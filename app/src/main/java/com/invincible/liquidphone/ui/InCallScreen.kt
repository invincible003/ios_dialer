package com.invincible.liquidphone.ui

import android.telecom.Call
import android.telecom.CallAudioState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddIcCall
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapCalls
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.invincible.liquidphone.telecom.CallUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun LiquidInCallScreen(
    uiState: CallUiState,
    wallpaper: ImageBitmap?,
    incomingStyle: IncomingCallStyle = IncomingCallPrefs.getStyle(LocalContext.current),
    onAnswer: () -> Unit,
    onDeclineOrHangup: () -> Unit,
    onRejectWithMessage: (String) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleHold: () -> Unit,
    onSwapCalls: () -> Unit,
    onPlayDtmf: (Char) -> Unit,
    onAddCall: () -> Unit,
    onOpenContacts: () -> Unit
) {
    val palette = LocalIosGlassPalette.current
    val shaderTime = rememberLiquidTime()
    val isRinging = uiState.state == Call.STATE_RINGING
    var showKeypad by remember { mutableStateOf(false) }
    var showQuickReplies by remember { mutableStateOf(false) }
    var dtmfHistory by remember { mutableStateOf("") }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(uiState.state, uiState.connectTimeMillis) {
        while (uiState.state == Call.STATE_ACTIVE) {
            nowMillis = System.currentTimeMillis()
            delay(1_000)
        }
    }

    val statusText = when (uiState.state) {
        Call.STATE_RINGING -> "mobile"
        Call.STATE_DIALING -> "calling…"
        Call.STATE_CONNECTING -> "connecting…"
        Call.STATE_ACTIVE -> {
            val base = if (uiState.connectTimeMillis > 0L) uiState.connectTimeMillis else nowMillis
            val secs = ((nowMillis - base) / 1000L).coerceAtLeast(0L)
            String.format("%02d:%02d", secs / 60, secs % 60)
        }
        Call.STATE_HOLDING -> "on hold"
        Call.STATE_DISCONNECTING -> "ending…"
        Call.STATE_DISCONNECTED -> uiState.disconnectReason ?: "call ended"
        else -> "calling…"
    }

    LiquidBackdropHost(
        modifier = Modifier.fillMaxSize(),
        backdropContent = {
            if (uiState.contactPhoto != null) {
                Image(
                    bitmap = uiState.contactPhoto,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(42.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.backdropVeil)
                )
            } else {
                WallpaperBackdrop(
                    wallpaper = wallpaper,
                    palette = palette,
                    extraDim = if (palette.isDark) 0.14f else 0.0f
                )
            }
        },
        foregroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (!isRinging && showKeypad) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { showKeypad = false }
                        } else Modifier
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top iOS Contact Poster Header
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = statusText,
                            color = palette.secondaryText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = (-0.2).sp
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = uiState.displayName.ifBlank { uiState.phoneNumber.ifBlank { "Unknown" } },
                            color = palette.primaryText,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.9).sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )

                        if (!uiState.isSavedContact &&
                            uiState.phoneNumber.isNotBlank() &&
                            uiState.phoneNumber != uiState.displayName
                        ) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = uiState.phoneNumber,
                                color = palette.secondaryText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal
                            )
                        }

                        if (uiState.contactPhoto != null || isRinging) {
                            Spacer(modifier = Modifier.height(22.dp))

                            LiquidLensCircle(
                                modifier = Modifier.size(116.dp),
                                shaderTime = shaderTime
                            ) {
                                if (uiState.contactPhoto != null) {
                                    Image(
                                        bitmap = uiState.contactPhoto,
                                        contentDescription = uiState.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(palette.accentContainer.copy(alpha = 0.45f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = palette.onAccentContainer,
                                            modifier = Modifier.size(54.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedContent(targetState = isRinging, label = "callMode") { ringing ->
                        if (ringing) {
                            IncomingControls(
                                incomingStyle = incomingStyle,
                                shaderTime = shaderTime,
                                showQuickReplies = showQuickReplies,
                                onToggleReplies = { showQuickReplies = !showQuickReplies },
                                onSelectReply = { msg ->
                                    showQuickReplies = false
                                    onRejectWithMessage(msg)
                                },
                                onAnswer = onAnswer,
                                onDecline = onDeclineOrHangup
                            )
                        } else {
                            ActiveCallControls(
                                uiState = uiState,
                                shaderTime = shaderTime,
                                showKeypad = showKeypad,
                                dtmfHistory = dtmfHistory,
                                onToggleKeypad = { showKeypad = !showKeypad },
                                onDtmfDigit = { d ->
                                    dtmfHistory = (dtmfHistory + d).takeLast(18)
                                    onPlayDtmf(d)
                                },
                                onToggleMute = onToggleMute,
                                onToggleSpeaker = onToggleSpeaker,
                                onToggleHold = onToggleHold,
                                onSwapCalls = onSwapCalls,
                                onAddCall = onAddCall,
                                onOpenContacts = onOpenContacts,
                                onHangup = onDeclineOrHangup
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun IncomingControls(
    incomingStyle: IncomingCallStyle,
    shaderTime: Float,
    showQuickReplies: Boolean,
    onToggleReplies: () -> Unit,
    onSelectReply: (String) -> Unit,
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    val palette = LocalIosGlassPalette.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        if (showQuickReplies) {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                tintColor = palette.surfaceTint
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Sorry, I can't talk right now.",
                        "I'll call you back in a few minutes.",
                        "On my way!"
                    ).forEach { reply ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.subtleFill)
                                .clickable { onSelectReply(reply) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(reply, color = palette.primaryText, fontSize = 14.sp)
                        }
                    }
                }
            }
        }

        when (incomingStyle) {
            IncomingCallStyle.SWIPE_UP_DOWN -> {
                val verticalOffset = remember { Animatable(0f) }
                var trackHeightPx by remember { mutableStateOf(1f) }
                var knobHeightPx by remember { mutableStateOf(180f) }
                val maxTravel = ((trackHeightPx - knobHeightPx - 16f) / 2f).coerceAtLeast(1f)
                val upProgress = (-verticalOffset.value / maxTravel).coerceIn(0f, 1f)
                val downProgress = (verticalOffset.value / maxTravel).coerceIn(0f, 1f)
                val knobTint = when {
                    upProgress > 0.12f -> androidx.compose.ui.graphics.lerp(
                        Color.White.copy(alpha = 0.28f),
                        palette.accentGreen.copy(alpha = 0.94f),
                        upProgress
                    )
                    downProgress > 0.12f -> androidx.compose.ui.graphics.lerp(
                        Color.White.copy(alpha = 0.28f),
                        palette.accentRed.copy(alpha = 0.94f),
                        downProgress
                    )
                    else -> Color.White.copy(alpha = 0.28f)
                }

                LiquidGlassSurface(
                    modifier = Modifier.height(38.dp),
                    shape = CircleShape,
                    tintColor = null,
                    isFloatingPill = true,
                    onClick = onToggleReplies
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Message,
                            contentDescription = "Message",
                            tint = palette.primaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text("Message", color = palette.primaryText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Text(
                    text = "Swipe up to answer",
                    color = palette.accentGreen.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )

                LiquidGlassSurface(
                    modifier = Modifier
                        .width(96.dp)
                        .height(216.dp)
                        .onSizeChanged { trackHeightPx = it.height.toFloat() },
                    shape = CircleShape,
                    tintColor = null,
                    isFloatingPill = true
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = null,
                        tint = palette.accentGreen.copy(alpha = (0.85f - downProgress).coerceAtLeast(0.2f)),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .size(28.dp)
                    )

                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = palette.accentRed.copy(alpha = (0.85f - upProgress).coerceAtLeast(0.2f)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                            .size(28.dp)
                    )

                    LiquidLensCircle(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset { IntOffset(0, verticalOffset.value.roundToInt()) }
                            .size(76.dp)
                            .onSizeChanged { knobHeightPx = it.height.toFloat().coerceAtLeast(90f) }
                            .pointerInput(maxTravel) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        scope.launch {
                                            when {
                                                verticalOffset.value < -maxTravel * 0.62f -> {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    verticalOffset.animateTo(-maxTravel)
                                                    onAnswer()
                                                }
                                                verticalOffset.value > maxTravel * 0.62f -> {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    verticalOffset.animateTo(maxTravel)
                                                    onDecline()
                                                }
                                                else -> {
                                                    verticalOffset.animateTo(
                                                        0f,
                                                        spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch { verticalOffset.animateTo(0f) }
                                    },
                                    onVerticalDrag = { _, dragAmount ->
                                        scope.launch {
                                            verticalOffset.snapTo((verticalOffset.value + dragAmount).coerceIn(-maxTravel, maxTravel))
                                        }
                                    }
                                )
                            },
                        tintColor = knobTint,
                        shaderTime = shaderTime
                    ) {
                        Icon(
                            imageVector = if (downProgress > 0.35f) Icons.Rounded.CallEnd else Icons.Rounded.Call,
                            contentDescription = "Answer or Decline",
                            tint = Color.White,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(31.dp)
                        )
                    }
                }

                Text(
                    text = "Swipe down to decline",
                    color = palette.accentRed.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            IncomingCallStyle.TWO_BUTTONS -> {
                LiquidGlassSurface(
                    modifier = Modifier.height(38.dp),
                    shape = CircleShape,
                    tintColor = null,
                    isFloatingPill = true,
                    onClick = onToggleReplies
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Message,
                            contentDescription = "Message",
                            tint = palette.primaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text("Message", color = palette.primaryText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 30.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidLensCircle(
                        modifier = Modifier.size(84.dp),
                        tintColor = palette.accentRed.copy(alpha = 0.94f),
                        shaderTime = shaderTime,
                        isEmissive = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDecline()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CallEnd,
                            contentDescription = "Decline",
                            tint = Color.White,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(36.dp)
                        )
                    }

                    LiquidLensCircle(
                        modifier = Modifier.size(84.dp),
                        tintColor = palette.accentGreen.copy(alpha = 0.94f),
                        shaderTime = shaderTime,
                        isEmissive = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAnswer()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = "Answer",
                            tint = Color.White,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(36.dp)
                        )
                    }
                }
            }

            IncomingCallStyle.SLIDE_TO_ANSWER -> {
                val slideOffset = remember { Animatable(0f) }
                var trackWidthPx by remember { mutableStateOf(1f) }
                var knobWidthPx by remember { mutableStateOf(180f) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LiquidLensCircle(
                            modifier = Modifier.size(68.dp),
                            tintColor = if (palette.isDark) Color(0x1CFFFFFF) else Color(0x440D111A),
                            reflectionColor = palette.accentGreen,
                            reflectionDir = Offset(0f, 1f),
                            reflectionStrength = 0.14f,
                            shaderTime = shaderTime,
                            onClick = onToggleReplies
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Message,
                                contentDescription = "Message",
                                tint = Color.White,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Message", color = palette.secondaryText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        LiquidLensCircle(
                            modifier = Modifier.size(68.dp),
                            tintColor = palette.accentRed.copy(alpha = 0.94f),
                            shaderTime = shaderTime,
                            isEmissive = true,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDecline()
                            }
                        ) {
                            Icon(
                                Icons.Rounded.CallEnd,
                                contentDescription = "Decline",
                                tint = Color.White,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Decline", color = palette.secondaryText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }

                val maxSlide = (trackWidthPx - knobWidthPx - 16f).coerceAtLeast(1f)
                val labelAlpha by animateFloatAsState(
                    targetValue = (1f - (slideOffset.value / maxSlide) * 1.6f).coerceIn(0f, 1f),
                    label = "slideAlpha"
                )

                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .onSizeChanged { trackWidthPx = it.width.toFloat() },
                    shape = CircleShape,
                    tintColor = null,
                    isFloatingPill = true
                ) {
                    Text(
                        text = "slide to answer",
                        color = palette.primaryText.copy(alpha = 0.86f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(start = 44.dp)
                            .alpha(labelAlpha)
                    )

                    LiquidLensCircle(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 6.dp)
                            .offset { IntOffset(slideOffset.value.roundToInt(), 0) }
                            .size(72.dp)
                            .onSizeChanged { knobWidthPx = it.width.toFloat().coerceAtLeast(90f) }
                            .pointerInput(maxSlide) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        scope.launch {
                                            if (slideOffset.value > maxSlide * 0.72f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                slideOffset.animateTo(maxSlide)
                                                onAnswer()
                                            } else {
                                                slideOffset.animateTo(
                                                    0f,
                                                    spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)
                                                )
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch { slideOffset.animateTo(0f) }
                                    },
                                    onHorizontalDrag = { _, dragAmount ->
                                        scope.launch {
                                            slideOffset.snapTo((slideOffset.value + dragAmount).coerceIn(0f, maxSlide))
                                        }
                                    }
                                )
                            },
                        tintColor = palette.accentGreen.copy(alpha = 0.94f),
                        isEmissive = true,
                        shaderTime = shaderTime
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = "Answer",
                            tint = Color.White,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(31.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveCallControls(
    uiState: CallUiState,
    shaderTime: Float,
    showKeypad: Boolean,
    dtmfHistory: String,
    onToggleKeypad: () -> Unit,
    onDtmfDigit: (Char) -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleHold: () -> Unit,
    onSwapCalls: () -> Unit,
    onAddCall: () -> Unit,
    onOpenContacts: () -> Unit,
    onHangup: () -> Unit
) {
    val palette = LocalIosGlassPalette.current
    val haptic = LocalHapticFeedback.current
    val speakerActive = uiState.audioRoute == CallAudioState.ROUTE_SPEAKER
    val bluetoothActive = uiState.audioRoute == CallAudioState.ROUTE_BLUETOOTH

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(tween(durationMillis = 140))
            .padding(bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedContent(
            targetState = showKeypad,
            transitionSpec = {
                val fastSpring = spring<Float>(dampingRatio = 0.90f, stiffness = 1800f)
                val fastSlide = spring<IntOffset>(dampingRatio = 0.90f, stiffness = 1800f)
                if (targetState) {
                    (fadeIn(tween(115)) + scaleIn(fastSpring, initialScale = 0.93f) + slideInVertically(fastSlide) { it / 10 }) togetherWith
                        fadeOut(tween(80))
                } else {
                    fadeIn(tween(110)) togetherWith
                        (fadeOut(tween(90)) + scaleOut(fastSpring, targetScale = 0.93f) + slideOutVertically(fastSlide) { it / 10 })
                }
            },
            label = "inCallKeypadAnim"
        ) { keypadOpen ->
            if (keypadOpen) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    InCallDtmfPad(
                        dtmfHistory = dtmfHistory,
                        shaderTime = shaderTime,
                        onDigit = onDtmfDigit
                    )
                    // Keep End Call accessible when Keypad is open
                    LiquidLensCircle(
                        modifier = Modifier.size(84.dp),
                        tintColor = palette.accentRed.copy(alpha = 0.94f),
                        shaderTime = shaderTime,
                        isEmissive = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onHangup()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CallEnd,
                            contentDescription = "End Call",
                            tint = Color.White,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(36.dp)
                        )
                    }
                }
            } else {
                // iOS 27.3 Compact 2x3 Circular Liquid Glass Grid (icons only; directional red glow on surrounding buttons)
                Column(
                    modifier = Modifier.padding(bottom = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        InCallGlassButton(
                            icon = Icons.Rounded.MicOff,
                            label = "mute",
                            active = uiState.isMuted,
                            reflectionColor = palette.accentRed,
                            reflectionDir = Offset(0.6f, 0.8f),
                            reflectionStrength = 0.24f,
                            shaderTime = shaderTime,
                            onClick = onToggleMute
                        )
                        InCallGlassButton(
                            icon = Icons.Rounded.Dialpad,
                            label = "keypad",
                            active = showKeypad,
                            reflectionColor = palette.accentRed,
                            reflectionDir = Offset(0f, 1f),
                            reflectionStrength = 0.42f,
                            shaderTime = shaderTime,
                            onClick = onToggleKeypad
                        )
                        InCallGlassButton(
                            icon = if (bluetoothActive) Icons.Rounded.BluetoothAudio else Icons.AutoMirrored.Rounded.VolumeUp,
                            label = if (bluetoothActive) "bluetooth" else "speaker",
                            active = speakerActive || bluetoothActive,
                            reflectionColor = palette.accentRed,
                            reflectionDir = Offset(-0.6f, 0.8f),
                            reflectionStrength = 0.24f,
                            shaderTime = shaderTime,
                            onClick = onToggleSpeaker
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        InCallGlassButton(
                            icon = Icons.Rounded.AddIcCall,
                            label = "add call",
                            active = false,
                            reflectionColor = palette.accentRed,
                            reflectionDir = Offset(1f, 0f),
                            reflectionStrength = 0.50f,
                            shaderTime = shaderTime,
                            onClick = onAddCall
                        )

                        // Bottom-middle Red End Call button (clean saturated ruby glass, no glow back onto itself)
                        LiquidLensCircle(
                            modifier = Modifier.size(84.dp),
                            tintColor = palette.accentRed.copy(alpha = 0.94f),
                            shaderTime = shaderTime,
                            isEmissive = true,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onHangup()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CallEnd,
                                contentDescription = "End Call",
                                tint = Color.White,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(36.dp)
                            )
                        }

                        if (uiState.callCount > 1) {
                            InCallGlassButton(
                                icon = Icons.Rounded.SwapCalls,
                                label = "swap",
                                active = false,
                                reflectionColor = palette.accentRed,
                                reflectionDir = Offset(-1f, 0f),
                                reflectionStrength = 0.50f,
                                shaderTime = shaderTime,
                                onClick = onSwapCalls
                            )
                        } else {
                            InCallGlassButton(
                                icon = Icons.Rounded.Pause,
                                label = if (uiState.state == Call.STATE_HOLDING) "resume" else "hold",
                                active = uiState.state == Call.STATE_HOLDING,
                                reflectionColor = palette.accentRed,
                                reflectionDir = Offset(-1f, 0f),
                                reflectionStrength = 0.50f,
                                shaderTime = shaderTime,
                                onClick = onToggleHold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InCallGlassButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    reflectionColor: Color,
    reflectionDir: Offset,
    reflectionStrength: Float,
    shaderTime: Float,
    onClick: () -> Unit
) {
    val palette = LocalIosGlassPalette.current
    val inactiveFill = if (palette.isDark) Color(0x1CFFFFFF) else Color(0x440D111A)
    val animatedTint by animateColorAsState(
        targetValue = if (active) Color.White else inactiveFill,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "inCallBtnTint"
    )
    val animatedIconTint by animateColorAsState(
        targetValue = if (active) Color(0xFF0E1118) else Color.White,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "inCallIconTint"
    )

    LiquidLensCircle(
        modifier = Modifier.size(84.dp),
        tintColor = animatedTint,
        reflectionColor = reflectionColor,
        reflectionDir = reflectionDir,
        reflectionStrength = if (active) 0f else reflectionStrength,
        shaderTime = shaderTime,
        isEmissive = active,
        onClick = onClick
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = animatedIconTint,
            modifier = Modifier
                .align(Alignment.Center)
                .size(32.dp)
        )
    }
}

@Composable
private fun InCallDtmfPad(
    dtmfHistory: String,
    shaderTime: Float,
    onDigit: (Char) -> Unit
) {
    val palette = LocalIosGlassPalette.current
    val rows = listOf(
        listOf('1', '2', '3'),
        listOf('4', '5', '6'),
        listOf('7', '8', '9'),
        listOf('*', '0', '#')
    )
    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {},
        shape = RoundedCornerShape(30.dp),
        tintColor = if (palette.isDark) Color(0x20FFFFFF) else Color(0x36FFFFFF),
        isFloatingPill = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = dtmfHistory.ifEmpty { "Keypad" },
                color = if (dtmfHistory.isEmpty()) palette.secondaryText else palette.primaryText,
                fontSize = 19.sp,
                fontWeight = if (dtmfHistory.isEmpty()) FontWeight.Normal else FontWeight.Medium,
                maxLines = 1
            )

            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    row.forEach { digit ->
                        LiquidLensCircle(
                            modifier = Modifier.size(68.dp),
                            tintColor = if (palette.isDark) Color(0x18FFFFFF) else Color(0x440D111A),
                            shaderTime = shaderTime,
                            onClick = { onDigit(digit) }
                        ) {
                            Text(
                                text = digit.toString(),
                                color = Color.White,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Light,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }
            }
        }
    }
}
