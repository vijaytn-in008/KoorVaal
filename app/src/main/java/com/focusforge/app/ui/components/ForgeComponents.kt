package com.focusforge.app.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focusforge.app.enforcement.PendingWeakeningChange
import com.focusforge.app.enforcement.RuleChangeGate
import com.focusforge.app.ui.theme.Amber500
import com.focusforge.app.ui.theme.Emerald400
import com.focusforge.app.ui.theme.Emerald500
import com.focusforge.app.ui.theme.Emerald600
import com.focusforge.app.ui.theme.Emerald700
import com.focusforge.app.ui.theme.GlassLevel
import com.focusforge.app.ui.theme.Indigo500
import com.focusforge.app.ui.theme.LocalHapticsEnabled
import com.focusforge.app.ui.theme.LocalResolvedEffects
import com.focusforge.app.ui.theme.LocalSanctuaryRadii
import com.focusforge.app.ui.theme.LocalSanctuarySpacing
import com.focusforge.app.ui.theme.ResolvedEffects
import com.focusforge.app.ui.theme.Sky500
import com.focusforge.app.ui.theme.Slate200
import com.focusforge.app.ui.theme.Slate700
import com.focusforge.app.ui.theme.Slate850
import com.focusforge.app.ui.theme.Slate900
import com.focusforge.app.ui.theme.Slate950

/**
 * Ensures accent text and icons maintain AA contrast in both Light and Dark Sanctuary themes.
 */
fun adaptiveAccentTextColor(accent: Color, isDark: Boolean): Color = when {
    !isDark && (accent == Emerald500 || accent == Emerald400 || accent == Emerald600) -> Emerald700
    isDark && (accent == Emerald600 || accent == Emerald700) -> Emerald400
    !isDark && accent == Amber500 -> Color(0xFFB45309)
    !isDark && accent == Sky500 -> Color(0xFF0284C7)
    else -> accent
}

/**
 * Ensures solid accent backgrounds with white foreground labels stay high-contrast in Light and Dark.
 */
fun adaptiveAccentFillColor(accent: Color, isDark: Boolean): Color = when {
    accent == Emerald500 || accent == Emerald400 -> Emerald600
    !isDark && accent == Amber500 -> Color(0xFFD97706)
    !isDark && accent == Sky500 -> Color(0xFF0284C7)
    else -> accent
}

/**
 * Tactile spring-scaled glass card with GlassLevel support, diagonal specular border,
 * press light spread, and subtle 1dp inner highlight.
 */
