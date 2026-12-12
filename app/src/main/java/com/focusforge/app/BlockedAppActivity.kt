package com.focusforge.app

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.focusforge.app.data.model.BlockingProfile
import com.focusforge.app.data.repository.BlockedAppRepository
import com.focusforge.app.data.repository.PolicyStore
import com.focusforge.app.service.AppBlockerService
import com.focusforge.app.service.TimerService
import com.focusforge.app.service.TimerStatus
import com.focusforge.app.ui.components.ForgeActionPill
import com.focusforge.app.ui.components.ForgeButton
import com.focusforge.app.ui.components.ForgeButtonStyle
import com.focusforge.app.ui.components.ForgeCard
import com.focusforge.app.ui.components.ForgeProgress
import com.focusforge.app.ui.components.SanctuaryAmbientBackground
import com.focusforge.app.ui.components.adaptiveAccentTextColor
import com.focusforge.app.ui.theme.Emerald500
import com.focusforge.app.ui.theme.FocusForgeTheme
import com.focusforge.app.ui.theme.GlassLevel
import com.focusforge.app.ui.theme.LocalSanctuaryRadii
import com.focusforge.app.ui.theme.LocalSanctuarySpacing
import com.focusforge.app.util.TimeUtils
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Full-screen interceptor displayed when a user opens a blocked distraction app.
 * Redirects the user back to work or launcher. Never locks the user out permanently:
 * includes a 3-second hold-to-confirm emergency bypass.
 */
@AndroidEntryPoint
class BlockedAppActivity : ComponentActivity() {

    @Inject
    lateinit var blockedAppRepository: BlockedAppRepository

    @Inject
    lateinit var policyStore: PolicyStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val isPrivateRule = intent.getBooleanExtra(EXTRA_IS_PRIVATE_RULE, false)
        val isSiteBlocked = intent.getBooleanExtra(EXTRA_IS_SITE_BLOCKED, false)
        val blockedDomain = intent.getStringExtra(EXTRA_BLOCKED_DOMAIN) ?: ""
        val dailyLimitMinutes = intent.getIntExtra(EXTRA_DAILY_LIMIT_MINUTES, 0)
        if (isPrivateRule) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        }

        val blockedPackage = if (isPrivateRule || isSiteBlocked) "" else (intent.getStringExtra(EXTRA_BLOCKED_PACKAGE) ?: "")

        // Handle back button press: always send user to home launcher
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                sendUserHome()
            }
        })

        setContent {
            val policy by policyStore.policySnapshot.collectAsState()
            FocusForgeTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    BlockedAppContent(
                        packageName = blockedPackage,
                        isPrivateRule = isPrivateRule,
                        isSiteBlocked = isSiteBlocked,
                        blockedDomain = blockedDomain,
                        dailyLimitMinutes = dailyLimitMinutes,
                        activeProfile = policy.activeProfile,
                        onGoHome = { sendUserHome() },
                        onEmergencyBypass = {
                            lifecycleScopeLaunchBypass()
                        }
                    )
                }
            }
        }
    }

    private fun lifecycleScopeLaunchBypass() {
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO)
        scope.launch {
            blockedAppRepository.logBypass(durationSeconds = 60, reason = "Quick override from interceptor")
        }
        AppBlockerService.triggerBypass(this, 60)
        finish()
    }

    private fun sendUserHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    companion object {
        const val EXTRA_BLOCKED_PACKAGE = "extra_blocked_package"
        const val EXTRA_IS_PRIVATE_RULE = "extra_is_private_rule"
        const val EXTRA_IS_SITE_BLOCKED = "extra_is_site_blocked"
        const val EXTRA_BLOCKED_DOMAIN = "extra_blocked_domain"
        const val EXTRA_DAILY_LIMIT_MINUTES = "extra_daily_limit_minutes"
        const val EXTRA_REASON = "extra_reason"
    }
}

