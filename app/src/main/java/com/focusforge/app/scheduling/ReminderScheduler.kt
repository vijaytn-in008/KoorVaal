package com.focusforge.app.scheduling

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.focusforge.app.ReminderPopupActivity
import com.focusforge.app.data.model.SessionType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

data class ReminderAccessStatus(
    val notificationsEnabled: Boolean,
    val canDrawOverlays: Boolean,
    val canUseFullScreenIntent: Boolean,
    val isIgnoringBatteryOptimization: Boolean
) {
    val allGranted: Boolean
        get() = notificationsEnabled && canDrawOverlays && canUseFullScreenIntent && isIgnoringBatteryOptimization
}

/**
 * Schedules full-screen reminder and wake-up alarms for Tasks, Time Blocks, and Activities.
 * Uses AlarmManager.setAlarmClock with explicit recurring rescheduling and lock-screen / overlay checks.
 */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun scheduleReminder(
        requestCode: Int,
        triggerAtMillis: Long,
        kind: String,
        title: String,
        subtitle: String,
        autoStartTimer: Boolean = false,
        durationMinutes: Int = 25,
        sessionType: SessionType = SessionType.DEEP,
        soundMode: String = "DEFAULT",
        soundUri: String? = null,
        notificationOnly: Boolean = false,
        customMessage: String = "",
        isCompletion: Boolean = false,
        repeatDaysCsv: String = "",
        minuteOfDay: Int = -1
    ) {
        if (triggerAtMillis <= System.currentTimeMillis()) return
        persistPendingReminder(
            context = context,
            requestCode = requestCode,
            triggerAtMillis = triggerAtMillis,
            kind = kind,
            title = title,
            subtitle = subtitle,
            autoStartTimer = autoStartTimer,
            durationMinutes = durationMinutes,
            sessionType = sessionType.name,
            soundMode = soundMode,
            soundUri = soundUri,
            notificationOnly = notificationOnly,
            customMessage = customMessage,
            isCompletion = isCompletion,
            repeatDaysCsv = repeatDaysCsv,
            minuteOfDay = minuteOfDay
        )
        scheduleAlarm(
            context = context,
            requestCode = requestCode,
            triggerAtMillis = triggerAtMillis,
            kind = kind,
            title = title,
            subtitle = subtitle,
            autoStartTimer = autoStartTimer,
            durationMinutes = durationMinutes,
            sessionType = sessionType,
            soundMode = soundMode,
            soundUri = soundUri,
            notificationOnly = notificationOnly,
            customMessage = customMessage,
            isCompletion = isCompletion,
            repeatDaysCsv = repeatDaysCsv,
            minuteOfDay = minuteOfDay
        )
    }

    fun cancelReminder(requestCode: Int) {
        Companion.cancelReminder(context, requestCode)
    }

    companion object {
        private const val PREFS_NAME = "koorvaal_pending_reminders"
        private const val KEY_JSON = "pending_json"

        const val EXTRA_REPEAT_DAYS_CSV = "extra_repeat_days_csv"
        const val EXTRA_REQUEST_CODE = "extra_request_code"
        const val EXTRA_MINUTE_OF_DAY = "extra_minute_of_day"

        fun checkAccess(context: Context): ReminderAccessStatus {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val fsi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                nm?.canUseFullScreenIntent() ?: true
            } else {
                true
            }
            return ReminderAccessStatus(
                notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled(),
                canDrawOverlays = Settings.canDrawOverlays(context),
                canUseFullScreenIntent = fsi,
                isIgnoringBatteryOptimization = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
            )
        }

        fun openOverlayPermissionSettings(context: Context) {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }

        fun openFullScreenIntentSettings(context: Context) {
            runCatching {
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    Intent(
                        Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        Uri.parse("package:${context.packageName}")
                    )
                } else {
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    }
                }
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }
        }

        fun openBatteryOptimizationSettings(context: Context) {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }

        fun triggerTestAlarmNow(context: Context, title: String = "Test Wake-Up & Reminder", isCompletion: Boolean = true) {
            val triggerAt = System.currentTimeMillis() + 3_000L
            scheduleAlarm(
                context = context,
                requestCode = 99991,
                triggerAtMillis = triggerAt,
                kind = if (isCompletion) "Wake-Up Alarm" else "Reminder",
                title = title,
                subtitle = "Testing full-screen overlay & speaker audio focus",
                autoStartTimer = false,
                durationMinutes = 15,
                sessionType = SessionType.DEEP,
                soundMode = "DEFAULT",
                soundUri = null,
                notificationOnly = false,
                customMessage = "Full-screen alarm is working reliably over lock screen and media apps.",
                isCompletion = isCompletion,
                repeatDaysCsv = "",
                minuteOfDay = -1
            )
        }

        fun cancelReminder(context: Context, requestCode: Int) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            listOf(ReminderAlarmReceiver::class.java, ReminderNotificationReceiver::class.java).forEach { cls ->
                val intent = Intent(context, cls)
                val pi = PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    intent,
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                )
                if (pi != null) {
                    am?.cancel(pi)
                    pi.cancel()
                }
            }
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val arr = try {
                org.json.JSONArray(prefs.getString(KEY_JSON, "[]") ?: "[]")
            } catch (_: Exception) {
                org.json.JSONArray()
            }
            val filtered = org.json.JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optInt("requestCode") != requestCode) {
                    filtered.put(obj)
                }
            }
            prefs.edit().putString(KEY_JSON, filtered.toString()).apply()
        }

        fun scheduleNextRecurringOccurrenceIfNeeded(context: Context, intent: Intent) {
            val daysCsv = intent.getStringExtra(EXTRA_REPEAT_DAYS_CSV)?.trim().orEmpty()
            val minuteOfDay = intent.getIntExtra(EXTRA_MINUTE_OF_DAY, -1)
            val reqCode = intent.getIntExtra(EXTRA_REQUEST_CODE, -1)
            if (daysCsv.isBlank() || minuteOfDay !in 0..1439 || reqCode <= 0) return

            val daySet = daysCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.toSet()
            if (daySet.isEmpty()) return

            val now = System.currentTimeMillis() + 60_000L // strictly future
            val cal = Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
                set(Calendar.MINUTE, minuteOfDay % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            var nextMillis: Long? = null
            for (offset in 0..7) {
                val checkCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
                val iso = OccurrenceEngine.calendarDayToIso(checkCal.get(Calendar.DAY_OF_WEEK))
                if (iso in daySet && checkCal.timeInMillis > now) {
                    nextMillis = checkCal.timeInMillis
                    break
                }
            }
            val triggerAt = nextMillis ?: return

            val kind = intent.getStringExtra(ReminderPopupActivity.EXTRA_KIND) ?: "Reminder"
            val title = intent.getStringExtra(ReminderPopupActivity.EXTRA_TITLE) ?: "KoorVaal"
            val subtitle = intent.getStringExtra(ReminderPopupActivity.EXTRA_SUBTITLE) ?: ""
            val autoStart = intent.getBooleanExtra(ReminderPopupActivity.EXTRA_AUTO_START_TIMER, false)
            val durationMin = intent.getIntExtra(ReminderPopupActivity.EXTRA_DURATION_MINUTES, 25).coerceAtLeast(1)
            val sTypeStr = intent.getStringExtra(ReminderPopupActivity.EXTRA_SESSION_TYPE)
            val sType = SessionType.entries.firstOrNull { it.name == sTypeStr } ?: SessionType.DEEP
            val soundMode = intent.getStringExtra(ReminderPopupActivity.EXTRA_SOUND_MODE) ?: "DEFAULT"
            val soundUri = intent.getStringExtra(ReminderPopupActivity.EXTRA_SOUND_URI)
            val customMsg = intent.getStringExtra(ReminderPopupActivity.EXTRA_CUSTOM_MESSAGE) ?: ""
            val isCompletion = intent.getBooleanExtra(ReminderPopupActivity.EXTRA_IS_COMPLETION, false)
            val notificationOnly = intent.getComponent()?.className == ReminderNotificationReceiver::class.java.name

            persistPendingReminder(
                context = context,
                requestCode = reqCode,
                triggerAtMillis = triggerAt,
                kind = kind,
                title = title,
                subtitle = subtitle,
                autoStartTimer = autoStart,
                durationMinutes = durationMin,
                sessionType = sType.name,
                soundMode = soundMode,
                soundUri = soundUri,
                notificationOnly = notificationOnly,
                customMessage = customMsg,
                isCompletion = isCompletion,
                repeatDaysCsv = daysCsv,
                minuteOfDay = minuteOfDay
            )
            scheduleAlarm(
                context = context,
                requestCode = reqCode,
                triggerAtMillis = triggerAt,
                kind = kind,
                title = title,
                subtitle = subtitle,
                autoStartTimer = autoStart,
                durationMinutes = durationMin,
                sessionType = sType,
                soundMode = soundMode,
                soundUri = soundUri,
                notificationOnly = notificationOnly,
                customMessage = customMsg,
                isCompletion = isCompletion,
                repeatDaysCsv = daysCsv,
                minuteOfDay = minuteOfDay
            )
        }

        fun scheduleAlarm(
            context: Context,
            requestCode: Int,
            triggerAtMillis: Long,
            kind: String,
            title: String,
            subtitle: String,
            autoStartTimer: Boolean,
            durationMinutes: Int,
            sessionType: SessionType,
            soundMode: String,
            soundUri: String?,
            notificationOnly: Boolean,
            customMessage: String = "",
            isCompletion: Boolean = false,
            repeatDaysCsv: String = "",
            minuteOfDay: Int = -1
        ) {
            if (triggerAtMillis <= System.currentTimeMillis()) return
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val targetClass = if (notificationOnly) {
                ReminderNotificationReceiver::class.java
            } else {
                ReminderAlarmReceiver::class.java
            }
            val intent = Intent(context, targetClass).apply {
                putExtra(ReminderPopupActivity.EXTRA_KIND, kind)
                putExtra(ReminderPopupActivity.EXTRA_TITLE, title)
                putExtra(ReminderPopupActivity.EXTRA_SUBTITLE, subtitle)
                putExtra(ReminderPopupActivity.EXTRA_AUTO_START_TIMER, autoStartTimer)
                putExtra(ReminderPopupActivity.EXTRA_DURATION_MINUTES, durationMinutes.coerceAtLeast(1))
                putExtra(ReminderPopupActivity.EXTRA_SESSION_TYPE, sessionType.name)
                putExtra(ReminderPopupActivity.EXTRA_SOUND_MODE, soundMode)
                putExtra(ReminderPopupActivity.EXTRA_SOUND_URI, soundUri)
                putExtra(ReminderPopupActivity.EXTRA_CUSTOM_MESSAGE, customMessage)
                putExtra(ReminderPopupActivity.EXTRA_IS_COMPLETION, isCompletion)
                putExtra(EXTRA_REPEAT_DAYS_CSV, repeatDaysCsv)
                putExtra(EXTRA_REQUEST_CODE, requestCode)
                putExtra(EXTRA_MINUTE_OF_DAY, minuteOfDay)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                val showIntent = if (!notificationOnly) {
                    Intent(context, ReminderPopupActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NO_USER_ACTION
                        putExtras(intent)
                    }
                } else {
                    Intent(context, com.focusforge.app.MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                }
                val showPi = PendingIntent.getActivity(
                    context,
                    requestCode + 50000,
                    showIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAtMillis, showPi), pi)
            } catch (_: SecurityException) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }

        fun persistPendingReminder(
            context: Context,
            requestCode: Int,
            triggerAtMillis: Long,
            kind: String,
            title: String,
            subtitle: String,
            autoStartTimer: Boolean,
            durationMinutes: Int,
            sessionType: String,
            soundMode: String,
            soundUri: String?,
            notificationOnly: Boolean,
            customMessage: String = "",
            isCompletion: Boolean = false,
            repeatDaysCsv: String = "",
            minuteOfDay: Int = -1
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val arr = try {
                org.json.JSONArray(prefs.getString(KEY_JSON, "[]") ?: "[]")
            } catch (_: Exception) {
                org.json.JSONArray()
            }
            val filtered = org.json.JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optInt("requestCode") != requestCode && obj.optLong("triggerAtMillis") > now) {
                    filtered.put(obj)
                }
            }
            filtered.put(
                org.json.JSONObject().apply {
                    put("requestCode", requestCode)
                    put("triggerAtMillis", triggerAtMillis)
                    put("kind", kind)
                    put("title", title)
                    put("subtitle", subtitle)
                    put("autoStartTimer", autoStartTimer)
                    put("durationMinutes", durationMinutes)
                    put("sessionType", sessionType)
                    put("soundMode", soundMode)
                    put("soundUri", soundUri ?: "")
                    put("notificationOnly", notificationOnly)
                    put("customMessage", customMessage)
                    put("isCompletion", isCompletion)
                    put("repeatDaysCsv", repeatDaysCsv)
                    put("minuteOfDay", minuteOfDay)
                }
            )
            prefs.edit().putString(KEY_JSON, filtered.toString()).apply()
        }

        fun rescheduleAllPendingAfterBoot(context: Context) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val arr = try {
                org.json.JSONArray(prefs.getString(KEY_JSON, "[]") ?: "[]")
            } catch (_: Exception) {
                org.json.JSONArray()
            }
            val kept = org.json.JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val triggerAt = obj.optLong("triggerAtMillis")
                if (triggerAt > now) {
                    kept.put(obj)
                    val sType = SessionType.entries.firstOrNull { it.name == obj.optString("sessionType") } ?: SessionType.DEEP
                    scheduleAlarm(
                        context = context,
                        requestCode = obj.optInt("requestCode"),
                        triggerAtMillis = triggerAt,
                        kind = obj.optString("kind", "Reminder"),
                        title = obj.optString("title", "KoorVaal"),
                        subtitle = obj.optString("subtitle", ""),
                        autoStartTimer = obj.optBoolean("autoStartTimer", false),
                        durationMinutes = obj.optInt("durationMinutes", 25),
                        sessionType = sType,
                        soundMode = obj.optString("soundMode", "DEFAULT"),
                        soundUri = obj.optString("soundUri", "").takeIf { it.isNotBlank() },
                        notificationOnly = obj.optBoolean("notificationOnly", false),
                        customMessage = obj.optString("customMessage", ""),
                        isCompletion = obj.optBoolean("isCompletion", false),
                        repeatDaysCsv = obj.optString("repeatDaysCsv", ""),
                        minuteOfDay = obj.optInt("minuteOfDay", -1)
                    )
                }
            }
            prefs.edit().putString(KEY_JSON, kept.toString()).apply()
        }
    }
}
