package com.example.data

import android.text.Html
import android.webkit.URLUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

class WebsiteRepository(
    private val websiteDao: WebsiteDao,
    scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) {
    val allWebsites: Flow<List<WebsiteEntity>> = websiteDao.getAllWebsites()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun getWebsitesList(): List<WebsiteEntity> = websiteDao.getWebsitesList()

    init {
        scope.launch {
            seedInitialWebsiteIfEmpty()
        }
    }

    suspend fun seedInitialWebsiteIfEmpty() {
        if (websiteDao.getCount() == 0) {
            websiteDao.insertWebsite(
                WebsiteEntity(
                    id = "default-watch-anime-world",
                    name = "Watch Anime World",
                    url = "https://watchanimeworld.one/",
                    iconUrl = "https://www.google.com/s2/favicons?domain=watchanimeworld.one&sz=128",
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    /**
     * Grabs the <title> from the given HTML URL or null if unreachable
     */
    suspend fun fetchSiteTitle(targetUrl: String): String? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(targetUrl)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Mobile Safari/537.36")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: return@withContext null
                    val pattern = Pattern.compile("<title[^>]*>(.*?)</title>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL)
                    val matcher = pattern.matcher(body)
                    if (matcher.find()) {
                        val raw = matcher.group(1)?.trim()
                        if (!raw.isNullOrBlank()) {
                            return@withContext Html.fromHtml(raw, Html.FROM_HTML_MODE_LEGACY).toString().trim()
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        null
    }

    /**
     * Adds a website. By default:
     * - Grabs the Favicon as an icon
     * - Grabs the Site title as a card title
     * Both can be customized/changed from the Admin Panel.
     */
    suspend fun addWebsite(
        rawUrl: String,
        customName: String? = null,
        customIconUrl: String? = null
    ): Result<WebsiteEntity> {
        val trimmedUrl = rawUrl.trim()

        if (trimmedUrl.isEmpty()) {
            return Result.failure(IllegalArgumentException("Website URL cannot be empty."))
        }

        val formattedUrl = when {
            trimmedUrl.startsWith("http://", ignoreCase = true) ||
            trimmedUrl.startsWith("https://", ignoreCase = true) -> trimmedUrl
            trimmedUrl.contains("://") -> return Result.failure(IllegalArgumentException("Only HTTP or HTTPS protocols are supported."))
            else -> "https://$trimmedUrl"
        }

        val host = try {
            val uri = URI(formattedUrl)
            val h = uri.host
            if (h.isNullOrBlank() || !h.contains(".") || (!URLUtil.isHttpUrl(formattedUrl) && !URLUtil.isHttpsUrl(formattedUrl))) {
                return Result.failure(IllegalArgumentException("Please enter a valid website URL."))
            }
            h
        } catch (e: Exception) {
            return Result.failure(IllegalArgumentException("Please enter a valid website URL."))
        }

        val cleanHost = if (host.startsWith("www.")) host.removePrefix("www.") else host

        // Site title: If customName provided in admin panel, use it; otherwise grab site title by default
        val resolvedName = if (!customName.isNullOrBlank()) {
            customName.trim()
        } else {
            val remoteTitle = fetchSiteTitle(formattedUrl)
            if (!remoteTitle.isNullOrBlank()) {
                remoteTitle
            } else {
                // Prettify host as title fallback
                cleanHost.split(".").firstOrNull()?.replaceFirstChar { it.uppercase() } ?: cleanHost
            }
        }

        // Favicon: If customIconUrl provided in admin panel, use it; otherwise grab favicon by default
        val resolvedIconUrl = if (!customIconUrl.isNullOrBlank()) {
            customIconUrl.trim()
        } else {
            "https://www.google.com/s2/favicons?domain=$cleanHost&sz=128"
        }

        val newWebsite = WebsiteEntity(
            id = UUID.randomUUID().toString(),
            name = resolvedName,
            url = formattedUrl,
            iconUrl = resolvedIconUrl,
            createdAt = System.currentTimeMillis()
        )

        websiteDao.insertWebsite(newWebsite)
        return Result.success(newWebsite)
    }

    suspend fun addWebsite(name: String, rawUrl: String): Result<WebsiteEntity> {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Website name cannot be empty."))
        }
        return addWebsite(rawUrl = rawUrl, customName = trimmedName, customIconUrl = null)
    }

    suspend fun removeWebsite(id: String) {
        websiteDao.deleteWebsite(id)
    }
}