@Composable
fun BlockedAppContent(
    packageName: String,
    isPrivateRule: Boolean = false,
    isSiteBlocked: Boolean = false,
    blockedDomain: String = "",
    dailyLimitMinutes: Int = 0,
    activeProfile: BlockingProfile = BlockingProfile.STRICT,
    onGoHome: () -> Unit,
    onEmergencyBypass: () -> Unit
) {
    val context = LocalContext.current
    val timerState by TimerService.timerState.collectAsState()

    // Resolve app details ONLY when not a private rule or blocked site
    var appName by remember { mutableStateOf(if (isPrivateRule || isSiteBlocked) "" else packageName) }
    var appIconDrawable by remember { mutableStateOf<Drawable?>(null) }

    LaunchedEffect(packageName, isPrivateRule, isSiteBlocked) {
        if (!isPrivateRule && !isSiteBlocked && packageName.isNotBlank()) {
            try {
                val pm = context.packageManager
                val appInfo = pm.getApplicationInfo(packageName, 0)
                appName = pm.getApplicationLabel(appInfo).toString()
                appIconDrawable = pm.getApplicationIcon(appInfo)
            } catch (_: Exception) {
                appName = packageName
            }
        }
    }

    var showBypassDialog by remember { mutableStateOf(false) }
    val spacing = LocalSanctuarySpacing.current
    val radii = LocalSanctuaryRadii.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val readableEmerald = adaptiveAccentTextColor(Emerald500, isDark)
    val readableError = adaptiveAccentTextColor(MaterialTheme.colorScheme.error, isDark)

    SanctuaryAmbientBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = spacing.screenPaddingHorizontal, vertical = spacing.sectionGap),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Shield status pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Emerald500.copy(alpha = if (isDark) 0.18f else 0.12f),
                border = BorderStroke(1.dp, Emerald500.copy(alpha = 0.42f))
            ) {
                Text(
                    text = "SHIELD ${activeProfile.name} • FOCUS PROTECTED",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = readableEmerald,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            ForgeCard(
                level = GlassLevel.HERO,
                accentColor = Emerald500,
                cornerRadius = radii.hero
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(spacing.cardPadding + 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // App icon with lock badge
                    Box(
                        modifier = Modifier.size(96.dp),
                        contentAlignment = Alignment.BottomEnd
                    ) {
                        if (appIconDrawable != null) {
                            val bitmap = remember(appIconDrawable) {
                                appIconDrawable!!.toBitmap(200, 200).asImageBitmap()
                            }
                            Image(
                                bitmap = bitmap,
                                contentDescription = appName,
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(RoundedCornerShape(20.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(44.dp),
                                    tint = readableEmerald
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onError
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = if (dailyLimitMinutes > 0) {
                            "Daily Limit Reached (${TimeUtils.formatMinutesToDuration(dailyLimitMinutes)})"
                        } else {
                            "Time to Focus"
                        },
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    val activeWork = if (timerState.status == TimerStatus.RUNNING || timerState.status == TimerStatus.PAUSED) {
                        timerState.subject
                    } else {
                        ""
                    }
                    val subtitleText = if (dailyLimitMinutes > 0) {
                        val limitLabel = TimeUtils.formatMinutesToDuration(dailyLimitMinutes)
                        val name = appName.ifBlank { "this app" }
                        if (activeWork.isNotBlank()) {
                            "You've used your $limitLabel daily limit for $name. Get back to $activeWork."
                        } else {
                            "You've reached your $limitLabel daily screen-time limit for $name."
                        }
                    } else {
                        com.focusforge.app.util.ReminderMessageFormatter.formatAppBlockHook(
                            context = context,
                            activeWork = activeWork,
                            blockedTarget = when {
                                isSiteBlocked -> "this site"
                                isPrivateRule -> "this app"
                                else -> appName
                            }
                        )
                    }

                    Text(
                        text = com.focusforge.app.util.ReminderMessageFormatter.styleWithUserName(
                            context = context,
                            message = subtitleText,
                            highlightColor = readableEmerald
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    if (isSiteBlocked && blockedDomain.isNotBlank()) {
                        var domainRevealed by remember { mutableStateOf(false) }
                        val authLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.StartActivityForResult()
                        ) { res ->
                            if (res.resultCode == Activity.RESULT_OK) {
                                domainRevealed = true
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        if (domainRevealed) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "Blocked site: $blockedDomain",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        } else {
                            ForgeActionPill(
                                text = "Verify to see blocked site",
                                onClick = {
                                    val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                                    @Suppress("DEPRECATION")
                                    val confirmIntent = km?.createConfirmDeviceCredentialIntent(
                                        "Verify Identity",
                                        "Authenticate to view which site triggered this block"
                                    )
                                    if (confirmIntent != null) {
                                        authLauncher.launch(confirmIntent)
                                    } else {
                                        domainRevealed = true
                                    }
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Active Session Status Card if timer is active
            if (timerState.status == TimerStatus.RUNNING || timerState.status == TimerStatus.PAUSED) {
                ForgeCard(
                    level = GlassLevel.STANDARD,
                    accentColor = Emerald500
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.cardPadding),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.HourglassTop,
                            contentDescription = null,
                            tint = readableEmerald,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = timerState.subject,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (timerState.topic.isNotBlank()) {
                                Text(
                                    text = timerState.topic,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${TimeUtils.formatSecondsToTime(timerState.remainingSeconds)} remaining",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = readableEmerald
                            )
                        }
                    }
                }
            } else {
                ForgeCard(level = GlassLevel.SUBTLE) {
                    Text(
                        text = "Take a breath. What was your original intention?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.cardPadding)
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.sectionGap))

            val activeWork = if (timerState.status == TimerStatus.RUNNING || timerState.status == TimerStatus.PAUSED) {
                timerState.subject
            } else ""

            // Primary CTA with subtle semantic glow
            ForgeButton(
                text = if (activeWork.isNotBlank()) "Focus on $activeWork →" else "Open KoorVaal & Focus →",
                onClick = {
                    val focusIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    context.startActivity(focusIntent)
                },
                style = ForgeButtonStyle.PRIMARY,
                glow = true,
                accentColor = Emerald500,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            ForgeButton(
                text = "Return to Home Screen",
                onClick = onGoHome,
                style = ForgeButtonStyle.SECONDARY,
                leadingIcon = Icons.AutoMirrored.Filled.ArrowBack,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Emergency Bypass trigger (48dp touch target)
            TextButton(
                onClick = { showBypassDialog = true },
                modifier = Modifier.defaultMinSize(minHeight = spacing.minTapTarget)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = readableError
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Emergency 60-second unlock",
                    color = readableError,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (showBypassDialog) {
        HoldToConfirmBypassDialog(
            onDismiss = { showBypassDialog = false },
            onConfirmBypass = {
                showBypassDialog = false
                onEmergencyBypass()
            }
        )
    }
}

/**
 * Hold-to-confirm dialog requiring 3 seconds of continuous pressing to bypass.
 * Ensures emergency access is always available while preventing mindless impulse clicking.
 */
@Composable
fun HoldToConfirmBypassDialog(
    onDismiss: () -> Unit,
    onConfirmBypass: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var isHolding by remember { mutableStateOf(false) }
    val animatedProgress by animateFloatAsState(
        targetValue = holdProgress,
        label = "holdProgress"
    )

    LaunchedEffect(isHolding) {
        if (isHolding) {
            val totalSteps = 30
            for (i in 1..totalSteps) {
                delay(100L) // 30 * 100ms = 3000ms (3s)
                if (!isHolding) {
                    holdProgress = 0f
                    break
                }
                holdProgress = i.toFloat() / totalSteps.toFloat()
            }
            if (isHolding && holdProgress >= 1f) {
                onConfirmBypass()
            }
        } else {
            holdProgress = 0f
        }
    }

    com.focusforge.app.ui.components.ForgeDialogContainer(
        onDismissRequest = onDismiss,
        title = "Emergency Bypass",
        subtitle = "Temporarily unblock apps for 60 seconds (logged in history)",
        accentColor = MaterialTheme.colorScheme.error,
        content = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(
                            if (isHolding) MaterialTheme.colorScheme.errorContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        )
                        .border(
                            1.5.dp,
                            MaterialTheme.colorScheme.error.copy(alpha = if (isHolding) 0.7f else 0.35f),
                            CircleShape
                        )
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    isHolding = true
                                    tryAwaitRelease()
                                    isHolding = false
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.size(120.dp),
                        color = MaterialTheme.colorScheme.error,
                        strokeWidth = 6.dp
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isHolding) "HOLD..." else "PRESS & HOLD",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "3 SEC",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = adaptiveAccentTextColor(MaterialTheme.colorScheme.error, isDark)
                        )
                    }
                }
                ForgeProgress(
                    progress = animatedProgress,
                    accentColor = MaterialTheme.colorScheme.error,
                    height = 6.dp
                )
            }
        },
        actions = {
            ForgeButton(
                text = "Cancel",
                onClick = onDismiss,
                style = ForgeButtonStyle.SECONDARY,
                modifier = Modifier.fillMaxWidth()
            )
        }
    )
}
