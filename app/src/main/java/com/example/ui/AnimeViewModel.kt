package com.example.ui

import android.app.Application
import android.media.AudioManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.SettingsManager
import com.example.data.WebsiteEntity
import com.example.data.WebsiteRepository
import com.example.util.AdBlockerAggressiveness
import com.example.util.AdBlockerConfig
import com.example.util.AdBlockerStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AnimeViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getInstance(application)
    private val repository = WebsiteRepository(database.websiteDao(), viewModelScope)
    private val settingsManager = SettingsManager(application)
    private val audioManager = application.getSystemService(Application.AUDIO_SERVICE) as? AudioManager

    val websites: StateFlow<List<WebsiteEntity>> = repository.allWebsites
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _currentScreen = MutableStateFlow<Screen>(Screen.Home)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _brightness = MutableStateFlow(settingsManager.brightness)
    val brightness: StateFlow<Float> = _brightness.asStateFlow()

    private val _volume = MutableStateFlow(settingsManager.volume)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _isMuted = MutableStateFlow(settingsManager.isMuted)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    // Ad Blocker Full Configuration
    private val _adBlockerConfig = MutableStateFlow(settingsManager.getAdBlockerConfig())
    val adBlockerConfig: StateFlow<AdBlockerConfig> = _adBlockerConfig.asStateFlow()

    // Backward-compatible Boolean flow
    val adBlockerEnabled: StateFlow<Boolean> = MutableStateFlow(settingsManager.adBlockerEnabled)

    // Ad Blocker Statistics
    private val _adBlockerStats = MutableStateFlow(settingsManager.getAdBlockerStats())
    val adBlockerStats: StateFlow<AdBlockerStats> = _adBlockerStats.asStateFlow()

    // Whitelisted Sites
    private val _whitelistedSites = MutableStateFlow(settingsManager.getWhitelistedSites())
    val whitelistedSites: StateFlow<Set<String>> = _whitelistedSites.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun selectWebsite(website: WebsiteEntity) {
        _currentScreen.value = Screen.WebsiteViewer(website)
    }

    fun navigateHome() {
        _currentScreen.value = Screen.Home
    }

    fun openAdminPanel() {
        _currentScreen.value = Screen.AdminPanel
    }

    fun addWebsite(name: String, rawUrl: String, onResult: (Boolean, String) -> Unit) {
        addWebsite(rawUrl = rawUrl, customName = name.ifBlank { null }, customIconUrl = null, onResult = onResult)
    }

    fun addWebsite(rawUrl: String, customName: String? = null, customIconUrl: String? = null, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val result = repository.addWebsite(rawUrl = rawUrl, customName = customName, customIconUrl = customIconUrl)
            if (result.isSuccess) {
                val added = result.getOrNull()
                val msg = "Added '${added?.name ?: "Website"}' successfully."
                _statusMessage.value = msg
                onResult(true, msg)
            } else {
                val errorMsg = result.exceptionOrNull()?.message ?: "Failed to add website."
                onResult(false, errorMsg)
            }
        }
    }

    fun removeWebsite(id: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            repository.removeWebsite(id)
            val msg = "Website removed."
            _statusMessage.value = msg
            onResult(msg)
        }
    }

    fun setBrightness(value: Float) {
        val clamped = value.coerceIn(0.15f, 1.0f)
        _brightness.value = clamped
        settingsManager.brightness = clamped
    }

    fun setVolume(value: Float) {
        val clamped = value.coerceIn(0.0f, 1.0f)
        _volume.value = clamped
        settingsManager.volume = clamped
        if (_isMuted.value && clamped > 0f) {
            _isMuted.value = false
            settingsManager.isMuted = false
        }
        applySystemAudioFallback(clamped, _isMuted.value)
    }

    fun toggleMute() {
        val newMuted = !_isMuted.value
        _isMuted.value = newMuted
        settingsManager.isMuted = newMuted
        applySystemAudioFallback(_volume.value, newMuted)
    }

    // ==========================================
    // AD BLOCKER CONTROLS
    // ==========================================
    fun setAdBlockerEnabled(enabled: Boolean) {
        settingsManager.adBlockerEnabled = enabled
        _adBlockerConfig.value = settingsManager.getAdBlockerConfig()
    }

    fun toggleAdBlocker() {
        val newState = !_adBlockerConfig.value.isEnabled
        setAdBlockerEnabled(newState)
    }

    fun setAggressiveness(aggressiveness: AdBlockerAggressiveness) {
        settingsManager.aggressiveness = aggressiveness
        _adBlockerConfig.value = settingsManager.getAdBlockerConfig()
    }

    fun setBlockAds(enabled: Boolean) {
        settingsManager.blockAds = enabled
        _adBlockerConfig.value = settingsManager.getAdBlockerConfig()
    }

    fun setBlockPopups(enabled: Boolean) {
        settingsManager.blockPopups = enabled
        _adBlockerConfig.value = settingsManager.getAdBlockerConfig()
    }

    fun setBlockRedirects(enabled: Boolean) {
        settingsManager.blockRedirects = enabled
        _adBlockerConfig.value = settingsManager.getAdBlockerConfig()
    }

    fun setBlockTrackers(enabled: Boolean) {
        settingsManager.blockTrackers = enabled
        _adBlockerConfig.value = settingsManager.getAdBlockerConfig()
    }

    fun setBlockAdIframes(enabled: Boolean) {
        settingsManager.blockAdIframes = enabled
        _adBlockerConfig.value = settingsManager.getAdBlockerConfig()
    }

    fun setBlockMaliciousDomains(enabled: Boolean) {
        settingsManager.blockMaliciousDomains = enabled
        _adBlockerConfig.value = settingsManager.getAdBlockerConfig()
    }

    fun setAntiAdblockProtection(enabled: Boolean) {
        settingsManager.antiAdblockProtection = enabled
        _adBlockerConfig.value = settingsManager.getAdBlockerConfig()
    }

    // ==========================================
    // AD BLOCKER STATS
    // ==========================================
    fun recordAdBlocked() {
        settingsManager.incrementAdsBlocked(1L)
        _adBlockerStats.value = settingsManager.getAdBlockerStats()
    }

    fun recordTrackerBlocked() {
        settingsManager.incrementTrackersBlocked(1L)
        _adBlockerStats.value = settingsManager.getAdBlockerStats()
    }

    fun recordPopupBlocked() {
        settingsManager.incrementPopupsBlocked(1L)
        _adBlockerStats.value = settingsManager.getAdBlockerStats()
    }

    fun recordRedirectBlocked() {
        settingsManager.incrementRedirectsBlocked(1L)
        _adBlockerStats.value = settingsManager.getAdBlockerStats()
    }

    fun clearStats() {
        settingsManager.clearStats()
        _adBlockerStats.value = settingsManager.getAdBlockerStats()
    }

    // ==========================================
    // SITE CONTROLS / WHITELIST
    // ==========================================
    fun isSiteWhitelisted(host: String): Boolean {
        return settingsManager.isSiteWhitelisted(host)
    }

    fun toggleSiteWhitelist(host: String) {
        val currentlyWhitelisted = isSiteWhitelisted(host)
        settingsManager.setSiteWhitelisted(host, !currentlyWhitelisted)
        _whitelistedSites.value = settingsManager.getWhitelistedSites()
    }

    fun resetSiteRules() {
        settingsManager.resetSiteRules()
        _whitelistedSites.value = settingsManager.getWhitelistedSites()
    }

    private fun applySystemAudioFallback(vol: Float, muted: Boolean) {
        try {
            audioManager?.let { am ->
                val maxVol = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                val targetVol = if (muted) 0 else (vol * maxVol).toInt()
                am.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
            }
        } catch (_: Exception) {}
    }

    fun getSavedBubblePos(): Pair<Float, Float> {
        return Pair(settingsManager.bubblePosX, settingsManager.bubblePosY)
    }

    fun saveBubblePos(x: Float, y: Float) {
        settingsManager.bubblePosX = x
        settingsManager.bubblePosY = y
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}
