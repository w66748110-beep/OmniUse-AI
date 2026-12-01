package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.Amber700
import com.example.ui.theme.Cyan300
import com.example.ui.theme.Cyan400
import com.example.ui.theme.Cyan700
import com.example.ui.theme.Emerald300
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Indigo300
import com.example.ui.theme.Indigo400
import com.example.ui.theme.Indigo600
import com.example.ui.theme.Obsidian700
import com.example.ui.theme.Obsidian850
import com.example.ui.theme.ObsidianAmberBorder
import com.example.ui.theme.ObsidianAmberSurface
import com.example.ui.theme.ObsidianCyanBorder
import com.example.ui.theme.ObsidianCyanSurface
import com.example.ui.theme.ObsidianEmeraldBorder
import com.example.ui.theme.ObsidianEmeraldSurface
import com.example.ui.theme.ObsidianRoseBorder
import com.example.ui.theme.ObsidianRoseSurface
import com.example.ui.theme.Rose300
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose700

enum class ChatBubbleTheme(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val userBubbleColor: Color,
    val userAccentColor: Color,
    val userHighlightTextColor: Color,
    val aiBubbleSurface: Color,
    val aiBubbleBorder: Color
) {
    OBSIDIAN_INDIGO(
        id = "obsidian_indigo",
        displayName = "Obsidian Indigo",
        subtitle = "Electric indigo & slate",
        userBubbleColor = Indigo600,
        userAccentColor = Indigo400,
        userHighlightTextColor = Indigo300,
        aiBubbleSurface = Obsidian850,
        aiBubbleBorder = Obsidian700
    ),
    AURORA_EMERALD(
        id = "aurora_emerald",
        displayName = "Aurora Emerald",
        subtitle = "Deep forest & jade",
        userBubbleColor = Emerald700,
        userAccentColor = Emerald400,
        userHighlightTextColor = Emerald300,
        aiBubbleSurface = ObsidianEmeraldSurface,
        aiBubbleBorder = ObsidianEmeraldBorder
    ),
    SOLAR_AMBER(
        id = "solar_amber",
        displayName = "Solar Amber",
        subtitle = "Warm bronze & obsidian",
        userBubbleColor = Amber700,
        userAccentColor = Amber400,
        userHighlightTextColor = Amber300,
        aiBubbleSurface = ObsidianAmberSurface,
        aiBubbleBorder = ObsidianAmberBorder
    ),
    CRIMSON_ROSE(
        id = "crimson_rose",
        displayName = "Crimson Rose",
        subtitle = "Velvet rose & charcoal",
        userBubbleColor = Rose700,
        userAccentColor = Rose400,
        userHighlightTextColor = Rose300,
        aiBubbleSurface = ObsidianRoseSurface,
        aiBubbleBorder = ObsidianRoseBorder
    ),
    CYBER_CYAN(
        id = "cyber_cyan",
        displayName = "Cyber Cyan",
        subtitle = "Electric teal & midnight",
        userBubbleColor = Cyan700,
        userAccentColor = Cyan400,
        userHighlightTextColor = Cyan300,
        aiBubbleSurface = ObsidianCyanSurface,
        aiBubbleBorder = ObsidianCyanBorder
    );

    companion object {
        fun fromId(id: String?): ChatBubbleTheme =
            entries.firstOrNull { it.id == id } ?: OBSIDIAN_INDIGO
    }
}

enum class ChatBubbleStyle(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    CLASSIC(
        id = "classic",
        displayName = "Classic",
        subtitle = "Tailed corners & crisp outline"
    ),
    PILL(
        id = "pill",
        displayName = "Soft Pill",
        subtitle = "Plush rounded capsules"
    ),
    GLASS(
        id = "glass",
        displayName = "Sleek Glass",
        subtitle = "Tinted translucent surface"
    ),
    EDITORIAL(
        id = "editorial",
        displayName = "Editorial",
        subtitle = "Sharp architectural cards"
    );

    companion object {
        fun fromId(id: String?): ChatBubbleStyle =
            entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

data class ChatBubbleAppearance(
    val theme: ChatBubbleTheme = ChatBubbleTheme.OBSIDIAN_INDIGO,
    val style: ChatBubbleStyle = ChatBubbleStyle.CLASSIC
)
