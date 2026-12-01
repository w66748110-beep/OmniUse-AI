package com.example.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CharacterCustomizationDefaults
import com.example.data.CustomCharacter
import com.example.data.CustomCharacterTemplate
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Obsidian700
import com.example.ui.theme.Obsidian800
import com.example.ui.theme.Obsidian850
import com.example.ui.theme.Obsidian900
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.Rose400
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomCharacterEditorSheet(
    initialCharacter: CustomCharacter?,
    isEditing: Boolean,
    onSave: (CustomCharacter) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var name by remember(initialCharacter) {
        mutableStateOf(initialCharacter?.name.orEmpty())
    }
    var tagline by remember(initialCharacter) {
        mutableStateOf(initialCharacter?.tagline.orEmpty())
    }
    var personaDescription by remember(initialCharacter) {
        mutableStateOf(initialCharacter?.personaDescription.orEmpty())
    }
    var systemInstructions by remember(initialCharacter) {
        mutableStateOf(initialCharacter?.systemInstructions.orEmpty())
    }
    var selectedAvatarId by remember(initialCharacter) {
        mutableStateOf(initialCharacter?.avatarIconId ?: "robot")
    }
    var selectedColorId by remember(initialCharacter) {
        mutableStateOf(initialCharacter?.colorAccentId ?: "indigo")
    }

    var selectedTemplateId by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val activeColor = CharacterCustomizationDefaults.resolveAccentColor(selectedColorId)
    val activeIcon = CharacterCustomizationDefaults.resolveAvatarIcon(selectedAvatarId)

    fun applyTemplate(template: CustomCharacterTemplate) {
        selectedTemplateId = template.id
        name = template.name
        tagline = template.tagline
        personaDescription = template.personaDescription
        systemInstructions = template.systemInstructions
        selectedAvatarId = template.avatarIconId
        selectedColorId = template.colorAccentId
        validationError = null
    }

    fun submitSave() {
        val trimmedName = name.trim()
        val trimmedPersona = personaDescription.trim()
        val trimmedInstructions = systemInstructions.trim()

        if (trimmedName.isEmpty()) {
            validationError = "Character name is required."
            return
        }
        if (trimmedPersona.isEmpty()) {
            validationError = "Persona description is required."
            return
        }
        if (trimmedInstructions.isEmpty()) {
            validationError = "System instructions for the LLM are required."
            return
        }

        val characterToSave = CustomCharacter(
            id = initialCharacter?.id ?: UUID.randomUUID().toString(),
            name = trimmedName,
            tagline = tagline.trim(),
            personaDescription = trimmedPersona,
            systemInstructions = trimmedInstructions,
            avatarIconId = selectedAvatarId,
            colorAccentId = selectedColorId
        )

        scope.launch {
            sheetState.hide()
            onSave(characterToSave)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Obsidian900,
        contentColor = TextPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Obsidian700)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(activeColor.copy(alpha = 0.20f))
                            .border(1.dp, activeColor.copy(alpha = 0.50f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = activeIcon,
                            contentDescription = null,
                            tint = activeColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isEditing) "Edit AI Character" else "Create AI Character",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Craft custom personas & system guidelines for Mode 1",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_character_editor_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = Obsidian800)
            Spacer(modifier = Modifier.height(14.dp))

            // Starter Templates Row
            Text(
                text = "START WITH A TEMPLATE",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = TextMuted,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CharacterCustomizationDefaults.starterTemplates.forEach { template ->
                    val isSelected = selectedTemplateId == template.id
                    val templateColor = CharacterCustomizationDefaults.resolveAccentColor(template.colorAccentId)
                    val templateIcon = CharacterCustomizationDefaults.resolveAvatarIcon(template.avatarIconId)

                    FilterChip(
                        selected = isSelected,
                        onClick = { applyTemplate(template) },
                        label = {
                            Text(
                                text = template.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) templateColor else TextPrimary
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = templateIcon,
                                contentDescription = null,
                                tint = if (isSelected) templateColor else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Obsidian800,
                            selectedContainerColor = templateColor.copy(alpha = 0.16f)
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = Obsidian700,
                            selectedBorderColor = templateColor.copy(alpha = 0.60f)
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("character_template_${template.id}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Live Character Card Preview
            Surface(
                color = Obsidian850,
                border = BorderStroke(1.dp, activeColor.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("character_preview_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(activeColor.copy(alpha = 0.30f), activeColor.copy(alpha = 0.10f))
                                )
                            )
                            .border(1.5.dp, activeColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = activeIcon,
                            contentDescription = null,
                            tint = activeColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = name.ifBlank { "Character Name" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (name.isNotBlank()) TextPrimary else TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = activeColor.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Mode 1 Persona",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = activeColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (tagline.isNotBlank()) {
                            Text(
                                text = tagline,
                                style = MaterialTheme.typography.bodySmall,
                                color = activeColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = personaDescription.ifBlank { "Persona overview will appear here..." },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Character Name Input
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    validationError = null
                },
                label = { Text("Character Name *") },
                placeholder = { Text("e.g. Captain Sol, Lyra, Professor Rowan") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = characterTextFieldColors(activeColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("character_name_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Tagline / Subtitle Input
            OutlinedTextField(
                value = tagline,
                onValueChange = { tagline = it },
                label = { Text("Tagline / Role (Optional)") },
                placeholder = { Text("e.g. Starship Navigator, Fantasy Bard") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = characterTextFieldColors(activeColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("character_tagline_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Persona Description Input
            OutlinedTextField(
                value = personaDescription,
                onValueChange = {
                    personaDescription = it
                    validationError = null
                },
                label = { Text("Persona & Worldview *") },
                placeholder = {
                    Text("Describe who they are, their backstory, quirks, emotional tone, and areas of expertise...")
                },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(12.dp),
                colors = characterTextFieldColors(activeColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("character_persona_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // System Instructions for LLM Input
            OutlinedTextField(
                value = systemInstructions,
                onValueChange = {
                    systemInstructions = it
                    validationError = null
                },
                label = { Text("System Instructions for LLM *") },
                placeholder = {
                    Text("Specify exact rules, manner of speech, catchphrases, what to avoid, and how to format responses...")
                },
                minLines = 4,
                maxLines = 8,
                shape = RoundedCornerShape(12.dp),
                colors = characterTextFieldColors(activeColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("character_instructions_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Avatar Icon Picker
            Text(
                text = "AVATAR ICON",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = TextMuted,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CharacterCustomizationDefaults.avatarOptions.forEach { opt ->
                    val isSelected = selectedAvatarId == opt.id
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) activeColor.copy(alpha = 0.20f) else Obsidian800)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) activeColor else Obsidian700,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedAvatarId = opt.id }
                            .testTag("avatar_option_${opt.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = opt.icon,
                            contentDescription = opt.label,
                            tint = if (isSelected) activeColor else TextSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Accent Color Picker
            Text(
                text = "THEME ACCENT COLOR",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = TextMuted,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CharacterCustomizationDefaults.colorOptions.forEach { col ->
                    val isSelected = selectedColorId == col.id
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(col.color.copy(alpha = 0.22f))
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) col.color else col.color.copy(alpha = 0.40f),
                                shape = CircleShape
                            )
                            .clickable { selectedColorId = col.id }
                            .testTag("color_option_${col.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(col.color)
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .align(Alignment.Center)
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = validationError != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = Rose400,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isEditing && initialCharacter != null) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                sheetState.hide()
                                onDelete(initialCharacter.id)
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_character_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "Delete character",
                            tint = Rose400
                        )
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = TextSecondary
                    ),
                    border = BorderStroke(1.dp, Obsidian700),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("cancel_character_button")
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = { submitSave() },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = activeColor,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("save_character_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isEditing) Icons.Rounded.Save else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isEditing) "Save Changes" else "Save & Activate",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun characterTextFieldColors(accent: Color) = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Obsidian800,
    unfocusedContainerColor = Obsidian850,
    focusedBorderColor = accent,
    unfocusedBorderColor = Obsidian700,
    focusedLabelColor = accent,
    unfocusedLabelColor = TextSecondary,
    cursorColor = accent,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary
)
