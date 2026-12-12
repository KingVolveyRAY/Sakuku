package com.sakuku.app.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sakuku.app.MainActivity
import com.sakuku.app.R
import com.sakuku.app.data.local.ScheduleCategory
import com.sakuku.app.data.local.ScheduleEntity
import com.sakuku.app.domain.MoneyFormatter
import com.sakuku.app.domain.ScheduleCalculator
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

object DynamicIslandPayloadBuilder {
    private val compactJson = Json { encodeDefaults = true }

    /**
     * Builds the Xiaomi HyperOS Focus Notification / Super Island JSON payload
     * attached under notification extras key `miui.focus.param`.
     * Works natively on whitelisted HyperOS 2/3 apps and with HyperBridge on POCO / Xiaomi flagships.
     */
    fun buildHyperOsFocusParamJson(
        title: String,
        subtitle: String,
        shortChip: String,
        targetMillis: Long,
        progressPercent: Int = 35,
        accentHex: String = "#10B981"
    ): String {
        val safeTitle = title.trim().take(36).ifEmpty { "Pengingat SakuKu" }
        val safeSub = subtitle.trim().take(60)
        val safeChip = shortChip.trim().take(8).ifEmpty { "Aktif" }
        val clampedProgress = progressPercent.coerceIn(0, 100)

        val root = buildJsonObject {
            put("protocol", 1)
            put("ticker", safeTitle)
            put("enableFloat", true)
            put("updatable", true)
            putJsonObject("param_v2") {
                put("business", "sakuku_schedule")
                put("ticker", safeTitle)
                put("enableFloat", true)
                put("updatable", true)
                putJsonObject("baseInfo") {
                    put("type", 2)
                    put("title", safeTitle)
                    put("content", safeSub)
                    put("subTitle", "SakuKu")
                    put("colorTitle", "#F8FAFC")
                    put("colorContent", "#CBD5E1")
                }
                putJsonObject("progressInfo") {
                    put("progress", clampedProgress)
                    put("colorProgress", accentHex)
                    put("colorProgressEnd", "#38BDF8")
                }
                putJsonObject("param_island") {
                    put("islandProperty", 1)
                    put("highlightColor", accentHex)
                    putJsonObject("bigIslandArea") {
                        putJsonObject("imageTextInfoLeft") {
                            put("type", 1)
                            putJsonObject("textInfo") {
                                put("title", safeTitle.take(18))
                                put("content", safeSub.take(26))
                            }
                        }
                        putJsonObject("textInfoRight") {
                            put("title", safeChip)
                            put("content", "SakuKu")
                            put("narrowFont", true)
                        }
                    }
                    putJsonObject("smallIslandArea") {
                        putJsonObject("combinePicInfo") {
                            put("title", safeChip)
                        }
                    }
                }
                putJsonObject("timerInfo") {
                    put("timerType", if (targetMillis > System.currentTimeMillis()) -1 else 1)
                    put("timerWhen", targetMillis)
                    put("timerSystemCurrent", System.currentTimeMillis())
                }
            }
        }
        return compactJson.encodeToString(root)
    }
}

