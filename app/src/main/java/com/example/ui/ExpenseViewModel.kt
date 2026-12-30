package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.ExpenseCategory
import com.example.data.ExpenseEntity
import com.example.data.ExpenseRepository
import com.example.data.SettingsRepository
import com.example.data.UserSettings
import com.example.reminders.NotificationHelper
import com.example.reminders.ReminderScheduler
import com.example.util.Formatters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HomeScope { TODAY, WEEK }

data class CategoryBreakdownItem(
    val category: ExpenseCategory,
    val total: Double,
    val count: Int,
    val ratio: Float
)

data class DailyTrendPoint(
    val dayStartMs: Long,
    val label: String,
    val total: Double,
    val isSelected: Boolean
)

data class HomeUiState(
    val todayTotal: Double = 0.0,
    val todayCount: Int = 0,
    val todayBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val visibleExpenses: List<ExpenseEntity> = emptyList(),
    val selectedCategory: ExpenseCategory? = null,
    val selectedScope: HomeScope = HomeScope.TODAY,
    val currencySymbol: String = "ر.س"
)

data class SummaryUiState(
    val selectedDayStartMs: Long = Formatters.startOfDay(System.currentTimeMillis()),
    val isToday: Boolean = true,
    val totalSpent: Double = 0.0,
    val expenseCount: Int = 0,
    val averageExpense: Double = 0.0,
    val topCategory: CategoryBreakdownItem? = null,
    val breakdown: List<CategoryBreakdownItem> = emptyList(),
    val last7DaysTrend: List<DailyTrendPoint> = emptyList(),
    val currencySymbol: String = "ر.س"
)

class ExpenseViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val database = AppDatabase.getInstance(appContext)
    private val expenseRepository = ExpenseRepository(database.expenseDao())
    private val settingsRepository = SettingsRepository(appContext)

    private val _selectedCategory = MutableStateFlow<ExpenseCategory?>(null)
    private val _homeScope = MutableStateFlow(HomeScope.TODAY)
    private val _summaryDayOffset = MutableStateFlow(0)

    private val _pendingRoute = MutableStateFlow<String?>(null)
    val pendingRoute: StateFlow<String?> = _pendingRoute.asStateFlow()

    val settings: StateFlow<UserSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserSettings()
        )

    val totalStoredCount: StateFlow<Int> = expenseRepository.totalCount
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val homeUiState: StateFlow<HomeUiState> = combine(
        expenseRepository.allExpenses,
        _selectedCategory,
        _homeScope,
        settings
    ) { allExpenses, selectedCategory, scope, currentSettings ->
        val todayStart = Formatters.startOfDay(System.currentTimeMillis())
        val todayEnd = Formatters.addDays(todayStart, 1)
        val weekStart = Formatters.addDays(todayStart, -6)

        val todayExpenses = allExpenses.filter { it.timestamp in todayStart until todayEnd }
        val todayTotal = todayExpenses.sumOf { it.amount }
        val todayBreakdown = computeBreakdown(todayExpenses, todayTotal)

        val scopedExpenses = when (scope) {
            HomeScope.TODAY -> todayExpenses
            HomeScope.WEEK -> allExpenses.filter { it.timestamp in weekStart until todayEnd }
        }
        val filteredExpenses = if (selectedCategory == null) {
            scopedExpenses
        } else {
            scopedExpenses.filter { it.category == selectedCategory }
        }

        HomeUiState(
            todayTotal = todayTotal,
            todayCount = todayExpenses.size,
            todayBreakdown = todayBreakdown,
            visibleExpenses = filteredExpenses,
            selectedCategory = selectedCategory,
            selectedScope = scope,
            currencySymbol = currentSettings.currencySymbol
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    val summaryUiState: StateFlow<SummaryUiState> = combine(
        expenseRepository.allExpenses,
        _summaryDayOffset,
        settings
    ) { allExpenses, offsetDays, currentSettings ->
        val todayStart = Formatters.startOfDay(System.currentTimeMillis())
        val selectedStart = Formatters.addDays(todayStart, offsetDays)
        val selectedEnd = Formatters.addDays(selectedStart, 1)

        val dayExpenses = allExpenses.filter { it.timestamp in selectedStart until selectedEnd }
        val total = dayExpenses.sumOf { it.amount }
        val count = dayExpenses.size
        val average = if (count > 0) total / count else 0.0
        val breakdown = computeBreakdown(dayExpenses, total)

        val trendPoints = (-6..0).map { delta ->
            val pointStart = Formatters.addDays(selectedStart, delta)
            val pointEnd = Formatters.addDays(pointStart, 1)
            val pointTotal = allExpenses
                .filter { it.timestamp in pointStart until pointEnd }
                .sumOf { it.amount }
            DailyTrendPoint(
                dayStartMs = pointStart,
                label = if (pointStart == todayStart) "اليوم" else Formatters.formatShortDayName(pointStart),
                total = pointTotal,
                isSelected = pointStart == selectedStart
            )
        }

        SummaryUiState(
            selectedDayStartMs = selectedStart,
            isToday = offsetDays == 0,
            totalSpent = total,
            expenseCount = count,
            averageExpense = average,
            topCategory = breakdown.firstOrNull(),
            breakdown = breakdown,
            last7DaysTrend = trendPoints,
            currencySymbol = currentSettings.currencySymbol
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SummaryUiState()
    )

    fun selectCategory(category: ExpenseCategory?) {
        _selectedCategory.value = if (_selectedCategory.value == category) null else category
    }

    fun selectScope(scope: HomeScope) {
        _homeScope.value = scope
    }

    fun shiftSummaryDay(delta: Int) {
        val next = (_summaryDayOffset.value + delta).coerceAtMost(0)
        _summaryDayOffset.value = next
    }

    fun resetSummaryToToday() {
        _summaryDayOffset.value = 0
    }

    fun setPendingRoute(route: String?) {
        _pendingRoute.value = route
    }

    fun addExpense(
        amount: Double,
        category: ExpenseCategory,
        note: String,
        fromVoice: Boolean
    ) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            expenseRepository.insert(
                ExpenseEntity(
                    amount = amount,
                    categoryKey = category.key,
                    note = note.trim().ifBlank { appContext.getString(category.labelRes) },
                    timestamp = System.currentTimeMillis(),
                    inputSource = if (fromVoice) ExpenseEntity.SOURCE_VOICE else ExpenseEntity.SOURCE_MANUAL
                )
            )
        }
    }

    fun updateExpense(
        existing: ExpenseEntity,
        amount: Double,
        category: ExpenseCategory,
        note: String
    ) {
        if (amount <= 0.0) return
        viewModelScope.launch {
            expenseRepository.update(
                existing.copy(
                    amount = amount,
                    categoryKey = category.key,
                    note = note.trim().ifBlank { appContext.getString(category.labelRes) }
                )
            )
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            expenseRepository.delete(expense)
        }
    }

    fun clearAllExpenses() {
        viewModelScope.launch {
            expenseRepository.deleteAll()
        }
    }

    fun updatePeriodicEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPeriodicEnabled(enabled)
            val updated = settingsRepository.getCurrentSettings()
            ReminderScheduler.applySettings(appContext, updated)
        }
    }

    fun updatePeriodicInterval(hours: Int) {
        viewModelScope.launch {
            settingsRepository.setPeriodicIntervalHours(hours)
            val updated = settingsRepository.getCurrentSettings()
            if (updated.periodicEnabled) {
                ReminderScheduler.schedulePeriodic(appContext, updated.periodicIntervalHours)
            }
        }
    }

    fun updateEveningEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setEveningEnabled(enabled)
            val updated = settingsRepository.getCurrentSettings()
            ReminderScheduler.applySettings(appContext, updated)
        }
    }

    fun updateEveningTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setEveningTime(hour, minute)
            val updated = settingsRepository.getCurrentSettings()
            if (updated.eveningEnabled) {
                ReminderScheduler.scheduleEvening(appContext, updated.eveningHour, updated.eveningMinute)
            }
        }
    }

    fun updateCurrency(symbol: String) {
        viewModelScope.launch {
            settingsRepository.setCurrencySymbol(symbol)
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            val (startMs, endMs) = Formatters.dayBounds(System.currentTimeMillis())
            val total = expenseRepository.getTotalInRange(startMs, endMs)
            val count = expenseRepository.getCountInRange(startMs, endMs)
            val currency = settingsRepository.getCurrentSettings().currencySymbol
            NotificationHelper.showEveningSummary(appContext, total, count, currency)
        }
    }

    private fun computeBreakdown(
        expenses: List<ExpenseEntity>,
        total: Double
    ): List<CategoryBreakdownItem> {
        if (expenses.isEmpty() || total <= 0.0) return emptyList()
        return expenses
            .groupBy { it.category }
            .map { (category, list) ->
                val catTotal = list.sumOf { it.amount }
                CategoryBreakdownItem(
                    category = category,
                    total = catTotal,
                    count = list.size,
                    ratio = (catTotal / total).toFloat().coerceIn(0f, 1f)
                )
            }
            .sortedByDescending { it.total }
    }
}
