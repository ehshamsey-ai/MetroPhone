package com.metrophone.dialer.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.metrophone.dialer.ui.theme.MetroStrings
import com.metrophone.dialer.ui.theme.MetroTheme
import com.metrophone.dialer.ui.theme.MetroTypography
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Windows Phone 8.1 subtle press-tilt scale feedback.
 */
fun Modifier.metroTilt(pressedScale: Float = 0.96f): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "metro_tilt"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            while (true) {
                awaitPointerEventScope {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
        }
}

/**
 * Sharp square Metro contact photo tile with automatic fallback to initials or person icon.
 */
@Composable
fun ContactAvatarTile(
    name: String?,
    photoUri: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    fallbackColor: Color? = null,
    useAccentFallback: Boolean = false
) {
    val palette = MetroTheme.palette
    val tileColor = when {
        fallbackColor != null -> fallbackColor
        useAccentFallback -> palette.accent
        else -> palette.accent
    }
    val initials = remember(name) { extractInitials(name) }

    Box(
        modifier = modifier
            .size(size)
            .background(tileColor, RectangleShape)
            .clip(RectangleShape),
        contentAlignment = Alignment.Center
    ) {
        if (initials != null) {
            Text(
                text = initials,
                color = Color.White,
                fontSize = (size.value * 0.36f).sp,
                fontWeight = FontWeight.Light,
                maxLines = 1
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(size * 0.56f)
            )
        }

        if (!photoUri.isNullOrBlank()) {
            AsyncImage(
                model = photoUri,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun extractInitials(name: String?): String? {
    val trimmed = name?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    val parts = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
    if (parts.isEmpty()) return null
    val first = parts.first().firstOrNull() ?: return null
    if (!first.isLetter()) return null
    return if (parts.size >= 2 && parts.last().firstOrNull()?.isLetter() == true) {
        "${first.uppercaseChar()}${parts.last().first().uppercaseChar()}"
    } else {
        first.uppercaseChar().toString()
    }
}

/**
 * Windows Phone 8.1 sharp rectangular outlined or filled button.
 */
@Composable
fun MetroButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    containerColor: Color? = null,
    contentColor: Color? = null,
    borderColor: Color? = null
) {
    val palette = MetroTheme.palette
    val bg = when {
        containerColor != null -> containerColor
        filled -> palette.accent
        else -> Color.Transparent
    }
    val fg = when {
        contentColor != null -> contentColor
        filled -> Color.White
        else -> palette.onBackground
    }
    val border = when {
        borderColor != null -> BorderStroke(2.dp, borderColor)
        filled -> null
        else -> BorderStroke(2.dp, palette.onBackground)
    }

    Surface(
        modifier = modifier
            .height(48.dp)
            .metroTilt(0.97f)
            .clickable(onClick = onClick),
        shape = RectangleShape,
        color = bg,
        border = border
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 18.dp)
        ) {
            Text(
                text = text,
                style = MetroTypography.ButtonText,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Authentic WP 8.1 sharp rectangular toggle switch.
 */
@Composable
fun MetroToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MetroTheme.palette
    val thumbBias by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "metro_toggle"
    )
    val trackWidth = 60.dp
    val trackHeight = 28.dp
    val thumbWidth = 14.dp
    val innerBorder = if (palette.isDark) Color.White else Color.Black

    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
    ) {
        Box(
            modifier = modifier
                .width(trackWidth)
                .height(trackHeight)
                .border(2.dp, innerBorder, RectangleShape)
                .padding(3.dp)
                .background(if (checked) palette.accent else Color.Transparent, RectangleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onCheckedChange(!checked) }
        ) {
            val travel = trackWidth - 6.dp - thumbWidth
            Box(
                modifier = Modifier
                    .width(thumbWidth)
                    .height(trackHeight - 6.dp)
                    .graphicsLayer {
                        translationX = travel.toPx() * thumbBias
                    }
                    .background(innerBorder, RectangleShape)
                    .border(1.5.dp, palette.background, RectangleShape)
            )
        }
    }
}

/**
 * Iconic WP 8.1 Pivot Header strip with bright active title and dimmed neighbors.
 */
@Composable
fun MetroPivotHeader(
    titles: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MetroTheme.palette
    val scrollState = rememberScrollState()

    LaunchedEffect(selectedIndex) {
        val target = (selectedIndex * 220).coerceAtLeast(0)
        scrollState.animateScrollTo(target)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        titles.forEachIndexed { index, title ->
            val selected = index == selectedIndex
            Text(
                text = title,
                style = MetroTypography.PivotTitle,
                color = if (selected) palette.onBackground else palette.onBackgroundSubtle,
                maxLines = 1,
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(index) }
                    .padding(vertical = 2.dp)
            )
        }
    }
}

data class MetroAppBarAction(
    val icon: ImageVector,
    val label: String,
    val selected: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Iconic WP 8.1 bottom Application Bar with outlined circular icon buttons and expandable labels.
 */
@Composable
fun MetroAppBar(
    actions: List<MetroAppBarAction>,
    modifier: Modifier = Modifier
) {
    val palette = MetroTheme.palette
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.appBar)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.width(32.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                actions.forEach { action ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .metroTilt(0.92f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                expanded = false
                                action.onClick()
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .border(
                                    width = 1.8.dp,
                                    color = if (action.selected) palette.accent else palette.onBackground,
                                    shape = CircleShape
                                )
                                .background(
                                    color = if (action.selected) palette.accent else Color.Transparent,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = action.label,
                                tint = if (action.selected) Color.White else palette.onBackground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        AnimatedVisibility(visible = expanded) {
                            Text(
                                text = action.label,
                                fontSize = 10.sp,
                                color = palette.onBackgroundMuted,
                                maxLines = 1,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { expanded = !expanded },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.MoreHoriz,
                    contentDescription = MetroTheme.strings.appBarMore,
                    tint = palette.onBackgroundMuted,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.appBar)
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                actions.forEach { action ->
                    Text(
                        text = action.label,
                        style = MetroTypography.TileLabel,
                        color = if (action.selected) palette.accent else palette.onBackground,
                        modifier = Modifier
                            .clickable {
                                expanded = false
                                action.onClick()
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

fun formatRelativeTime(timestampMillis: Long, strings: MetroStrings): String {
    val diff = (System.currentTimeMillis() - timestampMillis).coerceAtLeast(0L)
    val minutes = diff / 60_000L
    val hours = diff / 3_600_000L
    return when {
        minutes < 1 -> strings.nowLabel
        minutes < 60 -> String.format(Locale.US, strings.minutesAgoFormat, minutes)
        hours < 24 -> String.format(Locale.US, strings.hoursAgoFormat, hours)
        hours < 48 -> strings.yesterdayLabel
        else -> SimpleDateFormat("dd/MM", Locale.US).format(Date(timestampMillis))
    }
}

fun formatCallDuration(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    val hrs = mins / 60
    return if (hrs > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, mins % 60, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

@Composable
fun MetroBanner(
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MetroTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.accent.copy(alpha = 0.16f))
            .border(1.dp, palette.accent.copy(alpha = 0.6f), RectangleShape)
            .clickable(onClick = onAction)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = message,
            style = MetroTypography.ItemSubtitle,
            color = palette.onBackground,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Text(
            text = actionLabel,
            style = MetroTypography.SectionHeader,
            color = palette.accent,
            maxLines = 1
        )
    }
}
