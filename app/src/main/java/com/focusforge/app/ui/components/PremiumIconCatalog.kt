package com.focusforge.app.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bed
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsBike
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocalLaundryService
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NoDrinks
import androidx.compose.material.icons.outlined.NoFood
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PhonelinkOff
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material.icons.outlined.Pool
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.SentimentDissatisfied
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SmokeFree
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.SoupKitchen
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SportsBasketball
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.TvOff
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.outlined.Yard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.focusforge.app.data.local.entity.ActivityGoalType
import com.focusforge.app.scheduling.BlockType

enum class IconCategoryGroup(
    val title: String,
    val accent: Color,
    val categoryIcon: ImageVector
) {
    POPULAR("Popular", Color(0xFFF59E0B), Icons.Outlined.StarOutline),
    HEALTH("Health", Color(0xFF3B82F6), Icons.Outlined.FavoriteBorder),
    FITNESS("Fitness", Color(0xFF10B981), Icons.Outlined.FitnessCenter),
    MIND("Mind", Color(0xFF8B5CF6), Icons.Outlined.Spa),
    LEARNING("Learning", Color(0xFF6366F1), Icons.Outlined.MenuBook),
    WORK("Work", Color(0xFFF59E0B), Icons.Outlined.WorkOutline),
    CREATIVE("Creative", Color(0xFFEC4899), Icons.Outlined.Palette),
    HOME("Home", Color(0xFF06B6D4), Icons.Outlined.Home),
    MONEY("Money", Color(0xFF84CC16), Icons.Outlined.AccountBalanceWallet),
    PEOPLE("People", Color(0xFFF97316), Icons.Outlined.Group),
    QUIT("Quit", Color(0xFFEF4444), Icons.Outlined.Block)
}

data class PremiumIconEntry(
    val key: String,
    val label: String,
    val group: IconCategoryGroup,
    val vector: ImageVector,
    val tint: Color = group.accent
)

data class HabitTemplateItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconKey: String,
    val category: IconCategoryGroup,
    val goalType: ActivityGoalType,
    val goalValue: Int,
    val isQuitHabit: Boolean = false
)

/**
 * Curated monochrome outlined vector icons and habit/category presets.
 * Stores persistent `icon:<key>` tokens cleanly inside existing string columns without emoji clutter.
 */
object PremiumIconCatalog {

    const val PREFIX = "icon:"

