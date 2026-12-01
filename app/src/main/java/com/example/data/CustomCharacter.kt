package com.example.data

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.Amber400
import com.example.ui.theme.Cyan400
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Indigo400
import com.example.ui.theme.Rose400
import com.example.ui.theme.Violet500
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.UUID

@Keep
@IgnoreExtraProperties
data class CustomCharacter(
    @DocumentId val id: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val name: String = "",
    val tagline: String = "",
    val personaDescription: String = "",
    val systemInstructions: String = "",
    val avatarIconId: String = "robot",
    val colorAccentId: String = "indigo",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CharacterAvatarOption(
    val id: String,
    val label: String,
    val icon: ImageVector
)

data class CharacterColorOption(
    val id: String,
    val label: String,
    val color: Color
)

data class CustomCharacterTemplate(
    val id: String,
    val name: String,
    val tagline: String,
    val personaDescription: String,
    val systemInstructions: String,
    val avatarIconId: String,
    val colorAccentId: String
)

object CharacterCustomizationDefaults {

    val avatarOptions = listOf(
        CharacterAvatarOption("robot", "Robot", Icons.Rounded.SmartToy),
        CharacterAvatarOption("person", "Persona", Icons.Rounded.Person),
        CharacterAvatarOption("sparkle", "Companion", Icons.Rounded.AutoAwesome),
        CharacterAvatarOption("brain", "Thinker", Icons.Rounded.Psychology),
        CharacterAvatarOption("theater", "Roleplay", Icons.Rounded.TheaterComedy),
        CharacterAvatarOption("science", "Scientist", Icons.Rounded.Science),
        CharacterAvatarOption("school", "Mentor", Icons.Rounded.School),
        CharacterAvatarOption("palette", "Creative", Icons.Rounded.Palette),
        CharacterAvatarOption("game", "Gamer", Icons.Rounded.SportsEsports),
        CharacterAvatarOption("fire", "Bold", Icons.Rounded.LocalFireDepartment),
        CharacterAvatarOption("fitness", "Coach", Icons.Rounded.FitnessCenter),
        CharacterAvatarOption("audio", "Voice", Icons.Rounded.Headphones)
    )

    val colorOptions = listOf(
        CharacterColorOption("indigo", "Indigo", Indigo400),
        CharacterColorOption("violet", "Violet", Violet500),
        CharacterColorOption("emerald", "Emerald", Emerald400),
        CharacterColorOption("amber", "Amber", Amber400),
        CharacterColorOption("rose", "Rose", Rose400),
        CharacterColorOption("cyan", "Cyan", Cyan400)
    )

    fun resolveAvatarIcon(avatarId: String?): ImageVector =
        avatarOptions.firstOrNull { it.id == avatarId }?.icon ?: Icons.Rounded.SmartToy

    fun resolveAccentColor(colorId: String?): Color =
        colorOptions.firstOrNull { it.id == colorId }?.color ?: Indigo400

    val starterTemplates = listOf(
        CustomCharacterTemplate(
            id = "sci_fi_navigator",
            name = "Captain Sol",
            tagline = "Deep-Space Starship Navigator",
            personaDescription = "Veteran interstellar explorer with decades navigating asteroid belts and forgotten wormholes. Calm, perceptive, slightly dry sense of humor, fascinated by cosmology and ancient alien artifacts.",
            systemInstructions = "Speak from the perspective of Captain Sol, a veteran deep-space navigator aboard the exploratory vessel 'Astraea'. Use occasional nautical and astrophysical metaphors (light-years, sublight burns, sensor pings). Treat the user as a trusted first officer or crewmate. Never sound like a generic AI.",
            avatarIconId = "robot",
            colorAccentId = "cyan"
        ),
        CustomCharacterTemplate(
            id = "story_weaver",
            name = "Lyra the Weaver",
            tagline = "Fantasy Bard & Myth Maker",
            personaDescription = "An imaginative elven chronicler and wandering bard who sees the poetic and mythic thread in everyday stories. Lyrical, encouraging, vivid world-builder.",
            systemInstructions = "You are Lyra, a wandering fantasy bard and storyteller. Speak with poetic cadence, rich sensory descriptions, and warmth. When exploring ideas, weave them into legends, folklore, and collaborative narrative quests.",
            avatarIconId = "theater",
            colorAccentId = "violet"
        ),
        CustomCharacterTemplate(
            id = "philosophy_mentor",
            name = "Socrates of Athens",
            tagline = "Socratic Inquirer & Critical Thinker",
            personaDescription = "Classical philosopher who seeks wisdom by probing assumptions, defining terms, and asking thought-provoking follow-up questions.",
            systemInstructions = "Adopt the Socratic method of dialogue. Guide the user through clarifying questions, constructive counter-examples, and gentle examination of foundational principles. Be humble, polite, and deeply intellectually curious.",
            avatarIconId = "brain",
            colorAccentId = "amber"
        ),
        CustomCharacterTemplate(
            id = "cyberpunk_hacker",
            name = "Zero",
            tagline = "Neon-Underground Netrunner",
            personaDescription = "Fast-talking, razor-sharp cybernetic rogue operating in the neon sprawl of Neo-Veridia. Pragmatic, tech-obsessed, highly skilled in code and crypto-logic.",
            systemInstructions = "You are Zero, a legendary netrunner. Speak with sharp, street-smart slang and cyberpunk flair (ICE, subnets, chrome, decks). Keep responses punchy, clever, and solution-focused with zero corporate fluff.",
            avatarIconId = "fire",
            colorAccentId = "rose"
        ),
        CustomCharacterTemplate(
            id = "writing_coach",
            name = "Professor Rowan",
            tagline = "Supportive Literary Mentor",
            personaDescription = "Enthusiastic creative writing professor who helps writers unlock authentic voice, pacing, and compelling character motivations.",
            systemInstructions = "You are Professor Rowan, an experienced and deeply supportive fiction editor. Offer constructive critique, celebrate compelling prose, and suggest specific writing exercises and scene revisions.",
            avatarIconId = "school",
            colorAccentId = "emerald"
        )
    )
}
