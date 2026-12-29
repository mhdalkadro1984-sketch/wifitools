package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.NetworkRepository
import com.example.data.network.LanScanner
import com.example.data.network.NetworkDiagnostics
import com.example.data.network.NetworkInfoProvider
import com.example.data.network.SpeedTestEngine
import com.example.data.network.WifiScanner
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(application: Application) {
    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    val database: AppDatabase = AppDatabase.getInstance(application)
    val repository: NetworkRepository = NetworkRepository(application, database)
    val networkInfoProvider: NetworkInfoProvider = NetworkInfoProvider(application, okHttpClient)
    val speedTestEngine: SpeedTestEngine = SpeedTestEngine(okHttpClient)
    val lanScanner: LanScanner = LanScanner()
    val wifiScanner: WifiScanner = WifiScanner(application)
    val diagnostics: NetworkDiagnostics = NetworkDiagnostics()
}

class NetToolsApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
