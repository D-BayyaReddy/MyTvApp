package com.example.util

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream

enum class AdBlockerAggressiveness {
    STANDARD,
    AGGRESSIVE,
    MAXIMUM
}

data class AdBlockerConfig(
    val isEnabled: Boolean = true,
    val aggressiveness: AdBlockerAggressiveness = AdBlockerAggressiveness.MAXIMUM,
    val blockAds: Boolean = true,
    val blockPopups: Boolean = true,
    val blockRedirects: Boolean = true,
    val blockTrackers: Boolean = true,
    val blockAdIframes: Boolean = true,
    val blockMaliciousDomains: Boolean = true,
    val antiAdblockProtection: Boolean = true
)

data class AdBlockerStats(
    val adsBlocked: Long = 1284L,
    val trackersBlocked: Long = 347L,
    val popupsBlocked: Long = 29L,
    val redirectsBlocked: Long = 14L
)

enum class BlockReason {
    AD,
    TRACKER,
    POPUP,
    REDIRECT,
    MALICIOUS,
    IFRAME,
    NOT_BLOCKED
}

object AdBlocker {

    // ==========================================
    // ESSENTIAL SERVICES ALLOWLIST (NEVER BLOCK)
    // ==========================================
    val ESSENTIAL_WHITELIST_KEYWORDS = listOf(
        "challenges.cloudflare.com",
        "/cdn-cgi/",
        "cloudflare.com",
        "turnstile",
        "cf-chl",
        "hcaptcha.com",
        "recaptcha",
        "google.com/recaptcha",
        "gstatic.com/recaptcha",
        "gstatic.com",
        "accounts.google.com",
        "login",
        "signin"
    )

    // Streaming video extensions that must always be allowed for smooth media playback
    val VIDEO_EXTENSIONS = listOf(
        ".m3u8", ".ts", ".mp4", ".webm", ".m4s", ".mpd", ".key", ".vtt"
    )

    // Essential video and media delivery CDNs
    val VIDEO_CDNS = listOf(
        "megacloud",
        "vidstreaming",
        "streamtape",
        "vidcloud",
        "mp4upload",
        "doodstream",
        "filelions",
        "streamwish",
        "streamhide",
        "mixdrop",
        "bunnycdn",
        "cloudflarestream",
        "fastly",
        "akamai",
        "cloudfront.net",
        "storage.googleapis.com"
    )

