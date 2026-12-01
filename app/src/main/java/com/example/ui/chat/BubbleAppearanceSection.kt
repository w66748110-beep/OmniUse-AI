package com.example.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChatBubbleAppearance
import com.example.data.ChatBubbleStyle
import com.example.data.ChatBubbleTheme
import com.example.ui.theme.Obsidian700
import com.example.ui.theme.Obsidian850
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

fun userBubbleShape(style: ChatBubbleStyle): RoundedCornerShape = when (style) {
    ChatBubbleStyle.CLASSIC -> RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 20.dp,
        bottomStart = 20.dp,
        bottomEnd = 6.dp
    )
    ChatBubbleStyle.PILL -> RoundedCornerShape(26.dp)
    ChatBubbleStyle.GLASS -> RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = 16.dp,
        bottomEnd = 6.dp
    )
    ChatBubbleStyle.EDITORIAL -> RoundedCornerShape(10.dp)
}

fun aiBubbleShape(style: ChatBubbleStyle): RoundedCornerShape = when (style) {
    ChatBubbleStyle.CLASSIC -> RoundedCornerShape(
        topStart = 6.dp,
        topEnd = 20.dp,
        bottomStart = 20.dp,
        bottomEnd = 20.dp
    )
    ChatBubbleStyle.PILL -> RoundedCornerShape(26.dp)
    ChatBubbleStyle.GLASS -> RoundedCornerShape(
        topStart = 6.dp,
        topEnd = 16.dp,
        bottomStart = 16.dp,
        bottomEnd = 16.dp
    )
    ChatBubbleStyle.EDITORIAL -> RoundedCornerShape(10.dp)
}

fun userBubbleContainerColor(appearance: ChatBubbleAppearance): Color = when (appearance.style) {
    ChatBubbleStyle.GLASS -> appearance.theme.userBubbleColor.copy(alpha = 0.24f)
    ChatBubbleStyle.CLASSIC,
    ChatBubbleStyle.PILL,
    ChatBubbleStyle.EDITORIAL -> appearance.theme.userBubbleColor
}

fun userBubbleTextColor(appearance: ChatBubbleAppearance): Color = when (appearance.style) {
    ChatBubbleStyle.GLASS -> TextPrimary
    ChatBubbleStyle.CLASSIC,
    ChatBubbleStyle.PILL,
    ChatBubbleStyle.EDITORIAL -> Color.White
}

fun userBubbleBorder(
    appearance: ChatBubbleAppearance,
    isHighlighted: Boolean
): BorderStroke? = when {
    isHighlighted -> BorderStroke(2.dp, appearance.theme.userHighlightTextColor)
    appearance.style == ChatBubbleStyle.GLASS ->
        BorderStroke(1.dp, appearance.theme.userAccentColor.copy(alpha = 0.55f))
    appearance.style == ChatBubbleStyle.EDITORIAL ->
        BorderStroke(1.5.dp, appearance.theme.userAccentColor.copy(alpha = 0.65f))
    else -> null
}

fun aiBubbleContainerColor(appearance: ChatBubbleAppearance): Color = when (appearance.style) {
    ChatBubbleStyle.GLASS -> appearance.theme.aiBubbleSurface.copy(alpha = 0.62f)
    ChatBubbleStyle.CLASSIC,
    ChatBubbleStyle.PILL,
    ChatBubbleStyle.EDITORIAL -> appearance.theme.aiBubbleSurface
}

fun aiBubbleBorder(
    appearance: ChatBubbleAppearance,
    isHighlighted: Boolean
): BorderStroke = when {
    isHighlighted -> BorderStroke(2.dp, appearance.theme.userAccentColor)
    appearance.style == ChatBubbleStyle.EDITORIAL ->
        BorderStroke(1.5.dp, appearance.theme.userAccentColor.copy(alpha = 0.45f))
    appearance.style == ChatBubbleStyle.GLASS ->
        BorderStroke(1.dp, appearance.theme.userAccentColor.copy(alpha = 0.28f))
    else -> BorderStroke(1.dp, appearance.theme.aiBubbleBorder)
}

@Composable
fun BubbleAppearanceSettingsSection(
    appearance: ChatBubbleAppearance,
    onSelectTheme: (ChatBubbleTheme) -> Unit,
    onSelectStyle: (ChatBubbleStyle) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = appearance.theme.userAccentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.bubble_appearance_title),
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary
            )
        }

        // Live Mini-Preview Card
        Surface(
            color = Obsidian950,
            border = BorderStroke(1.dp, Obsidian700),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("bubble_appearance_preview")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Surface(
                        color = userBubbleContainerColor(appearance),
                        border = userBubbleBorder(appearance, isHighlighted = false),
                        shape = userBubbleShape(appearance.style)
                    ) {
                        Text(
                            text = stringResource(R.string.bubble_preview_user),
                            style = MaterialTheme.typography.bodySmall,
                            color = userBubbleTextColor(appearance),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    Surface(
                        color = aiBubbleContainerColor(appearance),
                        border = aiBubbleBorder(appearance, isHighlighted = false),
                        shape = aiBubbleShape(appearance.style)
                    ) {
                        Text(
                            text = stringResource(R.string.bubble_preview_ai),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.bubble_color_theme_label),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChatBubbleTheme.entries.forEach { theme ->
                val isSelected = theme == appearance.theme
                Surface(
                    onClick = { onSelectTheme(theme) },
                    color = if (isSelected) theme.userBubbleColor.copy(alpha = 0.16f) else Obsidian850,
                    border = BorderStroke(
                        if (isSelected) 1.5.dp else 1.dp,
                        if (isSelected) theme.userAccentColor else Obsidian700
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .semantics(mergeDescendants = true) {}
                        .testTag("bubble_theme_${theme.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(theme.userBubbleColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(theme.userAccentColor)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = theme.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) theme.userHighlightTextColor else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = theme.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.bubble_style_label),
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )

        val stylePairs = ChatBubbleStyle.entries.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            stylePairs.forEach { rowStyles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowStyles.forEach { style ->
                        val isSelected = style == appearance.style
                        Surface(
                            onClick = { onSelectStyle(style) },
                            color = if (isSelected) {
                                appearance.theme.userBubbleColor.copy(alpha = 0.16f)
                            } else {
                                Obsidian850
                            },
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) appearance.theme.userAccentColor else Obsidian700
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("bubble_style_${style.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 18.dp, height = 14.dp)
                                        .clip(userBubbleShape(style))
                                        .background(
                                            if (style == ChatBubbleStyle.GLASS) {
                                                appearance.theme.userBubbleColor.copy(alpha = 0.35f)
                                            } else {
                                                appearance.theme.userBubbleColor
                                            }
                                        )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = style.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            appearance.theme.userHighlightTextColor
                                        } else {
                                            TextPrimary
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = style.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