@Composable
fun ForgeCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    level: GlassLevel = GlassLevel.STANDARD,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
    cornerRadius: Dp = when (level) {
        GlassLevel.SUBTLE -> LocalSanctuaryRadii.current.subtle
        GlassLevel.STANDARD -> LocalSanctuaryRadii.current.standard
        GlassLevel.HERO -> LocalSanctuaryRadii.current.hero
        GlassLevel.OVERLAY -> LocalSanctuaryRadii.current.overlay
    },
    @Suppress("UNUSED_PARAMETER") elevation: Dp = 2.dp,
    accentColor: Color = Emerald500,
    content: @Composable ColumnScope.() -> Unit
) {
    val resolvedEffects = LocalResolvedEffects.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed && resolvedEffects != ResolvedEffects.OFF) 0.975f else 1f,
        animationSpec = if (resolvedEffects == ResolvedEffects.OFF) {
            snap()
        } else {
            spring(stiffness = Spring.StiffnessMediumLow)
        },
        label = "forgeCardScale"
    )
    val pressHighlightAlpha by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.08f else 0f,
        animationSpec = if (resolvedEffects == ResolvedEffects.OFF) snap() else spring(stiffness = Spring.StiffnessMedium),
        label = "forgeCardPressSheen"
    )

    val cardModifier = modifier
        .scale(scale)
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = {
                        if (hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onClick()
                    }
                )
            } else Modifier
        )

    val shape = RoundedCornerShape(cornerRadius)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val defaultOutline = MaterialTheme.colorScheme.outline
    val useCustomBorderAccent = borderColor != defaultOutline && borderColor != defaultOutline.copy(alpha = 0.55f)
    val topLeftSpecularColor = if (useCustomBorderAccent) borderColor else accentColor

    val glassBackground = remember(isDark, level, containerColor, accentColor) {
        when (level) {
            GlassLevel.SUBTLE -> if (isDark) {
                Brush.linearGradient(listOf(containerColor.copy(alpha = 0.68f), Slate850.copy(alpha = 0.48f)))
            } else {
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.88f), containerColor.copy(alpha = 0.74f)))
            }
            GlassLevel.HERO -> if (isDark) {
                Brush.linearGradient(listOf(containerColor.copy(alpha = 0.92f), accentColor.copy(alpha = 0.14f), Slate850.copy(alpha = 0.90f)))
            } else {
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.98f), accentColor.copy(alpha = 0.08f), containerColor.copy(alpha = 0.92f)))
            }
            GlassLevel.OVERLAY -> if (isDark) {
                Brush.linearGradient(listOf(Slate900.copy(alpha = 0.88f), Slate950.copy(alpha = 0.92f)))
            } else {
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.94f), containerColor.copy(alpha = 0.90f)))
            }
            GlassLevel.STANDARD -> if (isDark) {
                Brush.linearGradient(listOf(containerColor.copy(alpha = 0.84f), Color.White.copy(alpha = 0.05f), Slate850.copy(alpha = 0.70f)))
            } else {
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.95f), containerColor.copy(alpha = 0.88f)))
            }
        }
    }

    val borderWidth = if (level == GlassLevel.SUBTLE) 1.dp else 1.2.dp
    val glassBorder = remember(isDark, level, borderColor, topLeftSpecularColor) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    topLeftSpecularColor.copy(alpha = if (level == GlassLevel.HERO) 0.48f else 0.34f),
                    Slate700.copy(alpha = 0.55f),
                    Color.White.copy(alpha = 0.10f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    topLeftSpecularColor.copy(alpha = if (level == GlassLevel.HERO) 0.32f else 0.24f),
                    Slate200.copy(alpha = 0.65f)
                )
            )
        }
    }

    val innerHighlightAlpha = if (isDark) {
        when (level) {
            GlassLevel.SUBTLE -> 0.05f
            GlassLevel.STANDARD -> 0.08f
            GlassLevel.HERO -> 0.14f
            GlassLevel.OVERLAY -> 0.10f
        }
    } else {
        when (level) {
            GlassLevel.SUBTLE -> 0.60f
            GlassLevel.STANDARD -> 0.85f
            GlassLevel.HERO -> 0.88f
            GlassLevel.OVERLAY -> 0.85f
        }
    }

    Surface(
        modifier = cardModifier.fillMaxWidth(),
        shape = shape,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(glassBackground)
                .drawWithCache {
                    val sheenColor = Color.White.copy(alpha = innerHighlightAlpha)
                    onDrawWithContent {
                        drawContent()
                        // Subtle 1dp inner top-edge specular highlight
                        drawLine(
                            color = sheenColor,
                            start = Offset(0f, 0.5.dp.toPx()),
                            end = Offset(size.width, 0.5.dp.toPx()),
                            strokeWidth = 1.dp.toPx()
                        )
                        if (pressHighlightAlpha > 0f) {
                            drawRect(Color.White.copy(alpha = pressHighlightAlpha))
                        }
                    }
                }
                .border(BorderStroke(borderWidth, glassBorder), shape)
        ) {
            Column(content = content)
        }
    }
}

/**
 * Gradient surface container for hero focus cards and status headers with 1dp top inner sheen
 * and optional tactile press spring.
 */
