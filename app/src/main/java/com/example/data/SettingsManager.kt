package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.util.AdBlockerAggressiveness
import com.example.util.AdBlockerConfig
import com.example.util.AdBlockerStats

class SettingsManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("anime_world_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_BRIGHTNESS = "key_brightness"
        private const val KEY_VOLUME = "key_volume"
        private const val KEY_MUTED = "key_muted"
        private const val KEY_BUBBLE_X = "key_bubble_x"
        private const val KEY_BUBBLE_Y = "key_bubble_y"

        // Ad Blocker Keys
        private const val KEY_AD_BLOCKER_ENABLED = "key_ad_blocker"
        private const val KEY_AD_BLOCKER_AGGRESSIVENESS = "key_ad_blocker_aggressiveness"
        private const val KEY_BLOCK_ADS = "key_block_ads"
        private const val KEY_BLOCK_POPUPS = "key_block_popups"
        private const val KEY_BLOCK_REDIRECTS = "key_block_redirects"
        private const val KEY_BLOCK_TRACKERS = "key_block_trackers"
        private const val KEY_BLOCK_AD_IFRAMES = "key_block_ad_iframes"
        private const val KEY_BLOCK_MALICIOUS_DOMAINS = "key_block_malicious_domains"
        private const val KEY_ANTI_ADBLOCK_PROTECTION = "key_anti_adblock_protection"

        // Statistics Keys
        private const val KEY_STATS_ADS_BLOCKED = "key_stats_ads_blocked"
        private const val KEY_STATS_TRACKERS_BLOCKED = "key_stats_trackers_blocked"
        private const val KEY_STATS_POPUPS_BLOCKED = "key_stats_popups_blocked"
        private const val KEY_STATS_REDIRECTS_BLOCKED = "key_stats_redirects_blocked"
        private const val KEY_STATS_INITIALIZED = "key_stats_initialized"

        // Whitelist Keys
        private const val KEY_WHITELISTED_SITES = "key_whitelisted_sites"
    }

    init {
        // Initialize baseline stats requested by default if not set
        if (!prefs.getBoolean(KEY_STATS_INITIALIZED, false)) {
            prefs.edit()
                .putBoolean(KEY_STATS_INITIALIZED, true)
                .putLong(KEY_STATS_ADS_BLOCKED, 1284L)
                .putLong(KEY_STATS_TRACKERS_BLOCKED, 347L)
                .putLong(KEY_STATS_POPUPS_BLOCKED, 29L)
                .putLong(KEY_STATS_REDIRECTS_BLOCKED, 14L)
                .apply()
        }
    }

    // ==========================================
    // AD BLOCKER CONFIGURATION
    // ==========================================
    var adBlockerEnabled: Boolean
        get() = prefs.getBoolean(KEY_AD_BLOCKER_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_AD_BLOCKER_ENABLED, value).apply()

    var aggressiveness: AdBlockerAggressiveness
        get() {
            val name = prefs.getString(KEY_AD_BLOCKER_AGGRESSIVENESS, AdBlockerAggressiveness.MAXIMUM.name)
            return try {
                AdBlockerAggressiveness.valueOf(name ?: AdBlockerAggressiveness.MAXIMUM.name)
            } catch (_: Exception) {
                AdBlockerAggressiveness.MAXIMUM
            }
        }
        set(value) = prefs.edit().putString(KEY_AD_BLOCKER_AGGRESSIVENESS, value.name).apply()

    var blockAds: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_ADS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_ADS, value).apply()

    var blockPopups: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_POPUPS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_POPUPS, value).apply()

    var blockRedirects: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_REDIRECTS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_REDIRECTS, value).apply()

    var blockTrackers: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_TRACKERS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_TRACKERS, value).apply()

    var blockAdIframes: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_AD_IFRAMES, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_AD_IFRAMES, value).apply()

    var blockMaliciousDomains: Boolean
        get() = prefs.getBoolean(KEY_BLOCK_MALICIOUS_DOMAINS, true)
        set(value) = prefs.edit().putBoolean(KEY_BLOCK_MALICIOUS_DOMAINS, value).apply()

    var antiAdblockProtection: Boolean
        get() = prefs.getBoolean(KEY_ANTI_ADBLOCK_PROTECTION, true)
        set(value) = prefs.edit().putBoolean(KEY_ANTI_ADBLOCK_PROTECTION, value).apply()

    fun getAdBlockerConfig(): AdBlockerConfig {
        return AdBlockerConfig(
            isEnabled = adBlockerEnabled,
            aggressiveness = aggressiveness,
            blockAds = blockAds,
            blockPopups = blockPopups,
            blockRedirects = blockRedirects,
            blockTrackers = blockTrackers,
            blockAdIframes = blockAdIframes,
            blockMaliciousDomains = blockMaliciousDomains,
            antiAdblockProtection = antiAdblockProtection
        )
    }

    // ==========================================
    // AD BLOCKER STATISTICS
    // ==========================================
    var statsAdsBlocked: Long
        get() = prefs.getLong(KEY_STATS_ADS_BLOCKED, 0L)
        set(value) = prefs.edit().putLong(KEY_STATS_ADS_BLOCKED, value).apply()

    var statsTrackersBlocked: Long
        get() = prefs.getLong(KEY_STATS_TRACKERS_BLOCKED, 0L)
        set(value) = prefs.edit().putLong(KEY_STATS_TRACKERS_BLOCKED, value).apply()

    var statsPopupsBlocked: Long
        get() = prefs.getLong(KEY_STATS_POPUPS_BLOCKED, 0L)
        set(value) = prefs.edit().putLong(KEY_STATS_POPUPS_BLOCKED, value).apply()

    var statsRedirectsBlocked: Long
        get() = prefs.getLong(KEY_STATS_REDIRECTS_BLOCKED, 0L)
        set(value) = prefs.edit().putLong(KEY_STATS_REDIRECTS_BLOCKED, value).apply()

    fun getAdBlockerStats(): AdBlockerStats {
        return AdBlockerStats(
            adsBlocked = statsAdsBlocked,
            trackersBlocked = statsTrackersBlocked,
            popupsBlocked = statsPopupsBlocked,
            redirectsBlocked = statsRedirectsBlocked
        )
    }

    fun incrementAdsBlocked(delta: Long = 1L) {
        statsAdsBlocked += delta
    }

    fun incrementTrackersBlocked(delta: Long = 1L) {
        statsTrackersBlocked += delta
    }

    fun incrementPopupsBlocked(delta: Long = 1L) {
        statsPopupsBlocked += delta
    }

    fun incrementRedirectsBlocked(delta: Long = 1L) {
        statsRedirectsBlocked += delta
    }

    fun clearStats() {
        prefs.edit()
            .putLong(KEY_STATS_ADS_BLOCKED, 0L)
            .putLong(KEY_STATS_TRACKERS_BLOCKED, 0L)
            .putLong(KEY_STATS_POPUPS_BLOCKED, 0L)
            .putLong(KEY_STATS_REDIRECTS_BLOCKED, 0L)
            .apply()
    }

    // ==========================================
    // SITE CONTROLS & WHITELIST
    // ==========================================
    fun getWhitelistedSites(): Set<String> {
        return prefs.getStringSet(KEY_WHITELISTED_SITES, emptySet())?.toSet() ?: emptySet()
    }

    fun isSiteWhitelisted(host: String): Boolean {
        if (host.isBlank()) return false
        val normalized = host.lowercase().trim()
        val sites = getWhitelistedSites()
        return sites.contains(normalized) || sites.any { normalized.endsWith(".$it") }
    }

    fun setSiteWhitelisted(host: String, whitelisted: Boolean) {
        if (host.isBlank()) return
        val normalized = host.lowercase().trim()
        val current = getWhitelistedSites().toMutableSet()
        if (whitelisted) {
            current.add(normalized)
        } else {
            current.remove(normalized)
        }
        prefs.edit().putStringSet(KEY_WHITELISTED_SITES, current).apply()
    }

    fun resetSiteRules() {
        prefs.edit().remove(KEY_WHITELISTED_SITES).apply()
    }

    // ==========================================
    // BRIGHTNESS, VOLUME, BUBBLE POSITION
    // ==========================================
    var brightness: Float
        get() = prefs.getFloat(KEY_BRIGHTNESS, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_BRIGHTNESS, value.coerceIn(0.15f, 1.0f)).apply()

    var volume: Float
        get() = prefs.getFloat(KEY_VOLUME, 1.0f)
        set(value) = prefs.edit().putFloat(KEY_VOLUME, value.coerceIn(0.0f, 1.0f)).apply()

    var isMuted: Boolean
        get() = prefs.getBoolean(KEY_MUTED, false)
        set(value) = prefs.edit().putBoolean(KEY_MUTED, value).apply()

    var bubblePosX: Float
        get() = prefs.getFloat(KEY_BUBBLE_X, -1f)
        set(value) = prefs.edit().putFloat(KEY_BUBBLE_X, value).apply()

    var bubblePosY: Float
        get() = prefs.getFloat(KEY_BUBBLE_Y, -1f)
        set(value) = prefs.edit().putFloat(KEY_BUBBLE_Y, value).apply()
}
