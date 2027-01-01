package com.example.hooligan

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.hooligan.data.ExpenseCsvExporter
import com.example.hooligan.data.ExpenseRepository
import com.example.hooligan.data.ExportResult
import com.example.hooligan.data.SettingsRepository
import com.example.hooligan.data.ThemeMode
import com.example.hooligan.data.UserSettings
import com.example.hooligan.data.local.ExpenseDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

data class ExpenseDashboardUiState(
    val expenses: List<Expense> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val isSyncing: Boolean = false,
    val syncError: Boolean = false,
    val isExporting: Boolean = false
) {
    val currentMonth: YearMonth
        get() = YearMonth.now()

    val thisMonthExpenses: List<Expense>
        get() = expenses.filter { YearMonth.from(it.date) == currentMonth }

    // Computed from every expense in this month regardless of category filter (never stored)
    val thisMonthTotalUsd: Double
        get() = calculateMonthTotalUsd(expenses, currentMonth)

    // Derived value: budget minus this month's total of every expense (never stored)
    val budgetLeftUsd: Double
        get() = settings.monthlyBudgetUsd - thisMonthTotalUsd

    val isOverBudget: Boolean
        get() = budgetLeftUsd < 0.0
}

fun calculateMonthTotalUsd(
    expenses: List<Expense>,
    month: YearMonth = YearMonth.now()
): Double {
    return expenses
        .filter { YearMonth.from(it.date) == month }
        .sumOf { expense ->
            if (expense.currency.equals("USD", ignoreCase = true)) {
                expense.amount
            } else {
                expense.amount / USD_TO_KHR_RATE.toDouble()
            }
        }
}

fun isThisMonthOverBudget(
    expenses: List<Expense>,
    monthlyBudgetUsd: Double,
    month: YearMonth = YearMonth.now()
): Boolean {
    return calculateMonthTotalUsd(expenses, month) > monthlyBudgetUsd
}

class ExpenseViewModel(
    private val repository: ExpenseRepository,
    private val settingsRepository: SettingsRepository,
    private val csvExporter: ExpenseCsvExporter
) : ViewModel() {

    private val logTag = "ExpenseViewModel"

    private val _isSyncing = MutableStateFlow(false)
    private val _syncError = MutableStateFlow(false)
    private val _isExporting = MutableStateFlow(false)

    val uiState: StateFlow<ExpenseDashboardUiState> = combine(
        repository.expenses,
        settingsRepository.settings,
        _isSyncing,
        _syncError,
        _isExporting
    ) { expenses, settings, isSyncing, syncError, isExporting ->
        ExpenseDashboardUiState(
            expenses = expenses,
            settings = settings,
            isSyncing = isSyncing,
            syncError = syncError,
            isExporting = isExporting
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExpenseDashboardUiState()
    )

    init {
        refreshExpenses()
    }

    fun refreshExpenses() {
        viewModelScope.launch {
            _isSyncing.value = true
            _syncError.value = false
            try {
                repository.refreshExpenses()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(logTag, "Failed to refresh expenses from API; keeping Room data", e)
                _syncError.value = true
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun addExpense(
        expense: Expense,
        onComplete: (Boolean) -> Unit = {},
        onBudgetExceeded: (Expense) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val created = repository.addExpense(expense)
                Log.d(logTag, "Expense added to API and saved in Room: ID=${created.id}")
                val allExpenses = repository.getAllExpensesOnce()
                val monthlyBudgetUsd = settingsRepository.settings.first().monthlyBudgetUsd
                if (isThisMonthOverBudget(allExpenses, monthlyBudgetUsd)) {
                    onBudgetExceeded(created)
                }
                onComplete(true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(logTag, "Failed to add expense", e)
                onComplete(false)
            }
        }
    }

    fun updateExpense(
        expense: Expense,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val updated = repository.updateExpense(expense)
                Log.d(logTag, "Expense updated in API and saved in Room: ID=${updated.id}")
                onComplete(true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(logTag, "Failed to update expense", e)
                onComplete(false)
            }
        }
    }

    fun deleteExpense(
        expense: Expense,
        onDeleted: () -> Unit = {},
        onError: () -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                repository.deleteExpense(expense.id)
                Log.d(logTag, "Expense deleted from API and Room: ID=${expense.id}")
                onDeleted()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(logTag, "Failed to delete expense", e)
                onError()
            }
        }
    }

    fun restoreExpense(
        expense: Expense,
        onComplete: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val restored = repository.addExpense(expense)
                Log.d(logTag, "Expense restored (Undo) to API and Room: ID=${restored.id}")
                onComplete(true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(logTag, "Failed to restore expense", e)
                onComplete(false)
            }
        }
    }

    fun setDefaultCurrency(currency: String) {
        viewModelScope.launch {
            settingsRepository.setDefaultCurrency(currency)
        }
    }

    fun setThemeMode(themeMode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(themeMode)
        }
    }

    fun setMonthlyBudgetUsd(budgetUsd: Double) {
        viewModelScope.launch {
            settingsRepository.setMonthlyBudgetUsd(budgetUsd)
        }
    }

    fun exportExpenses(onResult: (Result<ExportResult>) -> Unit) {
        if (_isExporting.value) return
        viewModelScope.launch {
            _isExporting.value = true
            try {
                val allExpenses = repository.getAllExpensesOnce()
                val result = csvExporter.export(allExpenses)
                settingsRepository.setLastExportTimeMillis(result.exportedAtMillis)
                onResult(Result.success(result))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(logTag, "Failed to export expenses", e)
                onResult(Result.failure(e))
            } finally {
                _isExporting.value = false
            }
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val dao = ExpenseDatabase.getInstance(appContext).expenseDao()
                    val repository = ExpenseRepository(expenseDao = dao)
                    val settingsRepository = SettingsRepository(appContext)
                    val csvExporter = ExpenseCsvExporter(appContext)
                    return ExpenseViewModel(
                        repository = repository,
                        settingsRepository = settingsRepository,
                        csvExporter = csvExporter
                    ) as T
                }
            }
        }
    }
}
