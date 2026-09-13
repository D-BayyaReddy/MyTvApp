package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AdminPanelScreen
import com.example.ui.AnimeViewModel
import com.example.ui.HomeScreen
import com.example.ui.Screen
import com.example.ui.WebsiteViewerScreen
import com.example.ui.theme.AnimeDarkBackground
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        AnimeApp()
      }
    }
  }
}

@Composable
fun AnimeApp(viewModel: AnimeViewModel = viewModel()) {
  val websites by viewModel.websites.collectAsStateWithLifecycle()
  val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
  val brightness by viewModel.brightness.collectAsStateWithLifecycle()
  val volume by viewModel.volume.collectAsStateWithLifecycle()
  val isMuted by viewModel.isMuted.collectAsStateWithLifecycle()
  val adBlockerConfig by viewModel.adBlockerConfig.collectAsStateWithLifecycle()
  val adBlockerStats by viewModel.adBlockerStats.collectAsStateWithLifecycle()
  val whitelistedSites by viewModel.whitelistedSites.collectAsStateWithLifecycle()

  val context = LocalContext.current
  LaunchedEffect(brightness) {
    val activity = context as? ComponentActivity
    activity?.window?.attributes = activity?.window?.attributes?.apply {
      screenBrightness = brightness.coerceIn(0.15f, 1.0f)
    }
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = AnimeDarkBackground,
    contentWindowInsets = WindowInsets.safeDrawing
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(AnimeDarkBackground)
        .padding(innerPadding)
    ) {
      when (val screen = currentScreen) {
        is Screen.Home -> {
          HomeScreen(
            websites = websites,
            onSelectWebsite = { website -> viewModel.selectWebsite(website) },
            onOpenAdmin = { viewModel.openAdminPanel() },
            brightness = brightness,
            volume = volume,
            isMuted = isMuted,
            onBrightnessChange = { viewModel.setBrightness(it) },
            onVolumeChange = { viewModel.setVolume(it) },
            onToggleMute = { viewModel.toggleMute() },
            savedBubblePos = viewModel.getSavedBubblePos(),
            onSaveBubblePos = { x, y -> viewModel.saveBubblePos(x, y) },
            adBlockerConfig = adBlockerConfig,
            adBlockerStats = adBlockerStats,
            whitelistedSites = whitelistedSites,
            onToggleMasterAdBlocker = { viewModel.setAdBlockerEnabled(it) },
            onSetAggressiveness = { viewModel.setAggressiveness(it) },
            onToggleBlockAds = { viewModel.setBlockAds(it) },
            onToggleBlockPopups = { viewModel.setBlockPopups(it) },
            onToggleBlockRedirects = { viewModel.setBlockRedirects(it) },
            onToggleBlockTrackers = { viewModel.setBlockTrackers(it) },
            onToggleBlockAdIframes = { viewModel.setBlockAdIframes(it) },
            onToggleBlockMalicious = { viewModel.setBlockMaliciousDomains(it) },
            onToggleAntiAdblock = { viewModel.setAntiAdblockProtection(it) },
            onClearStats = { viewModel.clearStats() },
            onToggleSiteWhitelist = { viewModel.toggleSiteWhitelist(it) },
            onResetSiteRules = { viewModel.resetSiteRules() }
          )
        }
        is Screen.AdminPanel -> {
          AdminPanelScreen(
            websites = websites,
            onNavigateHome = { viewModel.navigateHome() },
            onAddWebsite = { url, name, iconUrl, onResult ->
              viewModel.addWebsite(rawUrl = url, customName = name, customIconUrl = iconUrl, onResult = onResult)
            },
            onRemoveWebsite = { id, onResult ->
              viewModel.removeWebsite(id, onResult)
            }
          )
        }
        is Screen.WebsiteViewer -> {
          WebsiteViewerScreen(
            website = screen.website,
            brightness = brightness,
            volume = volume,
            isMuted = isMuted,
            onBrightnessChange = { viewModel.setBrightness(it) },
            onVolumeChange = { viewModel.setVolume(it) },
            onToggleMute = { viewModel.toggleMute() },
            onNavigateHome = { viewModel.navigateHome() },
            savedBubblePos = viewModel.getSavedBubblePos(),
            onSaveBubblePos = { x, y -> viewModel.saveBubblePos(x, y) },
            adBlockerConfig = adBlockerConfig,
            adBlockerStats = adBlockerStats,
            whitelistedSites = whitelistedSites,
            onToggleMasterAdBlocker = { viewModel.setAdBlockerEnabled(it) },
            onSetAggressiveness = { viewModel.setAggressiveness(it) },
            onToggleBlockAds = { viewModel.setBlockAds(it) },
            onToggleBlockPopups = { viewModel.setBlockPopups(it) },
            onToggleBlockRedirects = { viewModel.setBlockRedirects(it) },
            onToggleBlockTrackers = { viewModel.setBlockTrackers(it) },
            onToggleBlockAdIframes = { viewModel.setBlockAdIframes(it) },
            onToggleBlockMalicious = { viewModel.setBlockMaliciousDomains(it) },
            onToggleAntiAdblock = { viewModel.setAntiAdblockProtection(it) },
            onClearStats = { viewModel.clearStats() },
            onToggleSiteWhitelist = { viewModel.toggleSiteWhitelist(it) },
            onResetSiteRules = { viewModel.resetSiteRules() },
            onRecordAdBlocked = { viewModel.recordAdBlocked() },
            onRecordTrackerBlocked = { viewModel.recordTrackerBlocked() },
            onRecordPopupBlocked = { viewModel.recordPopupBlocked() },
            onRecordRedirectBlocked = { viewModel.recordRedirectBlocked() }
          )
        }
      }
    }
  }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
  Text(text = "Hello $name!", modifier = modifier)
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
  MyApplicationTheme { Greeting("Android") }
}
