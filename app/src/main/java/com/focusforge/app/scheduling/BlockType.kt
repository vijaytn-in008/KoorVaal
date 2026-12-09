package com.focusforge.app.scheduling

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.focusforge.app.data.model.BlockingProfile
import com.focusforge.app.ui.theme.Amber500
import com.focusforge.app.ui.theme.Emerald500
import com.focusforge.app.ui.theme.Indigo500
import com.focusforge.app.ui.theme.Slate500

/**
 * Defines the five calendar block categories and their default enforcement policies
 * across App Shield, DNS filtering, Timer suggestions, and Notification silencing.
 */
enum class BlockType(
    val displayName: String,
    val emoji: String,
    val iconKey: String,
    val defaultShieldProfile: BlockingProfile,
    val defaultDnsDistraction: Boolean,
    val defaultDnsAdultExtended: Boolean,
    val defaultTimerAutoSuggest: Boolean,
    val defaultDndEnabled: Boolean,
    val colorToken: Color
) {
    DEEP_WORK(
        displayName = "Deep Focus",
        emoji = "Deep",
        iconKey = "deep_focus",
        defaultShieldProfile = BlockingProfile.STRICT,
        defaultDnsDistraction = true,
        defaultDnsAdultExtended = false,
        defaultTimerAutoSuggest = true,
        defaultDndEnabled = true,
        colorToken = Emerald500
    ),
    SHALLOW_WORK(
        displayName = "Shallow Focus",
        emoji = "Shallow",
        iconKey = "shallow_focus",
        defaultShieldProfile = BlockingProfile.RELAXED,
        defaultDnsDistraction = false,
        defaultDnsAdultExtended = false,
        defaultTimerAutoSuggest = true,
        defaultDndEnabled = false,
        colorToken = Amber500
    ),
    BREAK(
        displayName = "Deep Breaks",
        emoji = "Break",
        iconKey = "break_coffee",
        defaultShieldProfile = BlockingProfile.OFF,
        defaultDnsDistraction = false,
        defaultDnsAdultExtended = false,
        defaultTimerAutoSuggest = false,
        defaultDndEnabled = false,
        colorToken = Slate500
    ),
    SHORT_BREAK(
        displayName = "Short Break",
        emoji = "Quick",
        iconKey = "short_break",
        defaultShieldProfile = BlockingProfile.OFF,
        defaultDnsDistraction = false,
        defaultDnsAdultExtended = false,
        defaultTimerAutoSuggest = true,
        defaultDndEnabled = false,
        colorToken = Slate500
    ),
    SLEEP(
        displayName = "Sleep",
        emoji = "Sleep",
        iconKey = "sleep",
        defaultShieldProfile = BlockingProfile.STRICT,
        defaultDnsDistraction = true,
        defaultDnsAdultExtended = true,
        defaultTimerAutoSuggest = false,
        defaultDndEnabled = true,
        colorToken = Indigo500
    );

    fun iconVector(): ImageVector = when (this) {
        DEEP_WORK -> Icons.Outlined.Psychology
        SHALLOW_WORK -> Icons.Outlined.Checklist
        BREAK -> Icons.Outlined.Coffee
        SHORT_BREAK -> Icons.Outlined.Bolt
        SLEEP -> Icons.Outlined.NightsStay
    }

    companion object {
        fun fromStringOrDefault(raw: String?): BlockType {
            return entries.firstOrNull { it.name == raw } ?: DEEP_WORK
        }
    }
}