@Composable
fun ForgeGradientCard(
    brush: Brush,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    borderColor: Color = Color.White.copy(alpha = 0.18f),
    cornerRadius: Dp = LocalSanctuaryRadii.current.hero,
    elevation: Dp = 6.dp,
    showInnerSheen: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val resolvedEffects = LocalResolvedEffects.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed && resolvedEffects != ResolvedEffects.OFF) 0.975f else 1f,
        animationSpec = if (resolvedEffects == ResolvedEffects.OFF) snap() else spring(stiffness = Spring.StiffnessMediumLow),
        label = "forgeGradientCardScale"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val clickMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        )
    } else Modifier

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .then(clickMod),
        shape = shape,
        color = Color.Transparent,
        shadowElevation = if (resolvedEffects == ResolvedEffects.OFF) 0.dp else elevation,
        border = BorderStroke(1.25.dp, borderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(brush = brush)
                .drawWithCache {
                    val sheen = Color.White.copy(alpha = 0.14f)
                    onDrawWithContent {
                        drawContent()
                        if (showInnerSheen) {
                            drawLine(
                                color = sheen,
                                start = Offset(0f, 0.5.dp.toPx()),
                                end = Offset(size.width, 0.5.dp.toPx()),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                    }
                }
        ) {
            Column(content = content)
        }
    }
}

/**
 * Compact status pill with animated/colored indicator dot and AA contrast in light/dark.
 */
@Composable
fun ForgeStatusPill(
    label: String,
    active: Boolean,
    activeColor: Color = Emerald500,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val fgColor = if (active) adaptiveAccentTextColor(activeColor, isDark) else MaterialTheme.colorScheme.onSurfaceVariant
    val bgColor = if (active) activeColor.copy(alpha = if (isDark) 0.16f else 0.12f) else MaterialTheme.colorScheme.surfaceVariant

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(1.dp, if (active) activeColor.copy(alpha = 0.38f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 15-second safety delay dialog shown when weakening rules under STRICT mode.
 */
@Composable
fun StrictWeakeningGateDialog(
    pending: PendingWeakeningChange,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val total = RuleChangeGate.STRICT_WEAKEN_DELAY_SECONDS.toFloat().coerceAtLeast(1f)
    val progress = ((total - pending.remainingSeconds) / total).coerceIn(0f, 1f)

    AlertDialog(
        onDismissRequest = onCancel,
        icon = {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text("STRICT Mode Safety Delay")
        },
        text = {
            Column {
                Text(
                    text = pending.actionName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (pending.isReadyToConfirm) {
                        "Safety delay complete. Tap Confirm to apply this change."
                    } else {
                        "STRICT mode: 15-second safety delay (${pending.remainingSeconds}s remaining)..."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = pending.isReadyToConfirm
            ) {
                Text(
                    text = if (pending.isReadyToConfirm) "Confirm" else "Wait ${pending.remainingSeconds}s",
                    fontSize = 13.sp
                )
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onCancel) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Consistent section header with proper text wrapping/ellipsis and optional trailing action.
 */
@Composable
fun ForgeSectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(10.dp))
            trailing()
        }
    }
}

/**
 * Reusable pill button with generous horizontal/vertical padding, AA contrast,
 * and spring press feedback so labels never clip.
 */
@Composable
fun ForgeActionPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
    accentColor: Color = Emerald500
) {
    val resolvedEffects = LocalResolvedEffects.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && resolvedEffects != ResolvedEffects.OFF) 0.95f else 1f,
        animationSpec = if (resolvedEffects == ResolvedEffects.OFF) snap() else spring(stiffness = Spring.StiffnessMediumLow),
        label = "forgeActionPillScale"
    )
    val fillColor = if (isPrimary) adaptiveAccentFillColor(accentColor, isDark) else accentColor.copy(alpha = if (isDark) 0.14f else 0.10f)
    val textColor = if (isPrimary) Color.White else adaptiveAccentTextColor(accentColor, isDark)

    Surface(
        onClick = {
            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interactionSource,
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minHeight = 40.dp),
        shape = RoundedCornerShape(999.dp),
        color = fillColor,
        border = BorderStroke(
            1.dp,
            if (isPrimary) fillColor else accentColor.copy(alpha = if (isDark) 0.42f else 0.36f)
        )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Reusable OVERLAY glass modal dialog container with API 31+ backdrop layer blur (when Effects=Full),
 * diagonal specular border, generous padding, and predictable actions row.
 */
@Composable
fun ForgeDialogContainer(
    onDismissRequest: () -> Unit,
    title: String,
    subtitle: String? = null,
    accentColor: Color = Emerald500,
    content: @Composable ColumnScope.() -> Unit,
    actions: @Composable RowScope.() -> Unit
) {
    val resolvedEffects = LocalResolvedEffects.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(LocalSanctuaryRadii.current.overlay)
    val overlayBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(listOf(Slate900.copy(alpha = 0.90f), Slate950.copy(alpha = 0.94f)))
        } else {
            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.96f), Color(0xFFF8FAFC).copy(alpha = 0.92f)))
        }
    }
    val overlayBorder = remember(isDark, accentColor) {
        if (isDark) {
            Brush.linearGradient(
                listOf(accentColor.copy(alpha = 0.45f), Slate700.copy(alpha = 0.55f), Color.White.copy(alpha = 0.14f))
            )
        } else {
            Brush.linearGradient(
                listOf(accentColor.copy(alpha = 0.32f), Slate200.copy(alpha = 0.70f))
            )
        }
    }
    val useBackdropBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && resolvedEffects == ResolvedEffects.FULL

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp),
            shape = shape,
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = if (resolvedEffects == ResolvedEffects.OFF) 0.dp else 14.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(overlayBrush)
                    .border(BorderStroke(1.2.dp, overlayBorder), shape)
            ) {
                if (useBackdropBlur) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = if (isDark) 0.10f else 0.05f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    content()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions
                    )
                }
            }
        }
    }
}

