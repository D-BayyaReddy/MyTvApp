package com.example

import com.example.util.AdBlocker
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdBlockerTest {

    private val currentHost = "watchanimeworld.one"

    @Test
    fun `cloudflare challenges and turnstile must never be blocked`() {
        assertFalse(AdBlocker.isAd("https://challenges.cloudflare.com/turnstile/v0/api.js", currentHost))
        assertFalse(AdBlocker.isAd("https://watchanimeworld.one/cdn-cgi/challenge-platform/h/b/scripts/alpha/turnstile.js", currentHost))
        assertFalse(AdBlocker.isAd("https://watchanimeworld.one/cdn-cgi/scripts/cf-chl-widget.js", currentHost))
        assertFalse(AdBlocker.isAd("https://static.cloudflareinsights.com/beacon.min.js", currentHost))
        assertFalse(AdBlocker.isAd("https://www.google.com/recaptcha/api.js", currentHost))
        assertFalse(AdBlocker.isAd("https://www.gstatic.com/recaptcha/releases/123/recaptcha__en.js", currentHost))
    }

    @Test
    fun `essential website resources must never be blocked`() {
        assertFalse(AdBlocker.isAd("https://watchanimeworld.one/assets/app.js", currentHost))
        assertFalse(AdBlocker.isAd("https://watchanimeworld.one/css/style.css", currentHost))
        assertFalse(AdBlocker.isAd("https://api.watchanimeworld.one/v1/episodes", currentHost))
    }

    @Test
    fun `video streams and streaming CDNs must never be blocked`() {
        assertFalse(AdBlocker.isAd("https://megacloud.tv/embed-2/e-1/master.m3u8?token=xyz", currentHost))
        assertFalse(AdBlocker.isAd("https://vidstreaming.io/stream.mp4", currentHost))
        assertFalse(AdBlocker.isAd("https://streamtape.com/get_video?id=123", currentHost))
        assertFalse(AdBlocker.isAd("https://cdn.bunnycdn.net/hls/segment_001.ts", currentHost))
    }

    @Test
    fun `known ad networks and popups must be blocked`() {
        assertTrue(AdBlocker.isAd("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js", currentHost))
        assertTrue(AdBlocker.isAd("https://creative.hpyrdr.com/ad_banner.js", currentHost))
        assertTrue(AdBlocker.isAd("https://popads.net/serve/popunder.js", currentHost))
        assertTrue(AdBlocker.isAd("https://adsterra.com/direct_link", currentHost))
        assertTrue(AdBlocker.isAd("https://onclickmega.com/redirect?id=123", currentHost))
        assertTrue(AdBlocker.isAd("https://coinhive.com/lib/miner.min.js", currentHost))
    }

    @Test
    fun `evaluateRequest correctly identifies categories and respects whitelisting`() {
        val config = com.example.util.AdBlockerConfig()

        // Ad
        val adResult = AdBlocker.evaluateRequest(
            "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js",
            currentHost,
            config,
            isSiteWhitelisted = false
        )
        assertTrue(adResult == com.example.util.BlockReason.AD)

        // Tracker
        val trackerResult = AdBlocker.evaluateRequest(
            "https://www.google-analytics.com/analytics.js",
            currentHost,
            config,
            isSiteWhitelisted = false
        )
        assertTrue(trackerResult == com.example.util.BlockReason.TRACKER)

        // Popups
        val popupResult = AdBlocker.evaluateRequest(
            "https://popads.net/serve/popunder.js",
            currentHost,
            config,
            isSiteWhitelisted = false
        )
        assertTrue(popupResult == com.example.util.BlockReason.POPUP)

        // Whitelisted site should not be blocked
        val whitelistedResult = AdBlocker.evaluateRequest(
            "https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js",
            currentHost,
            config,
            isSiteWhitelisted = true
        )
        assertTrue(whitelistedResult == com.example.util.BlockReason.NOT_BLOCKED)
    }

    @Test
    fun `protection script contains cosmetic styles and anti-adblock neutralization`() {
        val config = com.example.util.AdBlockerConfig()
        val script = AdBlocker.getInjectedProtectionScript(config, isSiteWhitelisted = false)
        assertTrue(script.contains("el.style.display = 'none'"))
        assertTrue(script.contains("fuckAdBlock"))
        assertTrue(script.contains("adsbygoogle"))
    }
}
