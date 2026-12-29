package com.example.data.network

import com.example.data.model.SpeedTestPhase
import com.example.data.model.SpeedTestState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import java.io.IOException
import kotlin.coroutines.resume
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class SpeedTestEngine(
    private val okHttpClient: OkHttpClient
) {
    fun runSpeedTest(): Flow<SpeedTestState> = channelFlow {
        val samples = mutableListOf<Float>()
        send(SpeedTestState(phase = SpeedTestPhase.PING, progress = 0.05f, serverLabel = "Cloudflare Global"))

        try {
            // 1. Warm up TCP/TLS handshake once (discarded from ping average)
            try {
                val warmupReq = Request.Builder()
                    .url("https://speed.cloudflare.com/__down?bytes=0")
                    .header("Cache-Control", "no-store")
                    .build()
                okHttpClient.newCall(warmupReq).awaitResponse().use { it.body?.close() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Warm-up is optional; a failed warm-up must not abort the measurement.
            }

            // 2. Measure Ping & Jitter over 5 requests
            val pingResults = mutableListOf<Double>()
            for (i in 1..5) {
                if (!isActive) return@channelFlow
                val startNs = System.nanoTime()
                val req = Request.Builder()
                    .url("https://speed.cloudflare.com/__down?bytes=0&_=${System.currentTimeMillis()}_$i")
                    .header("Cache-Control", "no-store")
                    .build()
                okHttpClient.newCall(req).awaitResponse().use { response ->
                    if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                    response.body?.close()
                }
                val rttMs = (System.nanoTime() - startNs) / 1_000_000.0
                pingResults.add(rttMs)
                send(
                    SpeedTestState(
                        phase = SpeedTestPhase.PING,
                        progress = 0.05f + (i / 5f) * 0.15f,
                        pingMs = pingResults.average(),
                        jitterMs = computeJitter(pingResults),
                        serverLabel = "Cloudflare Global"
                    )
                )
            }

            val finalPing = pingResults.average()
            val finalJitter = computeJitter(pingResults)

            // 3. Measure Download Speed (streaming 25 MB, capped at 8 seconds)
            send(
                SpeedTestState(
                    phase = SpeedTestPhase.DOWNLOAD,
                    progress = 0.22f,
                    pingMs = finalPing,
                    jitterMs = finalJitter
                )
            )

            val downloadMbps = run {
                val maxDurationMs = 8_000L
                val startMs = System.currentTimeMillis()
                var lastEmitMs = startMs
                var totalBytes = 0L
                var currentMbps = 0.0

                val req = Request.Builder()
                    .url("https://speed.cloudflare.com/__down?bytes=25000000")
                    .header("Cache-Control", "no-store")
                    .build()

                okHttpClient.newCall(req).awaitResponse().use { response ->
                    if (!response.isSuccessful) throw IOException("Download HTTP ${response.code}")
                    val stream = response.body?.byteStream() ?: throw IOException("Empty body")
                    val buffer = ByteArray(32 * 1024)
                    while (isActive) {
                        val read = stream.read(buffer)
                        if (read == -1) break
                        totalBytes += read
                        val nowMs = System.currentTimeMillis()
                        val elapsedSec = max((nowMs - startMs) / 1000.0, 0.05)
                        currentMbps = (totalBytes * 8.0) / (elapsedSec * 1_000_000.0)

                        if (nowMs - lastEmitMs >= 160L) {
                            lastEmitMs = nowMs
                            samples.add(currentMbps.toFloat())
                            val frac = min((nowMs - startMs).toFloat() / maxDurationMs.toFloat(), 1f)
                            send(
                                SpeedTestState(
                                    phase = SpeedTestPhase.DOWNLOAD,
                                    progress = 0.22f + frac * 0.43f,
                                    currentMbps = currentMbps,
                                    downloadMbps = currentMbps,
                                    pingMs = finalPing,
                                    jitterMs = finalJitter,
                                    samples = samples.takeLast(32)
                                )
                            )
                        }
                        if (nowMs - startMs >= maxDurationMs) break
                    }
                }
                currentMbps
            }

            samples.add(downloadMbps.toFloat())
            send(
                SpeedTestState(
                    phase = SpeedTestPhase.UPLOAD,
                    progress = 0.67f,
                    currentMbps = 0.0,
                    downloadMbps = downloadMbps,
                    pingMs = finalPing,
                    jitterMs = finalJitter,
                    samples = samples.takeLast(32)
                )
            )

            // 4. Measure Upload Speed with live progress polling
            val uploadTargetBytes = 6 * 1024 * 1024L
            val maxUploadMs = 7_000L
            val uploadedBytes = AtomicLong(0L)
            val uploadDone = AtomicBoolean(false)
            val uploadStartMs = System.currentTimeMillis()

            val uploadJob = async(Dispatchers.IO) {
                val chunk = ByteArray(32 * 1024) { 0x5A }
                val body = object : RequestBody() {
                    override fun contentType() = "application/octet-stream".toMediaType()
                    override fun writeTo(sink: BufferedSink) {
                        var written = 0L
                        while (written < uploadTargetBytes) {
                            if (System.currentTimeMillis() - uploadStartMs >= maxUploadMs) break
                            val toWrite = min(chunk.size.toLong(), uploadTargetBytes - written).toInt()
                            sink.write(chunk, 0, toWrite)
                            written += toWrite
                            uploadedBytes.set(written)
                        }
                        sink.flush()
                    }
                }

                val req = Request.Builder()
                    .url("https://speed.cloudflare.com/__up")
                    .post(body)
                    .header("Cache-Control", "no-store")
                    .build()

                try {
                    okHttpClient.newCall(req).awaitResponse().use { response ->
                        if (!response.isSuccessful) throw IOException("Upload HTTP ${response.code}")
                        response.body?.close()
                    }
                } finally {
                    uploadDone.set(true)
                }
            }

            while (!uploadDone.get() && isActive) {
                delay(160L)
                val nowMs = System.currentTimeMillis()
                val elapsedSec = max((nowMs - uploadStartMs) / 1000.0, 0.05)
                val mbps = (uploadedBytes.get() * 8.0) / (elapsedSec * 1_000_000.0)
                if (mbps > 0.01) {
                    samples.add(mbps.toFloat())
                }
                val frac = min((nowMs - uploadStartMs).toFloat() / maxUploadMs.toFloat(), 1f)
                send(
                    SpeedTestState(
                        phase = SpeedTestPhase.UPLOAD,
                        progress = 0.67f + frac * 0.30f,
                        currentMbps = mbps,
                        downloadMbps = downloadMbps,
                        uploadMbps = mbps,
                        pingMs = finalPing,
                        jitterMs = finalJitter,
                        samples = samples.takeLast(32)
                    )
                )
            }

            val uploadRes = try {
                uploadJob.await()
                Result.success(Unit)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Result.failure(error)
            }
            val elapsedSec = max((System.currentTimeMillis() - uploadStartMs) / 1000.0, 0.05)
            val finalUploadMbps = (uploadedBytes.get() * 8.0) / (elapsedSec * 1_000_000.0)
            if (uploadRes.isFailure && uploadedBytes.get() < 64_000L) {
                throw uploadRes.exceptionOrNull() ?: IOException("Upload failed")
            }

            send(
                SpeedTestState(
                    phase = SpeedTestPhase.DONE,
                    progress = 1f,
                    currentMbps = 0.0,
                    downloadMbps = downloadMbps,
                    uploadMbps = finalUploadMbps,
                    pingMs = finalPing,
                    jitterMs = finalJitter,
                    samples = (samples + finalUploadMbps.toFloat()).takeLast(32)
                )
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            send(
                SpeedTestState(
                    phase = SpeedTestPhase.ERROR,
                    progress = 0f,
                    errorMessage = "تعذر إكمال قياس السرعة. تأكد من اتصالك بالإنترنت وحاول مجدداً."
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun Call.awaitResponse(): Response = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { cancel() }
        enqueue(object : Callback {
            override fun onFailure(call: Call, error: IOException) {
                if (continuation.isActive) continuation.resumeWith(Result.failure(error))
            }

            override fun onResponse(call: Call, response: Response) {
                if (continuation.isActive) continuation.resume(response) else response.close()
            }
        })
    }

    private fun computeJitter(rtts: List<Double>): Double {
        if (rtts.size < 2) return 0.0
        var sumDiff = 0.0
        for (i in 1 until rtts.size) {
            sumDiff += abs(rtts[i] - rtts[i - 1])
        }
        return sumDiff / (rtts.size - 1)
    }
}