/**
 * Reusable tinted callout banner with crisp border and readable padding.
 */
@Composable
fun ForgeInfoBanner(
    text: String,
    modifier: Modifier = Modifier,
    accentColor: Color = Emerald500,
    icon: ImageVector? = null
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val iconTint = adaptiveAccentTextColor(accentColor, isDark)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(LocalSanctuaryRadii.current.subtle),
        color = accentColor.copy(alpha = if (isDark) 0.12f else 0.09f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (isDark) 0.38f else 0.30f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 18.sp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

enum class ForgeButtonStyle { PRIMARY, SECONDARY }

@Composable
fun ForgeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ForgeButtonStyle = ForgeButtonStyle.PRIMARY,
    leadingIcon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    enabled: Boolean = true,
    glow: Boolean = false,
    accentColor: Color = Emerald600,
    containerColorOverride: Color? = null,
    contentColorOverride: Color? = null
) {
    val resolvedEffects = LocalResolvedEffects.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val showGlow = glow && style == ForgeButtonStyle.PRIMARY && enabled && resolvedEffects == ResolvedEffects.FULL
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed && resolvedEffects != ResolvedEffects.OFF) 0.965f else 1f,
        animationSpec = if (resolvedEffects == ResolvedEffects.OFF) snap() else spring(stiffness = Spring.StiffnessMediumLow),
        label = "forgeButtonScale"
    )

    val resolvedFill = containerColorOverride ?: adaptiveAccentFillColor(accentColor, isDark)
    val resolvedText = contentColorOverride ?: if (style == ForgeButtonStyle.PRIMARY) {
        Color.White
    } else {
        adaptiveAccentTextColor(accentColor, isDark)
    }

    val glowModifier = if (showGlow) {
        val peakAlpha = if (isDark) 0.36f else 0.18f
        Modifier.drawWithCache {
            val glowColor = containerColorOverride?.takeIf { it != Color.White } ?: accentColor
            val brush = Brush.radialGradient(
                colors = listOf(
                    glowColor.copy(alpha = peakAlpha),
                    glowColor.copy(alpha = peakAlpha * 0.35f),
                    Color.Transparent
                ),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = size.maxDimension * 0.65f
            )
            onDrawBehind {
                drawRect(brush = brush)
            }
        }
    } else Modifier

    val handleClick = {
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
    }

    Box(modifier = modifier.then(glowModifier).scale(scale)) {
        if (style == ForgeButtonStyle.PRIMARY) {
            Button(
                onClick = handleClick,
                enabled = enabled,
                interactionSource = interactionSource,
                colors = ButtonDefaults.buttonColors(
                    containerColor = resolvedFill,
                    contentColor = resolvedText
                ),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (trailingIcon != null) {
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(trailingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        } else {
            OutlinedButton(
                onClick = handleClick,
                enabled = enabled,
                interactionSource = interactionSource,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = if (isDark) 0.48f else 0.38f)),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(leadingIcon, contentDescription = null, tint = resolvedText, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = resolvedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (trailingIcon != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(trailingIcon, contentDescription = null, tint = resolvedText, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun ForgeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    accentColor: Color = Emerald500
) {
    val resolvedEffects = LocalResolvedEffects.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            resolvedEffects == ResolvedEffects.OFF -> 1f
            isPressed -> 0.95f
            selected -> 1f
            else -> 0.985f
        },
        animationSpec = if (resolvedEffects == ResolvedEffects.OFF) snap() else spring(stiffness = Spring.StiffnessMediumLow),
        label = "forgeChipScale"
    )
    val fillColor = if (selected) {
        adaptiveAccentFillColor(accentColor, isDark)
    } else {
        accentColor.copy(alpha = if (isDark) 0.12f else 0.09f)
    }
    val textColor = if (selected) Color.White else adaptiveAccentTextColor(accentColor, isDark)

    Surface(
        onClick = {
            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interactionSource,
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minHeight = 48.dp),
        shape = RoundedCornerShape(999.dp),
        color = fillColor,
        border = BorderStroke(
            1.dp,
            if (selected) fillColor else accentColor.copy(alpha = if (isDark) 0.38f else 0.30f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ForgeSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = Emerald500,
    contentDescription: String? = null
) {
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    Switch(
        checked = checked,
        onCheckedChange = { next ->
            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onCheckedChange(next)
        },
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = accentColor
        ),
        modifier = modifier.then(
            if (!contentDescription.isNullOrBlank()) {
                Modifier.semantics { this.contentDescription = contentDescription }
            } else Modifier
        )
    )
}

@Composable
fun ForgeTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val containerFill = if (isDark) {
        Slate900.copy(alpha = 0.68f)
    } else {
        Color.White.copy(alpha = 0.90f)
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder.isNotBlank()) ({ Text(placeholder) }) else null,
        leadingIcon = leadingIcon?.let { icon -> ({ Icon(icon, contentDescription = null) }) },
        supportingText = supportingText?.let { msg -> ({ Text(msg) }) },
        isError = isError,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = RoundedCornerShape(LocalSanctuaryRadii.current.subtle),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = containerFill,
            unfocusedContainerColor = containerFill,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForgeBottomSheet(
    onDismissRequest: () -> Unit,
    title: String,
    subtitle: String? = null,
    accentColor: Color = Emerald500,
    content: @Composable ColumnScope.() -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val resolvedEffects = LocalResolvedEffects.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val radius = LocalSanctuaryRadii.current.overlay
    val sheetShape = RoundedCornerShape(topStart = radius, topEnd = radius)
    val overlayBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(listOf(Slate900.copy(alpha = 0.94f), Slate950.copy(alpha = 0.98f)))
        } else {
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.97f), Color(0xFFF8FAFC).copy(alpha = 0.95f)))
        }
    }
    val useBackdropBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && resolvedEffects == ResolvedEffects.FULL

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = null
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(sheetShape)
                .background(overlayBrush)
                .border(
                    BorderStroke(
                        1.2.dp,
                        Brush.linearGradient(
                            listOf(
                                accentColor.copy(alpha = if (isDark) 0.42f else 0.28f),
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            )
                        )
                    ),
                    sheetShape
                )
        ) {
            if (useBackdropBlur) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    accentColor.copy(alpha = if (isDark) 0.08f else 0.04f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                content()
            }
        }
    }
}

