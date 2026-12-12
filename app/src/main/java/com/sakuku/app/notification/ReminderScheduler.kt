package com.sakuku.app.notification

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.sakuku.app.data.local.ScheduleEntity
import com.sakuku.app.data.local.ScheduleStatus
import com.sakuku.app.domain.ScheduleCalculator

object ReminderScheduler {

    fun scheduleReminder(context: Context, schedule: ScheduleEntity) {
        cancelReminder(context, schedule.id)
        if (schedule.status != ScheduleStatus.UPCOMING) return
        if (!schedule.dynamicIslandEnabled || schedule.reminderMinutesBefore < 0) return

        val triggerAt = ScheduleCalculator.scheduleReminderMillis(schedule) ?: return
        val now = System.currentTimeMillis()
        if (triggerAt <= now - 60_000L) return

        val startMillis = ScheduleCalculator.scheduleStartMillis(schedule)
        val subtitle = buildString {
            append(ScheduleCalculator.formatTimeRange(schedule.startMinute, schedule.endMinute))
            if (schedule.location.isNotBlank()) {
                append(" · ")
                append(schedule.location)
            }
        }

        scheduleExactOrFallback(
            context = context,
            requestCode = requestCodeFor(schedule.id),
            triggerAtMillis = triggerAt.coerceAtLeast(now + 2_000L),
            scheduleId = schedule.id,
            title = schedule.title,
            subtitle = subtitle,
            targetMillis = startMillis
        )
    }

    fun scheduleSnooze(
        context: Context,
        scheduleId: String,
        title: String,
        subtitle: String,
        delayMinutes: Int = 10
    ) {
        val triggerAt = System.currentTimeMillis() + delayMinutes * 60_000L
        scheduleExactOrFallback(
            context = context,
            requestCode = requestCodeFor("${scheduleId}_snooze"),
            triggerAtMillis = triggerAt,
            scheduleId = scheduleId,
            title = title,
            subtitle = "$subtitle · Tunda $delayMinutes menit",
            targetMillis = triggerAt
        )
    }

    fun cancelReminder(context: Context, scheduleId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = DynamicIslandNotifier.ACTION_SCHEDULE_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCodeFor(scheduleId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun scheduleExactOrFallback(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        scheduleId: String,
        title: String,
        subtitle: String,
        targetMillis: Long
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = DynamicIslandNotifier.ACTION_SCHEDULE_REMINDER
            putExtra(DynamicIslandNotifier.EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(DynamicIslandNotifier.EXTRA_TITLE, title)
            putExtra(DynamicIslandNotifier.EXTRA_SUBTITLE, subtitle)
            putExtra(DynamicIslandNotifier.EXTRA_TARGET_MILLIS, targetMillis)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        runCatching {
            if (canUseExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }
    }

    private fun requestCodeFor(key: String): Int = 4000 + (key.hashCode() and 0x7FFF) % 5000
}
