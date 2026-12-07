package com.sakuku.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sakuku.app.data.backup.ValidatedBackupData
import com.sakuku.app.data.local.CategoryEntity
import com.sakuku.app.data.local.QuickPresetEntity
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.data.local.TransactionType
import com.sakuku.app.data.local.WalletEntity
import com.sakuku.app.data.local.WalletType
import com.sakuku.app.data.preferences.ThemeMode
import com.sakuku.app.data.preferences.UserPreferences
import com.sakuku.app.data.repository.SakuKuRepository
import com.sakuku.app.domain.BudgetProgressItem
import com.sakuku.app.domain.CategoryBreakdownItem
import com.sakuku.app.domain.CycleRange
import com.sakuku.app.domain.CycleSummary
import com.sakuku.app.domain.FinanceCalculator
import com.sakuku.app.domain.PaydayCycle
import com.sakuku.app.domain.WalletWithBalance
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
    RIWAYAT("Riwayat"),
    ANGGARAN("Anggaran"),
    PENGATURAN("Pengaturan")
}

sealed interface UiEvent {
    data class ShowMessage(val text: String) : UiEvent
    data class ShowUndoDelete(val transactionId: String, val message: String) : UiEvent
    data class ShowError(val text: String) : UiEvent
    data class LaunchExportJson(val content: String) : UiEvent
    data class LaunchExportCsv(val content: String) : UiEvent
    data class ShowRestorePreview(val data: ValidatedBackupData) : UiEvent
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
    val budgetProgress: List<BudgetProgressItem> = emptyList()
)

class MainViewModel(private val repo: SakuKuRepository) : ViewModel() {

    private val cycleOffsetFlow = MutableStateFlow(0)
    private val loadErrorFlow = MutableStateFlow<String?>(null)
    private val isSeedReadyFlow = MutableStateFlow(false)
    private val retryTriggerFlow = MutableStateFlow(0)

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<MainUiState> = combine(
        repo.wallets,
        repo.categories,
        repo.transactions,
        repo.budgets,
        repo.quickPresets,
        repo.preferences,
        cycleOffsetFlow,
        loadErrorFlow,
        isSeedReadyFlow,
        retryTriggerFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val wallets = values[0] as List<WalletEntity>
        @Suppress("UNCHECKED_CAST")
        val categories = values[1] as List<CategoryEntity>
        @Suppress("UNCHECKED_CAST")
        val transactions = values[2] as List<TransactionEntity>
        @Suppress("UNCHECKED_CAST")
        val budgets = values[3] as List<com.sakuku.app.data.local.BudgetEntity>
        @Suppress("UNCHECKED_CAST")
        val presets = values[4] as List<QuickPresetEntity>
        val prefs = values[5] as UserPreferences
        val offset = values[6] as Int
        val err = values[7] as String?
        val seedReady = values[8] as Boolean

        val cycle = PaydayCycle.calculateCycle(
            referenceMillis = System.currentTimeMillis(),
            paydayStartDay = prefs.paydayStartDay,
            cycleOffset = offset
        )
        val walletsWithBal = FinanceCalculator.computeWalletBalances(wallets, transactions)
        val summary = FinanceCalculator.computeCycleSummary(walletsWithBal, transactions, cycle)
        val catMap = categories.associateBy { it.id }
        val cycleTxs = transactions.filter {
            it.occurredAt >= cycle.startMillis && it.occurredAt < cycle.endExclusiveMillis
        }
        val breakdown = FinanceCalculator.computeExpenseBreakdown(transactions, catMap, cycle)
        val budgetItems = FinanceCalculator.computeBudgetProgress(budgets, catMap, transactions, cycle)

        MainUiState(
            isLoading = !seedReady && err == null,
            loadError = err,
            preferences = prefs,
            cycleOffset = offset,
            activeCycle = cycle,
            walletsWithBalance = walletsWithBal,
            categories = categories,
            transactions = transactions,
            cycleTransactions = cycleTxs,
            quickPresets = presets,
            summary = summary,
            expenseBreakdown = breakdown,
            budgetProgress = budgetItems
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
        title: String,
        type: TransactionType,
        amount: Long,
        categoryId: String,
        walletId: String,
        note: String
    ) {
        viewModelScope.launch {
            repo.saveQuickPreset(title, type, amount, categoryId, walletId, note)
                .onSuccess { _events.send(UiEvent.ShowMessage("Template cepat tersimpan")) }
                .onFailure { _events.send(UiEvent.ShowError(it.message ?: "Gagal menyimpan template")) }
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
                .onSuccess { _events.send(UiEvent.ShowMessage("Data berhasil dipulihkan")) }
                .onFailure { _events.send(UiEvent.ShowError(it.message ?: "Gagal memulihkan data")) }
        }
    }

    class Factory(private val repo: SakuKuRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repo) as T
        }
    }
}
