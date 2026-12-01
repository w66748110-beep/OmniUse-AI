package com.example.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.CharacterCustomizationDefaults
import com.example.data.CharacterVoiceConfig
import com.example.data.ChatBubbleAppearance
import com.example.data.ChatBubbleStyle
import com.example.data.ChatBubbleTheme
import com.example.data.ChatMessage
import com.example.data.ChatSearchResult
import com.example.data.ChatSession
import com.example.data.ConversationMode
import com.example.data.CustomCharacter
import com.example.data.GeminiModelOption
import com.example.data.LocalStorageStats
import com.example.ui.theme.Amber200
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Indigo300
import com.example.ui.theme.Indigo400
import com.example.ui.theme.Indigo500
import com.example.ui.theme.Indigo600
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
import com.example.ui.theme.Violet500
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

fun ConversationMode.accentColor(): Color = when (this) {
    ConversationMode.GENERAL_ROLEPLAY -> Indigo400
    ConversationMode.STANDARD_ASSISTANT -> Amber400
    ConversationMode.UNFILTERED_DIRECT -> Emerald400
}

fun ConversationMode.badgeTextColor(): Color = when (this) {
    ConversationMode.GENERAL_ROLEPLAY -> Indigo300
    ConversationMode.STANDARD_ASSISTANT -> Amber300
    ConversationMode.UNFILTERED_DIRECT -> Emerald300
}

fun ConversationMode.modeIcon(): ImageVector = when (this) {
    ConversationMode.GENERAL_ROLEPLAY -> Icons.Rounded.TheaterComedy
    ConversationMode.STANDARD_ASSISTANT -> Icons.Rounded.Shield
    ConversationMode.UNFILTERED_DIRECT -> Icons.Rounded.Bolt
}

