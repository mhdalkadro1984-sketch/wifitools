package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.webkit.CookieManager
import android.webkit.HttpAuthHandler
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.io.ByteArrayInputStream
import com.example.data.router.RouterArabicTranslator
import com.example.data.router.RouterCatalog
import com.example.ui.theme.JetBrainsMonoFamily

data class RouterWebContext(
    val targetUrlOrIp: String,
    val brandNameAr: String? = null,
    val alternateIps: List<String> = emptyList(),
    val suggestedUsernames: List<String> = listOf("admin"),
    val suggestedPasswords: List<String> = emptyList()
)

private data class HttpAuthPrompt(
    val handler: HttpAuthHandler,
    val host: String,
    val realm: String
)

private data class JsDialogState(
    val message: String,
    val isConfirm: Boolean = false,
    val isPrompt: Boolean = false,
    val defaultValue: String = "",
    val jsResult: JsResult? = null,
    val jsPromptResult: JsPromptResult? = null
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RouterWebViewScreen(
    webContext: RouterWebContext,
    onClose: () -> Unit,
    onCopyUrl: (String) -> Unit
) {
    val context = LocalContext.current
    val initialUrl = remember(webContext.targetUrlOrIp) {
        normalizeRouterUrl(webContext.targetUrlOrIp, preferHttps = false)
    }

    var currentUrl by remember { mutableStateOf(initialUrl) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorDescription by remember { mutableStateOf<String?>(null) }
    var autoTriedAlternateScheme by remember { mutableStateOf(false) }
    var arabicTranslateEnabled by remember { mutableStateOf(true) }
    var desktopMode by remember { mutableStateOf(false) }
    var showGlossary by remember { mutableStateOf(false) }
    var pendingSslHandler by remember { mutableStateOf<Pair<SslErrorHandler, String>?>(null) }
    var pendingHttpAuth by remember { mutableStateOf<HttpAuthPrompt?>(null) }
    var pendingJsDialog by remember { mutableStateOf<JsDialogState?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val quickSwitchIps = remember(webContext) {
        buildList {
            val currentHost = webContext.targetUrlOrIp
                .removePrefix("http://")
                .removePrefix("https://")
                .substringBefore('/')
            add(currentHost)
            addAll(webContext.alternateIps)
            add("192.168.1.1")
            add("192.168.0.1")
            add("192.168.8.1")
            add("192.168.3.1")
            add("192.168.100.1")
        }.distinct().take(7)
    }

    val allowedRouterHosts = remember(quickSwitchIps) {
        quickSwitchIps.mapNotNull { candidate ->
            val candidateUrl = if (candidate.startsWith("http://", true) || candidate.startsWith("https://", true)) {
                candidate
            } else {
                "http://$candidate"
            }
            Uri.parse(candidateUrl).host?.lowercase()
        }.toSet()
    }

    val loadTarget: (String) -> Unit = { url ->
        errorDescription = null
        autoTriedAlternateScheme = false
        currentUrl = url
        webViewRef?.loadUrl(url)
    }

    val toggleProtocol: () -> Unit = {
        val nextUrl = if (currentUrl.startsWith("https://")) {
            "http://" + currentUrl.removePrefix("https://")
        } else {
            "https://" + currentUrl.removePrefix("http://")
        }
        loadTarget(nextUrl)
    }

    val applyDesktopMode: (Boolean) -> Unit = { enable ->
        desktopMode = enable
        webViewRef?.let { wv ->
            wv.settings.userAgentString = if (enable) {
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
            } else {
                WebSettings.getDefaultUserAgent(context)
            }
            wv.reload()
        }
    }

    val runArabicTranslation: (WebView?) -> Unit = { wv ->
        if (arabicTranslateEnabled && wv != null) {
            wv.evaluateJavascript(RouterArabicTranslator.buildTranslationScript(), null)
        }
    }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onClose()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingSslHandler?.first?.cancel()
            pendingHttpAuth?.handler?.cancel()
            pendingJsDialog?.jsResult?.cancel()
            pendingJsDialog?.jsPromptResult?.cancel()
            webViewRef?.destroy()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Arabic Top Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose, modifier = Modifier.testTag("webview_close_btn")) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق صفحة الراوتر")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = webContext.brandNameAr?.let { "إعدادات $it" } ?: "واجهة إعدادات الراوتر",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentUrl,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onCopyUrl(currentUrl) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ الرابط", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = {
                        errorDescription = null
                        webViewRef?.reload()
                    }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "إعادة التحميل", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)))
                        }
                    }) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = "فتح في المتصفح الخارجي", modifier = Modifier.size(20.dp))
                    }
                }

                // Controls Strip: Arabic translate, HTTP/HTTPS, Desktop mode, Glossary
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = arabicTranslateEnabled,
                        onClick = {
                            val next = !arabicTranslateEnabled
                            arabicTranslateEnabled = next
                            if (next) runArabicTranslation(webViewRef) else webViewRef?.reload()
                        },
                        leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("تعريب القوائم") },
                        modifier = Modifier.testTag("webview_translate_chip")
                    )
                    FilterChip(
                        selected = currentUrl.startsWith("https://"),
                        onClick = toggleProtocol,
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (currentUrl.startsWith("https://")) "HTTPS" else "HTTP") },
                        modifier = Modifier.testTag("webview_protocol_chip")
                    )
                    FilterChip(
                        selected = desktopMode,
                        onClick = { applyDesktopMode(!desktopMode) },
                        leadingIcon = { Icon(Icons.Rounded.DesktopWindows, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("سطح المكتب") },
                        modifier = Modifier.testTag("webview_desktop_chip")
                    )
                    FilterChip(
                        selected = showGlossary,
                        onClick = { showGlossary = !showGlossary },
                        leadingIcon = { Icon(Icons.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("قاموس عربي") }
                    )
                }

                // Quick IP Switcher Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickSwitchIps.forEach { ip ->
                        SuggestionChip(
                            onClick = { loadTarget(normalizeRouterUrl(ip, preferHttps = false)) },
                            label = {
                                Text(
                                    text = ip,
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }

                if (isLoading && loadProgress < 100) {
                    LinearProgressIndicator(
                        progress = { (loadProgress / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                }
            }
        }

        // Collapsible Arabic Glossary Strip
        AnimatedVisibility(visible = showGlossary) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RouterArabicTranslator.glossaryPairs.forEach { (en, ar) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text(
                                    text = en,
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = ar,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Main WebView or Friendly Arabic Error Overlay
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        val cm = CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, false)

                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.javaScriptCanOpenWindowsAutomatically = false
                        settings.setSupportZoom(true)
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                                isLoading = newProgress < 100
                            }

                            override fun onJsAlert(
                                view: WebView?,
                                url: String?,
                                message: String?,
                                result: JsResult?
                            ): Boolean {
                                pendingJsDialog = JsDialogState(
                                    message = message.orEmpty(),
                                    isConfirm = false,
                                    jsResult = result
                                )
                                return true
                            }

                            override fun onJsConfirm(
                                view: WebView?,
                                url: String?,
                                message: String?,
                                result: JsResult?
                            ): Boolean {
                                pendingJsDialog = JsDialogState(
                                    message = message.orEmpty(),
                                    isConfirm = true,
                                    jsResult = result
                                )
                                return true
                            }

                            override fun onJsPrompt(
                                view: WebView?,
                                url: String?,
                                message: String?,
                                defaultValue: String?,
                                result: JsPromptResult?
                            ): Boolean {
                                pendingJsDialog = JsDialogState(
                                    message = message.orEmpty(),
                                    isPrompt = true,
                                    defaultValue = defaultValue.orEmpty(),
                                    jsPromptResult = result
                                )
                                return true
                            }
                        }

                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                isLoading = true
                                errorDescription = null
                                if (!url.isNullOrBlank()) currentUrl = url
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                if (!url.isNullOrBlank()) currentUrl = url
                                runArabicTranslation(view)
                            }

                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): WebResourceResponse? {
                                val target = request?.url
                                val schemeAllowed = target?.scheme.equals("http", true) ||
                                    target?.scheme.equals("https", true)
                                val host = target?.host?.lowercase()
                                val hostAllowed = host != null &&
                                    host in allowedRouterHosts &&
                                    isPrivateRouterIpv4(host)
                                if (schemeAllowed && hostAllowed) return null

                                return WebResourceResponse(
                                    "text/plain",
                                    "UTF-8",
                                    403,
                                    "Blocked by router WebView policy",
                                    mapOf("Cache-Control" to "no-store"),
                                    ByteArrayInputStream(ByteArray(0))
                                )
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val target = request?.url ?: return true
                                if (!request.isForMainFrame) return false
                                val schemeAllowed = target.scheme.equals("http", true) || target.scheme.equals("https", true)
                                val hostAllowed = target.host?.lowercase()?.let { host ->
                                    host in allowedRouterHosts && isPrivateRouterIpv4(host)
                                } == true
                                if (!schemeAllowed || !hostAllowed) {
                                    isLoading = false
                                    errorDescription = "تم حظر الانتقال خارج واجهة الراوتر المحلية لحماية بيانات الشبكة. افتح الروابط الخارجية في المتصفح يدوياً إذا كنت تثق بها."
                                    return true
                                }
                                return false
                            }

                            override fun onReceivedHttpAuthRequest(
                                view: WebView?,
                                handler: HttpAuthHandler?,
                                host: String?,
                                realm: String?
                            ) {
                                if (handler != null) {
                                    pendingHttpAuth = HttpAuthPrompt(
                                        handler = handler,
                                        host = host.orEmpty(),
                                        realm = realm.orEmpty()
                                    )
                                }
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    val failingUrl = request.url?.toString().orEmpty()
                                    // Auto-fallback once between HTTP and HTTPS on local router gateways
                                    if (!autoTriedAlternateScheme && failingUrl.isNotBlank()) {
                                        autoTriedAlternateScheme = true
                                        val alt = if (failingUrl.startsWith("http://")) {
                                            "https://" + failingUrl.removePrefix("http://")
                                        } else {
                                            "http://" + failingUrl.removePrefix("https://")
                                        }
                                        view?.loadUrl(alt)
                                        currentUrl = alt
                                        return
                                    }
                                    isLoading = false
                                    errorDescription = error?.description?.toString()
                                        ?: "تعذر الاتصال بصفحة الراوتر على هذا العنوان."
                                }
                            }

                            override fun onReceivedSslError(
                                view: WebView?,
                                handler: SslErrorHandler?,
                                error: SslError?
                            ) {
                                if (handler != null) {
                                    val failingUrl = error?.url ?: currentUrl
                                    val host = Uri.parse(failingUrl).host.orEmpty()
                                    if (isPrivateRouterIpv4(host)) {
                                        pendingSslHandler = handler to failingUrl
                                    } else {
                                        handler.cancel()
                                        isLoading = false
                                        errorDescription = "تم حظر تجاوز شهادة الأمان لهذا العنوان. يسمح بتأكيد الشهادة الذاتية لعناوين الراوتر المحلية الخاصة فقط."
                                    }
                                }
                            }
                        }

                        webViewRef = this
                        loadUrl(initialUrl)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            if (errorDescription != null) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "تعذر فتح صفحة الراوتر",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "تأكد أن هاتفك متصل بنفس شبكة الواي فاي للراوتر (وليس بيانات الهاتف)، أو جرّب أحد العناوين البديلة بالأسفل.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { loadTarget(currentUrl) }) {
                                Text("إعادة المحاولة")
                            }
                            OutlinedButton(onClick = toggleProtocol) {
                                Text(if (currentUrl.startsWith("https://")) "تجربة HTTP" else "تجربة HTTPS")
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = "عناوين شائعة لأنواع الراوترات:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RouterCatalog.commonFallbackIps.take(6).forEach { ip ->
                                OutlinedButton(
                                    onClick = { loadTarget("http://$ip") },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(ip, fontFamily = JetBrainsMonoFamily)
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        TextButton(onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl)))
                            }
                        }) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("فتح في المتصفح الخارجي")
                        }
                    }
                }
            }
        }

        // Bottom Navigation Bar for WebView
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    IconButton(onClick = { webViewRef?.goBack() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                    IconButton(onClick = { webViewRef?.goForward() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "تقدم")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "يدعم جميع الراوترات + HTTP Auth",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    // HTTP Basic Auth Dialog (essential for TP-Link, D-Link, Netgear, Linksys, older ZTE)
    pendingHttpAuth?.let { auth ->
        val defaultUser = webContext.suggestedUsernames.firstOrNull { it != "بدون اسم مستخدم" && it != "فارغة" } ?: "admin"
        val defaultPass = webContext.suggestedPasswords.firstOrNull {
            it.length <= 16 && !it.contains(" ")
        } ?: "admin"
        var user by remember(auth) { mutableStateOf(defaultUser) }
        var pass by remember(auth) { mutableStateOf(defaultPass) }

        AlertDialog(
            onDismissRequest = {
                auth.handler.cancel()
                pendingHttpAuth = null
            },
            title = { Text("تسجيل الدخول للراوتر (${auth.host})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (auth.realm.isNotBlank()) {
                        Text(
                            text = auth.realm,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = user,
                        onValueChange = { user = it },
                        label = { Text("اسم المستخدم (Username)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pass,
                        onValueChange = { pass = it },
                        label = { Text("كلمة المرور (Password)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "مثال شائع: admin / admin أو راجع الملصق أسفل الراوتر.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    auth.handler.proceed(user, pass)
                    pendingHttpAuth = null
                }) {
                    Text("دخول")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    auth.handler.cancel()
                    pendingHttpAuth = null
                }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Native Arabic JS Alert / Confirm / Prompt Dialog
    pendingJsDialog?.let { dlg ->
        var promptValue by remember(dlg) { mutableStateOf(dlg.defaultValue) }
        AlertDialog(
            onDismissRequest = {
                dlg.jsResult?.cancel()
                dlg.jsPromptResult?.cancel()
                pendingJsDialog = null
            },
            title = { Text("تنبيه من صفحة الراوتر") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(dlg.message)
                    if (dlg.isPrompt) {
                        OutlinedTextField(
                            value = promptValue,
                            onValueChange = { promptValue = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (dlg.isPrompt) dlg.jsPromptResult?.confirm(promptValue)
                    else dlg.jsResult?.confirm()
                    pendingJsDialog = null
                }) {
                    Text("موافق")
                }
            },
            dismissButton = if (dlg.isConfirm || dlg.isPrompt) {
                {
                    TextButton(onClick = {
                        dlg.jsResult?.cancel()
                        dlg.jsPromptResult?.cancel()
                        pendingJsDialog = null
                    }) {
                        Text("إلغاء")
                    }
                }
            } else null
        )
    }

    // Explicit SSL warning for self-signed local router certificates
    pendingSslHandler?.let { (handler, url) ->
        AlertDialog(
            onDismissRequest = {
                handler.cancel()
                pendingSslHandler = null
            },
            title = { Text("شهادة الأمان غير موثوقة") },
            text = {
                Text("الراوترات المحلية غالباً تستخدم شهادة موقّعة ذاتياً. هل تريد المتابعة إلى ($url) على شبكتك المنزلية فقط؟")
            },
            confirmButton = {
                Button(onClick = {
                    handler.proceed()
                    pendingSslHandler = null
                }) {
                    Text("متابعة إلى الراوتر")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    handler.cancel()
                    pendingSslHandler = null
                }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

private fun normalizeRouterUrl(raw: String, preferHttps: Boolean): String {
    val clean = raw.trim()
    return when {
        clean.startsWith("http://") || clean.startsWith("https://") -> clean
        preferHttps -> "https://$clean"
        else -> "http://$clean"
    }
}
 
internal fun isPrivateRouterIpv4(host: String): Boolean {
    val octets = host.split('.').map { it.toIntOrNull() ?: return false }
    if (octets.size != 4 || octets.any { it !in 0..255 }) return false
    return when {
        octets[0] == 10 -> true
        octets[0] == 172 && octets[1] in 16..31 -> true
        octets[0] == 192 && octets[1] == 168 -> true
        octets[0] == 169 && octets[1] == 254 -> true
        else -> false
    }
}
