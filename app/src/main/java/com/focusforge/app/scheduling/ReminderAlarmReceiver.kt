package com.focusforge.app.scheduling

import android.app.ActivityOptions
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.focusforge.app.FocusForgeApp
import com.focusforge.app.R
import com.focusforge.app.ReminderPopupActivity
import com.focusforge.app.util.NotificationIconHelper
import com.focusforge.app.util.ReminderMessageFormatter

/**
 * Reliable full-screen reminder and wake-up alarm launcher.
 * - Reschedules repeating alarms immediately
 * - Acquires a wake-lock to wake locked screens
 * - Posts a public-visibility CATEGORY_ALARM full-screen notification
 * - Launches ReminderPopupActivity directly over full-screen apps when overlay permission is granted
 */
class ReminderAlarmReceiver : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.scheduleNextRecurringOccurrenceIfNeeded(context, intent)

        val kind = intent.getStringExtra(ReminderPopupActivity.EXTRA_KIND) ?: "Reminder"
        val title = intent.getStringExtra(ReminderPopupActivity.EXTRA_TITLE) ?: "KoorVaal"
        val subtitle = intent.getStringExtra(ReminderPopupActivity.EXTRA_SUBTITLE) ?: ""
        val customMessage = intent.getStringExtra(ReminderPopupActivity.EXTRA_CUSTOM_MESSAGE).orEmpty().trim()
        val reqCodeExtra = intent.getIntExtra(ReminderScheduler.EXTRA_REQUEST_CODE, -1)

        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = try {
            pm?.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "KoorVaal:ReminderWake"
            )?.apply { acquire(15_000L) }
        } catch (_: Exception) {
            null
        }

        try {
            val popupIntent = Intent(context, ReminderPopupActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION
                putExtras(intent)
            }

            val reqCode = if (reqCodeExtra > 0) reqCodeExtra else (title.hashCode() and 0x7FFF) + 9000
            val fullScreenPi = PendingIntent.getActivity(
                context,
                reqCode,
                popupIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val dynamicMessage = customMessage.ifBlank {
                ReminderMessageFormatter.format(
                    template = ReminderMessageFormatter.getReminderTemplate(context),
                    userName = ReminderMessageFormatter.getSavedUserName(context),
                    taskOrBlock = title,
                    activity = subtitle.ifBlank { title },
                    streakDays = ReminderMessageFormatter.getSavedStreakDays(context)
                )
            }

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val notif = NotificationCompat.Builder(context, FocusForgeApp.FULLSCREEN_ALARM_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setLargeIcon(NotificationIconHelper.launcherBitmap(context))
                .setColor(0xFF10B981.toInt())
                .setContentTitle("$kind: $title")
                .setContentText(dynamicMessage)
                .setStyle(NotificationCompat.BigTextStyle().bigText(dynamicMessage))
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setFullScreenIntent(fullScreenPi, true)
                .setAutoCancel(true)
                .build()
            nm?.notify(reqCode, notif)

            val hasOverlay = Settings.canDrawOverlays(context)
            if (hasOverlay) {
                // Directly open over any full-screen platform / video / game currently in foreground
                var opened = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    runCatching {
                        val opts = ActivityOptions.makeBasic()
                            .setPendingIntentBackgroundActivityStartMode(
                                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                            )
                        fullScreenPi.send(context, 0, null, null, null, null, opts.toBundle())
                        opened = true
                    }
                }
                if (!opened) {
                    runCatching { context.startActivity(popupIntent) }
                }
            } else {
                // Without overlay permission, attempt background launch if allowed & play audible alarm focus cue when screen is interactive
                if (pm?.isInteractive == true) {
                    ReminderPopupActivity.playCompletionAlert(context)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    runCatching {
                        val opts = ActivityOptions.makeBasic()
                            .setPendingIntentBackgroundActivityStartMode(
                                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                            )
                        fullScreenPi.send(context, 0, null, null, null, null, opts.toBundle())
                    }
                }
                runCatching { context.startActivity(popupIntent) }
            }
        } finally {
            try {
                if (wakeLock?.isHeld == true) wakeLock.release()
            } catch (_: Exception) {}
        }
    }
}
