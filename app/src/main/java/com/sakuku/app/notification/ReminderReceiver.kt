package com.sakuku.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sakuku.app.data.local.SakuKuDatabase
import com.sakuku.app.data.local.ScheduleStatus
import com.sakuku.app.domain.ScheduleCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val scheduleId = intent.getStringExtra(DynamicIslandNotifier.EXTRA_SCHEDULE_ID) ?: ""
        val notifId = intent.getIntExtra(
            DynamicIslandNotifier.EXTRA_NOTIFICATION_ID,
            DynamicIslandNotifier.notificationIdFor(scheduleId.ifBlank { "default" })
        )

        when (action) {
            DynamicIslandNotifier.ACTION_SCHEDULE_REMINDER -> {
                val title = intent.getStringExtra(DynamicIslandNotifier.EXTRA_TITLE) ?: "Pengingat Jadwal SakuKu"
                val subtitle = intent.getStringExtra(DynamicIslandNotifier.EXTRA_SUBTITLE) ?: "Jadwal Anda segera dimulai"
                val targetMillis = intent.getLongExtra(
                    DynamicIslandNotifier.EXTRA_TARGET_MILLIS,
                    System.currentTimeMillis()
                )
                val chip = ScheduleCalculator.computeCountdownChipText(targetMillis)
                DynamicIslandNotifier.showLiveIslandNotification(
                    context = context,
                    scheduleId = scheduleId,
                    title = title,
                    subtitle = subtitle,
                    shortChip = chip,
                    targetMillis = targetMillis,
                    progressPercent = 30,
                    notificationId = notifId
                )
            }

            DynamicIslandNotifier.ACTION_MARK_DONE -> {
                DynamicIslandNotifier.dismiss(context, notifId)
                if (scheduleId.isNotBlank() && scheduleId != "demo_island") {
                    val pending = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val dao = SakuKuDatabase.getInstance(context).dao()
                            val existing = dao.getScheduleById(scheduleId)
                            if (existing != null) {
                                val now = System.currentTimeMillis()
                                val startMs = ScheduleCalculator.scheduleStartMillis(existing)
                                val newStatus = if (now > startMs + 5 * 60_000L) {
                                    ScheduleStatus.LATE
                                } else {
                                    ScheduleStatus.ON_TIME
                                }
                                dao.upsertSchedule(
                                    existing.copy(
                                        status = newStatus,
                                        completedAt = now,
                                        updatedAt = now
                                    )
                                )
                            }
                        } finally {
                            pending.finish()
                        }
                    }
                }
            }

            DynamicIslandNotifier.ACTION_SNOOZE_10M -> {
                DynamicIslandNotifier.dismiss(context, notifId)
                val title = intent.getStringExtra(DynamicIslandNotifier.EXTRA_TITLE) ?: "Pengingat SakuKu"
                val subtitle = intent.getStringExtra(DynamicIslandNotifier.EXTRA_SUBTITLE) ?: "Ditunda 10 menit"
                ReminderScheduler.scheduleSnooze(
                    context = context,
                    scheduleId = scheduleId.ifBlank { "snooze" },
                    title = title,
                    subtitle = subtitle,
                    delayMinutes = 10
                )
            }

            DynamicIslandNotifier.ACTION_DISMISS_ISLAND -> {
                DynamicIslandNotifier.dismiss(context, notifId)
            }
        }
    }
}
