package com.example.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChatSearchResult
import com.example.data.ConversationMode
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

@Composable
fun HistorySearchDialog(
    query: String,
    results: List<ChatSearchResult>,
    onQueryChange: (String) -> Unit,
    onSelectResult: (ChatSearchResult) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Obsidian900,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = Indigo400,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.search_history_title),
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_history_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = Indigo400
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("clear_search_dialog_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                    tint = TextSecondary
                                )
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Obsidian850,
                        unfocusedContainerColor = Obsidian850,
                        focusedBorderColor = Indigo400,
                        unfocusedBorderColor = Obsidian700,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = Indigo400
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input")
                )

                when {
                    query.isBlank() -> {
                        Surface(
                            color = Obsidian850,
                            border = BorderStroke(1.dp, Obsidian700),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.search_prompt_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    results.isEmpty() -> {
                        Surface(
                            color = Obsidian850,
                            border = BorderStroke(1.dp, Obsidian700),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_empty_state")
                        ) {
                            Text(
                                text = stringResource(R.string.search_no_matches),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = "${results.size} ${if (results.size == 1) "conversation" else "conversations"} matched",
                            style = MaterialTheme.typography.labelSmall,
                            color = Indigo300
                        )

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(results, key = { it.session.id }) { result ->
                                val mode = ConversationMode.fromId(result.session.modeId)
                                val accent = mode.accentColor()
                                Surface(
                                    onClick = { onSelectResult(result) },
                                    color = Obsidian850,
                                    border = BorderStroke(1.dp, Obsidian700),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .testTag("search_result_${result.session.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(accent)
                                            )
                                            Text(
                                                text = buildHighlightedKeywordText(
                                                    text = result.session.title.ifBlank { "Untitled Chat" },
                                                    query = query
                                                ),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                color = Indigo500.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, Indigo400.copy(alpha = 0.3f)),
                                                shape = CircleShape
                                            ) {
                                                Text(
                                                    text = "${result.matchCount} ${if (result.matchCount == 1) "match" else "matches"}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Indigo300,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }

                                        val matchedRole = result.matchedMessage?.role
                                        if (!matchedRole.isNullOrBlank()) {
                                            Text(
                                                text = if (matchedRole == "user") "You:" else "OmniUse AI:",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = mode.badgeTextColor()
                                            )
                                        }

                                        Text(
                                            text = buildHighlightedKeywordText(
                                                text = result.snippet,
                                                query = query
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Indigo400)
            }
        }
    )
}

fun buildHighlightedKeywordText(
    text: String,
    query: String,
    highlightColor: Color = Indigo300,
    highlightBackground: Color = Indigo500.copy(alpha = 0.28f)
): AnnotatedString {
    val trimmed = query.trim()
    if (trimmed.isEmpty() || text.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        var cursor = 0
        var matchIndex = text.indexOf(trimmed, startIndex = cursor, ignoreCase = true)
        while (matchIndex >= 0) {
            if (matchIndex > cursor) {
                append(text.substring(cursor, matchIndex))
            }
            val end = matchIndex + trimmed.length
            withStyle(
                SpanStyle(
                    color = highlightColor,
                    background = highlightBackground,
                    fontWeight = FontWeight.SemiBold
                )
            ) {
                append(text.substring(matchIndex, end))
            }
            cursor = end
            matchIndex = text.indexOf(trimmed, startIndex = cursor, ignoreCase = true)
        }
        if (cursor < text.length) {
            append(text.substring(cursor))
        }
    }
}