    val allIcons: List<PremiumIconEntry> = listOf(
        // Popular / Focus
        PremiumIconEntry("deep_focus", "Deep Focus", IconCategoryGroup.POPULAR, Icons.Outlined.Psychology, Color(0xFF10B981)),
        PremiumIconEntry("shallow_focus", "Tasks & Lists", IconCategoryGroup.POPULAR, Icons.Outlined.Checklist, Color(0xFFF59E0B)),
        PremiumIconEntry("timer", "Focus Timer", IconCategoryGroup.POPULAR, Icons.Outlined.Timer, Color(0xFFF59E0B)),
        PremiumIconEntry("break_coffee", "Deep Break", IconCategoryGroup.POPULAR, Icons.Outlined.Coffee, Color(0xFF64748B)),
        PremiumIconEntry("short_break", "Quick Break", IconCategoryGroup.POPULAR, Icons.Outlined.Bolt, Color(0xFFF59E0B)),
        PremiumIconEntry("sleep", "Sleep", IconCategoryGroup.POPULAR, Icons.Outlined.NightsStay, Color(0xFF6366F1)),
        PremiumIconEntry("star", "Priority", IconCategoryGroup.POPULAR, Icons.Outlined.StarOutline, Color(0xFFF59E0B)),

        // Health
        PremiumIconEntry("health_heart", "Health", IconCategoryGroup.HEALTH, Icons.Outlined.FavoriteBorder),
        PremiumIconEntry("water", "Drink Water", IconCategoryGroup.HEALTH, Icons.Outlined.WaterDrop),
        PremiumIconEntry("bedtime", "Sleep 8h", IconCategoryGroup.HEALTH, Icons.Outlined.Bedtime),
        PremiumIconEntry("alarm", "Wake Early", IconCategoryGroup.HEALTH, Icons.Outlined.Alarm),
        PremiumIconEntry("vitamins", "Vitamins", IconCategoryGroup.HEALTH, Icons.Outlined.Medication),
        PremiumIconEntry("meals", "Healthy Meal", IconCategoryGroup.HEALTH, Icons.Outlined.Restaurant),
        PremiumIconEntry("fasting", "Fasting", IconCategoryGroup.HEALTH, Icons.Outlined.HourglassEmpty),
        PremiumIconEntry("sunlight", "Sunlight", IconCategoryGroup.HEALTH, Icons.Outlined.WbSunny),
        PremiumIconEntry("supplements", "Lab / Protein", IconCategoryGroup.HEALTH, Icons.Outlined.Science),

        // Fitness
        PremiumIconEntry("gym", "Gym", IconCategoryGroup.FITNESS, Icons.Outlined.FitnessCenter),
        PremiumIconEntry("steps", "Steps", IconCategoryGroup.FITNESS, Icons.Outlined.DirectionsWalk),
        PremiumIconEntry("run", "Run", IconCategoryGroup.FITNESS, Icons.Outlined.DirectionsRun),
        PremiumIconEntry("cycle", "Cycle", IconCategoryGroup.FITNESS, Icons.Outlined.DirectionsBike),
        PremiumIconEntry("swim", "Swim", IconCategoryGroup.FITNESS, Icons.Outlined.Pool),
        PremiumIconEntry("yoga", "Yoga", IconCategoryGroup.FITNESS, Icons.Outlined.SelfImprovement),
        PremiumIconEntry("stretch", "Stretch", IconCategoryGroup.FITNESS, Icons.Outlined.AccessibilityNew),
        PremiumIconEntry("sport", "Sports", IconCategoryGroup.FITNESS, Icons.Outlined.SportsBasketball),
        PremiumIconEntry("hike", "Hike", IconCategoryGroup.FITNESS, Icons.Outlined.Terrain),

        // Mind
        PremiumIconEntry("meditate", "Meditate", IconCategoryGroup.MIND, Icons.Outlined.Spa),
        PremiumIconEntry("journal", "Journal", IconCategoryGroup.MIND, Icons.Outlined.EditNote),
        PremiumIconEntry("gratitude", "Gratitude", IconCategoryGroup.MIND, Icons.Outlined.AutoAwesome),
        PremiumIconEntry("breathing", "Breathing", IconCategoryGroup.MIND, Icons.Outlined.Air),
        PremiumIconEntry("mood", "Mood Check", IconCategoryGroup.MIND, Icons.Outlined.Mood),
        PremiumIconEntry("visualize", "Focus Vision", IconCategoryGroup.MIND, Icons.Outlined.Visibility),
        PremiumIconEntry("nature", "Get Outside", IconCategoryGroup.MIND, Icons.Outlined.Park),
        PremiumIconEntry("therapy", "Reflect", IconCategoryGroup.MIND, Icons.Outlined.Forum),

        // Learning
        PremiumIconEntry("read", "Read", IconCategoryGroup.LEARNING, Icons.Outlined.MenuBook),
        PremiumIconEntry("study", "Study", IconCategoryGroup.LEARNING, Icons.Outlined.School),
        PremiumIconEntry("language", "Language", IconCategoryGroup.LEARNING, Icons.Outlined.Translate),
        PremiumIconEntry("code", "Coding", IconCategoryGroup.LEARNING, Icons.Outlined.Code),
        PremiumIconEntry("problem", "Problem Solving", IconCategoryGroup.LEARNING, Icons.Outlined.Terminal),
        PremiumIconEntry("podcast", "Podcast", IconCategoryGroup.LEARNING, Icons.Outlined.Podcasts),
        PremiumIconEntry("course", "Online Course", IconCategoryGroup.LEARNING, Icons.Outlined.LaptopMac),
        PremiumIconEntry("idea", "Learn New", IconCategoryGroup.LEARNING, Icons.Outlined.Lightbulb),
        PremiumIconEntry("documentary", "Documentary", IconCategoryGroup.LEARNING, Icons.Outlined.Movie),

        // Work
        PremiumIconEntry("work", "Work", IconCategoryGroup.WORK, Icons.Outlined.WorkOutline),
        PremiumIconEntry("priorities", "Top Priorities", IconCategoryGroup.WORK, Icons.Outlined.FormatListBulleted),
        PremiumIconEntry("inbox", "Clear Inbox", IconCategoryGroup.WORK, Icons.Outlined.Inbox),
        PremiumIconEntry("review", "Weekly Review", IconCategoryGroup.WORK, Icons.Outlined.TaskAlt),
        PremiumIconEntry("goals", "Review Goals", IconCategoryGroup.WORK, Icons.Outlined.TrackChanges),
        PremiumIconEntry("project", "Side Project", IconCategoryGroup.WORK, Icons.Outlined.Build),
        PremiumIconEntry("desk", "Organize Desk", IconCategoryGroup.WORK, Icons.Outlined.FolderOpen),
        PremiumIconEntry("breaks", "Rest Break", IconCategoryGroup.WORK, Icons.Outlined.Weekend),

        // Creative
        PremiumIconEntry("palette", "Creative", IconCategoryGroup.CREATIVE, Icons.Outlined.Palette),
        PremiumIconEntry("draw", "Draw", IconCategoryGroup.CREATIVE, Icons.Outlined.Brush),
        PremiumIconEntry("music", "Music", IconCategoryGroup.CREATIVE, Icons.Outlined.MusicNote),
        PremiumIconEntry("photo", "Photography", IconCategoryGroup.CREATIVE, Icons.Outlined.PhotoCamera),
        PremiumIconEntry("video", "Create Content", IconCategoryGroup.CREATIVE, Icons.Outlined.Videocam),
        PremiumIconEntry("cook", "Cook Recipe", IconCategoryGroup.CREATIVE, Icons.Outlined.SoupKitchen),
        PremiumIconEntry("diy", "Craft / DIY", IconCategoryGroup.CREATIVE, Icons.Outlined.ContentCut),

        // Home
        PremiumIconEntry("home", "Home", IconCategoryGroup.HOME, Icons.Outlined.Home),
        PremiumIconEntry("bed", "Make Bed", IconCategoryGroup.HOME, Icons.Outlined.Bed),
        PremiumIconEntry("tidy", "Tidy Up", IconCategoryGroup.HOME, Icons.Outlined.CleaningServices),
        PremiumIconEntry("laundry", "Laundry", IconCategoryGroup.HOME, Icons.Outlined.LocalLaundryService),
        PremiumIconEntry("plants", "Garden / Plants", IconCategoryGroup.HOME, Icons.Outlined.Yard),
        PremiumIconEntry("trash", "Declutter", IconCategoryGroup.HOME, Icons.Outlined.DeleteOutline),
        PremiumIconEntry("mail", "Check Mail", IconCategoryGroup.HOME, Icons.Outlined.MailOutline),
        PremiumIconEntry("pets", "Pets", IconCategoryGroup.HOME, Icons.Outlined.Pets),
        PremiumIconEntry("shopping", "Groceries", IconCategoryGroup.HOME, Icons.Outlined.ShoppingBag),

        // Money
        PremiumIconEntry("wallet", "Wallet", IconCategoryGroup.MONEY, Icons.Outlined.AccountBalanceWallet),
        PremiumIconEntry("expenses", "Expenses", IconCategoryGroup.MONEY, Icons.Outlined.ReceiptLong),
        PremiumIconEntry("save", "Save Money", IconCategoryGroup.MONEY, Icons.Outlined.Savings),
        PremiumIconEntry("budget", "Budget", IconCategoryGroup.MONEY, Icons.Outlined.Calculate),
        PremiumIconEntry("invest", "Investments", IconCategoryGroup.MONEY, Icons.Outlined.TrendingUp),
        PremiumIconEntry("bank", "Finance", IconCategoryGroup.MONEY, Icons.Outlined.AccountBalance),

        // People
        PremiumIconEntry("people", "People", IconCategoryGroup.PEOPLE, Icons.Outlined.Group),
        PremiumIconEntry("call", "Call Friend", IconCategoryGroup.PEOPLE, Icons.Outlined.Call),
        PremiumIconEntry("chat", "Message", IconCategoryGroup.PEOPLE, Icons.Outlined.ChatBubbleOutline),
        PremiumIconEntry("kindness", "Gift / Kindness", IconCategoryGroup.PEOPLE, Icons.Outlined.CardGiftcard),
        PremiumIconEntry("volunteer", "Volunteer", IconCategoryGroup.PEOPLE, Icons.Outlined.VolunteerActivism),
        PremiumIconEntry("compliment", "Appreciate", IconCategoryGroup.PEOPLE, Icons.Outlined.ThumbUp),
        PremiumIconEntry("connect", "Reach Out", IconCategoryGroup.PEOPLE, Icons.Outlined.Handshake),

        // Quit / Avoid
        PremiumIconEntry("no_smoke", "No Smoking", IconCategoryGroup.QUIT, Icons.Outlined.SmokeFree),
        PremiumIconEntry("no_alcohol", "No Alcohol", IconCategoryGroup.QUIT, Icons.Outlined.NoDrinks),
        PremiumIconEntry("no_junk", "No Junk Food", IconCategoryGroup.QUIT, Icons.Outlined.NoFood),
        PremiumIconEntry("no_caffeine", "No Caffeine", IconCategoryGroup.QUIT, Icons.Outlined.LocalCafe),
        PremiumIconEntry("no_social", "No Social Media", IconCategoryGroup.QUIT, Icons.Outlined.PhonelinkOff),
        PremiumIconEntry("screen_free", "Screen-Free", IconCategoryGroup.QUIT, Icons.Outlined.TvOff),
        PremiumIconEntry("no_gaming", "No Gaming", IconCategoryGroup.QUIT, Icons.Outlined.SportsEsports),
        PremiumIconEntry("no_adult", "Private Guard", IconCategoryGroup.QUIT, Icons.Outlined.VisibilityOff),
        PremiumIconEntry("no_snooze", "No Snoozing", IconCategoryGroup.QUIT, Icons.Outlined.Snooze),
        PremiumIconEntry("no_negativity", "Stay Positive", IconCategoryGroup.QUIT, Icons.Outlined.SentimentDissatisfied),
        PremiumIconEntry("quit_block", "Avoid Habit", IconCategoryGroup.QUIT, Icons.Outlined.Block),
        PremiumIconEntry("quiet", "Mute Alerts", IconCategoryGroup.QUIT, Icons.Outlined.NotificationsOff)
    )

