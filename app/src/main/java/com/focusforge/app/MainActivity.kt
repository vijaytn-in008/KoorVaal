package com.focusforge.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.focusforge.app.data.model.SessionType
import com.focusforge.app.service.TimerService
import com.focusforge.app.service.TimerStatus
import com.focusforge.app.ui.components.QuickAddBottomSheet
import com.focusforge.app.ui.components.QuickAddKind
import com.focusforge.app.ui.navigation.BottomNavBar
import com.focusforge.app.ui.navigation.NavGraph
import com.focusforge.app.ui.navigation.Screen
import com.focusforge.app.ui.theme.Emerald400
import com.focusforge.app.ui.theme.Emerald600
import com.focusforge.app.ui.theme.FocusForgeTheme
import com.focusforge.app.ui.theme.LocalHapticsEnabled
import com.focusforge.app.ui.theme.LocalResolvedEffects
import com.focusforge.app.ui.theme.QuickAddChromeController
import com.focusforge.app.ui.theme.LocalQuickAddController
import com.focusforge.app.ui.theme.ResolvedEffects
import com.focusforge.app.widget.KoorVaalWidgetUpdater
import com.focusforge.app.widget.WidgetActionBus
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    companion object {
        const val EXTRA_NAV_DESTINATION = "extra_nav_destination"
        const val EXTRA_NAV_ACTION = "extra_nav_action"
    }

    private val pendingNavDestination = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingNavDestination.value = intent?.getStringExtra(EXTRA_NAV_DESTINATION)
        handleWidgetAction(intent?.getStringExtra(EXTRA_NAV_ACTION))

        setContent {
            FocusForgeTheme {
                RequestNotificationPermissionOnAndroid13Plus()

                val navController = rememberNavController()
                val targetRoute = pendingNavDestination.value
                val quickAddController = remember { QuickAddChromeController() }
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                val topLevelRoutes = remember {
                    Screen.bottomNavScreens.map { it.route }.toSet()
                }
                val showGlobalQuickAddFab = (currentRoute == null || currentRoute in topLevelRoutes) &&
                    !quickAddController.isSuppressed

                LaunchedEffect(targetRoute) {
                    if (!targetRoute.isNullOrBlank()) {
                        navController.navigate(targetRoute) {
                            popUpTo(Screen.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                        pendingNavDestination.value = null
                    }
                }

                var showQuickAddSheet by remember { mutableStateOf(false) }
                val resolvedEffects = LocalResolvedEffects.current
                val hapticsEnabled = LocalHapticsEnabled.current
                val haptics = LocalHapticFeedback.current

                CompositionLocalProvider(LocalQuickAddController provides quickAddController) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        floatingActionButton = {
                            AnimatedVisibility(
                                visible = showGlobalQuickAddFab,
                                enter = if (resolvedEffects == ResolvedEffects.OFF) {
                                    fadeIn()
                                } else {
                                    fadeIn() + scaleIn(
                                        initialScale = 0.85f,
                                        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow)
                                    )
                                },
                                exit = if (resolvedEffects == ResolvedEffects.OFF) {
                                    fadeOut()
                                } else {
                                    fadeOut() + scaleOut(targetScale = 0.85f)
                                }
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, Emerald400.copy(alpha = 0.55f)),
                                    shadowElevation = if (resolvedEffects == ResolvedEffects.OFF) 0.dp else 6.dp
                                ) {
                                    FloatingActionButton(
                                        onClick = {
                                            if (hapticsEnabled) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            showQuickAddSheet = true
                                        },
                                        containerColor = Emerald600,
                                        contentColor = Color.White,
                                        shape = RoundedCornerShape(18.dp),
                                        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Quick Add"
                                        )
                                    }
                                }
                            }
                        },
                        bottomBar = {
                            BottomNavBar(navController = navController)
                        }
                    ) { innerPadding ->
                        NavGraph(
                            navController = navController,
                            modifier = Modifier.padding(innerPadding)
                        )
                    }

                    if (showQuickAddSheet) {
                        val defaultKind = when (currentRoute) {
                            Screen.Schedule.route -> QuickAddKind.EVENT
                            else -> QuickAddKind.TASK
                        }
                        QuickAddBottomSheet(
                            initialKind = defaultKind,
                            onDismiss = { showQuickAddSheet = false },
                            onOpenMoreOptions = { kind, draftTitle ->
                                val action = when (kind) {
                                    QuickAddKind.TASK -> KoorVaalWidgetUpdater.ACTION_CREATE_TASK
                                    QuickAddKind.EVENT -> KoorVaalWidgetUpdater.ACTION_CREATE_BLOCK
                                    QuickAddKind.ACTIVITY -> KoorVaalWidgetUpdater.ACTION_LOG_ACTIVITY
                                    QuickAddKind.NOTE -> null
                                }
                                WidgetActionBus.emit(action, draftTitle, fromQuickAdd = true)
                                navController.navigate(Screen.Schedule.route) {
                                    popUpTo(Screen.Home.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val destination = intent.getStringExtra(EXTRA_NAV_DESTINATION)
        if (!destination.isNullOrBlank()) {
            pendingNavDestination.value = destination
        }
        handleWidgetAction(intent.getStringExtra(EXTRA_NAV_ACTION))
    }

    private fun handleWidgetAction(action: String?) {
        if (action.isNullOrBlank()) return
        if (action == KoorVaalWidgetUpdater.ACTION_QUICK_FOCUS_25) {
            if (TimerService.timerState.value.status == TimerStatus.IDLE) {
                TimerService.startTimer(
                    context = this,
                    subject = "Deep Focus",
                    topic = "Started from Widget",
                    durationSeconds = 25 * 60,
                    sessionType = SessionType.DEEP
                )
            }
        } else {
            WidgetActionBus.emit(action)
        }
    }
}

/**
 * Handles the runtime notification permission required starting on Android 13 (Tiramisu / API 33).
 * This ensures the persistent timer countdown in the notification drawer can be presented to the user.
 */
@Composable
private fun ComponentActivity.RequestNotificationPermissionOnAndroid13Plus() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { _ ->
            // Permission result handled gracefully; service works regardless
        }

        LaunchedEffect(Unit) {
            val hasPermission = ContextCompat.checkSelfPermission(
                this@RequestNotificationPermissionOnAndroid13Plus,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasPermission) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