@Composable
fun ForgeDialog(
    onDismissRequest: () -> Unit,
    title: String,
    subtitle: String? = null,
    accentColor: Color = Emerald500,
    content: @Composable ColumnScope.() -> Unit,
    actions: @Composable RowScope.() -> Unit
) = ForgeDialogContainer(
    onDismissRequest = onDismissRequest,
    title = title,
    subtitle = subtitle,
    accentColor = accentColor,
    content = content,
    actions = actions
)

/**
 * Consistent Sanctuary Top Bar for both primary tabs and secondary sub-screens.
 * Follows the 4dp grid (`screenPaddingHorizontal`), ensures 48dp touch targets,
 * and keeps 1 clear title + optional subtitle + contextual action.
 */
@Composable
fun ForgeTopBar(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    compactTitle: Boolean = false,
    onBackClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null
) {
    val spacing = LocalSanctuarySpacing.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = spacing.screenPaddingHorizontal, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onBackClick != null) {
                Surface(
                    onClick = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBackClick()
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.72f else 0.85f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else {
                leading?.invoke()
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = if (compactTitle) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (action != null) {
            Spacer(modifier = Modifier.width(10.dp))
            action()
        }
    }
}

@Composable
fun ForgeProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    accentColor: Color = Emerald500,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    height: Dp = 8.dp
) {
    val resolvedEffects = LocalResolvedEffects.current
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (resolvedEffects == ResolvedEffects.OFF) {
            snap()
        } else {
            spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessLow)
        },
        label = "forgeProgress"
    )
    LinearProgressIndicator(
        progress = { animated },
        color = accentColor,
        trackColor = trackColor,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
    )
}

