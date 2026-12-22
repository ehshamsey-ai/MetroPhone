package com.metrophone.dialer.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AddIcCall
import androidx.compose.material.icons.outlined.BluetoothAudio
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.SwapCalls
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.metrophone.dialer.model.AudioRoute
import com.metrophone.dialer.model.CallPhase
import com.metrophone.dialer.model.CallSession
import com.metrophone.dialer.ui.components.ContactAvatarTile
import com.metrophone.dialer.ui.components.MetroButton
import com.metrophone.dialer.ui.components.formatCallDuration
import com.metrophone.dialer.ui.components.metroTilt
import com.metrophone.dialer.ui.theme.MetroPalette
import com.metrophone.dialer.ui.theme.MetroTheme
import com.metrophone.dialer.ui.theme.MetroTypography
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun InCallScreen(
    session: CallSession,
    hasSecondCall: Boolean,
    onAnswer: () -> Unit,
    onRejectOrEnd: () -> Unit,
    onRejectWithSms: (String) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleBluetooth: () -> Unit,
    onToggleHold: () -> Unit,
    onSwapCalls: () -> Unit,
    onAddCall: () -> Unit,
    onSendDtmf: (Char) -> Unit
) {
    val palette = MetroTheme.palette
    val strings = MetroTheme.strings
    var showKeypad by remember { mutableStateOf(false) }
    var dtmfBuffer by remember { mutableStateOf("") }
    var showQuickReply by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }

    LaunchedEffect(session.phase, session.connectedAtMillis) {
        while (session.connectedAtMillis != null &&
            (session.phase == CallPhase.ACTIVE || session.phase == CallPhase.HOLDING)
        ) {
            elapsedSeconds = ((System.currentTimeMillis() - session.connectedAtMillis) / 1000L)
                .coerceAtLeast(0L)
            delay(500L)
        }
    }

    val statusText = when (session.phase) {
        CallPhase.RINGING -> strings.incomingCall
        CallPhase.DIALING -> strings.dialing
        CallPhase.ACTIVE -> formatCallDuration(elapsedSeconds)
        CallPhase.HOLDING -> "${strings.onHold} · ${formatCallDuration(elapsedSeconds)}"
        CallPhase.DISCONNECTED -> strings.callEnded
        CallPhase.IDLE -> ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Optional full-bleed blurred caller photo backdrop
        if (!session.photoUri.isNullOrBlank()) {
            AsyncImage(
                model = session.photoUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(18.dp)
                    .alpha(0.32f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.55f),
                                Color.Black.copy(alpha = 0.85f),
                                Color.Black.copy(alpha = 0.96f)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.Start
        ) {
            // Top bar: app label + optional demo preview badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.appTitle,
                    style = MetroTypography.AppLabel,
                    color = Color.White.copy(alpha = 0.72f)
                )
                if (session.isSimulated) {
                    Text(
                        text = strings.simulatedCallTag,
                        fontSize = 11.sp,
                        color = palette.accent,
                        modifier = Modifier
                            .border(1.dp, palette.accent, RectangleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Caller identity hero block
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ContactAvatarTile(
                    name = session.name,
                    photoUri = session.photoUri,
                    size = 96.dp,
                    fallbackColor = palette.accent
                )
                Spacer(modifier = Modifier.width(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.displayName.ifBlank { strings.unknownCaller },
                        style = MetroTypography.CallerHero,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!session.name.isNullOrBlank() && session.number.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = session.number,
                                style = MetroTypography.ItemSubtitle,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = statusText,
                        style = MetroTypography.ItemTitle,
                        color = if (session.phase == CallPhase.DISCONNECTED) {
                            MetroPalette.Missed
                        } else {
                            palette.accent
                        },
                        fontWeight = FontWeight.Light
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            AnimatedContent(
                targetState = session.phase == CallPhase.RINGING,
                transitionSpec = {
                    (fadeIn() + slideInVertically { it / 3 }) togetherWith
                        (fadeOut() + slideOutVertically { it / 3 })
                },
                label = "call_controls_mode"
            ) { isRinging ->
                if (isRinging) {
                    IncomingCurtain(
                        showQuickReply = showQuickReply,
                        onToggleQuickReply = { showQuickReply = !showQuickReply },
                        onAnswer = onAnswer,
                        onIgnore = onRejectOrEnd,
                        onSendQuickReply = onRejectWithSms
                    )
                } else {
                    ActiveCallControls(
                        session = session,
                        hasSecondCall = hasSecondCall,
                        showKeypad = showKeypad,
                        dtmfBuffer = dtmfBuffer,
                        onToggleKeypad = { showKeypad = !showKeypad },
                        onDtmfPress = { digit ->
                            dtmfBuffer += digit
                            onSendDtmf(digit)
                        },
                        onEndCall = onRejectOrEnd,
                        onToggleMute = onToggleMute,
                        onToggleSpeaker = onToggleSpeaker,
                        onToggleBluetooth = onToggleBluetooth,
                        onToggleHold = onToggleHold,
                        onSwapCalls = onSwapCalls,
                        onAddCall = onAddCall
                    )
                }
            }
        }
    }
}

@Composable
private fun IncomingCurtain(
    showQuickReply: Boolean,
    onToggleQuickReply: () -> Unit,
    onAnswer: () -> Unit,
    onIgnore: () -> Unit,
    onSendQuickReply: (String) -> Unit
) {
    val palette = MetroTheme.palette
    val strings = MetroTheme.strings
    var revealed by remember { mutableStateOf(false) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    val pulseTransition = rememberInfiniteTransition(label = "slide_up_pulse")
    val arrowShift by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = -10f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrow_shift"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .offset { IntOffset(0, dragOffset.roundToInt().coerceAtMost(0)) }
            .pointerInput(revealed) {
                if (!revealed) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dragOffset < -90f) {
                                revealed = true
                            }
                            dragOffset = 0f
                        },
                        onDragCancel = { dragOffset = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            dragOffset = (dragOffset + dragAmount).coerceIn(-220f, 0f)
                        }
                    )
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!revealed) {
            // Iconic WP 8.1 Slide-Up Answer Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF141414), RectangleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RectangleShape)
                    .clickable { revealed = true }
                    .padding(vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowUp,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier
                        .size(36.dp)
                        .offset(y = arrowShift.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.slideUpToAnswer,
                    style = MetroTypography.ItemTitle,
                    color = Color.White,
                    fontWeight = FontWeight.Light
                )
            }
        } else {
            AnimatedVisibility(visible = showQuickReply) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .background(Color(0xFF161616), RectangleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RectangleShape)
                ) {
                    strings.quickReplies.forEach { reply ->
                        Text(
                            text = reply,
                            style = MetroTypography.ItemSubtitle,
                            color = Color.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSendQuickReply(reply) }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetroButton(
                    text = strings.answer,
                    filled = true,
                    containerColor = MetroPalette.Answer,
                    contentColor = Color.White,
                    onClick = onAnswer,
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                )
                MetroButton(
                    text = strings.ignore,
                    filled = true,
                    containerColor = MetroPalette.Danger,
                    contentColor = Color.White,
                    onClick = onIgnore,
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            MetroButton(
                text = strings.textReply,
                containerColor = Color(0xFF1C1C1C),
                contentColor = Color.White,
                borderColor = Color.White.copy(alpha = 0.35f),
                onClick = onToggleQuickReply,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            )
        }
    }
}

@Composable
private fun ActiveCallControls(
    session: CallSession,
    hasSecondCall: Boolean,
    showKeypad: Boolean,
    dtmfBuffer: String,
    onToggleKeypad: () -> Unit,
    onDtmfPress: (Char) -> Unit,
    onEndCall: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleBluetooth: () -> Unit,
    onToggleHold: () -> Unit,
    onSwapCalls: () -> Unit,
    onAddCall: () -> Unit
) {
    val palette = MetroTheme.palette
    val strings = MetroTheme.strings

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        if (showKeypad) {
            // In-call DTMF keypad overlay
            if (dtmfBuffer.isNotEmpty()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = dtmfBuffer,
                        style = MetroTypography.DialNumber,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    )
                }
            }
            val keys = listOf(
                listOf('1', '2', '3'),
                listOf('4', '5', '6'),
                listOf('7', '8', '9'),
                listOf('*', '0', '#')
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    keys.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            row.forEach { ch ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .metroTilt(0.94f)
                                        .background(Color(0xFF1F1F1F), RectangleShape)
                                        .border(1.dp, Color.White.copy(alpha = 0.22f), RectangleShape)
                                        .clickable { onDtmfPress(ch) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ch.toString(),
                                        style = MetroTypography.KeypadDigit,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            MetroButton(
                text = strings.hideKeypad,
                containerColor = Color(0xFF1F1F1F),
                contentColor = Color.White,
                borderColor = Color.White.copy(alpha = 0.35f),
                onClick = onToggleKeypad,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            // Iconic WP 8.1 3x2 sharp rectangular in-call action tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CallActionTile(
                    icon = Icons.AutoMirrored.Outlined.VolumeUp,
                    label = strings.speaker,
                    active = session.audioRoute == AudioRoute.SPEAKER,
                    activeColor = palette.accent,
                    onClick = onToggleSpeaker,
                    modifier = Modifier.weight(1f)
                )
                CallActionTile(
                    icon = Icons.Outlined.MicOff,
                    label = strings.mute,
                    active = session.isMuted,
                    activeColor = palette.accent,
                    onClick = onToggleMute,
                    modifier = Modifier.weight(1f)
                )
                CallActionTile(
                    icon = Icons.Outlined.Dialpad,
                    label = strings.keypad,
                    active = false,
                    activeColor = palette.accent,
                    onClick = onToggleKeypad,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CallActionTile(
                    icon = if (session.isOnHold) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                    label = if (session.isOnHold) strings.resume else strings.hold,
                    active = session.isOnHold,
                    activeColor = palette.accent,
                    onClick = onToggleHold,
                    modifier = Modifier.weight(1f)
                )
                CallActionTile(
                    icon = Icons.Outlined.BluetoothAudio,
                    label = strings.bluetooth,
                    active = session.audioRoute == AudioRoute.BLUETOOTH,
                    activeColor = palette.accent,
                    enabled = session.availableRoutes.contains(AudioRoute.BLUETOOTH),
                    onClick = onToggleBluetooth,
                    modifier = Modifier.weight(1f)
                )
                CallActionTile(
                    icon = if (hasSecondCall) Icons.Outlined.SwapCalls else Icons.Outlined.AddIcCall,
                    label = if (hasSecondCall) strings.swapCall else strings.addCall,
                    active = false,
                    activeColor = palette.accent,
                    onClick = if (hasSecondCall) onSwapCalls else onAddCall,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Full-width WP 8.1 Crimson End Call bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .metroTilt(0.97f)
                .background(MetroPalette.Danger, RectangleShape)
                .clickable(onClick = onEndCall),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.CallEnd,
                    contentDescription = strings.endCall,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = strings.endCall,
                    style = MetroTypography.ButtonText,
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun CallActionTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val bg = if (active) activeColor else Color(0xFF1A1A1A)
    val fg = when {
        !enabled -> Color.White.copy(alpha = 0.28f)
        else -> Color.White
    }

    Column(
        modifier = modifier
            .height(82.dp)
            .metroTilt(0.95f)
            .background(bg, RectangleShape)
            .border(
                width = 1.dp,
                color = if (active) activeColor else Color.White.copy(alpha = if (enabled) 0.24f else 0.10f),
                shape = RectangleShape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MetroTypography.TileLabel,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 12.sp
        )
    }
}
