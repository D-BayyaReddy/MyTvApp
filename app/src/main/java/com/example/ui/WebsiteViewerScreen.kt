package com.example.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.WebsiteEntity
import com.example.ui.theme.AnimeAccentCyan
import com.example.ui.theme.AnimeAccentIndigo
import com.example.ui.theme.AnimeBorder
import com.example.ui.theme.AnimeDarkBackground
import com.example.ui.theme.AnimeDarkSurface
import com.example.ui.theme.AnimeDarkSurfaceElevated
import com.example.ui.theme.AnimeDarkSurfaceVariant
import com.example.ui.theme.AnimeError
import com.example.ui.theme.AnimePrimaryViolet
import com.example.ui.theme.AnimeTextPrimary
import com.example.ui.theme.AnimeTextSecondary
import com.example.util.AdBlocker
import com.example.util.AdBlockerAggressiveness
import com.example.util.AdBlockerConfig
import com.example.util.AdBlockerStats
import com.example.util.BlockReason
import java.net.URI

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebsiteViewerScreen(
    website: WebsiteEntity,
    brightness: Float,
    volume: Float,
    isMuted: Boolean,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onNavigateHome: () -> Unit,
    savedBubblePos: Pair<Float, Float>,
    onSaveBubblePos: (Float, Float) -> Unit,
    adBlockerConfig: AdBlockerConfig = AdBlockerConfig(),
    adBlockerStats: AdBlockerStats = AdBlockerStats(),
    whitelistedSites: Set<String> = emptySet(),
    onToggleMasterAdBlocker: (Boolean) -> Unit = {},
    onSetAggressiveness: (AdBlockerAggressiveness) -> Unit = {},
    onToggleBlockAds: (Boolean) -> Unit = {},
    onToggleBlockPopups: (Boolean) -> Unit = {},
    onToggleBlockRedirects: (Boolean) -> Unit = {},
    onToggleBlockTrackers: (Boolean) -> Unit = {},
    onToggleBlockAdIframes: (Boolean) -> Unit = {},
    onToggleBlockMalicious: (Boolean) -> Unit = {},
    onToggleAntiAdblock: (Boolean) -> Unit = {},
    onClearStats: () -> Unit = {},
    onToggleSiteWhitelist: (String) -> Unit = {},
    onResetSiteRules: () -> Unit = {},
    onRecordAdBlocked: () -> Unit = {},
    onRecordTrackerBlocked: () -> Unit = {},
    onRecordPopupBlocked: () -> Unit = {},
    onRecordRedirectBlocked: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var webViewInstance by remember { mutableStateOf<WebView?>(null) }
    var pageLoadingProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var currentHost by remember { mutableStateOf<String?>(null) }

    // Full-screen video state
    var customView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    // Extract initial host for ad blocker whitelist
    LaunchedEffect(website.url) {
        currentHost = try {
            URI(website.url).host
        } catch (_: Exception) {
            null
        }
    }

    val isCurrentSiteWhitelisted = remember(currentHost, whitelistedSites) {
        currentHost?.let {
            val norm = it.lowercase().trim()
            whitelistedSites.contains(norm) || whitelistedSites.any { w -> norm.endsWith(".$w") }
        } ?: false
    }

    // Dynamic HTML5 media volume adjustment via JavaScript injection
    LaunchedEffect(volume, isMuted, webViewInstance) {
        val targetVolume = if (isMuted) 0f else volume
        val js = """
            (function() {
                try {
                    var vol = $targetVolume;
                    var muted = $isMuted;
                    var elements = document.querySelectorAll('video, audio');
                    elements.forEach(function(el) {
                        el.volume = vol;
                        el.muted = muted;
                    });
                } catch(e) {}
            })();
        """.trimIndent()
        webViewInstance?.evaluateJavascript(js, null)
    }

    // Android hardware Back navigation: Custom View (fullscreen video) -> WebView history -> Home
    BackHandler {
        if (customView != null) {
            customViewCallback?.onCustomViewHidden()
            customView = null
            customViewCallback = null
        } else if (webViewInstance?.canGoBack() == true) {
            webViewInstance?.goBack()
        } else {
            onNavigateHome()
        }
    }

    // Clean up WebView resources on disposal
    DisposableEffect(Unit) {
        onDispose {
            webViewInstance?.let { wv ->
                wv.stopLoading()
                wv.destroy()
            }
            webViewInstance = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("website_viewer_screen")
    ) {
        // Fitted Top Navigation Bar (Positioned above WebView so it never covers content)
        if (customView == null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AnimeDarkSurface,
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            IconButton(
                                onClick = { onNavigateHome() },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("viewer_home_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Home,
                                    contentDescription = "Home",
                                    tint = AnimeTextPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (webViewInstance?.canGoBack() == true) {
                                        webViewInstance?.goBack()
                                    } else {
                                        onNavigateHome()
                                    }
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("viewer_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = AnimeTextPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            Column(modifier = Modifier.padding(end = 8.dp)) {
                                Text(
                                    text = website.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AnimeTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = currentHost ?: website.url,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AnimeTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Right actions: Shield status badge & Reload
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (adBlockerConfig.isEnabled && !isCurrentSiteWhitelisted) AnimeAccentCyan.copy(alpha = 0.2f) else AnimeDarkSurfaceElevated,
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                Text(
                                    text = if (isCurrentSiteWhitelisted) "SHIELD OFF" else if (adBlockerConfig.isEnabled) "🛡️ BLOCKED" else "OFF",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isCurrentSiteWhitelisted) AnimeError else if (adBlockerConfig.isEnabled) AnimeAccentCyan else AnimeTextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    hasError = false
                                    errorMessage = null
                                    webViewInstance?.reload()
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("viewer_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh",
                                    tint = AnimeAccentCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Progress indicator line directly under the top bar
                    if (isLoading && pageLoadingProgress in 1..99) {
                        LinearProgressIndicator(
                            progress = { pageLoadingProgress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                            color = AnimeAccentCyan,
                            trackColor = Color.Transparent
                        )
                    }
                }
            }
        }

        // Web Content & Overlays Container (fills remaining viewport without covering)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            // Full screen native Android WebView
            AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )

                    // Robust modern configuration
                    val webSettings = settings
                    webSettings.javaScriptEnabled = true
                    webSettings.domStorageEnabled = true
                    webSettings.databaseEnabled = true
                    webSettings.useWideViewPort = true
                    webSettings.loadWithOverviewMode = true
                    webSettings.setSupportZoom(true)
                    webSettings.builtInZoomControls = true
                    webSettings.displayZoomControls = false
                    webSettings.mediaPlaybackRequiresUserGesture = false
                    webSettings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    webSettings.javaScriptCanOpenWindowsAutomatically = true
                    webSettings.setSupportMultipleWindows(true)
                    webSettings.allowContentAccess = true
                    webSettings.allowFileAccess = false
                    webSettings.cacheMode = WebSettings.LOAD_DEFAULT

                    // Configure clean modern Android Chrome User-Agent
                    val defaultUA = webSettings.userAgentString ?: ""
                    val cleanUA = if (defaultUA.contains("Version/4.0") || defaultUA.contains("; wv") || defaultUA.contains(";wv")) {
                        defaultUA
                            .replace("Version/4.0 ", "")
                            .replace("; wv", "")
                            .replace(";wv", "")
                    } else {
                        "Mozilla/5.0 (Linux; Android 14; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36"
                    }
                    webSettings.userAgentString = cleanUA

                    // Cookies & Sessions (essential for Cloudflare Turnstile & session persistence)
                    val cookieManager = CookieManager.getInstance()
                    cookieManager.setAcceptCookie(true)
                    cookieManager.setAcceptThirdPartyCookies(this, true)

                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val requestUrl = request?.url?.toString() ?: return null

                            val siteWhitelisted = currentHost?.let {
                                val norm = it.lowercase().trim()
                                whitelistedSites.contains(norm) || whitelistedSites.any { w -> norm.endsWith(".$w") }
                            } ?: false

                            // Real Ad Blocker filtering
                            val blockReason = AdBlocker.evaluateRequest(
                                url = requestUrl,
                                currentHost = currentHost,
                                config = adBlockerConfig,
                                isSiteWhitelisted = siteWhitelisted
                            )

                            if (blockReason != BlockReason.NOT_BLOCKED) {
                                when (blockReason) {
                                    BlockReason.AD -> onRecordAdBlocked()
                                    BlockReason.TRACKER -> onRecordTrackerBlocked()
                                    BlockReason.POPUP -> onRecordPopupBlocked()
                                    BlockReason.REDIRECT -> onRecordRedirectBlocked()
                                    BlockReason.MALICIOUS, BlockReason.IFRAME -> onRecordAdBlocked()
                                    else -> {}
                                }
                                return AdBlocker.createEmptyResponse()
                            }

                            return super.shouldInterceptRequest(view, request)
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val url = request?.url?.toString() ?: return false

                            val siteWhitelisted = currentHost?.let {
                                val norm = it.lowercase().trim()
                                whitelistedSites.contains(norm) || whitelistedSites.any { w -> norm.endsWith(".$w") }
                            } ?: false

                            // Prevent ad popups / redirects when ad blocker is active
                            if (adBlockerConfig.isEnabled && !siteWhitelisted) {
                                if (AdBlocker.isAdRedirectOrPopup(url, currentHost, adBlockerConfig, siteWhitelisted)) {
                                    onRecordRedirectBlocked()
                                    return true
                                }
                            }

                            // Handle external non-http protocols safely (e.g., mailto, tel, intent)
                            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                                return true
                            }

                            return false
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            isLoading = true
                            hasError = false
                            errorMessage = null
                            if (!url.isNullOrEmpty()) {
                                try {
                                    currentHost = URI(url).host
                                } catch (_: Exception) {}
                            }

                            // Cloudflare and Turnstile compatibility injection
                            val compatJs = """
                                try {
                                    if (navigator.webdriver) {
                                        Object.defineProperty(navigator, 'webdriver', { get: function() { return undefined; } });
                                    }
                                    if (!window.chrome) {
                                        window.chrome = { runtime: {} };
                                    }
                                } catch(e) {}
                            """.trimIndent()
                            view?.evaluateJavascript(compatJs, null)

                            // Page-level cosmetic ad cleanup & anti-adblock neutralization
                            val siteWhitelisted = currentHost?.let {
                                val norm = it.lowercase().trim()
                                whitelistedSites.contains(norm) || whitelistedSites.any { w -> norm.endsWith(".$w") }
                            } ?: false

                            val protectionScript = AdBlocker.getInjectedProtectionScript(adBlockerConfig, siteWhitelisted)
                            if (protectionScript.isNotEmpty()) {
                                view?.evaluateJavascript(protectionScript, null)
                            }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            isLoading = false
                            CookieManager.getInstance().flush()

                            // Apply volume settings to media elements on the loaded page
                            val targetVolume = if (isMuted) 0f else volume
                            val volJs = """
                                (function() {
                                    try {
                                        var vol = $targetVolume;
                                        var muted = $isMuted;
                                        var elements = document.querySelectorAll('video, audio');
                                        elements.forEach(function(el) {
                                            el.volume = vol;
                                            el.muted = muted;
                                        });
                                    } catch(e) {}
                                })();
                            """.trimIndent()
                            view?.evaluateJavascript(volJs, null)

                            // Reinforce cosmetic ad removal on complete page rendering
                            val siteWhitelisted = currentHost?.let {
                                val norm = it.lowercase().trim()
                                whitelistedSites.contains(norm) || whitelistedSites.any { w -> norm.endsWith(".$w") }
                            } ?: false

                            val protectionScript = AdBlocker.getInjectedProtectionScript(adBlockerConfig, siteWhitelisted)
                            if (protectionScript.isNotEmpty()) {
                                view?.evaluateJavascript(protectionScript, null)
                            }
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            super.onReceivedError(view, request, error)
                            if (request?.isForMainFrame == true) {
                                hasError = true
                                errorMessage = error?.description?.toString() ?: "Network error occurred"
                            }
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            super.onProgressChanged(view, newProgress)
                            pageLoadingProgress = newProgress
                            if (newProgress >= 100) {
                                isLoading = false
                            }
                        }

                        // Fullscreen Video Support
                        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                            if (customView != null) {
                                callback?.onCustomViewHidden()
                                return
                            }
                            customView = view
                            customViewCallback = callback
                        }

                        override fun onHideCustomView() {
                            customViewCallback?.onCustomViewHidden()
                            customView = null
                            customViewCallback = null
                        }

                        override fun onCreateWindow(
                            view: WebView?,
                            isDialog: Boolean,
                            isUserGesture: Boolean,
                            resultMsg: Message?
                        ): Boolean {
                            if (resultMsg != null) {
                                val transport = resultMsg.obj as? WebView.WebViewTransport
                                val popupWebView = WebView(view?.context ?: context).apply {
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(
                                            v: WebView?,
                                            req: WebResourceRequest?
                                        ): Boolean {
                                            val popupUrl = req?.url?.toString() ?: return false
                                            val siteWhitelisted = currentHost?.let {
                                                val norm = it.lowercase().trim()
                                                whitelistedSites.contains(norm) || whitelistedSites.any { w -> norm.endsWith(".$w") }
                                            } ?: false

                                            if (adBlockerConfig.isEnabled && !siteWhitelisted &&
                                                AdBlocker.isAdRedirectOrPopup(popupUrl, currentHost, adBlockerConfig, siteWhitelisted)
                                            ) {
                                                onRecordPopupBlocked()
                                                return true
                                            }
                                            view?.loadUrl(popupUrl)
                                            return true
                                        }
                                    }
                                }
                                transport?.webView = popupWebView
                                resultMsg.sendToTarget()
                                return true
                            }
                            return false
                        }
                    }

                    loadUrl(website.url)
                    webViewInstance = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Custom View Overlay for Fullscreen HTML5 Video
        if (customView != null) {
            AndroidView(
                factory = {
                    FrameLayout(it).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setBackgroundColor(android.graphics.Color.BLACK)
                        customView?.let { cv ->
                            (cv.parent as? ViewGroup)?.removeView(cv)
                            addView(
                                cv,
                                FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    FrameLayout.LayoutParams.MATCH_PARENT
                                )
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Error display card with Retry button
        if (hasError && customView == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .clip(RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = AnimeDarkSurface),
                    border = CardDefaults.outlinedCardBorder()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = AnimeError.copy(alpha = 0.15f),
                            modifier = Modifier.size(54.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = AnimeError,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Connection Issue",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AnimeTextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = errorMessage ?: "Could not load the page. Please check your network.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AnimeTextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onNavigateHome() },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Go Home")
                            }
                            Button(
                                onClick = {
                                    hasError = false
                                    errorMessage = null
                                    webViewInstance?.reload()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AnimePrimaryViolet),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry")
                            }
                        }
                    }
                }
            }
        }

        // Application-level dark overlay for display brightness control
        if (brightness < 1.0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (1.0f - brightness) * 0.85f))
            )
        }

        // Draggable Floating Utility Bubble while browsing
        if (customView == null) {
            FloatingUtilityBubble(
                brightness = brightness,
                volume = volume,
                isMuted = isMuted,
                onBrightnessChange = onBrightnessChange,
                onVolumeChange = onVolumeChange,
                onToggleMute = onToggleMute,
                savedPos = savedBubblePos,
                onSavePos = onSaveBubblePos,
                adBlockerConfig = adBlockerConfig,
                adBlockerStats = adBlockerStats,
                currentHost = currentHost ?: "watchanimeworld.one",
                isCurrentSiteWhitelisted = isCurrentSiteWhitelisted,
                whitelistedSitesCount = whitelistedSites.size,
                onToggleMasterAdBlocker = onToggleMasterAdBlocker,
                onSetAggressiveness = onSetAggressiveness,
                onToggleBlockAds = onToggleBlockAds,
                onToggleBlockPopups = onToggleBlockPopups,
                onToggleBlockRedirects = onToggleBlockRedirects,
                onToggleBlockTrackers = onToggleBlockTrackers,
                onToggleBlockAdIframes = onToggleBlockAdIframes,
                onToggleBlockMalicious = onToggleBlockMalicious,
                onToggleAntiAdblock = onToggleAntiAdblock,
                onClearStats = onClearStats,
                onToggleSiteWhitelist = {
                    currentHost?.let { onToggleSiteWhitelist(it) }
                },
                onResetSiteRules = onResetSiteRules,
                onNavigateHome = onNavigateHome,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
}
