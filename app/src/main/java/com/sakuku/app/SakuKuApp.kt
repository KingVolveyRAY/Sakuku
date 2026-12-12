package com.sakuku.app

import android.app.Application
import com.sakuku.app.data.local.SakuKuDatabase
import com.sakuku.app.data.preferences.UserPreferencesRepository
import com.sakuku.app.data.repository.SakuKuRepository
import com.sakuku.app.notification.DynamicIslandNotifier

class SakuKuApp : Application() {
    val database: SakuKuDatabase by lazy { SakuKuDatabase.getInstance(this) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val repository: SakuKuRepository by lazy { SakuKuRepository(database.dao(), preferencesRepository) }

    override fun onCreate() {
        super.onCreate()
        DynamicIslandNotifier.ensureChannels(this)
    }
}
