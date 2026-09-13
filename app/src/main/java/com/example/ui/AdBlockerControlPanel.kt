package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AnimeAccentCyan
import com.example.ui.theme.AnimeAccentIndigo
import com.example.ui.theme.AnimeBorder
import com.example.ui.theme.AnimeDarkBackground
import com.example.ui.theme.AnimeDarkSurface
import com.example.ui.theme.AnimeDarkSurfaceElevated
import com.example.ui.theme.AnimeDarkSurfaceVariant
import com.example.ui.theme.AnimeError
import com.example.ui.theme.AnimePrimaryViolet
import com.example.ui.theme.AnimeSuccess
import com.example.ui.theme.AnimeTextPrimary
import com.example.ui.theme.AnimeTextSecondary
import com.example.ui.theme.AnimeTextTertiary
import com.example.util.AdBlockerAggressiveness
import com.example.util.AdBlockerConfig
import com.example.util.AdBlockerStats
import java.text.NumberFormat
import java.util.Locale

@Composable
fun AdBlockerControlPanel(
    config: AdBlockerConfig,
    stats: AdBlockerStats,
    currentHost: String?,
    isCurrentSiteWhitelisted: Boolean,
    whitelistedSitesCount: Int,
    onToggleMaster: (Boolean) -> Unit,
    onSetAggressiveness: (AdBlockerAggressiveness) -> Unit,
    onToggleBlockAds: (Boolean) -> Unit,
    onToggleBlockPopups: (Boolean) -> Unit,
    onToggleBlockRedirects: (Boolean) -> Unit,
    onToggleBlockTrackers: (Boolean) -> Unit,
    onToggleBlockAdIframes: (Boolean) -> Unit,
    onToggleBlockMalicious: (Boolean) -> Unit,
    onToggleAntiAdblock: (Boolean) -> Unit,
    onClearStats: () -> Unit,
    onToggleSiteWhitelist: () -> Unit,
    onResetSiteRules: () -> Unit,
    onDismiss: () -> Unit
) {
    val numberFormatter = remember { NumberFormat.getNumberInstance(Locale.US) }
    var resetFeedbackMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, AnimeBorder, RoundedCornerShape(24.dp))
                .testTag("ad_blocker_control_panel"),
            colors = CardDefaults.cardColors(containerColor = AnimeDarkBackground)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AnimeDarkSurface)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = if (config.isEnabled) AnimeAccentCyan.copy(alpha = 0.15f) else AnimeDarkSurfaceElevated,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = if (config.isEnabled) AnimeAccentCyan else AnimeTextSecondary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "🛡️ Ad Blocker Control Panel",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = AnimeTextPrimary
                            )
                            Text(
                                text = if (config.isEnabled) "Aggressive Protection Active" else "Protection Paused",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (config.isEnabled) AnimeAccentCyan else AnimeTextSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_ad_blocker_panel")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Panel",
                            tint = AnimeTextSecondary
                        )
                    }
                }

                HorizontalDivider(color = AnimeBorder)

                // Scrollable Content
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // SECTION 1: MASTER TOGGLE
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (config.isEnabled) AnimeDarkSurfaceElevated else AnimeDarkSurface
                            ),
                            border = BorderStroke(1.dp, if (config.isEnabled) AnimeAccentCyan.copy(alpha = 0.5f) else AnimeBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Ad Blocking",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = AnimeTextPrimary
                                    )
                                    Text(
                                        text = if (config.isEnabled) "Blocking ads, popups, and trackers globally" else "Ad blocking is disabled",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AnimeTextSecondary
                                    )
                                }
                                Switch(
                                    checked = config.isEnabled,
                                    onCheckedChange = onToggleMaster,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = AnimeAccentCyan,
                                        checkedTrackColor = AnimeAccentCyan.copy(alpha = 0.4f),
                                        uncheckedThumbColor = AnimeTextSecondary,
                                        uncheckedTrackColor = AnimeDarkSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("master_ad_blocking_switch")
                                )
                            }
                        }
                    }

                    // SECTION 2: AGGRESSIVENESS LEVEL
                    item {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Speed,
                                    contentDescription = null,
                                    tint = AnimePrimaryViolet,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Aggressiveness Level",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AnimeTextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AggressivenessChip(
                                    title = "Standard",
                                    iconPrefix = "🟢",
                                    description = "Balanced",
                                    selected = config.aggressiveness == AdBlockerAggressiveness.STANDARD,
                                    onClick = { onSetAggressiveness(AdBlockerAggressiveness.STANDARD) },
                                    modifier = Modifier.weight(1f)
                                )

                                AggressivenessChip(
                                    title = "Aggressive",
                                    iconPrefix = "🟠",
                                    description = "Enhanced",
                                    selected = config.aggressiveness == AdBlockerAggressiveness.AGGRESSIVE,
                                    onClick = { onSetAggressiveness(AdBlockerAggressiveness.AGGRESSIVE) },
                                    modifier = Modifier.weight(1f)
                                )

                                AggressivenessChip(
                                    title = "Maximum",
                                    iconPrefix = "🔴",
                                    description = "Strict (Default)",
                                    selected = config.aggressiveness == AdBlockerAggressiveness.MAXIMUM,
                                    onClick = { onSetAggressiveness(AdBlockerAggressiveness.MAXIMUM) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // SECTION 3: INDIVIDUAL CONTROLS
                    item {
                        Column {
                            Text(
                                text = "Individual Controls",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = AnimeTextPrimary
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = AnimeDarkSurface),
                                border = BorderStroke(1.dp, AnimeBorder)
                            ) {
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    IndividualControlItem(
                                        title = "Block Ads",
                                        description = "Known ad networks, banner ads, and sponsored frames",
                                        icon = Icons.Default.Block,
                                        iconColor = AnimeError,
                                        checked = config.blockAds,
                                        onCheckedChange = onToggleBlockAds,
                                        testTag = "switch_block_ads"
                                    )
                                    HorizontalDivider(color = AnimeBorder.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 16.dp))

                                    IndividualControlItem(
                                        title = "Block Pop-ups",
                                        description = "Popups, pop-unders, and automatic new tab hijacks",
                                        icon = Icons.Default.OpenInBrowser,
                                        iconColor = AnimeAccentCyan,
                                        checked = config.blockPopups,
                                        onCheckedChange = onToggleBlockPopups,
                                        testTag = "switch_block_popups"
                                    )
                                    HorizontalDivider(color = AnimeBorder.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 16.dp))

                                    IndividualControlItem(
                                        title = "Block Redirects",
                                        description = "Automatic advertising redirects and hopping links",
                                        icon = Icons.Default.RestartAlt,
                                        iconColor = AnimeAccentIndigo,
                                        checked = config.blockRedirects,
                                        onCheckedChange = onToggleBlockRedirects,
                                        testTag = "switch_block_redirects"
                                    )
                                    HorizontalDivider(color = AnimeBorder.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 16.dp))

                                    IndividualControlItem(
                                        title = "Block Trackers",
                                        description = "Analytics scripts, tracking pixels, and telemetry beacons",
                                        icon = Icons.Default.Visibility,
                                        iconColor = AnimePrimaryViolet,
                                        checked = config.blockTrackers,
                                        onCheckedChange = onToggleBlockTrackers,
                                        testTag = "switch_block_trackers"
                                    )
                                    HorizontalDivider(color = AnimeBorder.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 16.dp))

                                    IndividualControlItem(
                                        title = "Block Ad Iframes",
                                        description = "Hidden advertising frames and interstitial iframe embeds",
                                        icon = Icons.Default.Layers,
                                        iconColor = AnimeAccentCyan,
                                        checked = config.blockAdIframes,
                                        onCheckedChange = onToggleBlockAdIframes,
                                        testTag = "switch_block_ad_iframes"
                                    )
                                    HorizontalDivider(color = AnimeBorder.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 16.dp))

                                    IndividualControlItem(
                                        title = "Block Malicious Domains",
                                        description = "Cryptocurrency miners, fake download buttons, and malware",
                                        icon = Icons.Default.Warning,
                                        iconColor = AnimeError,
                                        checked = config.blockMaliciousDomains,
                                        onCheckedChange = onToggleBlockMalicious,
                                        testTag = "switch_block_malicious"
                                    )
                                    HorizontalDivider(color = AnimeBorder.copy(alpha = 0.4f), modifier = Modifier.padding(horizontal = 16.dp))

                                    IndividualControlItem(
                                        title = "Anti-Adblock Protection",
                                        description = "Neutralizes anti-adblock detection traps & nag warnings",
                                        icon = Icons.Default.Security,
                                        iconColor = AnimeSuccess,
                                        checked = config.antiAdblockProtection,
                                        onCheckedChange = onToggleAntiAdblock,
                                        testTag = "switch_anti_adblock"
                                    )
                                }
                            }
                        }
                    }

                    // SECTION 4: 📊 STATISTICS
                    item {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "📊 Statistics",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AnimeTextPrimary
                                )
                                OutlinedButton(
                                    onClick = onClearStats,
                                    border = BorderStroke(1.dp, AnimeBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AnimeError),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("clear_stats_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteSweep,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Clear Statistics", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatCard(
                                    title = "Ads Blocked",
                                    value = numberFormatter.format(stats.adsBlocked),
                                    icon = Icons.Default.Block,
                                    color = AnimeError,
                                    modifier = Modifier.weight(1f)
                                )
                                StatCard(
                                    title = "Trackers Blocked",
                                    value = numberFormatter.format(stats.trackersBlocked),
                                    icon = Icons.Default.Visibility,
                                    color = AnimePrimaryViolet,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatCard(
                                    title = "Pop-ups Blocked",
                                    value = numberFormatter.format(stats.popupsBlocked),
                                    icon = Icons.Default.OpenInBrowser,
                                    color = AnimeAccentCyan,
                                    modifier = Modifier.weight(1f)
                                )
                                StatCard(
                                    title = "Redirects Blocked",
                                    value = numberFormatter.format(stats.redirectsBlocked),
                                    icon = Icons.Default.RestartAlt,
                                    color = AnimeAccentIndigo,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // SECTION 5: 🌐 SITE CONTROLS (EXCEPTIONS)
                    item {
                        Column {
                            Text(
                                text = "🌐 Site Controls",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = AnimeTextPrimary
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = AnimeDarkSurface),
                                border = BorderStroke(1.dp, AnimeBorder)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    val displaySite = currentHost ?: "watchanimeworld.one"
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Current Website",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AnimeTextTertiary
                                            )
                                            Text(
                                                text = displaySite,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = AnimeAccentCyan
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isCurrentSiteWhitelisted) AnimeError.copy(alpha = 0.2f) else AnimeSuccess.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = if (isCurrentSiteWhitelisted) "FILTERING OFF" else "FILTERING ON",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isCurrentSiteWhitelisted) AnimeError else AnimeSuccess,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    HorizontalDivider(color = AnimeBorder.copy(alpha = 0.4f))
                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Switch: Don't block ads on this site
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Don't block ads on this site",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                color = AnimeTextPrimary
                                            )
                                            Text(
                                                text = "Create an exception for this site while keeping blocker enabled elsewhere",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AnimeTextSecondary
                                            )
                                        }
                                        Switch(
                                            checked = isCurrentSiteWhitelisted,
                                            onCheckedChange = { onToggleSiteWhitelist() },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = AnimeAccentCyan,
                                                checkedTrackColor = AnimeAccentCyan.copy(alpha = 0.4f),
                                                uncheckedThumbColor = AnimeTextSecondary,
                                                uncheckedTrackColor = AnimeDarkSurfaceVariant
                                            ),
                                            modifier = Modifier.testTag("toggle_site_whitelist_switch")
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // Reset Site Rules Button
                                    OutlinedButton(
                                        onClick = {
                                            onResetSiteRules()
                                            resetFeedbackMessage = "All site rules have been reset."
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("reset_site_rules_button"),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, AnimeBorder),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AnimeTextPrimary)
                                    ) {
                                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Reset Site Rules ($whitelistedSitesCount customized)")
                                    }

                                    resetFeedbackMessage?.let { msg ->
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = msg,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AnimeSuccess
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 6: ☁️ CLOUDFLARE & ESSENTIAL SERVICES NOTICE
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = AnimeDarkSurfaceVariant.copy(alpha = 0.6f)),
                            border = BorderStroke(1.dp, AnimeBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudDone,
                                    contentDescription = null,
                                    tint = AnimeAccentCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Cloudflare & Essential Services Allowlist",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = AnimeTextPrimary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Cloudflare, Turnstile challenges (challenges.cloudflare.com, /cdn-cgi/), video streaming CDNs, and essential first-party media assets are always permitted so the website and video players load smoothly without interruption.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AnimeTextSecondary,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AggressivenessChip(
    title: String,
    iconPrefix: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .border(
                width = 1.dp,
                color = if (selected) AnimeAccentCyan else AnimeBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .testTag("aggressiveness_${title.lowercase()}"),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) AnimeAccentCyan.copy(alpha = 0.15f) else AnimeDarkSurface
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$iconPrefix $title",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = if (selected) AnimeAccentCyan else AnimeTextPrimary
            )
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall,
                color = AnimeTextSecondary,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun IndividualControlItem(
    title: String,
    description: String,
    icon: ImageVector,
    iconColor: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = iconColor.copy(alpha = 0.15f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = AnimeTextPrimary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.labelSmall,
                    color = AnimeTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = AnimeAccentCyan,
                checkedTrackColor = AnimeAccentCyan.copy(alpha = 0.4f),
                uncheckedThumbColor = AnimeTextSecondary,
                uncheckedTrackColor = AnimeDarkSurfaceVariant
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = AnimeDarkSurface),
        border = BorderStroke(1.dp, AnimeBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = color.copy(alpha = 0.15f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AnimeTextPrimary
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = AnimeTextSecondary
                )
            }
        }
    }
}
