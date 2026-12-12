package com.focusforge.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.focusforge.app.data.model.SessionType
import com.focusforge.app.scheduling.ReminderScheduler
import com.focusforge.app.service.TimerService
import com.focusforge.app.service.TimerStatus
import com.focusforge.app.ui.theme.FocusForgeTheme

class ReminderPopupActivity : ComponentActivity() {

    private var activeMediaPlayer: MediaPlayer? = null
    private var activeRingtone: Ringtone? = null
    private var activeVibrator: Vibrator? = null
    private var activeAudioFocusRequest: AudioFocusRequest? = null

    private data class PopupPayload(
        val kind: String = "Reminder",
        val title: String = "Scheduled Focus",
        val subtitle: String = "",
        val autoStartTimer: Boolean = false,
        val durationMin: Int = 25,
        val sessionType: SessionType = SessionType.DEEP,
        val soundMode: String = "DEFAULT",
        val soundUri: String? = null,
        val customMessage: String = "",
        val isCompletion: Boolean = false
    )

    private var payloadState by mutableStateOf(PopupPayload())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyLockScreenWakeFlags()
        enableEdgeToEdge()

        applyIncomingIntent(intent)

        setContent {
            val payload = payloadState
            val isWakeOrCompletion = payload.isCompletion || payload.kind.contains("Wake", ignoreCase = true)

            FocusForgeTheme {
                val ringtonePicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == Activity.RESULT_OK) {
                        val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
                        }
                        saveCustomSoundUri(this@ReminderPopupActivity, pickedUri?.toString())
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = if (isWakeOrCompletion) Icons.Default.Alarm else Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = payload.kind.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = payload.title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        val resolvedCue = payload.customMessage.ifBlank {
                            com.focusforge.app.util.ReminderMessageFormatter.format(
                                template = com.focusforge.app.util.ReminderMessageFormatter.getReminderTemplate(this@ReminderPopupActivity),
                                userName = com.focusforge.app.util.ReminderMessageFormatter.getSavedUserName(this@ReminderPopupActivity),
                                taskOrBlock = payload.title,
                                activity = payload.subtitle.ifBlank { payload.title },
                                streakDays = com.focusforge.app.util.ReminderMessageFormatter.getSavedStreakDays(this@ReminderPopupActivity)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        val fullText = if (payload.subtitle.isNotBlank() && payload.customMessage.isBlank()) {
                            "$resolvedCue\n${payload.subtitle}"
                        } else {
                            resolvedCue
                        }
                        Text(
                            text = com.focusforge.app.util.ReminderMessageFormatter.styleWithUserName(
                                context = this@ReminderPopupActivity,
                                message = fullText,
                                highlightColor = MaterialTheme.colorScheme.primary
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (payload.autoStartTimer && !isWakeOrCompletion) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Timer auto-started (${payload.durationMin}m)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = androidx.compose.ui.text.buildAnnotatedString {
                                    if (isWakeOrCompletion) {
                                        append("COMPLETION CHECK-IN: ")
                                        pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary))
                                        append("Silence Alarm & Open Schedule")
                                        pop()
                                        append(" to log sleep or completion.")
                                    } else {
                                        append("ACTION: ")
                                        pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary))
                                        append("Tap Start Now")
                                        pop()
                                        append(" to record your start & count toward your ")
                                        pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary))
                                        append("Emerald Streak")
                                        pop()
                                        append(".")
                                    }
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = {
                                stopAlertSoundAndVibration()
                                if (isWakeOrCompletion) {
                                    startActivity(
                                        Intent(this@ReminderPopupActivity, MainActivity::class.java).apply {
                                            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                            putExtra(MainActivity.EXTRA_NAV_DESTINATION, "schedule")
                                        }
                                    )
                                } else {
                                    getSharedPreferences("koorvaal_activity_starts", MODE_PRIVATE)
                                        .edit()
                                        .putLong("last_confirmed_start_title_${payload.title.hashCode()}", System.currentTimeMillis())
                                        .apply()
                                    if (!payload.autoStartTimer && TimerService.timerState.value.status == TimerStatus.IDLE) {
                                        TimerService.startTimer(
                                            context = this@ReminderPopupActivity,
                                            subject = payload.title,
                                            topic = payload.subtitle,
                                            durationSeconds = payload.durationMin * 60,
                                            sessionType = payload.sessionType
                                        )
                                    }
                                    startActivity(
                                        Intent(this@ReminderPopupActivity, MainActivity::class.java).apply {
                                            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                            putExtra(MainActivity.EXTRA_NAV_DESTINATION, "timer")
                                        }
                                    )
                                }
                                finish()
                            },
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = if (isWakeOrCompletion) Icons.Default.Alarm else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                when {
                                    payload.kind.contains("Wake", ignoreCase = true) -> "I'm Awake • Open Schedule"
                                    isWakeOrCompletion -> "Done • Open Schedule"
                                    payload.autoStartTimer -> "Open Timer"
                                    else -> "Start Now"
                                }
                            )
                        }
                        if (!payload.autoStartTimer || isWakeOrCompletion) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    stopAlertSoundAndVibration()
                                    val snoozeAt = System.currentTimeMillis() + 5 * 60_000L
                                    val snoozeCode = ("snooze_${payload.title}_${snoozeAt / 60000}").hashCode()
                                    ReminderScheduler.scheduleAlarm(
                                        context = this@ReminderPopupActivity,
                                        requestCode = snoozeCode,
                                        triggerAtMillis = snoozeAt,
                                        kind = payload.kind,
                                        title = payload.title,
                                        subtitle = payload.subtitle,
                                        autoStartTimer = false,
                                        durationMinutes = payload.durationMin,
                                        sessionType = payload.sessionType,
                                        soundMode = payload.soundMode,
                                        soundUri = payload.soundUri,
                                        notificationOnly = false,
                                        customMessage = payload.customMessage,
                                        isCompletion = payload.isCompletion
                                    )
                                    finish()
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Delay 5m (Remind Again)")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = {
                                stopAlertSoundAndVibration()
                                finish()
                            }
                        ) {
                            Text(
                                text = "Dismiss",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = {
                                stopAlertSoundAndVibration()
                                val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose Reminder Sound")
                                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                                }
                                ringtonePicker.launch(pickerIntent)
                            }
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Choose Reminder Sound")
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        stopAlertSoundAndVibration()
        applyLockScreenWakeFlags()
        applyIncomingIntent(intent)
    }

    private fun applyIncomingIntent(incoming: Intent?) {
        val kind = incoming?.getStringExtra(EXTRA_KIND) ?: "Reminder"
        val title = incoming?.getStringExtra(EXTRA_TITLE) ?: "Scheduled Focus"
        val subtitle = incoming?.getStringExtra(EXTRA_SUBTITLE) ?: ""
        val autoStartTimer = incoming?.getBooleanExtra(EXTRA_AUTO_START_TIMER, false) ?: false
        val durationMin = (incoming?.getIntExtra(EXTRA_DURATION_MINUTES, 25) ?: 25).coerceAtLeast(1)
        val rawType = incoming?.getStringExtra(EXTRA_SESSION_TYPE)
        val sessionType = SessionType.entries.firstOrNull { it.name == rawType } ?: SessionType.DEEP
        val soundMode = incoming?.getStringExtra(EXTRA_SOUND_MODE) ?: "DEFAULT"
        val soundUri = incoming?.getStringExtra(EXTRA_SOUND_URI)
        val customMessage = incoming?.getStringExtra(EXTRA_CUSTOM_MESSAGE).orEmpty().trim()
        val isCompletion = incoming?.getBooleanExtra(EXTRA_IS_COMPLETION, false) ?: false

        payloadState = PopupPayload(
            kind = kind,
            title = title,
            subtitle = subtitle,
            autoStartTimer = autoStartTimer,
            durationMin = durationMin,
            sessionType = sessionType,
            soundMode = soundMode,
            soundUri = soundUri,
            customMessage = customMessage,
            isCompletion = isCompletion
        )

        if (autoStartTimer && !isCompletion && TimerService.timerState.value.status == TimerStatus.IDLE) {
            TimerService.startTimer(
                context = this,
                subject = title,
                topic = subtitle,
                durationSeconds = durationMin * 60,
                sessionType = sessionType
            )
        }
        startAlertSoundAndVibration(soundMode, soundUri)
    }

    @Suppress("DEPRECATION")
    private fun applyLockScreenWakeFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
        )
    }

    private fun startAlertSoundAndVibration(itemSoundMode: String, itemSoundUri: String?) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val applyAll = prefs.getBoolean(KEY_APPLY_TO_ALL, false)
        val effectiveMode = if (applyAll || itemSoundMode == "DEFAULT") {
            prefs.getString(KEY_GLOBAL_SOUND_MODE, itemSoundMode) ?: itemSoundMode
        } else {
            itemSoundMode
        }
        val effectiveUriStr = when {
            effectiveMode == "CUSTOM" && !itemSoundUri.isNullOrBlank() && !applyAll -> itemSoundUri
            effectiveMode == "CUSTOM" -> prefs.getString(KEY_CUSTOM_SOUND_URI, itemSoundUri)
            else -> null
        }

        if (effectiveMode != "VIBRATION") {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val alarmAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioManager != null) {
                runCatching {
                    val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                        .setAudioAttributes(alarmAttrs)
                        .setWillPauseWhenDucked(true)
                        .build()
                    activeAudioFocusRequest = req
                    audioManager.requestAudioFocus(req)
                }
            }

            try {
                val soundUri = if (effectiveMode == "CUSTOM" && !effectiveUriStr.isNullOrBlank()) {
                    Uri.parse(effectiveUriStr)
                } else {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                }
                if (soundUri != null) {
                    var startedPlayer = false
                    runCatching {
                        val mp = MediaPlayer().apply {
                            setAudioAttributes(alarmAttrs)
                            setDataSource(this@ReminderPopupActivity, soundUri)
                            isLooping = true
                            setVolume(1.0f, 1.0f)
                            prepare()
                            start()
                        }
                        activeMediaPlayer = mp
                        startedPlayer = true
                    }
                    if (!startedPlayer) {
                        activeRingtone = RingtoneManager.getRingtone(this, soundUri)?.apply {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                isLooping = true
                            }
                            audioAttributes = alarmAttrs
                            play()
                        }
                    }
                }
            } catch (_: Exception) {
                // Fall back to vibration if sound playback is unavailable
            }
        }

        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            activeVibrator = vibrator
            val pattern = longArrayOf(0L, 500L, 300L, 500L, 300L)
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } catch (_: Exception) {
        }
    }

    private fun stopAlertSoundAndVibration() {
        runCatching {
            activeMediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
            activeMediaPlayer = null
        }
        runCatching {
            activeRingtone?.stop()
            activeRingtone = null
        }
        runCatching {
            activeVibrator?.cancel()
            activeVibrator = null
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            activeAudioFocusRequest?.let { req ->
                val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                runCatching { audioManager?.abandonAudioFocusRequest(req) }
            }
            activeAudioFocusRequest = null
        }
    }

    override fun onDestroy() {
        stopAlertSoundAndVibration()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_KIND = "extra_kind"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SUBTITLE = "extra_subtitle"
        const val EXTRA_AUTO_START_TIMER = "extra_auto_start_timer"
        const val EXTRA_DURATION_MINUTES = "extra_duration_minutes"
        const val EXTRA_SESSION_TYPE = "extra_session_type"
        const val EXTRA_SOUND_MODE = "extra_sound_mode"
        const val EXTRA_SOUND_URI = "extra_sound_uri"
        const val EXTRA_CUSTOM_MESSAGE = "extra_custom_message"
        const val EXTRA_IS_COMPLETION = "extra_is_completion"

        private const val PREFS_NAME = "focusforge_reminder_prefs"
        private const val KEY_CUSTOM_SOUND_URI = "custom_sound_uri"
        private const val KEY_GLOBAL_SOUND_MODE = "global_sound_mode"
        private const val KEY_APPLY_TO_ALL = "apply_sound_to_all"

        fun saveCustomSoundUri(context: Context, uriString: String?) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CUSTOM_SOUND_URI, uriString)
                .apply()
        }

        fun saveGlobalSoundPreference(context: Context, mode: String, uriString: String?, applyToAll: Boolean) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_GLOBAL_SOUND_MODE, mode)
                .putString(KEY_CUSTOM_SOUND_URI, uriString)
                .putBoolean(KEY_APPLY_TO_ALL, applyToAll)
                .apply()
        }

        fun playCompletionAlert(context: Context) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val mode = prefs.getString(KEY_GLOBAL_SOUND_MODE, "DEFAULT") ?: "DEFAULT"
            val customUri = prefs.getString(KEY_CUSTOM_SOUND_URI, null)
            if (mode != "VIBRATION") {
                val alarmAttrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                var focusReq: AudioFocusRequest? = null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && am != null) {
                    runCatching {
                        focusReq = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                            .setAudioAttributes(alarmAttrs)
                            .build()
                        focusReq?.let { am.requestAudioFocus(it) }
                    }
                }
                try {
                    val uri = if (mode == "CUSTOM" && !customUri.isNullOrBlank()) {
                        Uri.parse(customUri)
                    } else {
                        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    }
                    if (uri != null) {
                        RingtoneManager.getRingtone(context, uri)?.apply {
                            audioAttributes = alarmAttrs
                            play()
                        }
                    }
                } catch (_: Exception) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        focusReq?.let { runCatching { am?.abandonAudioFocusRequest(it) } }
                    }
                }
            }
            try {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(VibratorManager::class.java)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                vibrator?.vibrate(VibrationEffect.createOneShot(450L, VibrationEffect.DEFAULT_AMPLITUDE))
            } catch (_: Exception) {}
        }
    }
}