    private val byKey: Map<String, PremiumIconEntry> = allIcons.associateBy { it.key }

    val habitTemplates: List<HabitTemplateItem> = listOf(
        // Popular & Health
        HabitTemplateItem("tpl_gym", "Go to the gym", "4 times a week", "gym", IconCategoryGroup.FITNESS, ActivityGoalType.TIMES_PER_WEEK, 4),
        HabitTemplateItem("tpl_water", "Drink water", "8 glasses a day", "water", IconCategoryGroup.HEALTH, ActivityGoalType.TIMES_PER_DAY, 8),
        HabitTemplateItem("tpl_steps", "Steps", "10,000 steps a day", "steps", IconCategoryGroup.FITNESS, ActivityGoalType.TIMES_PER_DAY, 1),
        HabitTemplateItem("tpl_read", "Read", "20 minutes a day", "read", IconCategoryGroup.LEARNING, ActivityGoalType.MINUTES_PER_DAY, 20),
        HabitTemplateItem("tpl_sleep", "Sleep 8 hours", "Every day", "bedtime", IconCategoryGroup.HEALTH, ActivityGoalType.MINUTES_PER_DAY, 480),
        HabitTemplateItem("tpl_wake", "Wake up early", "Weekdays", "alarm", IconCategoryGroup.HEALTH, ActivityGoalType.TIMES_PER_WEEK, 5),
        HabitTemplateItem("tpl_vitamins", "Take vitamins", "Every day", "vitamins", IconCategoryGroup.HEALTH, ActivityGoalType.TIMES_PER_DAY, 1),
        HabitTemplateItem("tpl_sun", "Morning sunlight", "15 min a day", "sunlight", IconCategoryGroup.HEALTH, ActivityGoalType.MINUTES_PER_DAY, 15),

        // Fitness
        HabitTemplateItem("tpl_run", "Run", "3 times a week", "run", IconCategoryGroup.FITNESS, ActivityGoalType.TIMES_PER_WEEK, 3),
        HabitTemplateItem("tpl_cycle", "Cycle", "2 times a week", "cycle", IconCategoryGroup.FITNESS, ActivityGoalType.TIMES_PER_WEEK, 2),
        HabitTemplateItem("tpl_yoga", "Yoga & Stretch", "3 times a week", "yoga", IconCategoryGroup.FITNESS, ActivityGoalType.TIMES_PER_WEEK, 3),
        HabitTemplateItem("tpl_walk", "Walk", "30 min a day", "steps", IconCategoryGroup.FITNESS, ActivityGoalType.MINUTES_PER_DAY, 30),

        // Mind & Learning
        HabitTemplateItem("tpl_meditate", "Meditate", "15 min a day", "meditate", IconCategoryGroup.MIND, ActivityGoalType.MINUTES_PER_DAY, 15),
        HabitTemplateItem("tpl_journal", "Journal", "Every day", "journal", IconCategoryGroup.MIND, ActivityGoalType.TIMES_PER_DAY, 1),
        HabitTemplateItem("tpl_gratitude", "Gratitude", "Every day", "gratitude", IconCategoryGroup.MIND, ActivityGoalType.TIMES_PER_DAY, 1),
        HabitTemplateItem("tpl_study", "Study", "60 min a day", "study", IconCategoryGroup.LEARNING, ActivityGoalType.MINUTES_PER_DAY, 60),
        HabitTemplateItem("tpl_code", "Practice coding", "45 min a day", "code", IconCategoryGroup.LEARNING, ActivityGoalType.MINUTES_PER_DAY, 45),
        HabitTemplateItem("tpl_lang", "Practice a language", "20 min a day", "language", IconCategoryGroup.LEARNING, ActivityGoalType.MINUTES_PER_DAY, 20),

        // Work & Creative
        HabitTemplateItem("tpl_deep", "Deep work", "120 min a day", "deep_focus", IconCategoryGroup.WORK, ActivityGoalType.MINUTES_PER_DAY, 120),
        HabitTemplateItem("tpl_pomo", "Pomodoros", "4 sessions a day", "timer", IconCategoryGroup.WORK, ActivityGoalType.TIMES_PER_DAY, 4),
        HabitTemplateItem("tpl_review", "Weekly review", "Once a week", "review", IconCategoryGroup.WORK, ActivityGoalType.TIMES_PER_WEEK, 1),
        HabitTemplateItem("tpl_write", "Write", "30 min a day", "palette", IconCategoryGroup.CREATIVE, ActivityGoalType.MINUTES_PER_DAY, 30),
        HabitTemplateItem("tpl_music", "Play music", "30 min a day", "music", IconCategoryGroup.CREATIVE, ActivityGoalType.MINUTES_PER_DAY, 30),

        // Home, Money, People
        HabitTemplateItem("tpl_bed", "Make your bed", "Every day", "bed", IconCategoryGroup.HOME, ActivityGoalType.TIMES_PER_DAY, 1),
        HabitTemplateItem("tpl_tidy", "Tidy up", "Every day", "tidy", IconCategoryGroup.HOME, ActivityGoalType.TIMES_PER_DAY, 1),
        HabitTemplateItem("tpl_expense", "Track expenses", "Every day", "expenses", IconCategoryGroup.MONEY, ActivityGoalType.TIMES_PER_DAY, 1),
        HabitTemplateItem("tpl_save", "Save money", "Once a week", "save", IconCategoryGroup.MONEY, ActivityGoalType.TIMES_PER_WEEK, 1),
        HabitTemplateItem("tpl_call", "Call a friend or family", "3 times a week", "call", IconCategoryGroup.PEOPLE, ActivityGoalType.TIMES_PER_WEEK, 3),

        // Quit / Avoid Bad Habits
        HabitTemplateItem("tpl_no_social", "No social media", "Zero done today", "no_social", IconCategoryGroup.QUIT, ActivityGoalType.AVOID_ZERO, 0, isQuitHabit = true),
        HabitTemplateItem("tpl_screen_free", "Screen-free evening", "Zero done today", "screen_free", IconCategoryGroup.QUIT, ActivityGoalType.AVOID_ZERO, 0, isQuitHabit = true),
        HabitTemplateItem("tpl_no_junk", "No junk food", "Zero done today", "no_junk", IconCategoryGroup.QUIT, ActivityGoalType.AVOID_ZERO, 0, isQuitHabit = true),
        HabitTemplateItem("tpl_no_caffeine", "No caffeine after 2pm", "Zero done today", "no_caffeine", IconCategoryGroup.QUIT, ActivityGoalType.AVOID_ZERO, 0, isQuitHabit = true),
        HabitTemplateItem("tpl_no_smoke", "No smoking", "Zero done today", "no_smoke", IconCategoryGroup.QUIT, ActivityGoalType.AVOID_ZERO, 0, isQuitHabit = true),
        HabitTemplateItem("tpl_no_alcohol", "No alcohol", "Zero done today", "no_alcohol", IconCategoryGroup.QUIT, ActivityGoalType.AVOID_ZERO, 0, isQuitHabit = true),
        HabitTemplateItem("tpl_no_games", "No video games", "Zero done today", "no_gaming", IconCategoryGroup.QUIT, ActivityGoalType.AVOID_ZERO, 0, isQuitHabit = true),
        HabitTemplateItem("tpl_no_porn", "Clean internet focus", "Zero done today", "no_adult", IconCategoryGroup.QUIT, ActivityGoalType.AVOID_ZERO, 0, isQuitHabit = true),
        HabitTemplateItem("tpl_no_snooze", "No snoozing", "Zero done today", "no_snooze", IconCategoryGroup.QUIT, ActivityGoalType.AVOID_ZERO, 0, isQuitHabit = true)
    )

