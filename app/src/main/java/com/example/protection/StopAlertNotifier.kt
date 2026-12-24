package com.example.protection

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

/**
 * Posts high-priority heads-up notifications telling the user to STOP when video playback,
 * an adult website, or incognito/private browsing is detected.
 */
object StopAlertNotifier {
    private const val CHANNEL_STOP_ALERTS = "lastic_stop_alerts"
    private const val CHANNEL_GATE_ONGOING = "ember_focus_gate"
    private const val NOTIF_ID_STOP_WARNING = 4042
    private const val NOTIF_ID_GATE_ONGOING = 4041

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val stopChannel = NotificationChannel(
                CHANNEL_STOP_ALERTS,
                "Stop & Refocus Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Immediate alerts telling you to stop when a video, adult site, or incognito tab is detected"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 180, 90, 240)
            }
            nm.createNotificationChannel(stopChannel)

            val gateChannel = NotificationChannel(
                CHANNEL_GATE_ONGOING,
                "Focus Gate Controls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Neutral focus and delay gate controls"
            }
            nm.createNotificationChannel(gateChannel)
        }
    }

    fun postStopNotification(
        context: Context,
        isVideoDetected: Boolean,
        isAdultSiteDetected: Boolean,
        isIncognitoDetected: Boolean,
        neutralMode: Boolean,
        streakDays: Long = 0L
    ) {
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val streakWarn = if (streakDays > 0L) {
            val unit = if (streakDays == 1L) "day" else "days"
            "You'll lose $streakDays $unit of hard work! "
        } else {
            ""
        }

        val (title, body) = when {
            neutralMode && isVideoDetected ->
                "STOP — Close This Video Now" to
                    "${streakWarn}Lastic Focus Shield detected video playback. Close the tab now and start a quick reset."
            neutralMode ->
                "STOP — Close This Tab Now" to
                    "${streakWarn}Lastic Focus Shield caught a blocked session. Step away right now and keep your streak!"
            isVideoDetected && (isAdultSiteDetected || isIncognitoDetected) ->
                "STOP Watching Now!" to
                    "${streakWarn}Close this tab immediately — don't throw away your hard work!"
            isVideoDetected ->
                "STOP Watching That Video!" to
                    "${streakWarn}Pause, close the browser right now, and switch into Lastic Urge Mode."
            isAdultSiteDetected ->
                "STOP! Close This Adult Site" to
                    "${streakWarn}Lastic detected an adult site. Close it right now and protect your progress!"
            else ->
                "STOP! Exit Incognito Mode" to
                    "${streakWarn}Private browsing detected. Close incognito now before temptation takes over."
        }

        val urgeIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EmberBlockerAccessibilityService.EXTRA_GATE_ROUTE, "urge_mode")
        }
        val urgePi = PendingIntent.getActivity(
            context,
            201,
            urgeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val closedIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EmberBlockerAccessibilityService.EXTRA_GATE_ROUTE, "check_in")
        }
        val closedPi = PendingIntent.getActivity(
            context,
            202,
            closedIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_STOP_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setVibrate(longArrayOf(0, 180, 90, 240))
            .setContentIntent(urgePi)
            .addAction(0, "Open Urge Mode", urgePi)
            .addAction(0, "I Closed It", closedPi)
            .build()

        try {
            nm.notify(NOTIF_ID_STOP_WARNING, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted yet
        }
    }

    fun postOngoingGateNotification(context: Context, isVideoDetected: Boolean = false) {
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EmberBlockerAccessibilityService.EXTRA_GATE_ROUTE, "lag_mode")
        }
        val pi = PendingIntent.getActivity(
            context,
            101,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = if (isVideoDetected) {
            "Video/private session blocked. Tap to close and recover."
        } else {
            "Private browsing detected. Tap to open gate controls."
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_GATE_ONGOING)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("STOP — Focus Gate Active")
            .setContentText(text)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pi)
            .build()
        try {
            nm.notify(NOTIF_ID_GATE_ONGOING, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted yet
        }
    }

    fun postCheckInAfterCloseNotification(context: Context, streakDays: Long = 0L) {
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EmberBlockerAccessibilityService.EXTRA_GATE_ROUTE, "check_in")
        }
        val pi = PendingIntent.getActivity(
            context,
            203,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = if (streakDays > 0L) {
            "You closed the browser. Tap to log an honest check-in and protect your $streakDays-day streak."
        } else {
            "You closed the browser. Tap to log an honest check-in now."
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_STOP_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Quick Honest Check-In")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try {
            nm.notify(NOTIF_ID_STOP_WARNING, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted yet
        }
    }

    fun cancelOngoingGateNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIF_ID_GATE_ONGOING)
    }
}
