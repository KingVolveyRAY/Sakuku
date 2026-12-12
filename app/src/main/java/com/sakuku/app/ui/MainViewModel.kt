package com.sakuku.app.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sakuku.app.data.backup.ValidatedBackupData
import com.sakuku.app.data.local.BudgetEntity
import com.sakuku.app.data.local.CategoryEntity
import com.sakuku.app.data.local.QuickPresetEntity
import com.sakuku.app.data.local.SavingsGoalEntity
import com.sakuku.app.data.local.ScheduleCategory
import com.sakuku.app.data.local.ScheduleEntity
import com.sakuku.app.data.local.ScheduleStatus
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.data.local.WalletEntity
import com.sakuku.app.data.local.WalletType
import com.sakuku.app.data.preferences.ThemeMode
import com.sakuku.app.data.preferences.UserPreferences
import com.sakuku.app.data.preferences.WeatherMood
import com.sakuku.app.data.repository.SakuKuRepository
import com.sakuku.app.domain.BudgetProgressItem
import com.sakuku.app.domain.CategoryBreakdownItem
import com.sakuku.app.domain.CycleRange
import com.sakuku.app.domain.CycleSummary
import com.sakuku.app.domain.FinanceCalculator
import com.sakuku.app.domain.PaydayCycle
import com.sakuku.app.domain.SavingsGoalProgress
import com.sakuku.app.domain.ScheduleCalculator
import com.sakuku.app.domain.ScheduleStats
import com.sakuku.app.domain.WalletWithBalance
import com.sakuku.app.notification.DynamicIslandNotifier
import com.sakuku.app.notification.ReminderScheduler
import java.time.YearMonth
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    BERANDA("Beranda"),
    JADWAL("Jadwal"),
    RIWAYAT("Riwayat"),
    PROFIL("Profil")
}

enum class RiwayatSegment(val label: String) {
    TRANSAKSI("Transaksi"),
    ANGGARAN("Anggaran"),
    JADWAL("Jadwal")
}

data class ActiveIslandSession(
    val scheduleId: String,
    val title: String,
    val subtitle: String,
    val targetMillis: Long,
    val category: ScheduleCategory = ScheduleCategory.WORK,
    val isDemo: Boolean = false
)

sealed interface UiEvent {
    data class ShowMessage(val text: String) : UiEvent
    data class ShowUndoDelete(val transactionId: String, val message: String) : UiEvent
    data class ShowUndoInstantLog(val transactionId: String, val message: String) : UiEvent
    data class ShowError(val text: String) : UiEvent
    data class LaunchExportJson(val content: String) : UiEvent
    data class LaunchExportCsv(val content: String) : UiEvent
    data class ShowRestorePreview(val data: ValidatedBackupData) : UiEvent
    data object RequestNotificationPermission : UiEvent
}

data class MainUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val preferences: UserPreferences = UserPreferences(),
    val cycleOffset: Int = 0,
    val activeCycle: CycleRange = PaydayCycle.calculateCycle(System.currentTimeMillis(), 1, 0),
    val walletsWithBalance: List<WalletWithBalance> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val cycleTransactions: List<TransactionEntity> = emptyList(),
    val quickPresets: List<QuickPresetEntity> = emptyList(),
    val summary: CycleSummary = CycleSummary(0L, 0L, 0L, 0L),
    val expenseBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val budgetProgress: List<BudgetProgressItem> = emptyList(),
    val schedules: List<ScheduleEntity> = emptyList(),
    val scheduleStats: ScheduleStats = ScheduleStats(0, 0, 0, 0, 0, 0, 100, 0, 0L, 0L),
    val nextSchedule: ScheduleEntity? = null,
    val savingsGoals: List<SavingsGoalProgress> = emptyList(),
    val activeIsland: ActiveIslandSession? = null
)