    fun toStoredKey(iconKey: String): String {
        val clean = iconKey.removePrefix(PREFIX)
        return "$PREFIX$clean"
    }

    fun resolveIcon(
        storedKeyOrEmoji: String?,
        fallbackLabel: String = "",
        fallbackType: BlockType = BlockType.DEEP_WORK
    ): PremiumIconEntry {
        val raw = storedKeyOrEmoji?.trim().orEmpty()
        if (raw.startsWith(PREFIX)) {
            byKey[raw.removePrefix(PREFIX)]?.let { return it }
        }
        byKey[raw]?.let { return it }

        // Map legacy emoji defaults cleanly
        when (raw) {
            "🧠" -> return byKey.getValue("deep_focus")
            "📋" -> return byKey.getValue("shallow_focus")
            "☕" -> return byKey.getValue("break_coffee")
            "⚡" -> return byKey.getValue("short_break")
            "🌙" -> return byKey.getValue("sleep")
            "📌" -> return byKey.getValue("goals")
            "💻" -> return byKey.getValue("code")
            "📚" -> return byKey.getValue("study")
            "🏋️", "🏋" -> return byKey.getValue("gym")
            "🎯" -> return byKey.getValue("goals")
            "🎨" -> return byKey.getValue("palette")
            "💼" -> return byKey.getValue("work")
            "🧘" -> return byKey.getValue("meditate")
            "🎵" -> return byKey.getValue("music")
        }

        // Keyword fallback from title/category name
        val lower = fallbackLabel.lowercase()
        val matched = when {
            lower.contains("gym") || lower.contains("workout") || lower.contains("lift") || lower.contains("pushup") -> "gym"
            lower.contains("run") || lower.contains("jog") -> "run"
            lower.contains("walk") || lower.contains("step") -> "steps"
            lower.contains("water") || lower.contains("hydrat") -> "water"
            lower.contains("sleep") || lower.contains("bed") -> "bedtime"
            lower.contains("meditat") || lower.contains("breath") || lower.contains("mind") -> "meditate"
            lower.contains("journal") || lower.contains("diary") || lower.contains("note") -> "journal"
            lower.contains("read") || lower.contains("book") -> "read"
            lower.contains("study") || lower.contains("exam") || lower.contains("course") -> "study"
            lower.contains("code") || lower.contains("program") || lower.contains("dev") -> "code"
            lower.contains("work") || lower.contains("office") || lower.contains("meeting") -> "work"
            lower.contains("music") || lower.contains("piano") || lower.contains("guitar") -> "music"
            lower.contains("art") || lower.contains("draw") || lower.contains("paint") -> "palette"
            lower.contains("cook") || lower.contains("meal") || lower.contains("food") -> "meals"
            lower.contains("clean") || lower.contains("wash") || lower.contains("laundry") || lower.contains("tidy") -> "tidy"
            lower.contains("money") || lower.contains("budget") || lower.contains("expense") || lower.contains("save") -> "wallet"
            lower.contains("friend") || lower.contains("family") || lower.contains("call") -> "people"
            lower.contains("no ") || lower.contains("quit") || lower.contains("stop") || lower.contains("avoid") -> "quit_block"
            else -> null
        }
        if (matched != null) {
            byKey[matched]?.let { return it }
        }

        return when (fallbackType) {
            BlockType.DEEP_WORK -> byKey.getValue("deep_focus")
            BlockType.SHALLOW_WORK -> byKey.getValue("shallow_focus")
            BlockType.BREAK -> byKey.getValue("break_coffee")
            BlockType.SHORT_BREAK -> byKey.getValue("short_break")
            BlockType.SLEEP -> byKey.getValue("sleep")
        }
    }

