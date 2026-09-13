package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AnimeAccentCyan
import com.example.ui.theme.AnimeBorder
import com.example.ui.theme.AnimeDarkSurface
import com.example.ui.theme.AnimeDarkSurfaceElevated
import com.example.ui.theme.AnimeError
import com.example.ui.theme.AnimePrimaryViolet
import com.example.ui.theme.AnimeTextPrimary
import com.example.ui.theme.AnimeTextSecondary
import com.example.util.AdBlockerAggressiveness
import com.example.util.AdBlockerConfig
import com.example.util.AdBlockerStats
import kotlin.math.roundToInt

@Composable
fun FloatingUtilityBubble(
    brightness: Float,
    volume: Float,
    isMuted: Boolean,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    savedPos: Pair<Float, Float>,
    onSavePos: (Float, Float) -> Unit,
    adBlockerConfig: AdBlockerConfig = AdBlockerConfig(),
    adBlockerStats: AdBlockerStats = AdBlockerStats(),
    currentHost: String? = null,
    isCurrentSiteWhitelisted: Boolean = false,
    whitelistedSitesCount: Int = 0,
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
    onToggleSiteWhitelist: () -> Unit = {},
    onResetSiteRules: () -> Unit = {},
    onNavigateHome: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    var showControlPanel by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }
        val bubbleSizeDp = 52.dp
        val bubbleSizePx = with(density) { bubbleSizeDp.toPx() }

        val defaultX = with(density) { (maxWidth - bubbleSizeDp - 16.dp).toPx() }
        val defaultY = with(density) { (maxHeight - bubbleSizeDp - 100.dp).toPx() }

        var bubbleOffsetX by remember(maxWidthPx, maxHeightPx) {
            mutableFloatStateOf(
                if (savedPos.first > 0f && savedPos.first < maxWidthPx - bubbleSizePx) {
                    savedPos.first
                } else {
                    defaultX.coerceAtLeast(0f)
                }
            )
        }
        var bubbleOffsetY by remember(maxWidthPx, maxHeightPx) {
            mutableFloatStateOf(
                if (savedPos.second > 0f && savedPos.second < maxHeightPx - bubbleSizePx) {
                    savedPos.second
                } else {
                    defaultY.coerceAtLeast(0f)
                }
            )
        }

        // Draggable floating bubble
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        bubbleOffsetX.roundToInt(),
                        bubbleOffsetY.roundToInt()
                    )
                }
                .size(bubbleSizeDp)
                .shadow(12.dp, CircleShape)
                .clip(CircleShape)
                .background(AnimeDarkSurfaceElevated.copy(alpha = 0.94f))
                .border(1.dp, AnimePrimaryViolet.copy(alpha = 0.6f), CircleShape)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val minX = with(density) { 8.dp.toPx() }
                            val maxX = maxWidthPx - bubbleSizePx - with(density) { 8.dp.toPx() }
                            val minY = with(density) { 48.dp.toPx() }
                            val maxY = maxHeightPx - bubbleSizePx - with(density) { 16.dp.toPx() }

                            bubbleOffsetX = (bubbleOffsetX + dragAmount.x).coerceIn(minX, maxX)
                            bubbleOffsetY = (bubbleOffsetY + dragAmount.y).coerceIn(minY, maxY)
                        },
                        onDragEnd = {
                            onSavePos(bubbleOffsetX, bubbleOffsetY)
                        }
                    )
                }
                .clickable {
                    isMenuOpen = !isMenuOpen
                }
                .testTag("floating_utility_bubble"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = "Utility Controls",
                tint = AnimeAccentCyan,
                modifier = Modifier.size(24.dp)
            )

            // Small active shield badge if ad blocker is running
            if (adBlockerConfig.isEnabled) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .offset(x = 13.dp, y = (-13).dp)
                        .clip(CircleShape)
                        .background(AnimeAccentCyan)
                        .border(1.5.dp, AnimeDarkSurfaceElevated, CircleShape)
                )
            }
        }

        // Expanded Utility Popover / Dialog
        if (isMenuOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        isMenuOpen = false
                    },
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, AnimeBorder, RoundedCornerShape(20.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                        .testTag("utility_menu_card"),
                    colors = CardDefaults.cardColors(
                        containerColor = AnimeDarkSurface.copy(alpha = 0.98f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        // Title bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = AnimePrimaryViolet,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Quick Controls",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = AnimeTextPrimary
                                )
                            }

                            IconButton(
                                onClick = { isMenuOpen = false },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Menu",
                                    tint = AnimeTextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // SECTION 1: BRIGHTNESS
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (brightness < 0.5f) Icons.Default.BrightnessLow else Icons.Default.BrightnessMedium,
                                contentDescription = "Brightness Icon",
                                tint = AnimeAccentCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "☀️ Brightness",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AnimeTextPrimary
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = "${(brightness * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = AnimeAccentCyan
                            )
                        }

                        Slider(
                            value = brightness,
                            onValueChange = onBrightnessChange,
                            valueRange = 0.15f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = AnimeAccentCyan,
                                activeTrackColor = AnimeAccentCyan,
                                inactiveTrackColor = AnimeDarkSurfaceElevated
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("brightness_slider")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // SECTION 2: VOLUME
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isMuted || volume == 0f) Icons.AutoMirrored.Filled.VolumeMute else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Volume Icon",
                                tint = AnimePrimaryViolet,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "🔊 Media Volume",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AnimeTextPrimary
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = if (isMuted) "Muted" else "${(volume * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isMuted) AnimeError else AnimePrimaryViolet
                            )
                        }

                        Slider(
                            value = if (isMuted) 0f else volume,
                            onValueChange = { onVolumeChange(it) },
                            valueRange = 0.0f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = AnimePrimaryViolet,
                                activeTrackColor = AnimePrimaryViolet,
                                inactiveTrackColor = AnimeDarkSurfaceElevated
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("volume_slider")
                        )

                        // Mute/Unmute quick toggle button
                        Button(
                            onClick = onToggleMute,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mute_toggle_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isMuted) AnimeError.copy(alpha = 0.25f) else AnimeDarkSurfaceElevated,
                                contentColor = if (isMuted) AnimeError else AnimeTextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isMuted) "Unmute" else "Mute",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // SECTION 3: 🛡️ AD BLOCKER
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AnimeDarkSurfaceElevated.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, AnimeBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    isMenuOpen = false
                                    showControlPanel = true
                                }
                                .testTag("ad_blocker_section_row")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "🛡️ Ad Blocker",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = AnimeTextPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (adBlockerConfig.isEnabled) AnimeAccentCyan.copy(alpha = 0.2f) else AnimeDarkSurfaceElevated
                                        ) {
                                            Text(
                                                text = if (adBlockerConfig.isEnabled) "ACTIVE" else "DISABLED",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (adBlockerConfig.isEnabled) AnimeAccentCyan else AnimeTextSecondary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    Switch(
                                        checked = adBlockerConfig.isEnabled,
                                        onCheckedChange = { onToggleMasterAdBlocker(it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = AnimeAccentCyan,
                                            checkedTrackColor = AnimeAccentCyan.copy(alpha = 0.4f),
                                            uncheckedThumbColor = AnimeTextSecondary,
                                            uncheckedTrackColor = AnimeDarkSurface
                                        ),
                                        modifier = Modifier.testTag("ad_blocker_switch")
                                    )
                                }

                                Text(
                                    text = "Mode: ${adBlockerConfig.aggressiveness.name.lowercase().replaceFirstChar { it.uppercase() }} • Tap to configure rules & stats",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AnimeTextSecondary,
                                    modifier = Modifier.padding(top = 4.dp)
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                // Button to open full Control Panel
                                OutlinedButton(
                                    onClick = {
                                        isMenuOpen = false
                                        showControlPanel = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("open_ad_blocker_panel_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, AnimeAccentCyan.copy(alpha = 0.5f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = AnimeAccentCyan
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Open Ad Blocker Control Panel",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }

                        if (onNavigateHome != null) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    isMenuOpen = false
                                    onNavigateHome()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bubble_return_home_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AnimeDarkSurfaceElevated,
                                    contentColor = AnimeTextPrimary
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Home,
                                    contentDescription = null,
                                    tint = AnimeAccentCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Return to Home",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full Control Panel Dialog
        if (showControlPanel) {
            AdBlockerControlPanel(
                config = adBlockerConfig,
                stats = adBlockerStats,
                currentHost = currentHost,
                isCurrentSiteWhitelisted = isCurrentSiteWhitelisted,
                whitelistedSitesCount = whitelistedSitesCount,
                onToggleMaster = onToggleMasterAdBlocker,
                onSetAggressiveness = onSetAggressiveness,
                onToggleBlockAds = onToggleBlockAds,
                onToggleBlockPopups = onToggleBlockPopups,
                onToggleBlockRedirects = onToggleBlockRedirects,
                onToggleBlockTrackers = onToggleBlockTrackers,
                onToggleBlockAdIframes = onToggleBlockAdIframes,
                onToggleBlockMalicious = onToggleBlockMalicious,
                onToggleAntiAdblock = onToggleAntiAdblock,
                onClearStats = onClearStats,
                onToggleSiteWhitelist = onToggleSiteWhitelist,
                onResetSiteRules = onResetSiteRules,
                onDismiss = { showControlPanel = false }
            )
        }
    }
}
