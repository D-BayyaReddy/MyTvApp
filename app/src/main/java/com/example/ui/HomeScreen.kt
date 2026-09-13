package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import coil.compose.AsyncImage
import com.example.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WebsiteEntity
import com.example.ui.theme.AnimeAccentIndigo
import com.example.ui.theme.AnimeBorder
import com.example.ui.theme.AnimeDarkSurface
import com.example.ui.theme.AnimeDarkSurfaceElevated
import com.example.ui.theme.AnimeDarkSurfaceVariant
import com.example.ui.theme.AnimePrimaryPink
import com.example.ui.theme.AnimePrimaryViolet
import com.example.ui.theme.AnimeTextPrimary
import com.example.ui.theme.AnimeTextSecondary
import com.example.util.AdBlockerAggressiveness
import com.example.util.AdBlockerConfig
import com.example.util.AdBlockerStats
import java.net.URI

@Composable
fun HomeScreen(
    websites: List<WebsiteEntity>,
    onSelectWebsite: (WebsiteEntity) -> Unit,
    onOpenAdmin: () -> Unit,
    brightness: Float = 1.0f,
    volume: Float = 1.0f,
    isMuted: Boolean = false,
    onBrightnessChange: (Float) -> Unit = {},
    onVolumeChange: (Float) -> Unit = {},
    onToggleMute: () -> Unit = {},
    savedBubblePos: Pair<Float, Float> = Pair(0f, 0f),
    onSaveBubblePos: (Float, Float) -> Unit = { _, _ -> },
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
    modifier: Modifier = Modifier
) {
    // Secret 7-tap gesture detection on the title
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapTime by remember { mutableLongStateOf(0L) }

    val handleTitleTap = {
        val now = System.currentTimeMillis()
        if (now - lastTapTime > 1800L) {
            tapCount = 1
        } else {
            tapCount++
            if (tapCount >= 7) {
                tapCount = 0
                onOpenAdmin()
            }
        }
        lastTapTime = now
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen_root")
    ) {
        val isLandscape = maxWidth > maxHeight
        val isWideScreen = maxWidth >= 600.dp
        val useGrid = isLandscape || isWideScreen

        // Calculate columns based on width and orientation:
        // Landscape phone: 2 columns
        // Large tablet: 3 columns
        // Portrait phone: 1 column
        val columns = when {
            maxWidth >= 960.dp -> GridCells.Fixed(3)
            useGrid -> GridCells.Fixed(2)
            else -> GridCells.Fixed(1)
        }

        val horizontalPadding = when {
            maxWidth >= 840.dp -> 40.dp
            isLandscape -> 28.dp
            else -> 20.dp
        }
        val topPadding = if (isLandscape) 16.dp else 36.dp
        val bottomPadding = if (isLandscape) 24.dp else 44.dp

        LazyVerticalGrid(
            columns = columns,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1200.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = horizontalPadding),
            contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header with secret gesture on title - spans across all grid columns
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (isLandscape) 8.dp else 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Title with logo badge - tap 7 times quickly to trigger Admin Panel
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                handleTitleTap()
                            }
                            .padding(horizontal = 16.dp, vertical = if (isLandscape) 4.dp else 8.dp)
                            .testTag("anime_world_title_header")
                    ) {
                        Surface(
                            modifier = Modifier.size(if (isLandscape) 38.dp else 44.dp),
                            shape = CircleShape,
                            color = AnimeDarkSurfaceElevated
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Tv,
                                    contentDescription = null,
                                    tint = AnimePrimaryViolet,
                                    modifier = Modifier.size(if (isLandscape) 20.dp else 24.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Text(
                            text = stringResource(R.string.app_name),
                            style = (if (isLandscape) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineLarge).copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            ),
                            color = AnimeTextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(if (isLandscape) 2.dp else 6.dp))

                    Text(
                        text = "Choose a website",
                        style = if (isLandscape) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                        color = AnimeTextSecondary
                    )
                }
            }

            // Websites List / Grid
            if (websites.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = AnimeDarkSurfaceVariant
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = null,
                                tint = AnimeTextSecondary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No websites configured yet.",
                                style = MaterialTheme.typography.titleMedium,
                                color = AnimeTextPrimary
                            )
                        }
                    }
                }
            } else {
                items(websites, key = { it.id }) { website ->
                    WebsiteCard(
                        website = website,
                        isLandscape = isLandscape,
                        onClick = { onSelectWebsite(website) }
                    )
                }
            }
        }

        // Application-level dark overlay for display brightness adjustment
        if (brightness < 1.0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = (1.0f - brightness) * 0.78f))
            )
        }

        // Floating Utility Bubble on the Home Page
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
            currentHost = "watchanimeworld.one",
            isCurrentSiteWhitelisted = whitelistedSites.contains("watchanimeworld.one"),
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
            onToggleSiteWhitelist = { onToggleSiteWhitelist("watchanimeworld.one") },
            onResetSiteRules = onResetSiteRules,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun WebsiteCard(
    website: WebsiteEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLandscape: Boolean = false
) {
    val domain = remember(website.url) {
        try {
            val uri = URI(website.url)
            val host = uri.host
            if (!host.isNullOrBlank()) host.removePrefix("www.") else website.url
        } catch (_: Exception) {
            website.url
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("website_card_${website.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = AnimeDarkSurface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, AnimeBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp, pressedElevation = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isLandscape) 16.dp else 20.dp,
                    vertical = if (isLandscape) 14.dp else 18.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon capsule: Favicon as an icon by default
            Surface(
                modifier = Modifier.size(if (isLandscape) 42.dp else 48.dp),
                shape = RoundedCornerShape(12.dp),
                color = AnimeDarkSurfaceElevated
            ) {
                Box(contentAlignment = Alignment.Center) {
                    var isImageLoaded by remember { mutableStateOf(false) }
                    var hasImageError by remember { mutableStateOf(false) }

                    if (!hasImageError) {
                        AsyncImage(
                            model = website.getEffectiveIconUrl(),
                            contentDescription = "Website Favicon",
                            onSuccess = { isImageLoaded = true },
                            onError = { hasImageError = true },
                            modifier = Modifier.size(if (isLandscape) 26.dp else 30.dp)
                        )
                    }

                    if (!isImageLoaded || hasImageError) {
                        Icon(
                            imageVector = Icons.Default.Movie,
                            contentDescription = "Website Icon",
                            tint = AnimePrimaryPink,
                            modifier = Modifier.size(if (isLandscape) 22.dp else 24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(if (isLandscape) 12.dp else 16.dp))

            // Text Info: Site title as card title
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = website.name,
                    style = (if (isLandscape) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium).copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = AnimeTextPrimary,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = domain,
                    style = MaterialTheme.typography.bodySmall,
                    color = AnimeTextSecondary,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Trailing Chevron
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = "Open",
                tint = AnimeAccentIndigo,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
