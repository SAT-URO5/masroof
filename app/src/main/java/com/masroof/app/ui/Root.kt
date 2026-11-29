package com.masroof.app.ui

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.masroof.app.MainViewModel
import com.masroof.app.data.AppSettings
import com.masroof.app.data.TransactionEntity
import com.masroof.app.data.isIncome
import kotlinx.coroutines.launch

/** الشاشات: بنتنقل بينها بمتغير حالة بسيط بدل مكتبة Navigation. */
sealed interface Screen {
    data object Home : Screen
    data object History : Screen
    data object Settings : Screen
    data object EditBudget : Screen
    data class AddEdit(
        val editing: TransactionEntity?,
        val income: Boolean,
        val from: Screen
    ) : Screen
}

@Composable
fun MasroofRoot(vm: MainViewModel) {
    val settings by vm.settings.collectAsState()
    val current = settings
    val dark = current?.darkMode ?: true

    MasroofTheme(dark = dark) {
        val activity = LocalContext.current as? ComponentActivity

        // لون أيقونات شريط الحالة يتبع الثيم بتاع التطبيق (مش ثيم النظام)
        DisposableEffect(dark) {
            val style = if (dark) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(
                    android.graphics.Color.TRANSPARENT,
                    android.graphics.Color.TRANSPARENT
                )
            }
            activity?.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            onDispose { }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (current != null) {
                AppContent(vm = vm, settings = current)
            }
        }
    }
}

@Composable
private fun AppContent(vm: MainViewModel, settings: AppSettings) {
    val summaryState by vm.summary.collectAsState()
    val periodTx by vm.periodTransactions.collectAsState()
    val allTx by vm.allTransactions.collectAsState()
    val categories by vm.categories.collectAsState()

    val snackbar = remember { SnackbarHostState() }
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }

    // رسائل الـ Snackbar (تم الحفظ / تم الحذف ...) وزر "تراجع"
    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            snackbar.currentSnackbarData?.dismiss()
            launch {
                val result = snackbar.showSnackbar(
                    message = event.message,
                    actionLabel = if (event.undo != null) "تراجع" else null,
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed && event.undo != null) {
                    vm.undo(event.undo)
                }
            }
        }
    }

    val summary = summaryState

    if (!settings.setupDone) {
        SetupScreen(
            first = true,
            initialMode = settings.mode,
            initialBudgetMinor = 0L,
            currency = settings.currency,
            onSave = { mode, minor -> vm.completeSetup(mode, minor) },
            onBack = null
        )
    } else if (summary != null) {
        BackHandler(enabled = screen != Screen.Home) {
            screen = if (screen == Screen.EditBudget) Screen.Settings else Screen.Home
        }

        when (val current = screen) {
            Screen.Home -> HomeScreen(
                settings = settings,
                summary = summary,
                transactions = periodTx,
                snackbarHostState = snackbar,
                onAddExpense = { screen = Screen.AddEdit(null, false, Screen.Home) },
                onAddIncome = { screen = Screen.AddEdit(null, true, Screen.Home) },
                onEdit = { tx -> screen = Screen.AddEdit(tx, tx.isIncome, Screen.Home) },
                onDelete = { tx -> vm.deleteTransaction(tx) },
                onOpenHistory = { screen = Screen.History },
                onOpenSettings = { screen = Screen.Settings },
                onToggleDark = { vm.setDarkMode(!settings.darkMode) },
                onStartNewPeriod = { carry -> vm.startNewPeriod(carry) }
            )

            Screen.History -> HistoryScreen(
                periodTx = periodTx,
                allTx = allTx,
                currency = settings.currency,
                snackbarHostState = snackbar,
                onBack = { screen = Screen.Home },
                onEdit = { tx -> screen = Screen.AddEdit(tx, tx.isIncome, Screen.History) },
                onDelete = { tx -> vm.deleteTransaction(tx) }
            )

            Screen.Settings -> SettingsScreen(
                vm = vm,
                settings = settings,
                summary = summary,
                categories = categories,
                snackbarHostState = snackbar,
                onBack = { screen = Screen.Home },
                onEditBudget = { screen = Screen.EditBudget }
            )

            Screen.EditBudget -> SetupScreen(
                first = false,
                initialMode = settings.mode,
                initialBudgetMinor = settings.budgetMinor,
                currency = settings.currency,
                onSave = { mode, minor ->
                    vm.updateBudget(mode, minor)
                    screen = Screen.Settings
                },
                onBack = { screen = Screen.Settings }
            )

            is Screen.AddEdit -> {
                val editing = current.editing
                val deleteAction: (() -> Unit)? = editing?.let { tx ->
                    val action: () -> Unit = {
                        vm.deleteTransaction(tx)
                        screen = current.from
                    }
                    action
                }
                AddEditScreen(
                    editing = editing,
                    startAsIncome = current.income,
                    categories = categories,
                    currency = settings.currency,
                    lastCategory = settings.lastCategory,
                    periodStart = settings.periodStart,
                    onSave = { income, minor, name, emoji, note, day ->
                        vm.saveTransaction(editing, income, minor, name, emoji, note, day)
                        screen = current.from
                    },
                    onDelete = deleteAction,
                    onAddCategory = { name, emoji -> vm.addCategory(name, emoji) },
                    onBack = { screen = current.from }
                )
            }
        }
    }
}
