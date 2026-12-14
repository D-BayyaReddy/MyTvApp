package com.fitness.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.LocalContentColor as TvContentColor
import coil.compose.AsyncImage
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

val forgeGold = Color(0xfff6c375)
val night = Color(0xff101112)
val slate = Color(0xff222426)
val mist = Color(0xffafb2b6)
private val ivory = Color(0xfff8f5ef)
private val outline = Color(0xff353537)
private val tileShape = RoundedCornerShape(15.dp)

@Composable
fun Copy(s: String, size: Int = 18, color: Color = ivory, bold: Boolean = false) {
    Text(s, color = color, fontSize = size.sp, lineHeight = (size * 1.23f).sp,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal)
}

@Composable
private fun Eyebrow(text: String, color: Color = forgeGold) {
    Text(text.uppercase(), color = color, fontSize = 11.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.Bold)
}

@Composable
fun Action(s: String, modifier: Modifier = Modifier, primary: Boolean = false,
           icon: ImageVector? = null, click: () -> Unit) {
    Button(
        onClick = click,
        modifier = modifier.heightIn(min = 42.dp),
        shape = ButtonDefaults.shape(RoundedCornerShape(9.dp)),
        colors = ButtonDefaults.colors(
            containerColor = if (primary) forgeGold else slate,
            contentColor = if (primary) night else ivory,
            focusedContainerColor = if (primary) Color.White else forgeGold,
            focusedContentColor = night),
        scale = ButtonDefaults.scale(focusedScale = 1.04f),
        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 8.dp)
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(18.dp), tint = TvContentColor.current)
            Spacer(Modifier.width(7.dp))
        }
        Text(s, color = TvContentColor.current, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Shelf(title: String, labels: List<String>, select: (Int) -> Unit) {
    if (labels.isEmpty()) return
    Copy(title, 20, bold = true)
    LazyRow(contentPadding = PaddingValues(horizontal = 4.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        items(labels.size) { i -> Action(labels[i]) { select(i) } }
    }
}

@Composable
fun Poster(kicker: String, title: String, body: String) {
    Column(
        Modifier.fillMaxWidth().clip(tileShape)
            .background(Brush.horizontalGradient(listOf(Color(0xff30251d), slate, night)))
            .border(1.dp, outline, tileShape).padding(horizontal = 22.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Eyebrow(kicker)
        Copy(title, 32, bold = true)
        if (body.isNotBlank()) Copy(body, 16, mist)
    }
}

private data class Destination(val label: String, val icon: ImageVector)

private val destinations = listOf(
    Destination("Home", Icons.Outlined.Home),
    Destination("Trainer Live", Icons.Outlined.PeopleOutline),
    Destination("Live Gym", Icons.Outlined.LiveTv),
    Destination("Exercises", Icons.Outlined.FitnessCenter),
    Destination("Workout Programs", Icons.Outlined.ListAlt),
    Destination("Muscle Explorer", Icons.Outlined.AccessibilityNew),
    Destination("Guided Workout", Icons.Outlined.PlayCircleOutline),
    Destination("Timers", Icons.Outlined.Timer),
    Destination("Fitness Hub", Icons.Outlined.AutoStories),
    Destination("Announcements", Icons.Outlined.Campaign),
    Destination("Settings", Icons.Outlined.Settings)
)

@Composable
internal fun StudioRail(page: String, initialPage: String, first: FocusRequester, owner: Owner, go: (String) -> Unit) {
    Column(
        Modifier.width(174.dp).fillMaxHeight().background(Color(0xff171819))
            .focusGroup().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 15.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(Modifier.padding(start = 6.dp, bottom = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            val logo = owner.get("logo").takeIf { it.isNotBlank() } ?: R.drawable.fit_forge_logo
            AsyncImage(logo, null, Modifier.size(32.dp).clip(RoundedCornerShape(6.dp)))
            Spacer(Modifier.width(8.dp))
            Column {
                val name = owner.get("gym", "Fit Forge Studio TV")
                val branded = name == "Fit Forge Studio TV"
                Text(if (branded) "FIT FORGE" else name, color = ivory,
                    fontSize = if (branded) 17.sp else 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black)
                if (branded) Eyebrow("Studio", mist)
            }
        }
        destinations.forEach { destination ->
            val selected = page == destination.label
            val modifier = if (destination.label == (if (page == "Home") "Home" else initialPage)) Modifier.focusRequester(first) else Modifier
            Button(
                onClick = { go(destination.label) },
                modifier = modifier.fillMaxWidth().height(37.dp),
                shape = ButtonDefaults.shape(RoundedCornerShape(7.dp)),
                colors = ButtonDefaults.colors(
                    containerColor = if (selected) Color(0xff352a20) else Color.Transparent,
                    contentColor = if (selected) forgeGold else mist,
                    focusedContainerColor = forgeGold,
                    focusedContentColor = night
                ),
                scale = ButtonDefaults.scale(focusedScale = 1f),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(destination.icon, null, Modifier.size(17.dp), tint = TvContentColor.current)
                Spacer(Modifier.width(8.dp))
                Text(destination.label, color = TvContentColor.current, maxLines = 1, fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
    Spacer(Modifier.width(1.dp).fillMaxHeight().background(outline))
}

@Composable
internal fun StudioHeader(title: String, online: Boolean, active: Boolean) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(active) {
        while (active) {
            now = LocalDateTime.now()
            delay(15_000)
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Eyebrow(title)
        Spacer(Modifier.weight(1f))
        if (!online) {
            Eyebrow("Offline", mist)
            Spacer(Modifier.width(14.dp))
        }
        Copy(now.format(DateTimeFormatter.ofPattern("EEE, MMM d  ·  HH:mm")), 13, mist)
    }
}

@Composable
internal fun WorkoutHero(program: Program, welcome: String, start: () -> Unit, browse: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = 220.dp).clip(tileShape).background(Color(0xff251d18))
        .border(1.dp, outline, tileShape)) {
        AsyncImage("file:///android_asset/studio_hero.jpg", null, Modifier.matchParentSize(),
            contentScale = ContentScale.Crop, alignment = Alignment.TopEnd)
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
            0f to Color(0xff171412), .38f to Color(0xf2171412), .66f to Color(0x78171412), 1f to Color(0x0a171412)
        )))
        Column(Modifier.width((maxWidth * .69f).coerceAtMost(415.dp)).padding(23.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Eyebrow("Featured workout")
            Text(program.name, color = ivory, fontWeight = FontWeight.Black,
                fontSize = 36.sp, lineHeight = 38.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Copy("${program.level}  ·  ${program.steps.size} exercises  ·  ${program.sets} sets each", 14, mist)
            if (welcome.isNotBlank()) Text(welcome, color = mist, fontSize = 14.sp, maxLines = 2,
                overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(1.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Action("Start workout", primary = true, icon = Icons.Outlined.PlayArrow, click = start)
                Action("View program", click = browse)
            }
        }
    }
}

@Composable
internal fun StudioCard(
    title: String, description: String, icon: ImageVector,
    modifier: Modifier = Modifier, click: () -> Unit
) {
    Button(
        onClick = click,
        modifier = modifier.height(100.dp),
        shape = ButtonDefaults.shape(tileShape),
        colors = ButtonDefaults.colors(containerColor = slate, contentColor = ivory,
            focusedContainerColor = forgeGold, focusedContentColor = night),
        scale = ButtonDefaults.scale(focusedScale = 1.025f),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(icon, null, Modifier.size(19.dp), tint = TvContentColor.current)
            Text(title, color = TvContentColor.current, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(description, color = TvContentColor.current, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 12.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
internal fun PlaybackBar(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xff1c1d1f))
        .border(1.dp, outline, RoundedCornerShape(12.dp)).padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
        content = content)
}




