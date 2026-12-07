package com.jk.personalfinance.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jk.personalfinance.model.TransactionEntry
import com.jk.personalfinance.ui.screens.AccountsScreen
import com.jk.personalfinance.ui.screens.DashboardScreen
import com.jk.personalfinance.ui.screens.GoalsScreen
import com.jk.personalfinance.ui.screens.LogEntrySheet
import com.jk.personalfinance.ui.screens.LogScreen
import com.jk.personalfinance.ui.screens.ReportsScreen
import com.jk.personalfinance.ui.screens.SetupScreen
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JKFinanceApp(
    viewModel: FinanceViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableStateOf(AppTab.DASHBOARD) }
    var showSetup by remember { mutableStateOf(false) }
    var logIssuesOnly by remember { mutableStateOf(false) }
    var showEntrySheet by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<TransactionEntry?>(null) }

    fun showMessage(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.exportLogCsv().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                showMessage("Exported Log CSV")
            }.onFailure {
                showMessage("Export failed: ${it.message}")
            }
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { text ->
                val result = viewModel.importLogCsv(text)
                showMessage("Imported ${result.imported.size} rows (${result.skippedRows.size} skipped)")
            }.onFailure {
                showMessage("Import failed: ${it.message}")
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(viewModel.exportBackupJson().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                showMessage("Saved full JSON backup")
            }.onFailure {
                showMessage("Backup failed: ${it.message}")
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            }.onSuccess { text ->
                val ok = viewModel.importBackupJson(text)
                showMessage(if (ok) "Backup restored" else "Invalid backup JSON file")
            }.onFailure {
                showMessage("Restore failed: ${it.message}")
            }
        }
    }

    if (showEntrySheet) {
        LogEntrySheet(
            yearData = uiState.yearData,
            initialEntry = editingEntry,
            onDismiss = {
                showEntrySheet = false
                editingEntry = null
            },
            onSave = { entry ->
                viewModel.upsertTransaction(entry)
                showEntrySheet = false
                editingEntry = null
            },
            onDelete = editingEntry?.let { entry ->
                {
                    viewModel.deleteTransaction(entry.id)
                    showEntrySheet = false
                    editingEntry = null
                }
            },
        )
    }

    if (showSetup) {
        SetupScreen(
            uiState = uiState,
            onBack = { showSetup = false },
            onSwitchYear = viewModel::switchYear,
            onUpdateBasics = { rec, rate ->
                viewModel.updateSetupBasics(rec, rate)
                showMessage("Opening settings saved")
            },
            onUpsertAccount = viewModel::upsertAccount,
            onUpsertCategory = viewModel::upsertCategory,
            onDeleteCategory = viewModel::deleteCategory,
            onExportCsv = { exportCsvLauncher.launch("jk_finance_${uiState.activeYear}_log.csv") },
            onImportCsv = { importCsvLauncher.launch(arrayOf("text/*", "text/csv", "text/comma-separated-values")) },
            onExportJson = { exportJsonLauncher.launch("jk_finance_backup_${uiState.activeYear}.json") },
            onImportJson = { importJsonLauncher.launch(arrayOf("application/json", "text/*")) },
            onClearTransactions = {
                viewModel.clearTransactionsKeepSetup()
                showMessage("Cleared Log rows for ${uiState.activeYear}")
            },
            onLoadDemo2027 = {
                viewModel.loadDemo2027()
                showMessage("Loaded 2027 Google Sheet demo")
            },
        )
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (activeTab) {
                            AppTab.DASHBOARD -> "JK Finance • ${uiState.activeYear}"
                            AppTab.LOG -> "Log (${uiState.activeYear})"
                            AppTab.REPORTS -> "Reports (${uiState.activeYear})"
                            AppTab.ACCOUNTS -> "Accounts (${uiState.activeYear})"
                            AppTab.GOALS -> "Goals (${uiState.activeYear})"
                        },
                    )
                },
                actions = {
                    IconButton(onClick = { showSetup = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Setup & Backup")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingEntry = null
                    showEntrySheet = true
                },
            ) {
                Icon(Icons.Default.Add, contentDescription = "Log Entry")
            }
        },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        AppTab.DASHBOARD -> Icons.Default.Dashboard
                        AppTab.LOG -> Icons.AutoMirrored.Filled.ReceiptLong
                        AppTab.REPORTS -> Icons.Default.Assessment
                        AppTab.ACCOUNTS -> Icons.Default.AccountBalanceWallet
                        AppTab.GOALS -> Icons.Default.Flag
                    }
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = {
                            if (tab != AppTab.LOG) logIssuesOnly = false
                            activeTab = tab
                        },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (activeTab) {
                AppTab.DASHBOARD -> DashboardScreen(
                    uiState = uiState,
                    onOpenAttentionRows = {
                        logIssuesOnly = true
                        activeTab = AppTab.LOG
                    },
                    onOpenGoals = { activeTab = AppTab.GOALS },
                )
                AppTab.LOG -> LogScreen(
                    uiState = uiState,
                    showOnlyIssuesInitial = logIssuesOnly,
                    onEditTransaction = { tx ->
                        editingEntry = tx
                        showEntrySheet = true
                    },
                )
                AppTab.REPORTS -> ReportsScreen(
                    uiState = uiState,
                    onSelectMonth = viewModel::selectMonth,
                )
                AppTab.ACCOUNTS -> AccountsScreen(
                    uiState = uiState,
                    onSaveMonthClosings = viewModel::updateMonthClosings,
                )
                AppTab.GOALS -> GoalsScreen(
                    uiState = uiState,
                    onUpsertGoal = viewModel::upsertGoal,
                    onDeleteGoal = viewModel::deleteGoal,
                )
            }
        }
    }
}