class MainViewModel(
    private val appContext: Context,
    private val repo: SakuKuRepository
) : ViewModel() {

    private val cycleOffsetFlow = MutableStateFlow(0)
    private val loadErrorFlow = MutableStateFlow<String?>(null)
    private val isSeedReadyFlow = MutableStateFlow(false)
    private val retryTriggerFlow = MutableStateFlow(0)
    private val manualIslandFlow = MutableStateFlow<ActiveIslandSession?>(null)
    private val dismissedIslandScheduleIdFlow = MutableStateFlow<String?>(null)

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val coreFinanceFlow = combine(
        repo.wallets,
        repo.categories,
        repo.transactions,
        repo.budgets,
        repo.quickPresets
    ) { wallets, categories, transactions, budgets, presets ->
        FinanceBundle(wallets, categories, transactions, budgets, presets)
    }

    private val extrasFlow = combine(
        repo.schedules,
        repo.savingsGoals,
        repo.preferences,
        manualIslandFlow,
        dismissedIslandScheduleIdFlow
    ) { schedules, goals, prefs, manualIsland, dismissedId ->
        ExtrasBundle(schedules, goals, prefs, manualIsland, dismissedId)
    }

    val uiState: StateFlow<MainUiState> = combine(
        coreFinanceFlow,
        extrasFlow,
        cycleOffsetFlow,
        loadErrorFlow,
        isSeedReadyFlow
    ) { finance, extras, offset, err, seedReady ->
        val prefs = extras.preferences
        val now = System.currentTimeMillis()
        val cycle = PaydayCycle.calculateCycle(
            referenceMillis = now,
            paydayStartDay = prefs.paydayStartDay,
            cycleOffset = offset
        )
        val walletsWithBal = FinanceCalculator.computeWalletBalances(finance.wallets, finance.transactions)
        val summary = FinanceCalculator.computeCycleSummary(walletsWithBal, finance.transactions, cycle)
        val catMap = finance.categories.associateBy { it.id }
        val cycleTxs = finance.transactions.filter {
            it.occurredAt >= cycle.startMillis && it.occurredAt < cycle.endExclusiveMillis
        }
        val breakdown = FinanceCalculator.computeExpenseBreakdown(finance.transactions, catMap, cycle)
        val budgetItems = FinanceCalculator.computeBudgetProgress(finance.budgets, catMap, finance.transactions, cycle)
        val scheduleStats = ScheduleCalculator.computeStats(extras.schedules, YearMonth.now())
        val nextSched = ScheduleCalculator.findNextUpcoming(extras.schedules, now)
        val savingsProgress = ScheduleCalculator.computeSavingsProgress(extras.savingsGoals)

        val autoIsland = if (prefs.dynamicIslandEnabled && nextSched != null && nextSched.dynamicIslandEnabled && nextSched.id != extras.dismissedIslandId) {
            val startMs = ScheduleCalculator.scheduleStartMillis(nextSched)
            val diffMin = (startMs - now) / 60_000L
            if (diffMin in -60..360) {
                ActiveIslandSession(
                    scheduleId = nextSched.id,
                    title = nextSched.title,
                    subtitle = buildString {
                        append(ScheduleCalculator.formatTimeRange(nextSched.startMinute, nextSched.endMinute))
                        if (nextSched.location.isNotBlank()) {
                            append(" · ")
                            append(nextSched.location)
                        }
                    },
                    targetMillis = startMs,
                    category = nextSched.category,
                    isDemo = false
                )
            } else {
                null
            }
        } else {
            null
        }

        val activeIsland = extras.manualIsland ?: autoIsland

        MainUiState(
            isLoading = !seedReady && err == null,
            loadError = err,
            preferences = prefs,
            cycleOffset = offset,
            activeCycle = cycle,
            walletsWithBalance = walletsWithBal,
            categories = finance.categories,
            transactions = finance.transactions,
            cycleTransactions = cycleTxs,
            quickPresets = finance.presets,
            summary = summary,
            expenseBreakdown = breakdown,
            budgetProgress = budgetItems,
            schedules = extras.schedules,
            scheduleStats = scheduleStats,
            nextSchedule = nextSched,
            savingsGoals = savingsProgress,
            activeIsland = activeIsland
        )
    }
        .catch { throwable ->
            emit(
                MainUiState(
                    isLoading = false,
                    loadError = throwable.message ?: "Terjadi kesalahan saat membaca database"
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MainUiState(isLoading = true)
        )

    init {
        viewModelScope.launch {
            runCatching { repo.ensureSeeded() }
                .onFailure { loadErrorFlow.value = it.message ?: "Gagal menyiapkan data awal" }
            isSeedReadyFlow.value = true
        }
    }

    fun retryLoad() {
        viewModelScope.launch {
            loadErrorFlow.value = null
            isSeedReadyFlow.value = false
            runCatching { repo.ensureSeeded() }
                .onFailure { loadErrorFlow.value = it.message ?: "Gagal memuat ulang data" }
            isSeedReadyFlow.value = true
            retryTriggerFlow.value += 1
        }
    }

    fun shiftCycle(delta: Int) {
        cycleOffsetFlow.value += delta
    }

    fun resetCycleToCurrent() {
        cycleOffsetFlow.value = 0
    }

    fun togglePrivacyBlur() {
        viewModelScope.launch {
            val current = uiState.value.preferences.privacyBlurEnabled
            repo.setPrivacyBlur(!current)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repo.setThemeMode(mode) }
    }

    fun setPaydayStartDay(day: Int) {
        viewModelScope.launch {
            repo.setPaydayStartDay(day)
            _events.send(UiEvent.ShowMessage("Siklus gajian diatur ke tanggal ${PaydayCycle.clampPaydayStartDay(day)}"))
        }
    }

    fun setBiometricLock(enabled: Boolean) {
        viewModelScope.launch { repo.setBiometricLock(enabled) }
    }

    fun updateProfile(displayName: String, role: String) {
        viewModelScope.launch {
            repo.setProfile(displayName, role)
            _events.send(UiEvent.ShowMessage("Profil lokal diperbarui"))
        }
    }

    fun setShowIndonesianHolidays(enabled: Boolean) {
        viewModelScope.launch { repo.setShowIndonesianHolidays(enabled) }
    }

    fun setDynamicIslandEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setDynamicIslandEnabled(enabled)
            if (!enabled) {
                manualIslandFlow.value = null
                DynamicIslandNotifier.dismiss(appContext)
            }
        }
    }

    fun setWeatherMood(mood: WeatherMood) {
        viewModelScope.launch {
            repo.setWeatherMood(mood)
            _events.send(UiEvent.ShowMessage("Suasana cuaca: ${mood.label}"))
        }
    }

    fun setCompactMode(enabled: Boolean) {
        viewModelScope.launch { repo.setCompactMode(enabled) }
    }

    fun triggerDynamicIslandTest() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            manualIslandFlow.value = ActiveIslandSession(
                scheduleId = "demo_island",
                title = "Pengingat Jadwal SakuKu",
                subtitle = "Live Update & Super Island aktif",
                targetMillis = now + 15 * 60_000L,
                category = ScheduleCategory.WORK,
                isDemo = true
            )
            if (!DynamicIslandNotifier.hasNotificationPermission(appContext)) {
                _events.send(UiEvent.RequestNotificationPermission)
                _events.send(UiEvent.ShowMessage("Izinkan notifikasi agar Dynamic Island & Super Island muncul di status bar"))
                return@launch
            }
            val posted = DynamicIslandNotifier.showDemoIslandTest(appContext)
            if (posted) {
                val hint = if (DynamicIslandNotifier.isXiaomiOrPocoDevice()) {
                    "Notifikasi Super Island / Live Update dikirim ke perangkat POCO/Xiaomi"
                } else {
                    "Notifikasi Live Update & Dynamic Island aktif"
                }
                _events.send(UiEvent.ShowMessage(hint))
            } else {
                _events.send(UiEvent.ShowError("Gagal menampilkan notifikasi sistem. Periksa izin notifikasi."))
            }
        }
    }

    fun pinScheduleToDynamicIsland(schedule: ScheduleEntity) {
        viewModelScope.launch {
            val startMs = ScheduleCalculator.scheduleStartMillis(schedule)
            manualIslandFlow.value = ActiveIslandSession(
                scheduleId = schedule.id,
                title = schedule.title,
                subtitle = buildString {
                    append(ScheduleCalculator.formatTimeRange(schedule.startMinute, schedule.endMinute))
                    if (schedule.location.isNotBlank()) {
                        append(" · ")
                        append(schedule.location)
                    }
                },
                targetMillis = startMs,
                category = schedule.category,
                isDemo = false
            )
            dismissedIslandScheduleIdFlow.value = null
            if (!DynamicIslandNotifier.hasNotificationPermission(appContext)) {
                _events.send(UiEvent.RequestNotificationPermission)
                return@launch
            }
            DynamicIslandNotifier.showScheduleIsland(appContext, schedule)
            _events.send(UiEvent.ShowMessage("Jadwal disematkan ke Dynamic Island"))
        }
    }

    fun dismissActiveIsland() {
        val current = uiState.value.activeIsland
        manualIslandFlow.value = null
        if (current != null && !current.isDemo) {
            dismissedIslandScheduleIdFlow.value = current.scheduleId
            DynamicIslandNotifier.dismissForSchedule(appContext, current.scheduleId)
        } else {
            DynamicIslandNotifier.dismiss(appContext)
        }
    }

    fun snoozeActiveIsland() {
        val current = uiState.value.activeIsland ?: return
        val newTarget = System.currentTimeMillis() + 10 * 60_000L
        manualIslandFlow.value = current.copy(targetMillis = newTarget)
        ReminderScheduler.scheduleSnooze(appContext, current.scheduleId, current.title, current.subtitle, 10)
        viewModelScope.launch {
            _events.send(UiEvent.ShowMessage("Pengingat ditunda 10 menit"))
        }
    }

    fun completeActiveIsland() {
        val current = uiState.value.activeIsland ?: return
        if (current.isDemo) {
            dismissActiveIsland()
            viewModelScope.launch { _events.send(UiEvent.ShowMessage("Simulasi Dynamic Island selesai")) }
            return
        }
        val match = uiState.value.schedules.firstOrNull { it.id == current.scheduleId }
        if (match != null) {
            completeSchedule(match, logLinkedTransaction = false)
        }
        dismissActiveIsland()
    }

    fun showErrorMessage(message: String) {
        viewModelScope.launch { _events.send(UiEvent.ShowError(message)) }
    }

    fun showInfoMessage(message: String) {
        viewModelScope.launch { _events.send(UiEvent.ShowMessage(message)) }
    }

    fun saveTransaction(
        existingId: String?,
        type: TransactionType,
        amount: Long?,
        walletId: String?,
        targetWalletId: String?,
        categoryId: String?,
        note: String,
        occurredAt: Long,
        onFieldError: (field: String, message: String) -> Unit,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            val result = repo.saveTransaction(
                existingId = existingId,
                type = type,
                amount = amount,
                walletId = walletId,
                targetWalletId = targetWalletId,
                categoryId = categoryId,
                note = note,
                occurredAt = occurredAt
            )
            result.onSuccess {
                onSaved()
                _events.send(
                    UiEvent.ShowMessage(
                        if (existingId == null) "Transaksi tersimpan" else "Transaksi diperbarui"
                    )
                )
            }.onFailure { err ->
                val raw = err.message ?: "general:Gagal menyimpan transaksi"
                val parts = raw.split(":", limit = 2)
                if (parts.size == 2) {
                    onFieldError(parts[0], parts[1])
                } else {
                    onFieldError("general", raw)
                }
            }
        }
    }

    fun deleteTransaction(txId: String) {
        viewModelScope.launch {
            repo.softDeleteTransaction(txId)
            _events.send(UiEvent.ShowUndoDelete(txId, "Transaksi dihapus"))
        }
    }

    fun undoDeleteTransaction(txId: String) {
        viewModelScope.launch {
            repo.restoreSoftDeletedTransaction(txId)
            _events.send(UiEvent.ShowMessage("Transaksi dikembalikan"))
        }
    }

    // --- Schedules ---
    fun saveSchedule(
        existingId: String?,
        title: String,
        category: ScheduleCategory,
        dateEpochDay: Long,
        startMinute: Int,
        endMinute: Int,
        location: String,
        note: String,
        amount: Long?,
        reminderMinutesBefore: Int,
        dynamicIslandEnabled: Boolean,
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            repo.saveSchedule(
                existingId = existingId,
                title = title,
                category = category,
                dateEpochDay = dateEpochDay,
                startMinute = startMinute,
                endMinute = endMinute,
                location = location,
                note = note,
                amount = amount,
                reminderMinutesBefore = reminderMinutesBefore,
                dynamicIslandEnabled = dynamicIslandEnabled
            ).onSuccess { saved ->
                if (saved.dynamicIslandEnabled && saved.reminderMinutesBefore >= 0) {
                    ReminderScheduler.scheduleReminder(appContext, saved)
                    if (!DynamicIslandNotifier.hasNotificationPermission(appContext)) {
                        _events.send(UiEvent.RequestNotificationPermission)
                    }
                } else {
                    ReminderScheduler.cancelReminder(appContext, saved.id)
                }
                onSaved()
                _events.send(
                    UiEvent.ShowMessage(
                        if (existingId == null) "Jadwal & pengingat tersimpan" else "Jadwal diperbarui"
                    )
                )
            }.onFailure { err ->
                _events.send(UiEvent.ShowError(err.message ?: "Gagal menyimpan jadwal"))
            }
        }
    }

    fun completeSchedule(schedule: ScheduleEntity, logLinkedTransaction: Boolean = false) {
        viewModelScope.launch {
            repo.completeSchedule(schedule, logLinkedTransaction = logLinkedTransaction)
                .onSuccess { updated ->
                    ReminderScheduler.cancelReminder(appContext, updated.id)
                    DynamicIslandNotifier.dismissForSchedule(appContext, updated.id)
                    if (manualIslandFlow.value?.scheduleId == updated.id) {
                        manualIslandFlow.value = null
                    }
                    val suffix = if (logLinkedTransaction && schedule.amount != null) {
                        " & transaksi dicatat"
                    } else ""
                    _events.send(UiEvent.ShowMessage("Jadwal ditandai selesai$suffix"))
                }
                .onFailure { _events.send(UiEvent.ShowError(it.message ?: "Gagal memperbarui jadwal")) }
        }
    }

    fun reopenSchedule(schedule: ScheduleEntity) {
        viewModelScope.launch {
            val updated = repo.reopenSchedule(schedule)
            ReminderScheduler.scheduleReminder(appContext, updated)
            _events.send(UiEvent.ShowMessage("Jadwal dibuka kembali"))
        }
    }

    fun deleteSchedule(scheduleId: String) {
        viewModelScope.launch {
            ReminderScheduler.cancelReminder(appContext, scheduleId)
            DynamicIslandNotifier.dismissForSchedule(appContext, scheduleId)
            if (manualIslandFlow.value?.scheduleId == scheduleId) {
                manualIslandFlow.value = null
            }
            repo.deleteSchedule(scheduleId)
            _events.send(UiEvent.ShowMessage("Jadwal dihapus"))
        }
    }

    // --- Savings Goals ---
    fun saveSavingsGoal(
        existingId: String?,
        title: String,
        targetAmount: Long,
        currentAmount: Long,
        iconKey: String,
        colorToken: String
    ) {
        viewModelScope.launch {
            repo.saveSavingsGoal(existingId, title, targetAmount, currentAmount, iconKey, colorToken)
                .onSuccess { _events.send(UiEvent.ShowMessage("Target tabungan tersimpan")) }
                .onFailure { _events.send(UiEvent.ShowError(it.message ?: "Gagal menyimpan target")) }
        }
    }

    fun topUpSavingsGoal(goal: SavingsGoalEntity, deltaAmount: Long) {
        viewModelScope.launch {
            repo.topUpSavingsGoal(goal, deltaAmount)
                .onSuccess { _events.send(UiEvent.ShowMessage("Saldo target tabungan ditambah")) }
                .onFailure { _events.send(UiEvent.ShowError(it.message ?: "Gagal menambah tabungan")) }
        }
    }

    fun deleteSavingsGoal(id: String) {
        viewModelScope.launch {
            repo.deleteSavingsGoal(id)
            _events.send(UiEvent.ShowMessage("Target tabungan dihapus"))
        }
    }

    fun saveWallet(
        existingId: String?,
        name: String,
        type: WalletType,
        initialBalance: Long,
        iconKey: String,
        colorToken: String
    ) {
        viewModelScope.launch {
            repo.saveWallet(existingId, name, type, initialBalance, iconKey, colorToken)
                .onSuccess { _events.send(UiEvent.ShowMessage("Dompet tersimpan")) }
                .onFailure { _events.send(UiEvent.ShowError(it.message ?: "Gagal menyimpan dompet")) }
        }
    }

    fun toggleWalletArchived(wallet: WalletEntity) {
        viewModelScope.launch {
            repo.setWalletArchived(wallet, !wallet.isArchived)
                .onSuccess {
                    _events.send(
                        UiEvent.ShowMessage(
                            if (!wallet.isArchived) "Dompet diarsipkan" else "Dompet diaktifkan kembali"
                        )
                    )
                }
                .onFailure { _events.send(UiEvent.ShowError(it.message ?: "Gagal mengubah status dompet")) }
        }
    }

    fun saveCustomCategory(name: String, type: TransactionType, iconKey: String, colorToken: String) {
        viewModelScope.launch {
            repo.saveCustomCategory(name, type, iconKey, colorToken)
                .onSuccess { _events.send(UiEvent.ShowMessage("Kategori ditambahkan")) }
                .onFailure { _events.send(UiEvent.ShowError(it.message ?: "Gagal menambah kategori")) }
        }
    }

    fun deleteCustomCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repo.deleteCustomCategory(category)
                .onSuccess { _events.send(UiEvent.ShowMessage("Kategori dihapus")) }
                .onFailure { _events.send(UiEvent.ShowError(it.message ?: "Gagal menghapus kategori")) }
        }
    }

    fun saveBudget(categoryId: String, limitAmount: Long) {
        viewModelScope.launch {
            val monthKey = uiState.value.activeCycle.monthKey
            repo.saveBudget(categoryId, monthKey, limitAmount)
                .onSuccess { _events.send(UiEvent.ShowMessage("Anggaran tersimpan")) }
                .onFailure { _events.send(UiEvent.ShowError(it.message ?: "Gagal menyimpan anggaran")) }
        }
    }

    fun deleteBudget(id: String) {
        viewModelScope.launch {
            repo.deleteBudget(id)
            _events.send(UiEvent.ShowMessage("Anggaran dihapus"))
        }
    }

    fun saveQuickPreset(
        existingId: String?,
        title: String,
        type: TransactionType,
        amount: Long,
        categoryId: String,
        walletId: String,
        note: String
    ) {
        viewModelScope.launch {
            repo.saveQuickPreset(existingId, title, type, amount, categoryId, walletId, note)
                .onSuccess {
                    _events.send(
                        UiEvent.ShowMessage(
                            if (existingId == null) "Template cepat tersimpan" else "Template cepat diperbarui"
                        )
                    )
                }
                .onFailure { _events.send(UiEvent.ShowError(it.message ?: "Gagal menyimpan template")) }
        }
    }

    fun instantLogQuickPreset(preset: QuickPresetEntity) {
        viewModelScope.launch {
            repo.instantLogQuickPreset(preset)
                .onSuccess { txId ->
                    _events.send(
                        UiEvent.ShowUndoInstantLog(
                            transactionId = txId,
                            message = "${preset.title} (${com.sakuku.app.domain.MoneyFormatter.formatRupiah(preset.amount)}) tercatat"
                        )
                    )
                }
                .onFailure { _events.send(UiEvent.ShowError(it.message ?: "Gagal mencatat cepat")) }
        }
    }

    fun cancelInstantTransaction(transactionId: String) {
        viewModelScope.launch {
            repo.softDeleteTransaction(transactionId)
            _events.send(UiEvent.ShowMessage("Pencatatan cepat dibatalkan"))
        }
    }

    fun deleteQuickPreset(id: String) {
        viewModelScope.launch {
            repo.deleteQuickPreset(id)
            _events.send(UiEvent.ShowMessage("Template dihapus"))
        }
    }

    fun requestExportJson() {
        viewModelScope.launch {
            runCatching { repo.exportBackupJson() }
                .onSuccess { _events.send(UiEvent.LaunchExportJson(it)) }
                .onFailure { _events.send(UiEvent.ShowError(it.message ?: "Gagal mengekspor backup JSON")) }
        }
    }

    fun requestExportCsv() {
        viewModelScope.launch {
            runCatching { repo.exportTransactionsCsv() }
                .onSuccess { _events.send(UiEvent.LaunchExportCsv(it)) }
                .onFailure { _events.send(UiEvent.ShowError(it.message ?: "Gagal mengekspor CSV")) }
        }
    }

    fun inspectBackupJson(rawJson: String) {
        repo.previewBackupJson(rawJson)
            .onSuccess { validated ->
                viewModelScope.launch { _events.send(UiEvent.ShowRestorePreview(validated)) }
            }
            .onFailure { err ->
                viewModelScope.launch {
                    _events.send(UiEvent.ShowError(err.message ?: "Format file backup JSON tidak valid"))
                }
            }
    }

    fun confirmRestoreBackup(validated: ValidatedBackupData) {
        viewModelScope.launch {
            runCatching { repo.restoreBackup(validated) }
                .onSuccess {
                    validated.schedules.forEach { ReminderScheduler.scheduleReminder(appContext, it) }
                    _events.send(UiEvent.ShowMessage("Data berhasil dipulihkan"))
                }
                .onFailure { _events.send(UiEvent.ShowError(it.message ?: "Gagal memulihkan data")) }
        }
    }

    class Factory(
        private val appContext: Context,
        private val repo: SakuKuRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(appContext, repo) as T
        }
    }
}

private data class FinanceBundle(
    val wallets: List<WalletEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>,
    val presets: List<QuickPresetEntity>
)

private data class ExtrasBundle(
    val schedules: List<ScheduleEntity>,
    val savingsGoals: List<SavingsGoalEntity>,
    val preferences: UserPreferences,
    val manualIsland: ActiveIslandSession?,
    val dismissedIslandId: String?
)
