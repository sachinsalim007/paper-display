package com.paper.reader.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paper.reader.data.CalendarGridHelper
import com.paper.reader.data.PaperCalendarEvent
import com.paper.reader.data.PaperSettings
import com.paper.reader.ui.components.PaperModePill
import com.paper.reader.ui.components.paperClickable
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class DitherWallpaper(
    val id: Int,
    val title: String
)

private val LockWallpapers = listOf(
    DitherWallpaper(1, "STILL WATER"),
    DitherWallpaper(2, "MISTY PEAKS"),
    DitherWallpaper(3, "QUIET DUNES")
)

@Composable
fun PaperLockScreen(
    settings: PaperSettings,
    nextEvent: PaperCalendarEvent?,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenControls: () -> Unit,
    onOpenCalendar: () -> Unit,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    var wallpaperIndex by rememberSaveable { mutableIntStateOf(0) }
    val activeWallpaper = LockWallpapers[wallpaperIndex % LockWallpapers.size]

    BackHandler(onBack = onUnlock)

    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(15_000L)
        }
    }

    val dateStr = remember(now) {
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault())
            .format(now)
            .uppercase(Locale.getDefault())
    }
    val clockStr = remember(now) {
        SimpleDateFormat("h:mm", Locale.getDefault()).format(now)
    }
    val todayIso = remember(now) { CalendarGridHelper.todayIso(now) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top row: subtle Unlock trigger + date + clock + Paper Mode pill
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .paperClickable(
                            role = Role.Button,
                            contentDescription = "Unlock to Home",
                            onClick = onUnlock
                        ),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LockOpen,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = dateStr,
                    style = PaperType.microUppercase,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.size(48.dp))
            }

            Text(
                text = clockStr,
                style = PaperType.lockClock,
                color = colors.onSurface
            )

            PaperModePill(
                paperModeEnabled = settings.paperModeEnabled,
                onClick = onOpenControls
            )
        }

        // Procedural Bayer-dithered e-ink landscape frame
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.18f)
                    .border(1.dp, colors.outline, RoundedCornerShape(0.dp))
                    .background(colors.surfaceLowest)
                    .paperClickable(
                        role = Role.Button,
                        contentDescription = "Wallpaper ${activeWallpaper.title}, tap to cycle",
                        onClick = { wallpaperIndex = (wallpaperIndex + 1) % LockWallpapers.size }
                    )
                    .padding(2.dp)
            ) {
                DitheredLandscapeCanvas(
                    variant = activeWallpaper.id,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = activeWallpaper.title,
                    style = PaperType.microUppercase,
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = "0${activeWallpaper.id} / WALLPAPER",
                    style = PaperType.microUppercase,
                    color = colors.onSurfaceVariant
                )
            }
        }

        // Upcoming Calendar Event Preview + Bottom Shortcuts
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceLowest)
                    .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                    .paperClickable(
                        role = Role.Button,
                        contentDescription = "Open Calendar",
                        onClick = onOpenCalendar
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .border(1.dp, colors.outline, RoundedCornerShape(6.dp))
                        .background(colors.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "CALENDAR",
                        style = PaperType.microUppercase,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        text = nextEvent?.title ?: "No upcoming events",
                        style = PaperType.editorialTitle,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (nextEvent != null) {
                            val dayPart = if (nextEvent.dateIso == todayIso) {
                                "Today"
                            } else {
                                CalendarGridHelper.formatSelectedDateHeading(nextEvent.dateIso)
                            }
                            "$dayPart at ${nextEvent.timeLabel}"
                        } else {
                            "Tap to schedule in Paper Calendar"
                        },
                        style = PaperType.labelMd,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = if (nextEvent?.dateIso == todayIso) "today" else "",
                    style = PaperType.labelMd,
                    color = colors.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (torchOn) colors.primary else colors.surfaceLowest)
                        .border(1.dp, colors.outline, CircleShape)
                        .paperClickable(
                            role = Role.Button,
                            contentDescription = if (torchOn) "Turn off flashlight" else "Turn on flashlight",
                            onClick = onToggleTorch
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (torchOn) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                        contentDescription = null,
                        tint = if (torchOn) colors.onPrimary else colors.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .paperClickable(
                            role = Role.Button,
                            contentDescription = "Unlock screen",
                            onClick = onUnlock
                        )
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "TAP TO UNLOCK",
                        style = PaperType.microUppercase,
                        color = colors.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceLowest)
                        .border(1.dp, colors.outline, CircleShape)
                        .paperClickable(
                            role = Role.Button,
                            contentDescription = "Open camera",
                            onClick = onOpenCamera
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoCamera,
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Renders a genuine 4x4 Bayer ordered-dithered e-ink landscape using tiny crisp ink dots.
 */
@Composable
private fun DitheredLandscapeCanvas(
    variant: Int,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    Canvas(modifier = modifier) {
        val ink = colors.onSurface
        val bayer4 = arrayOf(
            intArrayOf(0, 8, 2, 10),
            intArrayOf(12, 4, 14, 6),
            intArrayOf(3, 11, 1, 9),
            intArrayOf(15, 7, 13, 5)
        )

        val cols = 88
        val rows = 68
        val cellW = size.width / cols
        val cellH = size.height / rows
        val dotSize = Size(cellW * 0.85f, cellH * 0.85f)

        for (r in 0 until rows) {
            val ny = r.toFloat() / rows
            for (c in 0 until cols) {
                val nx = c.toFloat() / cols
                val shade = when (variant) {
                    2 -> {
                        // Misty Peaks
                        val ridge1 = 0.42f + 0.14f * sin(nx * 5.2f + 0.4f)
                        val ridge2 = 0.58f + 0.10f * cos(nx * 7.8f + 1.2f)
                        val ridge3 = 0.76f + 0.06f * sin(nx * 9.5f)
                        when {
                            ny > ridge3 -> 0.56f
                            ny > ridge2 -> 0.36f
                            ny > ridge1 -> 0.22f
                            else -> (0.04f + 0.10f * ny)
                        }
                    }
                    3 -> {
                        // Quiet Dunes
                        val moonDist = hypot((nx - 0.72f) * 1.18f, ny - 0.26f)
                        val dune1 = 0.55f + 0.08f * sin(nx * 4.1f + 0.9f)
                        val dune2 = 0.74f + 0.06f * cos(nx * 3.4f - 0.3f)
                        when {
                            moonDist < 0.085f -> 0.32f
                            ny > dune2 -> 0.52f
                            ny > dune1 -> 0.26f
                            else -> 0.06f
                        }
                    }
                    else -> {
                        // Still Water (matches reference wallpaper)
                        val sunDist = hypot((nx - 0.74f) * 1.18f, ny - 0.30f)
                        val hill1 = 0.48f + 0.08f * sin(nx * 5.6f - 0.6f)
                        val hill2 = 0.60f + 0.05f * cos(nx * 6.5f + 1.0f)
                        val horizon = 0.68f
                        when {
                            sunDist < 0.11f && ny < hill1 -> 0.36f
                            ny >= horizon -> {
                                val ripple = ((ny - horizon) * 40f).toInt() % 3 == 0
                                val sunReflect = kotlin.math.abs(nx - 0.74f) < 0.10f
                                when {
                                    sunReflect && ripple -> 0.18f
                                    ripple -> 0.46f
                                    else -> 0.30f
                                }
                            }
                            ny > hill2 -> 0.44f
                            ny > hill1 -> 0.24f
                            else -> 0.05f + 0.12f * ny
                        }
                    }
                }.coerceIn(0f, 1f)

                val threshold = (bayer4[r % 4][c % 4] + 0.5f) / 16f
                if (shade > threshold) {
                    drawRect(
                        color = ink,
                        topLeft = Offset(c * cellW, r * cellH),
                        size = dotSize
                    )
                }
            }
        }
    }
}
