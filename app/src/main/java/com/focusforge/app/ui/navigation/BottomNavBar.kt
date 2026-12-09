package com.focusforge.app.ui.navigation

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import com.focusforge.app.ui.theme.Emerald500
import com.focusforge.app.ui.theme.Emerald600
import com.focusforge.app.ui.theme.Emerald700
import com.focusforge.app.ui.theme.LocalHapticsEnabled
import com.focusforge.app.ui.theme.LocalResolvedEffects
import com.focusforge.app.ui.theme.ResolvedEffects
import com.focusforge.app.ui.theme.Slate200
import com.focusforge.app.ui.theme.Slate900
import com.focusforge.app.ui.theme.Slate950
import kotlin.math.abs
import kotlin.math.min

@Composable
fun ForgeBottomNav(navController: NavController) = BottomNavBar(navController)

@Composable
fun BottomNavBar(navController: NavController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val shieldRoutes = remember {
        setOf("shield", "protection", "private_list", "why_blocked", "permissions")
    }
    val currentRoute = navBackStackEntry?.destination?.route
    val screens = Screen.bottomNavScreens
    val selectedIndex = remember(currentRoute, screens) {
        val idx = screens.indexOfFirst { screen ->
            currentRoute == screen.route || (screen == Screen.Shield && currentRoute in shieldRoutes)
        }
        if (idx >= 0) idx else 0
    }

    var previousIndex by remember { mutableIntStateOf(selectedIndex) }
    val movingRight = selectedIndex >= previousIndex
    LaunchedEffect(selectedIndex) {
        previousIndex = selectedIndex
    }

    val resolvedEffects = LocalResolvedEffects.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    val bgColor = MaterialTheme.colorScheme.background
    val surfaceColor = MaterialTheme.colorScheme.surface
    val isDark = bgColor.luminance() < 0.5f

    val overlayBrush = remember(isDark, surfaceColor, bgColor) {
        if (isDark) {
            Brush.verticalGradient(
                listOf(
                    Slate900.copy(alpha = 0.88f),
                    Slate950.copy(alpha = 0.94f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.93f),
                    surfaceColor.copy(alpha = 0.97f)
                )
            )
        }
    }
    val useBackdropBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && resolvedEffects == ResolvedEffects.FULL

    Surface(
        color = Color.Transparent,
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(overlayBrush)
        ) {
            if (useBackdropBlur) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Emerald500.copy(alpha = if (isDark) 0.08f else 0.04f),
                                    Color.Transparent,
                                    Emerald500.copy(alpha = if (isDark) 0.06f else 0.03f)
                                )
                            )
                        )
                )
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = if (isDark) Emerald500.copy(alpha = 0.28f) else Slate200.copy(alpha = 0.70f)
                )
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(68.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    val tabWidth = maxWidth / screens.size.coerceAtLeast(1)
                    val target = selectedIndex.toFloat()
                    val leadingSpec = if (resolvedEffects == ResolvedEffects.OFF) {
                        snap<Float>()
                    } else {
                        spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                    }
                    val trailingSpec = if (resolvedEffects == ResolvedEffects.OFF) {
                        snap<Float>()
                    } else {
                        spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow)
                    }

                    // Liquid stretching indicator: leading edge leads, trailing edge catches up with a spring
                    val leftEdge by animateFloatAsState(
                        targetValue = target,
                        animationSpec = if (movingRight) trailingSpec else leadingSpec,
                        label = "liquidPillLeft"
                    )
                    val rightEdge by animateFloatAsState(
                        targetValue = target,
                        animationSpec = if (movingRight) leadingSpec else trailingSpec,
                        label = "liquidPillRight"
                    )

                    val pillStartDp = tabWidth * min(leftEdge, rightEdge)
                    val pillSpan = abs(rightEdge - leftEdge) + 1f
                    val pillWidthDp = tabWidth * pillSpan
                    val pillShape = RoundedCornerShape(999.dp)

                    Box(
                        modifier = Modifier
                            .offset(x = pillStartDp)
                            .width(pillWidthDp)
                            .fillMaxHeight()
                            .padding(horizontal = 3.dp, vertical = 2.dp)
                            .clip(pillShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.20f else 0.14f),
                                        Emerald500.copy(alpha = if (isDark) 0.12f else 0.08f)
                                    )
                                )
                            )
                            .border(
                                BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.38f else 0.26f)
                                ),
                                pillShape
                            )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        screens.forEachIndexed { index, screen ->
                            val isSelected = index == selectedIndex
                            val activeContentColor = if (isDark) MaterialTheme.colorScheme.primary else Emerald700
                            val contentColor = if (isSelected) {
                                activeContentColor
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val iconScale by animateFloatAsState(
                                targetValue = if (isSelected && resolvedEffects != ResolvedEffects.OFF) 1.08f else 1f,
                                animationSpec = if (resolvedEffects == ResolvedEffects.OFF) {
                                    snap()
                                } else {
                                    spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium)
                                },
                                label = "navIconScale"
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(pillShape)
                                    .semantics {
                                        selected = isSelected
                                        contentDescription = "${screen.title} tab"
                                    }
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Tab
                                    ) {
                                        if (hapticsEnabled) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        if (currentRoute != screen.route) {
                                            navController.navigate(screen.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) screen.selectedIcon else screen.unselectedIcon,
                                        contentDescription = null,
                                        tint = contentColor,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .scale(iconScale)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = screen.title,
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = contentColor,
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
