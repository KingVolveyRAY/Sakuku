package com.sakuku.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sakuku.app.data.backup.ValidatedBackupData
import com.sakuku.app.data.local.QuickPresetEntity
import com.sakuku.app.data.local.ScheduleEntity
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.data.preferences.WeatherMood
import com.sakuku.app.ui.AppTab
import com.sakuku.app.ui.MainUiState
import com.sakuku.app.ui.MainViewModel
import com.sakuku.app.ui.RiwayatSegment
import com.sakuku.app.ui.UiEvent
import com.sakuku.app.ui.components.DynamicIslandBar
import com.sakuku.app.ui.components.ErrorStateView
import com.sakuku.app.ui.components.FloatingGlassBottomDock
import com.sakuku.app.ui.components.LivingAtmosphereBackdrop
import com.sakuku.app.ui.components.LoadingStateView
import com.sakuku.app.ui.components.LocalBackdropHazeState
import com.sakuku.app.ui.components.LocalContentHazeState
import com.sakuku.app.ui.components.rememberCurrentDayPhase
import com.sakuku.app.ui.screens.BerandaScreen
import com.sakuku.app.ui.screens.JadwalScreen
import com.sakuku.app.ui.screens.LockScreen
import com.sakuku.app.ui.screens.PresetEditorDialogV2
import com.sakuku.app.ui.screens.ProfilScreen
import com.sakuku.app.ui.screens.RiwayatScreen
import com.sakuku.app.ui.screens.ScheduleSheet
import com.sakuku.app.ui.screens.TransactionSheet
import com.sakuku.app.ui.theme.SakuKuSpacing
import com.sakuku.app.ui.theme.SakuKuTheme
import com.sakuku.app.ui.theme.SakuKuThemeTokens
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.time.LocalDate

class MainActivity : FragmentActivity() {
    private var isUnlockedState = mutableStateOf(false)
    private var authErrorState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as SakuKuApp
        val factory = MainViewModel.Factory(applicationContext, app.repository)

        setContent {
            val viewModel: MainViewModel = viewModel(factory = factory)
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            SakuKuTheme(themeMode = state.preferences.themeMode) {
                val requiresLock = !state.isLoading &&
                    state.preferences.biometricLockEnabled &&
                    !isUnlockedState.value

                LaunchedEffect(requiresLock) {
                    if (requiresLock) {
                        launchBiometricPrompt()
                    }
                }

                if (requiresLock) {
                    LockScreen(
                        errorText = authErrorState.value,
                        onUnlockClick = { launchBiometricPrompt() }
                    )
                } else {
                    SakuKuRoot(viewModel = viewModel, state = state)
                }
            }
        }
    }

    private fun launchBiometricPrompt() {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val manager = BiometricManager.from(this)
        if (manager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            isUnlockedState.value = true
            return
        }

        authErrorState.value = null
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    isUnlockedState.value = true
                    authErrorState.value = null
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    authErrorState.value = errString.toString()
                }

                override fun onAuthenticationFailed() {
                    authErrorState.value = "Verifikasi gagal. Coba lagi."
                }
            }
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Buka SakuKu")
            .setSubtitle("Verifikasi identitas Anda untuk melihat data keuangan")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }
}

