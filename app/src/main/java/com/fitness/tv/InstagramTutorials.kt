package com.fitness.tv

import android.annotation.SuppressLint
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject

internal fun instagramLink(raw: String): String? {
    val match = Regex("""https://(?:www\.)?instagram\.com/(reel|p|tv)/([A-Za-z0-9_-]{1,64})/?(?:[?#].*)?""")
        .matchEntire(raw.trim()) ?: return null
    return "https://www.instagram.com/" + match.groupValues[1] + "/" + match.groupValues[2] + "/"
}

@SuppressLint("SetJavaScriptEnabled")
@Composable fun InstagramTutorials(name: String, active: Boolean) {
    val context = LocalContext.current
    val clips = remember(name) {
        runCatching {
            val json = context.assets.open("instagram_tutorials.json").bufferedReader().use { it.readText() }
            val list = JSONObject(json).getJSONArray("videos")
            (0 until list.length()).mapNotNull { i ->
                val item = list.optJSONObject(i) ?: return@mapNotNull null
                val title = item.optString("title").trim()
                val url = instagramLink(item.optString("url")) ?: return@mapNotNull null
                if (item.optString("exercise") == name && title.isNotEmpty()) title to url else null
            }
        }.getOrDefault(emptyList())
    }
    if (clips.isEmpty()) return
    var selected by remember(name) { mutableStateOf<String?>(null) }
    Shelf("Watch on Instagram", clips.map { it.first }) { selected = clips[it].second }
    val url = selected ?: return
    BackHandler { selected = null }
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        if (active) key(url) {
            AndroidView(modifier = Modifier.width(340.dp).height(405.dp), factory = { ctx ->
                WebView(ctx).apply {
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                            request.isForMainFrame && request.url.toString() != url + "embed/"
                    }
                    loadUrl(url + "embed/")
                }
            }, onRelease = { it.destroy() })
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Copy("Watch on your phone", 20, forgeGold, true)
            Copy("Scan if Instagram cannot play this clip on TV.", 16)
            LinkCode(url)
            Action("Close video") { selected = null }
        }
    }
}