    fun resolveForActivity(context: Context, activityId: Long, name: String, isQuitHabit: Boolean): PremiumIconEntry {
        val savedKey = ItemIconStorage.getActivityIconKey(context, activityId)
        if (savedKey != null) return resolveIcon(savedKey, name)
        if (isQuitHabit) {
            val lower = name.lowercase()
            val qKey = when {
                lower.contains("social") || lower.contains("instagram") || lower.contains("scroll") -> "no_social"
                lower.contains("phone") || lower.contains("screen") -> "screen_free"
                lower.contains("smok") || lower.contains("vape") -> "no_smoke"
                lower.contains("alcohol") || lower.contains("drink") -> "no_alcohol"
                lower.contains("junk") || lower.contains("sugar") || lower.contains("snack") -> "no_junk"
                lower.contains("coffee") || lower.contains("caffeine") -> "no_caffeine"
                lower.contains("game") -> "no_gaming"
                else -> "quit_block"
            }
            return byKey.getValue(qKey)
        }
        return resolveIcon(null, name)
    }
}

/**
 * Lightweight SharedPreferences mapping so any Activity can keep a user-selected custom icon key
 * without requiring a schema change on existing tables.
 */
object ItemIconStorage {
    private const val PREFS_NAME = "koorvaal_item_icons"