@Composable
private fun SakuKuRoot(
    viewModel: MainViewModel,
    state: MainUiState
) {
    val colors = SakuKuThemeTokens.colors
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Dual Haze Architecture:
    // 1. backdropHazeState: blurred live weather/sky/aurora canvas behind EVERY crystal glass card
    // 2. contentHazeState: blurred backdrop + scrollable content behind floating dock & glass bottom sheets
    val backdropHazeState = rememberHazeState()
    val contentHazeState = rememberHazeState()
    val dayPhase = rememberCurrentDayPhase()

    var activeTab by rememberSaveable { mutableStateOf(AppTab.BERANDA) }
    var riwayatSegment by rememberSaveable { mutableStateOf(RiwayatSegment.TRANSAKSI) }
    var isDockCompact by remember { mutableStateOf(false) }

    var showTxSheet by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var initialPreset by remember { mutableStateOf<QuickPresetEntity?>(null) }

    var showPresetEditor by remember { mutableStateOf(false) }
    var editingPresetTarget by remember { mutableStateOf<QuickPresetEntity?>(null) }

    var showScheduleSheet by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<ScheduleEntity?>(null) }
    var scheduleInitialDate by remember { mutableStateOf(LocalDate.now()) }

    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var pendingExportCsv by remember { mutableStateOf<String?>(null) }
    var restorePreviewData by remember { mutableStateOf<ValidatedBackupData?>(null) }

    LaunchedEffect(activeTab) {
        isDockCompact = false
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.showInfoMessage("Izin notifikasi aktif. Dynamic Island & pengingat siap digunakan.")
        } else {
            viewModel.showErrorMessage("Izin notifikasi ditolak. Kapsul dalam aplikasi tetap berjalan.")
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val content = pendingExportJson
        pendingExportJson = null
        if (uri != null && content != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                } ?: error("Tidak dapat membuka lokasi simpan file")
            }.onSuccess {
                viewModel.showInfoMessage("Backup JSON v2 berhasil disimpan")
            }.onFailure {
                viewModel.showErrorMessage(it.message ?: "Gagal menyimpan file JSON")
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val content = pendingExportCsv
        pendingExportCsv = null
        if (uri != null && content != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                } ?: error("Tidak dapat membuka lokasi simpan file")
            }.onSuccess {
                viewModel.showInfoMessage("File CSV berhasil disimpan")
            }.onFailure {
                viewModel.showErrorMessage(it.message ?: "Gagal menyimpan file CSV")
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: error("File tidak dapat dibaca")
            }.onSuccess { raw ->
                viewModel.inspectBackupJson(raw)
            }.onFailure {
                viewModel.showErrorMessage(it.message ?: "Gagal membaca file backup")
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.text, duration = SnackbarDuration.Short)
                }
                is UiEvent.ShowError -> {
                    snackbarHostState.showSnackbar(event.text, duration = SnackbarDuration.Long)
                }
                is UiEvent.ShowUndoDelete -> {
                    val res = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = "Urungkan",
                        duration = SnackbarDuration.Long
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        viewModel.undoDeleteTransaction(event.transactionId)
                    }
                }
                is UiEvent.ShowUndoInstantLog -> {
                    val res = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = "Urungkan",
                        duration = SnackbarDuration.Long
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        viewModel.cancelInstantTransaction(event.transactionId)
                    }
                }
                is UiEvent.LaunchExportJson -> {
                    pendingExportJson = event.content
                    exportJsonLauncher.launch("sakuku-backup-${LocalDate.now()}.json")
                }
                is UiEvent.LaunchExportCsv -> {
                    pendingExportCsv = event.content
                    exportCsvLauncher.launch("sakuku-transaksi-${LocalDate.now()}.csv")
                }
                is UiEvent.ShowRestorePreview -> {
                    restorePreviewData = event.data
                }
                is UiEvent.RequestNotificationPermission -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
        }
    }

    val navItems = remember {
        listOf(
            Triple(AppTab.BERANDA, Icons.Outlined.Home, "Beranda"),
            Triple(AppTab.JADWAL, Icons.Outlined.CalendarMonth, "Jadwal"),
            Triple(AppTab.RIWAYAT, Icons.Outlined.History, "Riwayat"),
            Triple(AppTab.PROFIL, Icons.Outlined.PersonOutline, "Profil")
        )
    }

    CompositionLocalProvider(
        LocalBackdropHazeState provides backdropHazeState,
        LocalContentHazeState provides contentHazeState
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Layer 1 + 2 combined as contentHazeState source (so dock & sheets blur everything underneath)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = contentHazeState)
            ) {
                // Layer 1: Living animated time-of-day sky + weather canvas (hazeSource for every card!)
                LivingAtmosphereBackdrop(
                    dayPhase = dayPhase,
                    weatherMood = state.preferences.weatherMood,
                    emphasizeSky = activeTab == AppTab.BERANDA,
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(state = backdropHazeState)
                )

                // Layer 2: Active Tab Screen
                when {
                    state.isLoading -> {
                        LoadingStateView(modifier = Modifier.align(Alignment.Center))
                    }
                    state.loadError != null -> {
                        ErrorStateView(
                            message = state.loadError,
                            onRetry = { viewModel.retryLoad() },
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(SakuKuSpacing.md)
                        )
                    }
                    else -> when (activeTab) {
                        AppTab.BERANDA -> BerandaScreen(
                            state = state,
                            dayPhase = dayPhase,
                            onDockCompactChange = { isDockCompact = it },
                            onCycleWeatherMood = {
                                val list = WeatherMood.entries
                                val next = list[(list.indexOf(state.preferences.weatherMood) + 1) % list.size]
                                viewModel.setWeatherMood(next)
                            },
                            onTogglePrivacyBlur = { viewModel.togglePrivacyBlur() },
                            onShiftCycle = { viewModel.shiftCycle(it) },
                            onResetCycle = { viewModel.resetCycleToCurrent() },
                            onOpenNewTransaction = {
                                editingTx = null
                                initialPreset = null
                                showTxSheet = true
                            },
                            onOpenNewSchedule = {
                                editingSchedule = null
                                scheduleInitialDate = LocalDate.now()
                                showScheduleSheet = true
                            },
                            onOpenStats = {
                                riwayatSegment = RiwayatSegment.ANGGARAN
                                activeTab = AppTab.RIWAYAT
                            },
                            onOpenProfile = { activeTab = AppTab.PROFIL },
                            onTriggerIslandTest = { viewModel.triggerDynamicIslandTest() },
                            onPinScheduleIsland = { viewModel.pinScheduleToDynamicIsland(it) },
                            onCompleteSchedule = { viewModel.completeSchedule(it, it.amount != null && it.amount > 0L) },
                            onTopUpGoal = {
                                riwayatSegment = RiwayatSegment.ANGGARAN
                                activeTab = AppTab.RIWAYAT
                            },
                            onInstantLogPreset = { preset -> viewModel.instantLogQuickPreset(preset) },
                            onEditPreset = { preset ->
                                editingPresetTarget = preset
                                showPresetEditor = true
                            },
                            onAddPreset = {
                                editingPresetTarget = null
                                showPresetEditor = true
                            },
                            onEditTransaction = { tx ->
                                editingTx = tx
                                initialPreset = null
                                showTxSheet = true
                            },
                            onViewAllHistory = {
                                riwayatSegment = RiwayatSegment.TRANSAKSI
                                activeTab = AppTab.RIWAYAT
                            },
                            onViewAllSchedules = { activeTab = AppTab.JADWAL }
                        )

                        AppTab.JADWAL -> JadwalScreen(
                            state = state,
                            onDockCompactChange = { isDockCompact = it },
                            onAddScheduleForDate = { date ->
                                editingSchedule = null
                                scheduleInitialDate = date
                                showScheduleSheet = true
                            },
                            onEditSchedule = { sched ->
                                editingSchedule = sched
                                scheduleInitialDate = LocalDate.ofEpochDay(sched.dateEpochDay)
                                showScheduleSheet = true
                            },
                            onCompleteSchedule = { sched, withTx ->
                                viewModel.completeSchedule(sched, logLinkedTransaction = withTx)
                            },
                            onReopenSchedule = { viewModel.reopenSchedule(it) },
                            onPinToIsland = { viewModel.pinScheduleToDynamicIsland(it) },
                            onToggleHolidays = { viewModel.setShowIndonesianHolidays(it) }
                        )

                        AppTab.RIWAYAT -> RiwayatScreen(
                            state = state,
                            activeSegment = riwayatSegment,
                            onDockCompactChange = { isDockCompact = it },
                            onSelectSegment = { riwayatSegment = it },
                            onShiftCycle = { viewModel.shiftCycle(it) },
                            onResetCycle = { viewModel.resetCycleToCurrent() },
                            onEditTransaction = { tx ->
                                editingTx = tx
                                initialPreset = null
                                showTxSheet = true
                            },
                            onOpenNewTransaction = {
                                editingTx = null
                                initialPreset = null
                                showTxSheet = true
                            },
                            onSaveBudget = { catId, limit -> viewModel.saveBudget(catId, limit) },
                            onDeleteBudget = { viewModel.deleteBudget(it) },
                            onSaveSavingsGoal = { id, title, target, current ->
                                viewModel.saveSavingsGoal(id, title, target, current, "savings", "emerald")
                            },
                            onTopUpSavingsGoal = { goal, delta ->
                                viewModel.topUpSavingsGoal(goal, delta)
                            },
                            onDeleteSavingsGoal = { viewModel.deleteSavingsGoal(it) },
                            onEditSchedule = { sched ->
                                editingSchedule = sched
                                scheduleInitialDate = LocalDate.ofEpochDay(sched.dateEpochDay)
                                showScheduleSheet = true
                            },
                            onOpenNewSchedule = {
                                editingSchedule = null
                                scheduleInitialDate = LocalDate.now()
                                showScheduleSheet = true
                            },
                            onExportCsv = { viewModel.requestExportCsv() }
                        )

                        AppTab.PROFIL -> ProfilScreen(
                            state = state,
                            onDockCompactChange = { isDockCompact = it },
                            onOpenStats = {
                                riwayatSegment = RiwayatSegment.ANGGARAN
                                activeTab = AppTab.RIWAYAT
                            },
                            onUpdateProfile = { name, role -> viewModel.updateProfile(name, role) },
                            onSetThemeMode = { viewModel.setThemeMode(it) },
                            onSetWeatherMood = { viewModel.setWeatherMood(it) },
                            onSetPrivacyBlur = { viewModel.togglePrivacyBlur() },
                            onSetPaydayStartDay = { viewModel.setPaydayStartDay(it) },
                            onSetBiometricLock = { viewModel.setBiometricLock(it) },
                            onSetDynamicIslandEnabled = { viewModel.setDynamicIslandEnabled(it) },
                            onTriggerIslandTest = { viewModel.triggerDynamicIslandTest() },
                            onShowError = { viewModel.showErrorMessage(it) },
                            onSaveWallet = { id, name, type, initBal, iconKey, colorToken ->
                                viewModel.saveWallet(id, name, type, initBal, iconKey, colorToken)
                            },
                            onToggleWalletArchived = { viewModel.toggleWalletArchived(it) },
                            onSaveCustomCategory = { name, type, iconKey, colorToken ->
                                viewModel.saveCustomCategory(name, type, iconKey, colorToken)
                            },
                            onDeleteCustomCategory = { viewModel.deleteCustomCategory(it) },
                            onSaveQuickPreset = { existingId, title, type, amt, catId, wId, note ->
                                viewModel.saveQuickPreset(existingId, title, type, amt, catId, wId, note)
                            },
                            onDeleteQuickPreset = { viewModel.deleteQuickPreset(it) },
                            onExportCsv = { viewModel.requestExportCsv() },
                            onExportJson = { viewModel.requestExportJson() },
                            onImportJson = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) }
                        )
                    }
                }
            }

            // Interactive In-App Dynamic Island Pill overlaid cleanly at top
            DynamicIslandBar(
                session = state.activeIsland,
                onComplete = { viewModel.completeActiveIsland() },
                onSnooze = { viewModel.snoozeActiveIsland() },
                onDismiss = { viewModel.dismissActiveIsland() },
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // Scroll-Reactive Sinking & Shrinking Crystal Liquid Glass Bottom Navigation Dock
            if (!state.isLoading && state.loadError == null && !showTxSheet && !showScheduleSheet) {
                FloatingGlassBottomDock(
                    activeTab = activeTab,
                    isCompact = isDockCompact,
                    onSelectTab = {
                        activeTab = it
                        isDockCompact = false
                    },
                    navItems = navItems,
                    actionIcon = Icons.Outlined.Add,
                    actionDescription = if (activeTab == AppTab.JADWAL) "Tambah Jadwal" else "Catat Transaksi",
                    onActionClick = {
                        if (activeTab == AppTab.JADWAL) {
                            editingSchedule = null
                            scheduleInitialDate = LocalDate.now()
                            showScheduleSheet = true
                        } else {
                            editingTx = null
                            initialPreset = null
                            showTxSheet = true
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // Snackbar positioned cleanly above dock
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 94.dp, start = 16.dp, end = 16.dp)
            )

            // Crystal Liquid Glass Transaction Sheet (synchronized with app blur!)
            if (showTxSheet) {
                TransactionSheet(
                    state = state,
                    editingTransaction = editingTx,
                    initialPreset = initialPreset,
                    onDismiss = { showTxSheet = false },
                    onEditPreset = { preset ->
                        editingPresetTarget = preset
                        showPresetEditor = true
                    },
                    onSubmit = { id, type, amt, wId, tgtId, catId, note, occurredAt, onFieldErr ->
                        viewModel.saveTransaction(
                            existingId = id,
                            type = type,
                            amount = amt,
                            walletId = wId,
                            targetWalletId = tgtId,
                            categoryId = catId,
                            note = note,
                            occurredAt = occurredAt,
                            onFieldError = onFieldErr,
                            onSaved = { showTxSheet = false }
                        )
                    },
                    onDelete = { txId ->
                        viewModel.deleteTransaction(txId)
                        showTxSheet = false
                    }
                )
            }

            // Crystal Liquid Glass Schedule Sheet
            if (showScheduleSheet) {
                ScheduleSheet(
                    editingSchedule = editingSchedule,
                    initialDate = scheduleInitialDate,
                    onDismiss = { showScheduleSheet = false },
                    onSubmit = { id, title, cat, epochDay, startMin, endMin, loc, note, amt, remMin, island ->
                        viewModel.saveSchedule(
                            existingId = id,
                            title = title,
                            category = cat,
                            dateEpochDay = epochDay,
                            startMinute = startMin,
                            endMinute = endMin,
                            location = loc,
                            note = note,
                            amount = amt,
                            reminderMinutesBefore = remMin,
                            dynamicIslandEnabled = island,
                            onSaved = { showScheduleSheet = false }
                        )
                    },
                    onDelete = { schedId ->
                        viewModel.deleteSchedule(schedId)
                        showScheduleSheet = false
                    }
                )
            }
        }
    }

    if (showPresetEditor) {
        PresetEditorDialogV2(
            state = state,
            existing = editingPresetTarget,
            onDismiss = { showPresetEditor = false },
            onSave = { existingId, title, type, amt, catId, wId, note ->
                viewModel.saveQuickPreset(existingId, title, type, amt, catId, wId, note)
                showPresetEditor = false
            }
        )
    }

    val preview = restorePreviewData
    if (preview != null) {
        AlertDialog(
            onDismissRequest = { restorePreviewData = null },
            title = { Text("Pulihkan Data Backup?") },
            text = {
                Text(
                    "File backup valid:\n" +
                        "- ${preview.wallets.size} dompet\n" +
                        "- ${preview.categories.size} kategori\n" +
                        "- ${preview.transactions.size} transaksi\n" +
                        "- ${preview.budgets.size} anggaran\n" +
                        "- ${preview.schedules.size} jadwal\n" +
                        "- ${preview.savingsGoals.size} target tabungan\n\n" +
                        "Data saat ini akan digantikan oleh isi file backup ini."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.confirmRestoreBackup(preview)
                        restorePreviewData = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                ) {
                    Text("Pulihkan Sekarang")
                }
            },
            dismissButton = {
                TextButton(onClick = { restorePreviewData = null }) {
                    Text("Batal")
                }
            }
        )
    }
}