    // ==========================================
    // KNOWN AD SERVING NETWORKS & CDNS
    // ==========================================
    val AD_DOMAINS = listOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adnxs.com",
        "adsterra.com",
        "monetag.com",
        "onclickmega.com",
        "trafficfactory.biz",
        "adk2x.com",
        "hilltopads.com",
        "richpush.co",
        "adreactor",
        "creative.hpyrdr",
        "mousetrap",
        "adsco",
        "a-ads.com",
        "mgid.com",
        "clickadu.com",
        "evadav.com",
        "rollerads.com",
        "ad-maven.com",
        "admaven.com",
        "juicyads",
        "trafficjunky",
        "ero-advertising",
        "realsrv.com",
        "tsyndicate.com",
        "yllix.com",
        "infolinks.com",
        "media.net",
        "adblade.com",
        "bidvertiser.com",
        "yieldmo.com",
        "adlightning",
        "propellerads.com",
        "exoclick.com",
        "syndication.exoclick.com",
        "exdynsrv.com",
        "bidgear.com",
        "adform.net",
        "criteo.com",
        "criteo.net",
        "pubmatic.com",
        "rubiconproject.com",
        "smartadserver.com",
        "sovrn.com",
        "teads.tv",
        "openx.net",
        "amazon-adsystem.com",
        "adtrue.com",
        "adsupply.com",
        "popcash.net",
        "popads.net"
    )

    // ==========================================
    // TRACKERS, ANALYTICS & PIXELS
    // ==========================================
    val TRACKER_DOMAINS = listOf(
        "google-analytics.com",
        "hotjar.com",
        "quantserve.com",
        "adroll.com",
        "scorecardresearch.com",
        "outbrain.com",
        "taboola.com",
        "revcontent.com",
        "chartbeat.com",
        "yandex.ru/metrika",
        "statcounter.com",
        "histats.com",
        "clicky.com",
        "crazyegg.com",
        "mouseflow.com",
        "fullstory.com",
        "mixpanel.com",
        "segment.io",
        "segment.com",
        "branch.io",
        "appsflyer.com",
        "adjust.com",
        "facebook.net/en_us/fbevents.js",
        "connect.facebook.net/signals",
        "tr.snapchat.com",
        "analytics.twitter.com"
    )

    // ==========================================
    // POP-UPS, POP-UNDERS & AD REDIRECT DOMAINS
    // ==========================================
    val POPUP_DOMAINS = listOf(
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "onclickmega.com",
        "clickadu.com",
        "evadav.com",
        "rollerads.com",
        "admaven.com",
        "ad-maven.com",
        "zeroredirect",
        "directrev.com",
        "popmyads.com",
        "popunder.net",
        "trafficstars.com"
    )

    val POPUP_PATTERNS = listOf(
        "/pop.js",
        "/popunder",
        "/popup.js",
        "/pop_under",
        "popup=1",
        "onclickpop",
        "adcash.com/script/java.php"
    )

    // ==========================================
    // MALICIOUS DOMAINS, CRYPTO MINERS & SPAM
    // ==========================================
    val MALICIOUS_DOMAINS = listOf(
        "coinhive.com",
        "coin-hive.com",
        "crypto-loot.com",
        "jsecoin.com",
        "authedmine.com",
        "minr.pw",
        "fakedownload",
        "notification-alert",
        "update-browser",
        "win-cleaner",
        "pushcrew.com",
        "notix.io",
        "pushengage.com",
        "onesignal.com/sdks",
        "subscribers.com",
        "system-warning",
        "virus-detected",
        "clean-mac",
        "android-security-update",
        "install-flash-player"
    )

    // ==========================================
    // AD IFRAMES & INTERSTITIAL PATTERNS
    // ==========================================
    val AD_IFRAME_PATTERNS = listOf(
        "/ads/iframe",
        "/adframe",
        "doubleclick.net/pagead/ads",
        "googlesyndication.com/safeframe",
        "/interstitial/",
        "/ad_frame",
        "/ad-container/iframe",
        "creative.hpyrdr.com",
        "syndication.exdynsrv.com/splash.php"
    )

    /**
     * Checks whether a URL matches the Essential Services Allowlist.
     * Cloudflare, Turnstile, CAPTCHA, and video streaming resources must NEVER be blocked.
     */
    fun isEssentialResource(url: String, currentHost: String?): Boolean {
        val lowerUrl = url.lowercase()

        // 1. Cloudflare, Turnstile, CAPTCHA
        for (essential in ESSENTIAL_WHITELIST_KEYWORDS) {
            if (lowerUrl.contains(essential)) {
                return true
            }
        }

        // 2. Essential first-party site resources
        if (!currentHost.isNullOrEmpty()) {
            val normalizedHost = currentHost.lowercase()
            try {
                val uri = Uri.parse(url)
                val requestHost = uri.host?.lowercase()
                if (requestHost != null && (requestHost == normalizedHost || requestHost.endsWith(".$normalizedHost"))) {
                    // Do not block first party unless it's explicitly a known ad path
                    if (!lowerUrl.contains("/pop.js") && !lowerUrl.contains("adsbygoogle")) {
                        return true
                    }
                }
            } catch (_: Exception) {}
        }

        // 3. Video streams and streaming CDNs
        for (ext in VIDEO_EXTENSIONS) {
            if (lowerUrl.contains(ext)) {
                return true
            }
        }
        for (cdn in VIDEO_CDNS) {
            if (lowerUrl.contains(cdn)) {
                return true
            }
        }

        return false
    }

    /**
     * Evaluates a network request against the active configuration and returns the block reason.
     */
    fun evaluateRequest(
        url: String?,
        currentHost: String?,
        config: AdBlockerConfig = AdBlockerConfig(),
        isSiteWhitelisted: Boolean = false
    ): BlockReason {
        if (url.isNullOrEmpty() || !config.isEnabled || isSiteWhitelisted) {
            return BlockReason.NOT_BLOCKED
        }

        // Never block essential Cloudflare, CAPTCHA, or video streaming resources
        if (isEssentialResource(url, currentHost)) {
            return BlockReason.NOT_BLOCKED
        }

        val lowerUrl = url.lowercase()

        // 1. Check Malicious Domains & Crypto Miners
        if (config.blockMaliciousDomains) {
            for (malicious in MALICIOUS_DOMAINS) {
                if (lowerUrl.contains(malicious)) {
                    return BlockReason.MALICIOUS
                }
            }
        }

        // 2. Check Pop-ups & Pop-unders
        if (config.blockPopups) {
            for (popDomain in POPUP_DOMAINS) {
                if (lowerUrl.contains(popDomain)) {
                    return BlockReason.POPUP
                }
            }
            for (popPattern in POPUP_PATTERNS) {
                if (lowerUrl.contains(popPattern)) {
                    return BlockReason.POPUP
                }
            }
        }

        // 3. Check Ad Iframes & Interstitials
        if (config.blockAdIframes) {
            for (iframePattern in AD_IFRAME_PATTERNS) {
                if (lowerUrl.contains(iframePattern)) {
                    return BlockReason.IFRAME
                }
            }
        }

        // 4. Check Trackers & Analytics
        if (config.blockTrackers) {
            for (tracker in TRACKER_DOMAINS) {
                if (lowerUrl.contains(tracker)) {
                    return BlockReason.TRACKER
                }
            }
            if (config.aggressiveness == AdBlockerAggressiveness.MAXIMUM) {
                if (lowerUrl.contains("/pixel") ||
                    lowerUrl.contains("/telemetry") ||
                    lowerUrl.contains("/beacon") && !lowerUrl.contains("cloudflare")
                ) {
                    return BlockReason.TRACKER
                }
            }
        }

        // 5. Check Ad Networks & Servers
        if (config.blockAds) {
            for (adDomain in AD_DOMAINS) {
                if (lowerUrl.contains(adDomain)) {
                    return BlockReason.AD
                }
            }
            if (lowerUrl.contains("adsbygoogle") ||
                lowerUrl.contains("/advert/banner") ||
                lowerUrl.contains("/ad_banner")
            ) {
                return BlockReason.AD
            }
        }

        // 6. Aggressiveness-specific rules
        if (config.aggressiveness == AdBlockerAggressiveness.MAXIMUM && config.blockAds) {
            if (lowerUrl.contains("/ads.js") ||
                lowerUrl.contains("banner_ad") ||
                lowerUrl.contains("/adserver/") ||
                lowerUrl.contains("/show_ads")
            ) {
                return BlockReason.AD
            }
        }

        return BlockReason.NOT_BLOCKED
    }

    /**
     * Determines whether a navigation URL or popup represents an ad redirect or pop-under.
     */
    fun isAdRedirectOrPopup(
        url: String?,
        currentHost: String?,
        config: AdBlockerConfig,
        isSiteWhitelisted: Boolean
    ): Boolean {
        if (url.isNullOrEmpty() || !config.isEnabled || isSiteWhitelisted) {
            return false
        }

        if (isEssentialResource(url, currentHost)) {
            return false
        }

        val reason = evaluateRequest(url, currentHost, config, isSiteWhitelisted)
        if (reason == BlockReason.POPUP && config.blockPopups) return true
        if (reason == BlockReason.REDIRECT && config.blockRedirects) return true
        if (reason == BlockReason.MALICIOUS && config.blockMaliciousDomains) return true
        if (reason == BlockReason.AD && config.blockAds) return true

        // Check for ad redirect query hops
        if (config.blockRedirects) {
            val lower = url.lowercase()
            if (lower.contains("clickout") ||
                lower.contains("aff_c?") ||
                lower.contains("ad_url=") ||
                lower.contains("dest_url=") && lower.contains("track")
            ) {
                return true
            }
        }

        return false
    }

    /**
     * Injected client-side cosmetic filter and anti-adblock protector script.
     */
    fun getInjectedProtectionScript(
        config: AdBlockerConfig,
        isSiteWhitelisted: Boolean
    ): String {
        if (!config.isEnabled || isSiteWhitelisted) {
            return ""
        }

        val sb = StringBuilder()
        sb.append("(function() {\n")
        sb.append("  try {\n")

        // 1. Anti-Adblock Protection: neutralize detection traps (FuckAdBlock, BlockAdBlock, etc.)
        if (config.antiAdblockProtection) {
            sb.append("""
                window.canRunAds = true;
                window.isAdBlockActive = false;
                window.fuckAdBlock = {
                    on: function(status, cb) { if(!status) { try{cb();}catch(e){} } return this; },
                    check: function() { return true; },
                    clearEvent: function() {}
                };
                window.blockAdBlock = window.fuckAdBlock;
                window.snackBar = window.snackBar || {};
            """.trimIndent())
            sb.append("\n")
        }

        // 2. Block Popups via window.open override if enabled
        if (config.blockPopups) {
            sb.append("""
                var originalOpen = window.open;
                window.open = function(url, target, features) {
                    if (!url) return null;
                    var lower = (url + '').toLowerCase();
                    if (lower.indexOf('pop') !== -1 || lower.indexOf('click') !== -1 || lower.indexOf('ad') !== -1) {
                        console.log('[AdBlocker] Blocked window.open popup: ' + url);
                        return null;
                    }
                    return originalOpen.apply(this, arguments);
                };
            """.trimIndent())
            sb.append("\n")
        }

        // 3. Cosmetic DOM cleanup of intrusive banner elements
        if (config.blockAds || config.blockAdIframes) {
            sb.append("""
                var removeAdElements = function() {
                    var selectors = [
                        'ins.adsbygoogle',
                        'div[class*=\"ad-container\"]',
                        'div[class*=\"ad-wrapper\"]',
                        'div[id*=\"ad-banner\"]',
                        'div[class*=\"banner-ad\"]',
                        'div[id*=\"advertisement\"]',
                        'iframe[src*=\"doubleclick\"]',
                        'iframe[src*=\"googlesyndication\"]',
                        'iframe[src*=\"popads\"]',
                        'iframe[src*=\"onclickmega\"]',
                        'iframe[src*=\"creative.hpyrdr\"]'
                    ];
                    try {
                        var elements = document.querySelectorAll(selectors.join(','));
                        elements.forEach(function(el) {
                            el.style.display = 'none';
                            el.style.visibility = 'hidden';
                            el.style.height = '0px';
                            el.style.pointerEvents = 'none';
                        });
                    } catch(e) {}
                };
                if (document.readyState === 'loading') {
                    document.addEventListener('DOMContentLoaded', removeAdElements);
                } else {
                    removeAdElements();
                }
                setInterval(removeAdElements, 1500);
            """.trimIndent())
            sb.append("\n")
        }

        sb.append("  } catch(e) {}\n")
        sb.append("})();")

        return sb.toString()
    }

    /**
     * Creates an empty WebResourceResponse to block ad requests cleanly.
     */
    fun createEmptyResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "UTF-8",
            ByteArrayInputStream(ByteArray(0))
        )
    }

    /**
     * Helper to test if a URL is an ad, tracker, popup or malicious resource.
     */
    fun isAd(url: String?, currentHost: String? = null): Boolean {
        return evaluateRequest(url, currentHost) != BlockReason.NOT_BLOCKED
    }
}