    fun setActivityIconKey(context: Context, activityId: Long, iconKey: String) {
        if (activityId <= 0L) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("act_$activityId", iconKey.removePrefix(PremiumIconCatalog.PREFIX))
            .apply()
    }

    fun getActivityIconKey(context: Context, activityId: Long): String? {
        if (activityId <= 0L) return null
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString("act_$activityId", null)
    }
}

@Composable
fun PremiumIconBadge(
    entry: PremiumIconEntry,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    iconSize: Dp = 18.dp,
    tintOverride: Color? = null
) {
    val tint = tintOverride ?: entry.tint
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = entry.vector,
            contentDescription = entry.label,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PremiumIconPickerDialog(
    initialIconKey: String?,
    onSelect: (PremiumIconEntry) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedGroup by remember { mutableStateOf<IconCategoryGroup?>(null) }
    var search by remember { mutableStateOf("") }
    val filtered = remember(selectedGroup, search) {
        val q = search.trim().lowercase()
        PremiumIconCatalog.allIcons.filter { item ->
            (selectedGroup == null || item.group == selectedGroup) &&
                (q.isEmpty() || item.label.lowercase().contains(q) || item.group.title.lowercase().contains(q))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Choose Icon", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search health, work, gym, study...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedGroup == null,
                        onClick = { selectedGroup = null },
                        label = { Text("All") }
                    )
                    IconCategoryGroup.entries.forEach { grp ->
                        FilterChip(
                            selected = selectedGroup == grp,
                            onClick = { selectedGroup = if (selectedGroup == grp) null else grp },
                            leadingIcon = {
                                Icon(
                                    imageVector = grp.categoryIcon,
                                    contentDescription = null,
                                    tint = grp.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(grp.title) }
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val rows = filtered.chunked(2)
                    items(rows) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { entry ->
                                val isSelected = initialIconKey?.removePrefix(PremiumIconCatalog.PREFIX) == entry.key
                                Surface(
                                    onClick = { onSelect(entry) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) entry.tint.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) entry.tint else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = entry.vector,
                                            contentDescription = entry.label,
                                            tint = entry.tint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = entry.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitLibraryPickerDialog(
    onPickTemplate: (HabitTemplateItem) -> Unit,
    onDismiss: () -> Unit
) {
    var showQuitOnly by remember { mutableStateOf(false) }
    var selectedGroup by remember { mutableStateOf<IconCategoryGroup?>(null) }
    var search by remember { mutableStateOf("") }

    val matching = remember(showQuitOnly, selectedGroup, search) {
        val q = search.trim().lowercase()
        PremiumIconCatalog.habitTemplates.filter { item ->
            item.isQuitHabit == showQuitOnly &&
                (showQuitOnly || selectedGroup == null || item.category == selectedGroup) &&
                (q.isEmpty() || item.title.lowercase().contains(q) || item.category.title.lowercase().contains(q))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Pick from Library", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showQuitOnly,
                        onClick = { showQuitOnly = false },
                        label = { Text("Build Habits") }
                    )
                    FilterChip(
                        selected = showQuitOnly,
                        onClick = {
                            showQuitOnly = true
                            selectedGroup = null
                        },
                        label = { Text("Quit Habits") }
                    )
                }
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search templates...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!showQuitOnly) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = selectedGroup == null,
                            onClick = { selectedGroup = null },
                            label = { Text("All") }
                        )
                        IconCategoryGroup.entries
                            .filter { it != IconCategoryGroup.QUIT && it != IconCategoryGroup.POPULAR }
                            .forEach { grp ->
                                FilterChip(
                                    selected = selectedGroup == grp,
                                    onClick = { selectedGroup = if (selectedGroup == grp) null else grp },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = grp.categoryIcon,
                                            contentDescription = null,
                                            tint = grp.accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(grp.title) }
                                )
                            }
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 330.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(matching, key = { it.id }) { tpl ->
                        val iconEntry = PremiumIconCatalog.resolveIcon(tpl.iconKey, tpl.title)
                        Surface(
                            onClick = { onPickTemplate(tpl) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, iconEntry.tint.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PremiumIconBadge(entry = iconEntry, size = 34.dp, iconSize = 18.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tpl.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tpl.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(iconEntry.tint.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "+",
                                        color = iconEntry.tint,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
