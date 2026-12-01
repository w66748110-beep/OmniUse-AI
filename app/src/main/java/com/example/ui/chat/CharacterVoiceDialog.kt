package com.example.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CharacterVoiceConfig
import com.example.data.CharacterVoicePreset
import com.example.data.DeviceVoiceOption
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Indigo300
import com.example.ui.theme.Indigo400
import com.example.ui.theme.Indigo500
import com.example.ui.theme.Obsidian700
import com.example.ui.theme.Obsidian800
import com.example.ui.theme.Obsidian850
import com.example.ui.theme.Obsidian900
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun CharacterVoiceDialog(
    voiceConfig: CharacterVoiceConfig,
    availableDeviceVoices: List<DeviceVoiceOption>,
    isPreviewing: Boolean,
    onUpdateVoice: (CharacterVoiceConfig) -> Unit,
    onPreviewVoice: (CharacterVoiceConfig, String) -> Unit,
    onStopPreview: () -> Unit,
    onDismiss: () -> Unit
) {
    var deviceVoiceMenuExpanded by remember { mutableStateOf(false) }
    val sampleText = stringResource(R.string.character_voice_sample)

    AlertDialog(
        onDismissRequest = {
            if (isPreviewing) onStopPreview()
            onDismiss()
        },
        containerColor = Obsidian900,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = Indigo400,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.character_voice_title),
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.character_voice_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                // Live Preview & Active Summary Card
                Surface(
                    color = Obsidian850,
                    border = BorderStroke(1.dp, Obsidian700),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = voiceConfig.preset.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "Pitch %.2fx • Speed %.2fx",
                                        voiceConfig.effectivePitch,
                                        voiceConfig.effectiveSpeechRate
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Emerald300
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                if (isPreviewing) {
                                    onStopPreview()
                                } else {
                                    onPreviewVoice(voiceConfig, sampleText)
                                }
                            },
                            border = BorderStroke(1.dp, if (isPreviewing) Indigo400 else Obsidian700),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (isPreviewing) Indigo300 else TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("preview_voice_button")
                        ) {
                            Icon(
                                imageVector = if (isPreviewing) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (isPreviewing) R.string.character_voice_stop_preview else R.string.character_voice_preview
                                )
                            )
                        }
                    }
                }

                Text(
                    text = "Voice Style",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CharacterVoicePreset.entries.forEach { preset ->
                        val isSelected = voiceConfig.preset == preset
                        Surface(
                            onClick = {
                                val updated = if (preset == CharacterVoicePreset.CUSTOM) {
                                    voiceConfig.copy(preset = preset)
                                } else {
                                    voiceConfig.copy(
                                        preset = preset,
                                        customPitch = preset.pitch,
                                        customSpeechRate = preset.speechRate
                                    )
                                }
                                onUpdateVoice(updated)
                            },
                            color = if (isSelected) Indigo500.copy(alpha = 0.14f) else Obsidian850,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) Indigo400.copy(alpha = 0.55f) else Obsidian700
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("voice_preset_${preset.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        val updated = if (preset == CharacterVoicePreset.CUSTOM) {
                                            voiceConfig.copy(preset = preset)
                                        } else {
                                            voiceConfig.copy(
                                                preset = preset,
                                                customPitch = preset.pitch,
                                                customSpeechRate = preset.speechRate
                                            )
                                        }
                                        onUpdateVoice(updated)
                                    },
                                    colors = RadioButtonDefaults.colors(selectedColor = Indigo400)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Pitch & Speed Sliders (always accessible; adjusting switches to Custom)
                Surface(
                    color = Obsidian850,
                    border = BorderStroke(1.dp, Obsidian700),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pitch (Older / Deeper ↔ Younger)",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = String.format(Locale.US, "%.2fx", voiceConfig.effectivePitch),
                                style = MaterialTheme.typography.labelSmall,
                                color = Indigo300
                            )
                        }
                        Slider(
                            value = voiceConfig.effectivePitch,
                            onValueChange = { newPitch ->
                                onUpdateVoice(
                                    voiceConfig.copy(
                                        preset = CharacterVoicePreset.CUSTOM,
                                        customPitch = newPitch,
                                        customSpeechRate = voiceConfig.effectiveSpeechRate
                                    )
                                )
                            },
                            valueRange = CharacterVoiceConfig.MIN_PITCH..CharacterVoiceConfig.MAX_PITCH,
                            colors = SliderDefaults.colors(
                                thumbColor = Indigo400,
                                activeTrackColor = Indigo500,
                                inactiveTrackColor = Obsidian700
                            ),
                            modifier = Modifier.testTag("voice_pitch_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Speaking Speed",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = String.format(Locale.US, "%.2fx", voiceConfig.effectiveSpeechRate),
                                style = MaterialTheme.typography.labelSmall,
                                color = Indigo300
                            )
                        }
                        Slider(
                            value = voiceConfig.effectiveSpeechRate,
                            onValueChange = { newRate ->
                                onUpdateVoice(
                                    voiceConfig.copy(
                                        preset = CharacterVoicePreset.CUSTOM,
                                        customPitch = voiceConfig.effectivePitch,
                                        customSpeechRate = newRate
                                    )
                                )
                            },
                            valueRange = CharacterVoiceConfig.MIN_SPEED..CharacterVoiceConfig.MAX_SPEED,
                            colors = SliderDefaults.colors(
                                thumbColor = Indigo400,
                                activeTrackColor = Indigo500,
                                inactiveTrackColor = Obsidian700
                            ),
                            modifier = Modifier.testTag("voice_speed_slider")
                        )
                    }
                }

                if (availableDeviceVoices.size > 1) {
                    Text(
                        text = "System Voice Timbre",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )

                    val selectedDeviceVoiceLabel = availableDeviceVoices
                        .firstOrNull { it.name == voiceConfig.deviceVoiceName }
                        ?.label
                        ?: "Device Default Voice"

                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            onClick = { deviceVoiceMenuExpanded = true },
                            color = Obsidian850,
                            border = BorderStroke(1.dp, Obsidian700),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("device_voice_selector_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = Indigo400,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = selectedDeviceVoiceLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = deviceVoiceMenuExpanded,
                            onDismissRequest = { deviceVoiceMenuExpanded = false },
                            containerColor = Obsidian900,
                            border = BorderStroke(1.dp, Obsidian700),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.widthIn(min = 240.dp, max = 320.dp)
                        ) {
                            DropdownMenuItem(
                                onClick = {
                                    onUpdateVoice(voiceConfig.copy(deviceVoiceName = null))
                                    deviceVoiceMenuExpanded = false
                                },
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Device Default Voice",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (voiceConfig.deviceVoiceName == null) Indigo300 else TextPrimary
                                        )
                                        if (voiceConfig.deviceVoiceName == null) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = Indigo400,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            )
                            availableDeviceVoices.forEach { option ->
                                val selected = voiceConfig.deviceVoiceName == option.name
                                DropdownMenuItem(
                                    onClick = {
                                        onUpdateVoice(voiceConfig.copy(deviceVoiceName = option.name))
                                        deviceVoiceMenuExpanded = false
                                    },
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = option.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) Indigo300 else TextPrimary
                                            )
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = Indigo400,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (isPreviewing) onStopPreview()
                    onDismiss()
                }
            ) {
                Text("Done", color = Indigo400)
            }
        }
    )
}