object DynamicIslandNotifier {
    const val CHANNEL_ISLAND = "sakuku_dynamic_island_live"
    const val ACTION_SCHEDULE_REMINDER = "com.sakuku.app.ACTION_SCHEDULE_REMINDER"
    const val ACTION_MARK_DONE = "com.sakuku.app.ACTION_MARK_DONE"
    const val ACTION_SNOOZE_10M = "com.sakuku.app.ACTION_SNOOZE_10M"
    const val ACTION_DISMISS_ISLAND = "com.sakuku.app.ACTION_DISMISS_ISLAND"
    const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_SUBTITLE = "extra_subtitle"
    const val EXTRA_TARGET_MILLIS = "extra_target_millis"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    private const val LIVE_ISLAND_NOTIFICATION_ID = 2001

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ISLAND) == null) {
            val channel = NotificationChannel(
                CHANNEL_ISLAND,
                "Pengingat & Dynamic Island",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi jadwal kerja, tagihan rutin, dan live pill Dynamic Island / HyperOS Super Island."
                enableVibration(true)
                setShowBadge(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isXiaomiOrPocoDevice(): Boolean {
        val brand = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
        return brand.contains("xiaomi") || brand.contains("poco") || brand.contains("redmi")
    }

    fun showScheduleIsland(
        context: Context,
        schedule: ScheduleEntity,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val startMillis = ScheduleCalculator.scheduleStartMillis(schedule)
        val timeRange = ScheduleCalculator.formatTimeRange(schedule.startMinute, schedule.endMinute)
        val subtitleParts = mutableListOf<String>()
        subtitleParts += timeRange
        if (schedule.location.isNotBlank()) subtitleParts += schedule.location
        if (schedule.amount != null && schedule.amount > 0L) {
            subtitleParts += MoneyFormatter.formatRupiah(schedule.amount)
        }
        val subtitle = subtitleParts.joinToString(" · ")
        val chip = ScheduleCalculator.computeCountdownChipText(startMillis, nowMillis)
        val accentHex = when (schedule.category) {
            ScheduleCategory.WORK -> "#38BDF8"
            ScheduleCategory.MEETING -> "#818CF8"
            ScheduleCategory.BILL -> "#F59E0B"
            ScheduleCategory.PERSONAL -> "#10B981"
        }
        return showLiveIslandNotification(
            context = context,
            scheduleId = schedule.id,
            title = schedule.title,
            subtitle = subtitle,
            shortChip = chip,
            targetMillis = startMillis,
            progressPercent = if (startMillis <= nowMillis) 70 else 25,
            accentHex = accentHex,
            notificationId = notificationIdFor(schedule.id)
        )
    }

    fun showDemoIslandTest(context: Context): Boolean {
        val now = System.currentTimeMillis()
        val targetMillis = now + 15 * 60_000L
        return showLiveIslandNotification(
            context = context,
            scheduleId = "demo_island",
            title = "Pengingat Jadwal SakuKu",
            subtitle = "Tes Live Update & Super Island · 15 menit lagi",
            shortChip = "15m",
            targetMillis = targetMillis,
            progressPercent = 40,
            accentHex = "#10B981",
            notificationId = LIVE_ISLAND_NOTIFICATION_ID
        )
    }

    @SuppressLint("MissingPermission")
    fun showLiveIslandNotification(
        context: Context,
        scheduleId: String,
        title: String,
        subtitle: String,
        shortChip: String,
        targetMillis: Long,
        progressPercent: Int,
        accentHex: String = "#10B981",
        notificationId: Int = LIVE_ISLAND_NOTIFICATION_ID
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) {
            return false
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_MARK_DONE
            putExtra(EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val donePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 10_000,
            doneIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_SNOOZE_10M
            putExtra(EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_SUBTITLE, subtitle)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 20_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_DISMISS_ISLAND
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 30_000,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val focusJson = DynamicIslandPayloadBuilder.buildHyperOsFocusParamJson(
            title = title,
            subtitle = subtitle,
            shortChip = shortChip,
            targetMillis = targetMillis,
            progressPercent = progressPercent,
            accentHex = accentHex
        )

        val hyperOsExtras = Bundle().apply {
            putString("miui.focus.param", focusJson)
            putBoolean("miui.focus.ticker", true)
        }

        val now = System.currentTimeMillis()
        val isCountdown = targetMillis > now

        val notification: Notification = if (Build.VERSION.SDK_INT >= 36) {
            val progressStyle = Notification.ProgressStyle()
                .setProgress(progressPercent.coerceIn(0, 100))

            Notification.Builder(context, CHANNEL_ISLAND)
                .setSmallIcon(R.drawable.ic_stat_sakuku)
                .setContentTitle(title)
                .setContentText(subtitle)
                .setContentIntent(contentPendingIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(true)
                .setWhen(targetMillis)
                .setUsesChronometer(true)
                .setChronometerCountDown(isCountdown)
                .setCategory(Notification.CATEGORY_EVENT)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setStyle(progressStyle)
                .setShortCriticalText(shortChip.take(7))
                .addExtras(hyperOsExtras)
                .addAction(
                    Notification.Action.Builder(null, "Selesai", donePendingIntent).build()
                )
                .addAction(
                    Notification.Action.Builder(null, "+10 mnt", snoozePendingIntent).build()
                )
                .addAction(
                    Notification.Action.Builder(null, "Tutup", dismissPendingIntent).build()
                )
                .apply {
                    // Android 16 Live Update promotion request
                    runCatching {
                        val method = this::class.java.getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
                        method.invoke(this, true)
                    }
                }
                .build()
        } else {
            NotificationCompat.Builder(context, CHANNEL_ISLAND)
                .setSmallIcon(R.drawable.ic_stat_sakuku)
                .setContentTitle(title)
                .setContentText(subtitle)
                .setContentIntent(contentPendingIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(true)
                .setWhen(targetMillis)
                .setUsesChronometer(true)
                .setChronometerCountDown(isCountdown)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_EVENT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setProgress(100, progressPercent.coerceIn(0, 100), false)
                .addExtras(hyperOsExtras)
                .addAction(0, "Selesai", donePendingIntent)
                .addAction(0, "+10 mnt", snoozePendingIntent)
                .addAction(0, "Tutup", dismissPendingIntent)
                .build()
        }

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        }.getOrDefault(false)
    }

    fun dismiss(context: Context, notificationId: Int = LIVE_ISLAND_NOTIFICATION_ID) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    fun dismissForSchedule(context: Context, scheduleId: String) {
        NotificationManagerCompat.from(context).cancel(notificationIdFor(scheduleId))
    }

    fun notificationIdFor(scheduleId: String): Int {
        return 2100 + (scheduleId.hashCode() and 0x7FFF) % 5000
    }
}
