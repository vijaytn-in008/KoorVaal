package com.focusforge.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

private val DarkColorScheme = darkColorScheme(
    primary = Emerald400,
    onPrimary = Slate950,
    primaryContainer = Slate850,
    onPrimaryContainer = Emerald100,
    secondary = Amber500,
    onSecondary = Slate950,
    secondaryContainer = Slate800,
    onSecondaryContainer = Amber100,
    background = Slate950,
    onBackground = Slate50,
    surface = Slate900,
    onSurface = Slate50,
    surfaceVariant = Slate800,
    onSurfaceVariant = Slate400,
    outline = Slate700,
    error = Rose500,
    onError = Color.White,
    errorContainer = Color(0xFF3B1220),
    onErrorContainer = Color(0xFFFFD9E0)
)

private val LightColorScheme = lightColorScheme(
    primary = Emerald600,
    onPrimary = Color.White,
    primaryContainer = Emerald100,
    onPrimaryContainer = Slate900,
    secondary = Amber600,
    onSecondary = Color.White,
    secondaryContainer = Amber100,
    onSecondaryContainer = Slate900,
    background = Slate50,
    onBackground = Slate900,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    outline = Slate200,
    error = Rose600,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E8),
    onErrorContainer = Color(0xFF7F1D32)
)

@Composable
fun FocusForgeTheme(
    darkTheme: Boolean = androidx.compose.foundation.isSystemInDarkTheme(),
    // Keep FocusForge's intentional Sanctuary palette consistent instead of wallpaper overrides
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    LaunchedEffect(context) {
        AppearancePreferences.ensureLoaded(context)
    }

    val effectsMode by AppearancePreferences.effectsMode.collectAsState()
    val uiDensity by AppearancePreferences.uiDensity.collectAsState()
    val themePref by AppearancePreferences.themePreference.collectAsState()
    val hapticsPref by AppearancePreferences.hapticsEnabled.collectAsState()
    val quietMode by AppearancePreferences.quietMode.collectAsState()

    val isDark = when (themePref) {
        ThemePreference.SYSTEM -> darkTheme
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    var resolvedEffects by remember(context, effectsMode) {
        mutableStateOf(AppearancePreferences.resolveEffects(context, effectsMode))
    }
    DisposableEffect(lifecycleOwner, context, effectsMode) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resolvedEffects = AppearancePreferences.resolveEffects(context, effectsMode)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val spacing = remember(uiDensity) {
        if (uiDensity == UiDensity.COMPACT) SanctuarySpacing.Compact else SanctuarySpacing.Comfortable
    }
    val radii = remember { SanctuaryRadii() }
    val effectiveHaptics = hapticsPref && !quietMode

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(
        LocalEffectsMode provides effectsMode,
        LocalResolvedEffects provides resolvedEffects,
        LocalUiDensity provides uiDensity,
        LocalHapticsEnabled provides effectiveHaptics,
        LocalQuietMode provides quietMode,
        LocalSanctuarySpacing provides spacing,
        LocalSanctuaryRadii provides radii
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
