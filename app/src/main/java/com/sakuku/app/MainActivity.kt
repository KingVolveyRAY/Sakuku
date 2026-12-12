package com.sakuku.app

import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChartOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sakuku.app.data.backup.ValidatedBackupData
import com.sakuku.app.data.local.QuickPresetEntity
import com.sakuku.app.data.local.TransactionEntity
import com.sakuku.app.ui.AppTab
import com.sakuku.app.ui.MainUiState
import com.sakuku.app.ui.MainViewModel
import com.sakuku.app.ui.UiEvent
import com.sakuku.app.ui.components.ErrorStateView
import com.sakuku.app.ui.components.LiquidGlassBackdrop
import com.sakuku.app.ui.components.LiquidGlassCard
import com.sakuku.app.ui.components.LoadingStateView
import com.sakuku.app.ui.components.WordRevealHeading
import com.sakuku.app.ui.screens.AnggaranScreen
import com.sakuku.app.ui.screens.BerandaScreen
import com.sakuku.app.ui.screens.LockScreen
import com.sakuku.app.ui.screens.PengaturanScreen
import com.sakuku.app.ui.screens.RiwayatScreen
import com.sakuku.app.ui.screens.TransactionSheet
import com.sakuku.app.ui.theme.SakuKuRadius
import com.sakuku.app.ui.theme.SakuKuSpacing
import com.sakuku.app.ui.theme.SakuKuTheme
import com.sakuku.app.ui.theme.SakuKuThemeTokens
import java.time.LocalDate

class MainActivity : FragmentActivity() {
    private var isUnlockedState = mutableStateOf(false)
    private var authErrorState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as SakuKuApp
        val factory = MainViewModel.Factory(app.repository)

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SakuKuRoot(
    viewModel: MainViewModel,
    state: MainUiState
) {
    val colors = SakuKuThemeTokens.colors
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by rememberSaveable { mutableStateOf(AppTab.BERANDA) }
    var showTxSheet by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var initialPreset by remember { mutableStateOf<QuickPresetEntity?>(null) }

    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var pendingExportCsv by remember { mutableStateOf<String?>(null) }
    var restorePreviewData by remember { mutableStateOf<ValidatedBackupData?>(null) }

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
                viewModel.showInfoMessage("Backup JSON berhasil disimpan")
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
            }
        }
    }

    LiquidGlassBackdrop {
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    WordRevealHeading(
                        text = if (activeTab == AppTab.BERANDA) "SakuKu" else activeTab.label,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.glassFillTop,
                    titleContentColor = colors.textPrimary
                )
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (!state.isLoading && state.loadError == null && activeTab != AppTab.PENGATURAN) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingTx = null
                        initialPreset = null
                        showTxSheet = true
                    },
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                    shape = RoundedCornerShape(SakuKuRadius.fab),
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = { Text("Catat") }
                )
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                LiquidGlassCard(
                    shape = RoundedCornerShape(24.dp),
                    animateEntrance = false
                ) {
                    NavigationBar(
                        containerColor = Color.Transparent,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets(0, 0, 0, 0)
                    ) {
                        val navItems = listOf(
                            Triple(AppTab.BERANDA, Icons.Outlined.Home, "Beranda"),
                            Triple(AppTab.RIWAYAT, Icons.AutoMirrored.Outlined.ReceiptLong, "Riwayat"),
                            Triple(AppTab.ANGGARAN, Icons.Outlined.PieChartOutline, "Anggaran"),
                            Triple(AppTab.PENGATURAN, Icons.Outlined.Settings, "Pengaturan")
                        )
                        for ((tab, icon, label) in navItems) {
                            NavigationBarItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = { Icon(imageVector = icon, contentDescription = label) },
                                label = { Text(label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.primary,
                                    selectedTextColor = colors.primary,
                                    indicatorColor = colors.primarySoft,
                                    unselectedIconColor = colors.textMuted,
                                    unselectedTextColor = colors.textMuted
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                state.isLoading -> {
                    LoadingStateView()
                }
                state.loadError != null -> {
                    ErrorStateView(
                        message = state.loadError,
                        onRetry = { viewModel.retryLoad() },
                        modifier = Modifier.padding(SakuKuSpacing.md)
                    )
                }
                else -> when (activeTab) {
                    AppTab.BERANDA -> BerandaScreen(
                        state = state,
                        onTogglePrivacyBlur = { viewModel.togglePrivacyBlur() },
                        onShiftCycle = { viewModel.shiftCycle(it) },
                        onResetCycle = { viewModel.resetCycleToCurrent() },
                        onOpenNewTransaction = {
                            editingTx = null
                            initialPreset = null
                            showTxSheet = true
                        },
                        onSelectPreset = { preset ->
                            editingTx = null
                            initialPreset = preset
                            showTxSheet = true
                        },
                        onEditTransaction = { tx ->
                            editingTx = tx
                            initialPreset = null
                            showTxSheet = true
                        },
                        onViewAllHistory = { activeTab = AppTab.RIWAYAT }
                    )

                    AppTab.RIWAYAT -> RiwayatScreen(
                        state = state,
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
                        }
                    )

                    AppTab.ANGGARAN -> AnggaranScreen(
                        state = state,
                        onShiftCycle = { viewModel.shiftCycle(it) },
                        onResetCycle = { viewModel.resetCycleToCurrent() },
                        onSaveBudget = { catId, limit -> viewModel.saveBudget(catId, limit) },
                        onDeleteBudget = { viewModel.deleteBudget(it) }
                    )

                    AppTab.PENGATURAN -> PengaturanScreen(
                        state = state,
                        onSetThemeMode = { viewModel.setThemeMode(it) },
                        onSetPaydayStartDay = { viewModel.setPaydayStartDay(it) },
                        onSetBiometricLock = { viewModel.setBiometricLock(it) },
                        onShowError = { msg -> viewModel.showErrorMessage(msg) },
                        onSaveWallet = { id, name, type, initBal, iconKey, colorToken ->
                            viewModel.saveWallet(id, name, type, initBal, iconKey, colorToken)
                        },
                        onToggleWalletArchived = { viewModel.toggleWalletArchived(it) },
                        onSaveCustomCategory = { name, type, iconKey, colorToken ->
                            viewModel.saveCustomCategory(name, type, iconKey, colorToken)
                        },
                        onDeleteCustomCategory = { viewModel.deleteCustomCategory(it) },
                        onSaveQuickPreset = { title, type, amt, catId, wId, note ->
                            viewModel.saveQuickPreset(title, type, amt, catId, wId, note)
                        },
                        onDeleteQuickPreset = { viewModel.deleteQuickPreset(it) },
                        onExportCsv = { viewModel.requestExportCsv() },
                        onExportJson = { viewModel.requestExportJson() },
                        onImportJson = {
                            importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                        }
                    )
                }
            }
        }
    }
    }

    if (showTxSheet) {
        TransactionSheet(
            state = state,
            editingTransaction = editingTx,
            initialPreset = initialPreset,
            onDismiss = { showTxSheet = false },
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
                        "- ${preview.budgets.size} anggaran\n\n" +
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
