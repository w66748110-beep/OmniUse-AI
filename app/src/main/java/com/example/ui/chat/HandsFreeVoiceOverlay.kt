package com.example.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ConversationMode
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Indigo300
import com.example.ui.theme.Indigo400
import com.example.ui.theme.Indigo600
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Obsidian700
import com.example.ui.theme.Obsidian800
import com.example.ui.theme.Obsidian850
import com.example.ui.theme.Obsidian900
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.Rose300
import com.example.ui.theme.Rose400
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.Violet500
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HandsFreeVoiceOverlay(
    state: HandsFreeVoiceState,
    audioRmsDb: Float,
    selectedMode: ConversationMode,
    onInterruptSpeaking: () -> Unit,
    onTogglePause: () -> Unit,
    onCycleMode: () -> Unit,
    onClose: () -> Unit
) {
    if (!state.isActive) return

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val tapInteraction = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            when (state.phase) {
                                HandsFreeVoicePhase.LISTENING -> Indigo600.copy(alpha = 0.22f)
                                HandsFreeVoicePhase.THINKING -> Amber400.copy(alpha = 0.18f)
                                HandsFreeVoicePhase.SPEAKING -> Emerald400.copy(alpha = 0.20f)
                                HandsFreeVoicePhase.INTERRUPTED -> Rose400.copy(alpha = 0.22f)
                                HandsFreeVoicePhase.PAUSED,
                                HandsFreeVoicePhase.IDLE -> Obsidian800
                            },
                            Obsidian950,
                            Color.Black
                        )
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(
                    interactionSource = tapInteraction,
                    indication = null
                ) {
                    if (state.phase == HandsFreeVoicePhase.SPEAKING) {
                        onInterruptSpeaking()
                    }
                }
                .testTag("hands_free_voice_overlay")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = onCycleMode,
                            color = selectedMode.accentColor().copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, selectedMode.accentColor().copy(alpha = 0.4f)),
                            shape = CircleShape,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("handsfree_mode_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(selectedMode.accentColor())
                                )
                                Text(
                                    text = "${selectedMode.badge}: ${selectedMode.shortTitle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = selectedMode.badgeTextColor(),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("handsfree_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_hands_free),
                            tint = TextSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Center Dynamic Audio Waveform and Phase Indicator
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Phase Status Badge
                    Surface(
                        color = when (state.phase) {
                            HandsFreeVoicePhase.LISTENING -> Indigo600.copy(alpha = 0.20f)
                            HandsFreeVoicePhase.THINKING -> Amber400.copy(alpha = 0.18f)
                            HandsFreeVoicePhase.SPEAKING -> Emerald400.copy(alpha = 0.20f)
                            HandsFreeVoicePhase.INTERRUPTED -> Rose400.copy(alpha = 0.22f)
                            HandsFreeVoicePhase.PAUSED,
                            HandsFreeVoicePhase.IDLE -> Obsidian800
                        },
                        border = BorderStroke(
                            1.dp,
                            when (state.phase) {
                                HandsFreeVoicePhase.LISTENING -> Indigo400.copy(alpha = 0.5f)
                                HandsFreeVoicePhase.THINKING -> Amber400.copy(alpha = 0.5f)
                                HandsFreeVoicePhase.SPEAKING -> Emerald400.copy(alpha = 0.5f)
                                HandsFreeVoicePhase.INTERRUPTED -> Rose400.copy(alpha = 0.65f)
                                HandsFreeVoicePhase.PAUSED,
                                HandsFreeVoicePhase.IDLE -> Obsidian700
                            }
                        ),
                        shape = CircleShape,
                        modifier = Modifier.testTag("handsfree_phase_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = when (state.phase) {
                                    HandsFreeVoicePhase.LISTENING -> Icons.Rounded.Mic
                                    HandsFreeVoicePhase.THINKING -> Icons.Rounded.AutoAwesome
                                    HandsFreeVoicePhase.SPEAKING -> Icons.AutoMirrored.Rounded.VolumeUp
                                    HandsFreeVoicePhase.INTERRUPTED -> Icons.Rounded.GraphicEq
                                    HandsFreeVoicePhase.PAUSED,
                                    HandsFreeVoicePhase.IDLE -> Icons.Rounded.Pause
                                },
                                contentDescription = null,
                                tint = when (state.phase) {
                                    HandsFreeVoicePhase.LISTENING -> Indigo300
                                    HandsFreeVoicePhase.THINKING -> Amber300
                                    HandsFreeVoicePhase.SPEAKING -> Emerald300
                                    HandsFreeVoicePhase.INTERRUPTED -> Rose400
                                    HandsFreeVoicePhase.PAUSED,
                                    HandsFreeVoicePhase.IDLE -> TextMuted
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when (state.phase) {
                                    HandsFreeVoicePhase.LISTENING -> stringResource(R.string.hands_free_listening)
                                    HandsFreeVoicePhase.THINKING -> stringResource(R.string.hands_free_thinking)
                                    HandsFreeVoicePhase.SPEAKING -> stringResource(R.string.hands_free_speaking)
                                    HandsFreeVoicePhase.INTERRUPTED -> stringResource(R.string.hands_free_interrupted)
                                    HandsFreeVoicePhase.PAUSED,
                                    HandsFreeVoicePhase.IDLE -> stringResource(R.string.hands_free_paused)
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = when (state.phase) {
                                    HandsFreeVoicePhase.LISTENING -> Color.White
                                    HandsFreeVoicePhase.THINKING -> Amber300
                                    HandsFreeVoicePhase.SPEAKING -> Emerald300
                                    HandsFreeVoicePhase.INTERRUPTED -> Rose300
                                    HandsFreeVoicePhase.PAUSED,
                                    HandsFreeVoicePhase.IDLE -> TextSecondary
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    // Organic Visualizer Ring & Bars Canvas
                    FluidVoiceVisualizer(
                        phase = state.phase,
                        audioRmsDb = audioRmsDb,
                        modifier = Modifier
                            .size(220.dp)
                            .testTag("handsfree_visualizer_canvas")
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    // Live Speech Transcript / Subtitle Box
                    Surface(
                        color = Obsidian900.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, Obsidian800),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 88.dp, max = 160.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            val displayText = when {
                                state.phase == HandsFreeVoicePhase.LISTENING && state.liveTranscript.isNotBlank() ->
                                    state.liveTranscript
                                state.phase == HandsFreeVoicePhase.LISTENING ->
                                    "Speak naturally… OmniUse will answer as soon as you pause."
                                state.phase == HandsFreeVoicePhase.THINKING ->
                                    state.liveTranscript.ifBlank { "Formulating response with Gemini…" }
                                state.phase == HandsFreeVoicePhase.SPEAKING && state.latestAiResponse.isNotBlank() ->
                                    state.latestAiResponse
                                state.phase == HandsFreeVoicePhase.INTERRUPTED ->
                                    state.liveTranscript.ifBlank { stringResource(R.string.hands_free_interrupted_notice) }
                                state.phase == HandsFreeVoicePhase.PAUSED ->
                                    "Voice conversation loop paused. Tap resume when ready."
                                else ->
                                    stringResource(R.string.hands_free_subtitle)
                            }

                            Text(
                                text = displayText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    lineHeight = 20.sp
                                ),
                                textAlign = TextAlign.Center,
                                color = if (state.phase == HandsFreeVoicePhase.LISTENING && state.liveTranscript.isBlank()) {
                                    TextMuted
                                } else {
                                    TextPrimary
                                },
                                modifier = Modifier.testTag("handsfree_live_transcript")
                            )
                        }
                    }

                    if (state.phase == HandsFreeVoicePhase.SPEAKING) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.hands_free_tap_interrupt),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }

                // Bottom Action Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Interrupt / Listen Now Button (Active during Speaking or Thinking)
                    if (state.phase == HandsFreeVoicePhase.SPEAKING || state.phase == HandsFreeVoicePhase.THINKING) {
                        Button(
                            onClick = onInterruptSpeaking,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Indigo600,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("handsfree_interrupt_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.cd_interrupt_speech),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        // Pause / Resume Toggle Button
                        OutlinedButton(
                            onClick = onTogglePause,
                            border = BorderStroke(
                                1.dp,
                                if (state.phase == HandsFreeVoicePhase.PAUSED) Emerald400 else Obsidian700
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (state.phase == HandsFreeVoicePhase.PAUSED) Emerald300 else TextSecondary
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("handsfree_pause_button")
                        ) {
                            Icon(
                                imageVector = if (state.phase == HandsFreeVoicePhase.PAUSED) {
                                    Icons.Rounded.PlayArrow
                                } else {
                                    Icons.Rounded.Pause
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.phase == HandsFreeVoicePhase.PAUSED) "Resume Loop" else "Pause Loop",
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Exit Button
                    Surface(
                        onClick = onClose,
                        color = Obsidian850,
                        border = BorderStroke(1.dp, Obsidian700),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("handsfree_exit_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "Exit Voice",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FluidVoiceVisualizer(
    phase: HandsFreeVoicePhase,
    audioRmsDb: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "aura_transition")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation_angle"
    )

    val primaryColor = when (phase) {
        HandsFreeVoicePhase.LISTENING -> Indigo400
        HandsFreeVoicePhase.THINKING -> Amber400
        HandsFreeVoicePhase.SPEAKING -> Emerald400
        HandsFreeVoicePhase.INTERRUPTED -> Rose400
        HandsFreeVoicePhase.PAUSED,
        HandsFreeVoicePhase.IDLE -> Obsidian700
    }
    val secondaryColor = when (phase) {
        HandsFreeVoicePhase.LISTENING -> Violet500
        HandsFreeVoicePhase.THINKING -> Amber300
        HandsFreeVoicePhase.SPEAKING -> Indigo400
        HandsFreeVoicePhase.INTERRUPTED -> Violet500
        HandsFreeVoicePhase.PAUSED,
        HandsFreeVoicePhase.IDLE -> Obsidian850
    }

    Canvas(modifier = modifier) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        val baseRadius = size.minDimension / 3.4f
        val dynamicBoost = (audioRmsDb.coerceIn(0f, 15f) / 15f) * 24.dp.toPx()

        // Outer ambient glow ring
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryColor.copy(alpha = 0.35f), Color.Transparent),
                center = Offset(centerX, centerY),
                radius = baseRadius * 1.8f + dynamicBoost
            ),
            radius = baseRadius * 1.8f + dynamicBoost,
            center = Offset(centerX, centerY)
        )

        // Middle animated ring
        val middleRadius = (baseRadius * 1.25f * (if (phase == HandsFreeVoicePhase.SPEAKING || phase == HandsFreeVoicePhase.THINKING) pulseScale else 1f)) + dynamicBoost
        drawCircle(
            color = secondaryColor.copy(alpha = 0.25f),
            radius = middleRadius,
            center = Offset(centerX, centerY)
        )

        // Core central orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryColor, secondaryColor),
                center = Offset(centerX, centerY),
                radius = baseRadius
            ),
            radius = baseRadius,
            center = Offset(centerX, centerY)
        )

        // Waveform satellite particles / bars around perimeter
        val barCount = 24
        val angleStep = (2 * Math.PI) / barCount
        val radOffset = Math.toRadians(rotationAngle.toDouble())

        for (i in 0 until barCount) {
            val angle = i * angleStep + if (phase == HandsFreeVoicePhase.THINKING) radOffset else 0.0
            val barAmp = if (phase == HandsFreeVoicePhase.LISTENING) {
                dynamicBoost * (0.4f + 0.6f * sin((i * 1.5).toFloat()).coerceAtLeast(0f))
            } else if (phase == HandsFreeVoicePhase.SPEAKING) {
                16.dp.toPx() * (0.3f + 0.7f * sin((i * 2.0 + rotationAngle / 20).toFloat()).coerceAtLeast(0f))
            } else {
                4.dp.toPx()
            }

            val startR = baseRadius + 4.dp.toPx()
            val endR = startR + barAmp

            val startX = centerX + (startR * cos(angle)).toFloat()
            val startY = centerY + (startR * sin(angle)).toFloat()
            val endX = centerX + (endR * cos(angle)).toFloat()
            val endY = centerY + (endR * sin(angle)).toFloat()

            drawLine(
                color = primaryColor.copy(alpha = 0.75f),
                start = Offset(startX, startY),
                end = Offset(endX, endY),
                strokeWidth = 3.dp.toPx()
            )
        }
    }
}
