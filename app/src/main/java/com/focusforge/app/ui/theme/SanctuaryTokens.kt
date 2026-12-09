package com.focusforge.app.ui.theme

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class GlassLevel { SUBTLE, STANDARD, HERO, OVERLAY }

enum class EffectsMode(val label: String) {
    AUTO("Auto"),
    FULL("Full"),
    LIGHT("Light"),
    OFF("Off")
}

enum class ResolvedEffects { FULL, LIGHT, OFF }

enum class UiDensity(val label: String) {
    COMFORTABLE("Comfortable"),
    COMPACT("Compact")
}

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Immutable
data class SanctuaryRadii(
    val subtle: Dp = 16.dp,
    val standard: Dp = 22.dp,
    val hero: Dp = 24.dp,
    val overlay: Dp = 26.dp,
    val pill: Dp = 999.dp
)

@Immutable
data class SanctuarySpacing(
    val screenPaddingHorizontal: Dp = 20.dp,
    val cardPadding: Dp = 16.dp,
    val listRowPaddingH: Dp = 14.dp,
    val listRowPaddingV: Dp = 12.dp,
    val cardGap: Dp = 12.dp,
    val sectionGap: Dp = 20.dp,
    val minTapTarget: Dp = 48.dp
) {
    companion object {
        val Comfortable = SanctuarySpacing()
        val Compact = SanctuarySpacing(
            screenPaddingHorizontal = 16.dp,
            cardPadding = 12.dp,
            listRowPaddingH = 12.dp,
            listRowPaddingV = 10.dp,
            cardGap = 8.dp,
            sectionGap = 16.dp,
            minTapTarget = 48.dp
        )
    }
}

val LocalEffectsMode = compositionLocalOf { EffectsMode.AUTO }
val LocalResolvedEffects = compositionLocalOf { ResolvedEffects.FULL }
val LocalUiDensity = compositionLocalOf { UiDensity.COMFORTABLE }
val LocalHapticsEnabled = compositionLocalOf { true }
val LocalQuietMode = compositionLocalOf { false }
val LocalSanctuarySpacing = staticCompositionLocalOf { SanctuarySpacing.Comfortable }
val LocalSanctuaryRadii = staticCompositionLocalOf { SanctuaryRadii() }

@Stable
class QuickAddChromeController {
    private var suppressCount by mutableIntStateOf(0)
    val isSuppressed: Boolean get() = suppressCount > 0

    fun pushSuppress() {
        suppressCount += 1
    }

    fun popSuppress() {
        suppressCount = (suppressCount - 1).coerceAtLeast(0)
    }
}

val LocalQuickAddController = staticCompositionLocalOf<QuickAddChromeController?> { null }

/**
 * Local-first persisted Appearance preferences driving live CompositionLocals.
 */
object AppearancePreferences {
    private const val PREFS_NAME = "koorvaal_appearance_prefs"
    private const val KEY_EFFECTS = "effects_mode"
    private const val KEY_DENSITY = "ui_density"
    private const val KEY_THEME = "theme_pref"
    private const val KEY_HAPTICS = "haptics_enabled"
    private const val KEY_QUIET = "quiet_mode"

    private val _effectsMode = MutableStateFlow(EffectsMode.AUTO)
    val effectsMode: StateFlow<EffectsMode> = _effectsMode.asStateFlow()

    private val _uiDensity = MutableStateFlow(UiDensity.COMFORTABLE)
    val uiDensity: StateFlow<UiDensity> = _uiDensity.asStateFlow()

    private val _themePreference = MutableStateFlow(ThemePreference.SYSTEM)
    val themePreference: StateFlow<ThemePreference> = _themePreference.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(true)
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    private val _quietMode = MutableStateFlow(false)
    val quietMode: StateFlow<Boolean> = _quietMode.asStateFlow()

    @Volatile
    private var initialized = false

    fun ensureLoaded(context: Context) {
        if (initialized) return
        val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _effectsMode.value = EffectsMode.entries.firstOrNull {
            it.name == p.getString(KEY_EFFECTS, EffectsMode.AUTO.name)
        } ?: EffectsMode.AUTO
        _uiDensity.value = UiDensity.entries.firstOrNull {
            it.name == p.getString(KEY_DENSITY, UiDensity.COMFORTABLE.name)
        } ?: UiDensity.COMFORTABLE
        _themePreference.value = ThemePreference.entries.firstOrNull {
            it.name == p.getString(KEY_THEME, ThemePreference.SYSTEM.name)
        } ?: ThemePreference.SYSTEM
        _hapticsEnabled.value = p.getBoolean(KEY_HAPTICS, true)
        _quietMode.value = p.getBoolean(KEY_QUIET, false)
        initialized = true
    }

    fun setEffectsMode(context: Context, mode: EffectsMode) {
        _effectsMode.value = mode
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_EFFECTS, mode.name).apply()
    }

    fun setUiDensity(context: Context, density: UiDensity) {
        _uiDensity.value = density
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_DENSITY, density.name).apply()
    }

    fun setThemePreference(context: Context, pref: ThemePreference) {
        _themePreference.value = pref
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_THEME, pref.name).apply()
    }

    fun setHapticsEnabled(context: Context, enabled: Boolean) {
        _hapticsEnabled.value = enabled
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_HAPTICS, enabled).apply()
    }

    fun setQuietMode(context: Context, quiet: Boolean) {
        _quietMode.value = quiet
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_QUIET, quiet).apply()
    }

    fun resolveEffects(context: Context, mode: EffectsMode): ResolvedEffects {
        val animScale = runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        if (animScale == 0f || mode == EffectsMode.OFF) return ResolvedEffects.OFF
        val powerSave = runCatching {
            (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
        }.getOrDefault(false)
        if (powerSave && mode == EffectsMode.AUTO) return ResolvedEffects.LIGHT
        return when (mode) {
            EffectsMode.FULL -> ResolvedEffects.FULL
            EffectsMode.LIGHT -> ResolvedEffects.LIGHT
            EffectsMode.OFF -> ResolvedEffects.OFF
            EffectsMode.AUTO -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ResolvedEffects.FULL
            } else {
                ResolvedEffects.LIGHT
            }
        }
    }
}