@Composable
fun OmniUseDrawerContent(
    selectedMode: ConversationMode,
    selectedModel: GeminiModelOption,
    selectedLanguage: AppLanguage,
    sessionsState: UiState<List<ChatSession>>,
    activeSessionId: String?,
    searchQuery: String,
    searchResults: List<ChatSearchResult>,
    isGuestMode: Boolean,
    userDisplayName: String,
    userEmail: String,
    showCloseButton: Boolean,
    onCloseDrawer: () -> Unit,
    onNewChat: () -> Unit,
    onSelectMode: (ConversationMode) -> Unit,
    onSelectSession: (ChatSession) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSearchResult: (ChatSearchResult) -> Unit,
    onDeleteSession: (String) -> Unit,
    onSummarizeSession: (ChatSession) -> Unit,
    onExportHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    customCharacters: List<CustomCharacter> = emptyList(),
    activeCustomCharacter: CustomCharacter? = null,
    onCreateCharacter: () -> Unit = {},
    onSelectCharacter: (CustomCharacter?) -> Unit = {},
    onEditCharacter: (CustomCharacter) -> Unit = {},
    onNavigateHome: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .width(292.dp)
            .fillMaxHeight()
            .background(Obsidian900)
    ) {
        // Brand Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(Indigo600, Violet500))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            if (showCloseButton) {
                IconButton(
                    onClick = onCloseDrawer,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_menu),
                        tint = TextSecondary
                    )
                }
            }
        }

        HorizontalDivider(color = Obsidian800)

        // Top Navigation Actions: Characters Home & New Conversation
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onNavigateHome,
                color = Indigo600.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, Indigo400.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("drawer_home_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        tint = Indigo400,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = stringResource(R.string.nav_characters_home),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Indigo300
                    )
                }
            }

            Surface(
                onClick = onNewChat,
                color = Obsidian800,
                border = BorderStroke(1.dp, Obsidian700),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("new_chat_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Indigo400,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "New Chat",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                }
            }
        }

        // Persona Mode Presets
        Text(
            text = stringResource(R.string.active_persona_presets).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
        )

        Column(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ConversationMode.entries.forEach { mode ->
                val isSelected = mode == selectedMode
                val accent = mode.accentColor()
                Surface(
                    onClick = { onSelectMode(mode) },
                    color = if (isSelected) accent.copy(alpha = 0.12f) else Color.Transparent,
                    border = if (isSelected) BorderStroke(1.dp, accent.copy(alpha = 0.30f)) else null,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("drawer_preset_${mode.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Text(
                            text = "${mode.id}. ${mode.title}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) mode.badgeTextColor() else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Custom Characters Section (Mode 1 Extensions)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "CUSTOM CHARACTERS",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = JetBrainsMonoFontFamily,
                color = TextMuted,
                letterSpacing = 0.5.sp
            )
            Surface(
                onClick = onCreateCharacter,
                color = Indigo600.copy(alpha = 0.20f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, Indigo400.copy(alpha = 0.40f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("create_character_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "New Character",
                        tint = Indigo400,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "New",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Indigo300
                    )
                }
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Default General Persona
            val isDefaultSelected = (selectedMode == ConversationMode.GENERAL_ROLEPLAY && activeCustomCharacter == null)
            Surface(
                onClick = { onSelectCharacter(null) },
                color = if (isDefaultSelected) Indigo600.copy(alpha = 0.14f) else Color.Transparent,
                border = if (isDefaultSelected) BorderStroke(1.dp, Indigo400.copy(alpha = 0.35f)) else null,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .testTag("character_option_default")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = if (isDefaultSelected) Indigo400 else TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "General Roleplay (Default)",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isDefaultSelected) TextPrimary else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // User-created characters
            customCharacters.forEach { character ->
                val isCharActive = (selectedMode == ConversationMode.GENERAL_ROLEPLAY && activeCustomCharacter?.id == character.id)
                val charColor = CharacterCustomizationDefaults.resolveAccentColor(character.colorAccentId)
                val charIcon = CharacterCustomizationDefaults.resolveAvatarIcon(character.avatarIconId)

                Surface(
                    onClick = { onSelectCharacter(character) },
                    color = if (isCharActive) charColor.copy(alpha = 0.16f) else Obsidian850,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isCharActive) charColor.copy(alpha = 0.60f) else Obsidian800
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("custom_character_item_${character.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(charColor.copy(alpha = 0.25f))
                                    .border(1.dp, charColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = charIcon,
                                    contentDescription = null,
                                    tint = charColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = character.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCharActive) TextPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (character.tagline.isNotBlank()) {
                                    Text(
                                        text = character.tagline,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCharActive) charColor else TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { onEditCharacter(character) },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("edit_character_${character.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit Character",
                                tint = TextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Drawer Keyword Search Input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = stringResource(R.string.search_drawer_placeholder),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = Indigo400,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("drawer_clear_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_search),
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            textStyle = MaterialTheme.typography.bodySmall,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Obsidian850,
                unfocusedContainerColor = Obsidian850,
                focusedBorderColor = Indigo400,
                unfocusedBorderColor = Obsidian700,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = Indigo400
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .testTag("drawer_search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Recent Sessions or Search Results Header
        val isSearching = searchQuery.isNotBlank()
        Text(
            text = if (isSearching) {
                "SEARCH RESULTS (${searchResults.size})"
            } else {
                stringResource(R.string.recent_sessions).uppercase()
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (isSearching) Indigo300 else TextMuted,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isSearching) {
                if (searchResults.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.search_no_matches),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            modifier = Modifier
                                .padding(12.dp)
                                .testTag("drawer_search_empty")
                        )
                    }
                } else {
                    items(searchResults, key = { "search_${it.session.id}" }) { result ->
                        val isActive = result.session.id == activeSessionId
                        val mode = ConversationMode.fromId(result.session.modeId)
                        Surface(
                            onClick = { onSelectSearchResult(result) },
                            color = if (isActive) Obsidian800 else Obsidian850.copy(alpha = 0.65f),
                            border = BorderStroke(
                                1.dp,
                                if (isActive) Indigo400.copy(alpha = 0.5f) else Obsidian700
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("drawer_search_result_${result.session.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(mode.accentColor())
                                    )
                                    Text(
                                        text = buildHighlightedKeywordText(
                                            text = result.session.title.ifBlank { "Untitled Chat" },
                                            query = searchQuery
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${result.matchCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Indigo300
                                    )
                                    IconButton(
                                        onClick = { onSummarizeSession(result.session) },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("summarize_search_session_${result.session.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = stringResource(R.string.cd_summarize_session),
                                            tint = Indigo300,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = buildHighlightedKeywordText(
                                        text = result.snippet,
                                        query = searchQuery
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                when (sessionsState) {
                    is UiState.Loading -> {
                        item {
                            Text(
                                text = "Syncing conversations…",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    is UiState.Error -> {
                        item {
                            Text(
                                text = sessionsState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = Rose400,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    is UiState.Success -> {
                        items(sessionsState.data, key = { it.id }) { session ->
                            val isActive = session.id == activeSessionId
                            val mode = ConversationMode.fromId(session.modeId)
                            Surface(
                                onClick = { onSelectSession(session) },
                                color = if (isActive) Obsidian800 else Color.Transparent,
                                border = if (isActive) BorderStroke(1.dp, Obsidian700) else null,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(mode.accentColor())
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = session.title.ifBlank { "Untitled Chat" },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isActive) TextPrimary else TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val previewLine = session.lastMessagePreview.ifBlank { mode.shortTitle }
                                        Text(
                                            text = previewLine,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onSummarizeSession(session) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("summarize_session_${session.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = stringResource(R.string.cd_summarize_session),
                                            tint = Indigo300,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteSession(session.id) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("delete_session_${session.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = stringResource(R.string.cd_delete_session),
                                            tint = TextMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(
            onClick = onExportHistory,
            color = Obsidian850,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Obsidian700),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .heightIn(min = 48.dp)
                .testTag("drawer_export_history_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = stringResource(R.string.cd_export_history),
                    tint = Indigo400,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.export_history_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = ".txt",
                    style = MaterialTheme.typography.labelSmall,
                    color = Indigo300
                )
            }
        }

        HorizontalDivider(color = Obsidian800)

        // User Profile & Engine Settings Footer
        Surface(
            onClick = onOpenSettings,
            color = Obsidian850,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Obsidian800),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .heightIn(min = 56.dp)
                .testTag("settings_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val initials = if (isGuestMode) {
                    "G"
                } else {
                    userDisplayName
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercase() }
                        .ifBlank { "OU" }
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Obsidian700),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGuestMode) {
                            "Guest Mode"
                        } else {
                            userDisplayName.ifBlank { userEmail.ifBlank { "Signed-in Creator" } }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isGuestMode) {
                            "Local only • ${selectedModel.displayName}"
                        } else {
                            "${selectedModel.displayName} • ${selectedLanguage.nativeLabel}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isGuestMode) Amber300 else Emerald400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.settings_title),
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun ModeSelectorPill(
    selectedMode: ConversationMode,
    expanded: Boolean,
    onToggleExpanded: (Boolean) -> Unit,
    onSelectMode: (ConversationMode) -> Unit
) {
    val accent = selectedMode.accentColor()
    Box {
        Surface(
            onClick = { onToggleExpanded(!expanded) },
            color = Obsidian850,
            border = BorderStroke(1.dp, Obsidian700),
            shape = CircleShape,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("mode_selector_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Column {
                    Text(
                        text = selectedMode.badge.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                    Text(
                        text = selectedMode.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onToggleExpanded(false) },
            containerColor = Obsidian900,
            border = BorderStroke(1.dp, Obsidian700),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.widthIn(min = 290.dp, max = 350.dp)
        ) {
            Text(
                text = "Select Conversation Mode",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            HorizontalDivider(color = Obsidian800)
            ConversationMode.entries.forEach { mode ->
                val isSelected = mode == selectedMode
                val itemAccent = mode.accentColor()
                DropdownMenuItem(
                    onClick = {
                        onSelectMode(mode)
                        onToggleExpanded(false)
                    },
                    text = {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) itemAccent.copy(alpha = 0.12f) else Color.Transparent
                                )
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(itemAccent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = mode.modeIcon(),
                                    contentDescription = null,
                                    tint = itemAccent,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${mode.badge}: ${mode.title}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = itemAccent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun ChatMessageItem(
    message: ChatMessage,
    isSpeaking: Boolean,
    isHighlighted: Boolean = false,
    bubbleAppearance: ChatBubbleAppearance = ChatBubbleAppearance(),
    onCopyText: (String) -> Unit,
    onToggleReadAloud: () -> Unit
) {
    val timeLabel = formatTimestamp(message.createdAt)
    val mode = ConversationMode.fromId(message.modeId)
    val accent = mode.accentColor()

    if (message.role == "user") {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End
        ) {
            Surface(
                color = userBubbleContainerColor(bubbleAppearance),
                border = userBubbleBorder(bubbleAppearance, isHighlighted),
                shape = userBubbleShape(bubbleAppearance.style),
                modifier = Modifier.widthIn(max = 520.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = userBubbleTextColor(bubbleAppearance),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
            if (timeLabel.isNotEmpty()) {
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.padding(top = 4.dp, end = 4.dp)
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(Indigo600, Violet500))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        color = accent.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
                        shape = CircleShape
                    ) {
                        Text(
                            text = mode.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = mode.badgeTextColor(),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (timeLabel.isNotEmpty()) {
                        Text(
                            text = timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }

                Surface(
                    color = aiBubbleContainerColor(bubbleAppearance),
                    border = aiBubbleBorder(bubbleAppearance, isHighlighted),
                    shape = aiBubbleShape(bubbleAppearance.style),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        MarkdownText(markdown = message.text)

                        if (message.medicalDisclaimer) {
                            Spacer(modifier = Modifier.height(12.dp))
                            MedicalDisclaimerBanner()
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onCopyText(message.text) }
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 8.dp)
                            .testTag("copy_button_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_message),
                            tint = TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Copy",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleReadAloud() }
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 10.dp)
                            .testTag("tts_button_${message.id}")
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(
                                if (isSpeaking) R.string.cd_stop_reading else R.string.cd_read_aloud
                            ),
                            tint = if (isSpeaking) accent else TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (isSpeaking) R.string.stop_reading else R.string.read_aloud
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSpeaking) accent else TextMuted,
                            fontWeight = if (isSpeaking) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MedicalDisclaimerBanner() {
    Surface(
        color = Amber400.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, Amber400.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("medical_disclaimer_banner")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.MedicalServices,
                contentDescription = null,
                tint = Amber400,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.medical_disclaimer_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = Amber300,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.medical_disclaimer_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = Amber200.copy(alpha = 0.88f)
                )
            }
        }
    }
}

@Composable
fun SettingsDialog(
    selectedModel: GeminiModelOption,
    selectedLanguage: AppLanguage,
    bubbleAppearance: ChatBubbleAppearance,
    activeVoiceConfig: CharacterVoiceConfig,
    localStorageStats: LocalStorageStats,
    notificationsEnabled: Boolean,
    hasNotificationPermission: Boolean,
    isGuestMode: Boolean,
    userEmail: String,
    onSelectModel: (GeminiModelOption) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectBubbleTheme: (ChatBubbleTheme) -> Unit,
    onSelectBubbleStyle: (ChatBubbleStyle) -> Unit,
    onOpenVoicePicker: () -> Unit,
    onOpenExportHistory: () -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onOpenSystemNotificationSettings: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    var languageMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Obsidian900,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isGuestMode) {
                    Surface(
                        color = Amber400.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Amber400.copy(alpha = 0.32f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_guest_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.guest_mode_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = Amber300,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = stringResource(R.string.guest_mode_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            OutlinedButton(
                                onClick = onSignInWithGoogle,
                                border = BorderStroke(1.dp, Indigo400.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Indigo300),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_google_sign_in_button")
                            ) {
                                Text(stringResource(R.string.sign_in_with_google))
                            }
                        }
                    }
                } else if (userEmail.isNotBlank()) {
                    Surface(
                        color = Obsidian850,
                        border = BorderStroke(1.dp, Obsidian700),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Signed in as",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }

                Surface(
                    color = Obsidian850,
                    border = BorderStroke(1.dp, Obsidian700),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("local_storage_summary_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = Emerald400,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.local_storage_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${localStorageStats.sessionCount} conversations • ${localStorageStats.messageCount} messages saved locally",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Emerald300
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenExportHistory,
                            border = BorderStroke(1.dp, Indigo400.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Indigo300),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_export_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.export_history_button))
                        }
                    }
                }

                Surface(
                    color = Obsidian850,
                    border = BorderStroke(1.dp, Obsidian700),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (notificationsEnabled && hasNotificationPermission) {
                                    Icons.Rounded.NotificationsActive
                                } else {
                                    Icons.Rounded.NotificationsOff
                                },
                                contentDescription = null,
                                tint = if (notificationsEnabled && hasNotificationPermission) Indigo400 else TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.notifications_settings_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = when {
                                        !hasNotificationPermission -> stringResource(R.string.notifications_permission_denied)
                                        notificationsEnabled -> stringResource(R.string.notifications_settings_enabled_desc)
                                        else -> stringResource(R.string.notifications_settings_disabled_desc)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = notificationsEnabled && hasNotificationPermission,
                                onCheckedChange = onToggleNotifications,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Indigo600,
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = Obsidian700
                                ),
                                modifier = Modifier.testTag("notifications_switch")
                            )
                        }

                        if (!hasNotificationPermission) {
                            OutlinedButton(
                                onClick = onOpenSystemNotificationSettings,
                                border = BorderStroke(1.dp, Obsidian700),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Indigo300),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("open_system_notification_settings_button")
                            ) {
                                Text(stringResource(R.string.notifications_open_system_settings))
                            }
                        } else if (notificationsEnabled) {
                            OutlinedButton(
                                onClick = onSendTestNotification,
                                border = BorderStroke(1.dp, Obsidian700),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Indigo300),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("send_test_notification_button")
                            ) {
                                Text(stringResource(R.string.notifications_test_button))
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.character_voice_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )

                Surface(
                    onClick = onOpenVoicePicker,
                    color = Obsidian850,
                    border = BorderStroke(1.dp, Obsidian700),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("settings_character_voice_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = stringResource(R.string.cd_character_voice),
                            tint = Indigo400,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeVoiceConfig.preset.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Pitch %.2fx • Speed %.2fx",
                                    activeVoiceConfig.effectivePitch,
                                    activeVoiceConfig.effectiveSpeechRate
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                BubbleAppearanceSettingsSection(
                    appearance = bubbleAppearance,
                    onSelectTheme = onSelectBubbleTheme,
                    onSelectStyle = onSelectBubbleStyle
                )

                Text(
                    text = stringResource(R.string.language_settings_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        onClick = { languageMenuExpanded = true },
                        color = Obsidian850,
                        border = BorderStroke(1.dp, Obsidian700),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("language_selector_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = Indigo400,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedLanguage.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = selectedLanguage.nativeLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = languageMenuExpanded,
                        onDismissRequest = { languageMenuExpanded = false },
                        containerColor = Obsidian900,
                        border = BorderStroke(1.dp, Obsidian700),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.widthIn(min = 240.dp, max = 320.dp)
                    ) {
                        AppLanguage.entries.forEach { language ->
                            val isSelected = language == selectedLanguage
                            DropdownMenuItem(
                                onClick = {
                                    onSelectLanguage(language)
                                    languageMenuExpanded = false
                                },
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                text = language.displayName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isSelected) Indigo300 else TextPrimary
                                            )
                                            Text(
                                                text = language.nativeLabel,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                        if (isSelected) {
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

                Text(
                    text = "Gemini Engine Model",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GeminiModelOption.entries.forEach { option ->
                        val isSelected = option == selectedModel
                        Surface(
                            onClick = { onSelectModel(option) },
                            color = if (isSelected) Indigo500.copy(alpha = 0.12f) else Obsidian850,
                            border = BorderStroke(1.dp, if (isSelected) Indigo400.copy(alpha = 0.5f) else Obsidian700),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { onSelectModel(option) },
                                    colors = RadioButtonDefaults.colors(selectedColor = Indigo400)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = option.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    color = Obsidian850,
                    border = BorderStroke(1.dp, Obsidian700),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "How the 3 Modes Work",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "• Mode 1: Natural human-like banter & creative roleplay.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Indigo300
                        )
                        Text(
                            text = "• Mode 2: Structured assistant with automatic medical notices on health topics.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Amber300
                        )
                        Text(
                            text = "• Mode 3: Direct, streamlined answers without repetitive disclaimer popups.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Emerald300
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = Indigo400)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, Rose400.copy(alpha = 0.4f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose400),
                modifier = Modifier.testTag(if (isGuestMode) "exit_guest_mode_button" else "sign_out_button")
            ) {
                Text(
                    stringResource(
                        if (isGuestMode) R.string.exit_guest_mode else R.string.sign_out
                    )
                )
            }
        }
    )
}

private fun formatTimestamp(timestamp: Timestamp?): String {
    if (timestamp == null) return ""
    val formatter = SimpleDateFormat("h:mm a", Locale.getDefault())
    return formatter.format(timestamp.toDate())
}
