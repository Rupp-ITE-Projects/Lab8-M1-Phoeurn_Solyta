package com.example.hooligan

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.hooligan.data.ThemeMode
import com.example.hooligan.notifications.NotificationHelper
import com.example.hooligan.ui.theme.HooliganTheme
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val openDashboardTrigger = MutableStateFlow(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        NotificationHelper.createNotificationChannels(applicationContext)
        logFcmToken()
        handleNotificationIntent(intent)

        setContent {
            val expenseViewModel: ExpenseViewModel = viewModel(
                factory = ExpenseViewModel.factory(applicationContext)
            )
            val uiState by expenseViewModel.uiState.collectAsStateWithLifecycle()
            val dashboardTrigger by openDashboardTrigger.collectAsStateWithLifecycle()

            var notificationsEnabled by remember {
                mutableStateOf(NotificationHelper.hasNotificationPermission(this))
            }
            var hasRequestedNotifPermission by rememberSaveable { mutableStateOf(false) }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) {
                notificationsEnabled = NotificationHelper.hasNotificationPermission(this)
            }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !notificationsEnabled &&
                    !hasRequestedNotifPermission
                ) {
                    hasRequestedNotifPermission = true
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                notificationsEnabled = NotificationHelper.hasNotificationPermission(this)
            }

            fun turnOnNotifications() {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openAppNotificationSettings()
                }
            }

            val useDarkTheme = when (uiState.settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            HooliganTheme(darkTheme = useDarkTheme) {
                val currentExpenses = uiState.expenses
                val coroutineScope = rememberCoroutineScope()
                val dashboardSnackbarHostState = remember { SnackbarHostState() }
                val settingsSnackbarHostState = remember { SnackbarHostState() }

                val availableCategories = listOf(
                    getString(R.string.cat_food),
                    getString(R.string.cat_shopping),
                    getString(R.string.cat_drinks),
                    getString(R.string.cat_transport)
                )

                val backStack = rememberNavBackStack(NavKey.Dashboard)

                LaunchedEffect(dashboardTrigger) {
                    if (dashboardTrigger > 0) {
                        while (backStack.size > 1) {
                            backStack.removeLastOrNull()
                        }
                    }
                }

                fun handleDelete(expenseToDelete: Expense, popBack: Boolean = false) {
                    expenseViewModel.deleteExpense(
                        expense = expenseToDelete,
                        onDeleted = {
                            if (popBack && backStack.size > 1) {
                                backStack.removeLastOrNull()
                            }
                            coroutineScope.launch {
                                dashboardSnackbarHostState.currentSnackbarData?.dismiss()
                                val result = dashboardSnackbarHostState.showSnackbar(
                                    message = getString(R.string.msg_expense_deleted),
                                    actionLabel = getString(R.string.action_undo),
                                    duration = SnackbarDuration.Short
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    expenseViewModel.restoreExpense(
                                        expense = expenseToDelete
                                    ) { restored ->
                                        if (!restored) {
                                            coroutineScope.launch {
                                                dashboardSnackbarHostState.showSnackbar(
                                                    message = getString(R.string.msg_action_failed),
                                                    duration = SnackbarDuration.Short
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        onError = {
                            coroutineScope.launch {
                                dashboardSnackbarHostState.showSnackbar(
                                    message = getString(R.string.msg_action_failed),
                                    duration = SnackbarDuration.Short
                                )
                            }
                        }
                    )
                }

                NavDisplay(
                    backStack = backStack,
                    onBack = {
                        if (backStack.size > 1) {
                            backStack.removeLastOrNull()
                        }
                    }
                ) { navKey ->
                    when (navKey) {
                        is NavKey.Dashboard -> {
                            ExpenseDashboard(
                                uiState = uiState,
                                categories = availableCategories,
                                notificationsEnabled = notificationsEnabled,
                                onTurnOnNotifications = { turnOnNotifications() },
                                onExpenseClick = { clickedExpense ->
                                    backStack.add(NavKey.Detail(clickedExpense.id))
                                },
                                onAddExpense = {
                                    backStack.add(NavKey.Form(null))
                                },
                                onDeleteExpense = { expenseToDelete ->
                                    handleDelete(expenseToDelete, popBack = false)
                                },
                                onOpenSettings = {
                                    backStack.add(NavKey.Settings)
                                },
                                onRetry = {
                                    expenseViewModel.refreshExpenses()
                                },
                                snackbarHostState = dashboardSnackbarHostState
                            )
                        }

                        is NavKey.Settings -> {
                            SettingsScreen(
                                settings = uiState.settings,
                                isExporting = uiState.isExporting,
                                onBack = {
                                    backStack.removeLastOrNull()
                                },
                                onCurrencyChange = { currency ->
                                    expenseViewModel.setDefaultCurrency(currency)
                                },
                                onThemeChange = { themeMode ->
                                    expenseViewModel.setThemeMode(themeMode)
                                },
                                onMonthlyBudgetChange = { budgetUsd ->
                                    expenseViewModel.setMonthlyBudgetUsd(budgetUsd)
                                },
                                onExportClick = {
                                    expenseViewModel.exportExpenses { result ->
                                        coroutineScope.launch {
                                            settingsSnackbarHostState.currentSnackbarData?.dismiss()
                                            result.fold(
                                                onSuccess = { exportResult ->
                                                    settingsSnackbarHostState.showSnackbar(
                                                        message = getString(
                                                            R.string.msg_export_success,
                                                            exportResult.exportedCount,
                                                            exportResult.downloadsLocation
                                                        ),
                                                        duration = SnackbarDuration.Long
                                                    )
                                                },
                                                onFailure = {
                                                    settingsSnackbarHostState.showSnackbar(
                                                        message = getString(R.string.msg_export_failed),
                                                        duration = SnackbarDuration.Short
                                                    )
                                                }
                                            )
                                        }
                                    }
                                },
                                snackbarHostState = settingsSnackbarHostState
                            )
                        }

                        is NavKey.Detail -> {
                            ExpenseDetailScreen(
                                expenseId = navKey.expenseId,
                                expenses = currentExpenses,
                                onBack = {
                                    backStack.removeLastOrNull()
                                },
                                onEdit = { expenseToEdit ->
                                    backStack.add(NavKey.Form(expenseToEdit.id))
                                },
                                onDelete = { expenseToDelete ->
                                    handleDelete(expenseToDelete, popBack = true)
                                },
                                snackbarHostState = dashboardSnackbarHostState
                            )
                        }

                        is NavKey.Form -> {
                            val isEdit = navKey.expenseId != null
                            ExpenseFormScreen(
                                expenseId = navKey.expenseId,
                                expenses = currentExpenses,
                                categories = availableCategories,
                                defaultCurrency = uiState.settings.defaultCurrency,
                                onBack = {
                                    backStack.removeLastOrNull()
                                },
                                onSave = { savedExpense ->
                                    val onSaveComplete: (Boolean) -> Unit = { success ->
                                        if (success) {
                                            while (backStack.size > 1 && (backStack.last() is NavKey.Form || backStack.last() is NavKey.Detail)) {
                                                backStack.removeLastOrNull()
                                            }
                                            coroutineScope.launch {
                                                dashboardSnackbarHostState.showSnackbar(
                                                    message = getString(R.string.msg_expense_saved),
                                                    duration = SnackbarDuration.Short
                                                )
                                            }
                                        } else {
                                            coroutineScope.launch {
                                                dashboardSnackbarHostState.showSnackbar(
                                                    message = getString(R.string.msg_action_failed),
                                                    duration = SnackbarDuration.Short
                                                )
                                            }
                                        }
                                    }

                                    if (isEdit) {
                                        expenseViewModel.updateExpense(savedExpense, onSaveComplete)
                                    } else {
                                        expenseViewModel.addExpense(
                                            expense = savedExpense,
                                            onComplete = onSaveComplete,
                                            onBudgetExceeded = { createdExpense ->
                                                NotificationHelper.showBudgetWarningNotification(
                                                    context = applicationContext,
                                                    expense = createdExpense
                                                )
                                            }
                                        )
                                    }
                                },
                                snackbarHostState = dashboardSnackbarHostState
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(NotificationHelper.EXTRA_OPEN_DASHBOARD, false) == true) {
            intent.removeExtra(NotificationHelper.EXTRA_OPEN_DASHBOARD)
            openDashboardTrigger.value += 1
        }
    }

    private fun openAppNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
            startActivity(fallback)
        }
    }

    private fun logFcmToken() {
        try {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    Log.w("FCM", "Fetching FCM registration token failed", task.exception)
                    return@addOnCompleteListener
                }
                Log.d("FCM", "FCM registration token: ${task.result}")
            }
        } catch (e: IllegalStateException) {
            Log.w("FCM", "Firebase not initialized yet (add app/google-services.json)", e)
        }
    }
}
