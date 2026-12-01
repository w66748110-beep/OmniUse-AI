package com.example.ui.chat

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Indigo300
import com.example.ui.theme.Indigo400
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.Obsidian700
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private sealed interface MarkdownBlock {
    data class TextBlock(val text: String) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
}

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = TextPrimary,
    showTypingCursor: Boolean = false,
    cursorColor: Color = Indigo400
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }

    val cursorAlpha = if (showTypingCursor) {
        val transition = rememberInfiniteTransition(label = "typing_cursor")
        val alpha by transition.animateFloat(
            initialValue = 0.2f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "cursor_alpha"
        )
        alpha
    } else {
        0f
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEachIndexed { index, block ->
            val isLastBlock = index == blocks.lastIndex
            when (block) {
                is MarkdownBlock.TextBlock -> {
                    val annotated = remember(block.text, textColor) {
                        parseInlineMarkdown(block.text, textColor)
                    }
                    val renderedText = if (showTypingCursor && isLastBlock) {
                        buildAnnotatedString {
                            append(annotated)
                            withStyle(
                                SpanStyle(
                                    color = cursorColor.copy(alpha = cursorAlpha),
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append(" ▍")
                            }
                        }
                    } else {
                        annotated
                    }
                    Text(
                        text = renderedText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = textColor
                    )
                }
                is MarkdownBlock.CodeBlock -> {
                    Surface(
                        color = Obsidian950,
                        border = BorderStroke(1.dp, Obsidian700),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            if (block.language.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = block.language.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        fontFamily = JetBrainsMonoFontFamily
                                    )
                                }
                            }
                            Text(
                                text = block.code,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = TextPrimary,
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            )
                        }
                    }
                    if (showTypingCursor && isLastBlock) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .width(6.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(cursorColor.copy(alpha = cursorAlpha))
                        )
                    }
                }
            }
        }
    }
}

private fun parseMarkdownBlocks(input: String): List<MarkdownBlock> {
    val blocks = mutableListOf<MarkdownBlock>()
    val fenceRegex = Regex("```([\\w-]*)\\n?([\\s\\S]*?)```")
    var cursor = 0

    for (match in fenceRegex.findAll(input)) {
        if (match.range.first > cursor) {
            val preceding = input.substring(cursor, match.range.first).trim()
            if (preceding.isNotEmpty()) {
                blocks.add(MarkdownBlock.TextBlock(preceding))
            }
        }
        val lang = match.groupValues[1].trim()
        val code = match.groupValues[2].trimEnd()
        blocks.add(MarkdownBlock.CodeBlock(lang, code))
        cursor = match.range.last + 1
    }

    if (cursor < input.length) {
        val trailing = input.substring(cursor).trim()
        if (trailing.isNotEmpty()) {
            blocks.add(MarkdownBlock.TextBlock(trailing))
        }
    }

    if (blocks.isEmpty() && input.isNotBlank()) {
        blocks.add(MarkdownBlock.TextBlock(input))
    }
    return blocks
}

private fun parseInlineMarkdown(text: String, baseColor: Color): AnnotatedString {
    val tokenRegex = Regex("(`[^`\\n]+`|\\*\\*(.+?)\\*\\*|(?<![*\\w])\\*([^*\n]+)\\*(?![*\\w]))")
    return buildAnnotatedString {
        var cursor = 0
        for (match in tokenRegex.findAll(text)) {
            if (match.range.first > cursor) {
                append(text.substring(cursor, match.range.first))
            }
            val token = match.value
            when {
                token.startsWith("`") && token.endsWith("`") -> {
                    withStyle(
                        SpanStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            color = Indigo300,
                            background = Obsidian950
                        )
                    ) {
                        append(" ${token.drop(1).dropLast(1)} ")
                    }
                }
                token.startsWith("**") && token.endsWith("**") -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = baseColor)) {
                        append(token.drop(2).dropLast(2))
                    }
                }
                token.startsWith("*") && token.endsWith("*") -> {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = TextSecondary)) {
                        append(token.drop(1).dropLast(1))
                    }
                }
                else -> append(token)
            }
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            append(text.substring(cursor))
        }
    }
}
