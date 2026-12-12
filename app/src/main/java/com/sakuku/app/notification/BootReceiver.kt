package com.sakuku.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sakuku.app.data.local.SakuKuDatabase
import com.sakuku.app.data.local.ScheduleStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = SakuKuDatabase.getInstance(context).dao()
                val upcoming = dao.getAllSchedulesOnce().filter {
                    it.status == ScheduleStatus.UPCOMING && it.dynamicIslandEnabled
                }
                for (item in upcoming) {
                    ReminderScheduler.scheduleReminder(context, item)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