@Composable
fun ForgeListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val spacing = LocalSanctuarySpacing.current
    ForgeCard(
        modifier = modifier,
        level = GlassLevel.SUBTLE,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = spacing.minTapTarget)
                .padding(horizontal = spacing.listRowPaddingH, vertical = spacing.listRowPaddingV),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            leading?.invoke()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            trailing?.invoke()
        }
    }
}

/**
 * Low-alpha ambient radial orbs behind screen content, paused when off-screen and
 * automatically disabled when Effects are Light/Off or Battery Saver is active.
 */
@Composable
fun SanctuaryAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val resolvedEffects = LocalResolvedEffects.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val lifecycleState by lifecycleOwner.lifecycle.currentStateFlow.collectAsState()
    val isVisible = lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    // Static cached radial ambient orbs: renders atmospheric depth with zero idle frame redraws
    val bgModifier = if (resolvedEffects == ResolvedEffects.FULL && isVisible) {
        val orb1Alpha = if (isDark) 0.07f else 0.045f
        val orb2Alpha = if (isDark) 0.05f else 0.03f
        Modifier.drawWithCache {
            val r1 = size.width * 0.65f
            val r2 = size.width * 0.60f
            val c1 = Offset(size.width * 0.25f, size.height * 0.16f)
            val c2 = Offset(size.width * 0.80f, size.height * 0.70f)
            val b1 = Brush.radialGradient(
                colors = listOf(Emerald400.copy(alpha = orb1Alpha), Color.Transparent),
                center = c1,
                radius = r1
            )
            val b2 = Brush.radialGradient(
                colors = listOf(Indigo500.copy(alpha = orb2Alpha), Color.Transparent),
                center = c2,
                radius = r2
            )
            onDrawBehind {
                drawCircle(brush = b1, radius = r1, center = c1)
                drawCircle(brush = b2, radius = r2, center = c2)
            }
        }
    } else {
        Modifier
    }

    Box(modifier = modifier.fillMaxSize().then(bgModifier)) {
        content()
    }
}
