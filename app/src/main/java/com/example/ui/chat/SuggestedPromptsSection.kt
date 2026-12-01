package com.example.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ConversationMode
import com.example.ui.theme.Obsidian800
import com.example.ui.theme.Obsidian850
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

data class SuggestedPrompt(
    val title: String,
    val prompt: String,
    val icon: ImageVector
)

fun suggestedPromptsForMode(mode: ConversationMode): List<SuggestedPrompt> = when (mode) {
    ConversationMode.GENERAL_ROLEPLAY -> listOf(
        SuggestedPrompt(
            title = "Sci-Fi Mechanic",
            prompt = "Let's do a sci-fi roleplay: You're a witty mechanic on an orbital dock and I just limped in with a damaged hyperdrive.",
            icon = Icons.Rounded.RocketLaunch
        ),
        SuggestedPrompt(
            title = "Tavern Keeper",
            prompt = "Imagine you're the keeper of a rain-soaked fantasy tavern. Greet me as I step inside looking for rumors about the sunken spire.",
            icon = Icons.Rounded.TheaterComedy
        ),
        SuggestedPrompt(
            title = "Coffee Catch-Up",
            prompt = "Pretend we're old friends catching up over coffee—ask what's new with me and help brainstorm a fun weekend project.",
            icon = Icons.Rounded.ChatBubbleOutline
        ),
        SuggestedPrompt(
            title = "Noir Mystery",
            prompt = "Set up a 1940s noir detective scene where I'm your partner and a priceless clock just vanished from the museum.",
            icon = Icons.Rounded.AutoAwesome
        )
    )
    ConversationMode.STANDARD_ASSISTANT -> listOf(
        SuggestedPrompt(
            title = "Back Ache Relief",
            prompt = "My lower back has been aching after lifting boxes yesterday. What gentle stretches or recovery options help?",
            icon = Icons.Rounded.FitnessCenter
        ),
        SuggestedPrompt(
            title = "5-Day Meal Plan",
            prompt = "Create a balanced 5-day high-protein weeknight dinner plan along with a categorized grocery list.",
            icon = Icons.Rounded.CalendarToday
        ),
        SuggestedPrompt(
            title = "Weekend Itinerary",
            prompt = "Plan a relaxed 3-day city trip itinerary balancing morning landmarks, local food spots, and scenic evening walks.",
            icon = Icons.Rounded.Explore
        ),
        SuggestedPrompt(
            title = "Explain Simply",
            prompt = "Explain how compound interest grows over time using a clear \$100/month example and 3 key takeaways.",
            icon = Icons.Rounded.School
        )
    )
    ConversationMode.UNFILTERED_DIRECT -> listOf(
        SuggestedPrompt(
            title = "Fasting Breakdown",
            prompt = "Give me a straight-to-the-point breakdown of how intermittent fasting affects energy levels, no fluff.",
            icon = Icons.Rounded.Bolt
        ),
        SuggestedPrompt(
            title = "Stack Comparison",
            prompt = "Compare Kotlin Multiplatform vs Flutter in 5 crisp bullet points covering performance, UI sharing, and ecosystem.",
            icon = Icons.AutoMirrored.Rounded.CompareArrows
        ),
        SuggestedPrompt(
            title = "Deep Work Habits",
            prompt = "List the top 5 high-leverage habits to double deep-work focus—keep it practical and under 150 words.",
            icon = Icons.Rounded.Checklist
        ),
        SuggestedPrompt(
            title = "API Debug Steps",
            prompt = "Give me a fast, ordered root-cause checklist for diagnosing sudden high API latency in production.",
            icon = Icons.Rounded.Build
        )
    )
}

@Composable
fun SuggestedPromptsSection(
    selectedMode: ConversationMode,
    isGenerating: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSelectPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = selectedMode.accentColor()
    val prompts = suggestedPromptsForMode(selectedMode)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 780.dp)
            .padding(horizontal = 16.dp)
            .testTag("suggested_prompts_section")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = stringResource(R.string.suggested_prompts_title),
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
                        text = selectedMode.shortTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = selectedMode.badgeTextColor(),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            IconButton(
                onClick = onToggleExpanded,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("toggle_suggested_prompts_button")
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.cd_toggle_suggested_prompts),
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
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
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                prompts.forEachIndexed { index, item ->
                    Surface(
                        onClick = {
                            if (!isGenerating) {
                                onSelectPrompt(item.prompt)
                            }
                        },
                        enabled = !isGenerating,
                        color = Obsidian850,
                        border = BorderStroke(1.dp, Obsidian800),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .widthIn(min = 176.dp, max = 232.dp)
                            .heightIn(min = 60.dp)
                            .testTag("suggested_prompt_${selectedMode.id}_$index")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = item.prompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
