package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.ChatTurn
import com.example.data.ai.WallyAiService
import com.example.data.firebase.WallyRepository
import com.example.data.model.CategoryBreakdown
import com.example.data.model.CurrencyOption
import com.example.data.model.EntryType
import com.example.data.model.MonthlyBudget
import com.example.data.model.SupportedCurrencies
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WallyCategory
import com.example.data.model.WallyTransaction
import com.example.data.model.WeeklyStatementSummary
import com.example.data.model.currentMonthKey
import com.example.data.model.formatMonthLabel
import com.example.data.model.isFirstWeekOfMonth
import com.example.data.model.shiftMonthKey
import com.example.data.preferences.NotificationPrefsDataStore
import com.example.notifications.WallyNotificationHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val TAG = "WallyViewModel"
private const val STOP_TIMEOUT_MS = 5000L

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data object Loading : AiStreamState
    data class Streaming(val text: String) : AiStreamState
    data class Success(val text: String) : AiStreamState
    data class Error(val message: String) : AiStreamState
}

data class WallyDashboardData(
    val profile: UserProfile?,
    val selectedMonthKey: String,
    val monthBudget: MonthlyBudget?,
    val currentMonthBudget: MonthlyBudget?,
    val allTransactions: List<WallyTransaction>,
    val monthTransactions: List<WallyTransaction>,
    val baseMonthlyIncome: Double,
    val extraMonthIncome: Double,
    val totalMonthlyIncome: Double,
    val totalMonthExpenses: Double,
    val budgetGoal: Double,
    val savingsTarget: Double,
    val remainingBudget: Double,
    val projectedSavings: Double,
    val monthCategoryBreakdown: List<CategoryBreakdown>,
    val weeklyStatement: WeeklyStatementSummary,
    val showMonthlyCheckInBanner: Boolean
)

class WallyViewModel(
    private val repository: WallyRepository,
    private val aiService: WallyAiService,
    private val prefsStore: NotificationPrefsDataStore,
    private val currentUserId: String,
    val initialDisplayName: String
) : ViewModel() {

    private val _selectedMonthKey = MutableStateFlow(currentMonthKey())
    val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

    private val _monthlyPromptDismissed = MutableStateFlow(false)

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome",
                isUser = false,
                text = "Hi! I'm Wally, your friendly finance companion. Ask me anything about your monthly budget, weekly spending, or easy ways to grow your savings!"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatSending = MutableStateFlow(false)
    val isChatSending: StateFlow<Boolean> = _isChatSending.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _savingsTipsState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val savingsTipsState: StateFlow<AiStreamState> = _savingsTipsState.asStateFlow()

    private val profileFlow = repository.observeUserProfile(currentUserId)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val selectedBudgetFlow = _selectedMonthKey.flatMapLatest { monthKey ->
        repository.observeMonthlyBudget(currentUserId, monthKey)
    }

    private val currentMonthBudgetFlow =
        repository.observeMonthlyBudget(currentUserId, currentMonthKey())

    private val transactionsFlow = repository.observeTransactions(currentUserId)

    val dashboardState: StateFlow<UiState<WallyDashboardData>> = combine(
        profileFlow,
        selectedBudgetFlow,
        currentMonthBudgetFlow,
        transactionsFlow,
        combine(_selectedMonthKey, _monthlyPromptDismissed) { m, d -> m to d }
    ) { profile, selectedBudget, currentBudget, transactions, (monthKey, dismissed) ->
        val monthTxs = transactions.filter { it.monthKey == monthKey }
        val extraIncome = monthTxs
            .filter { it.resolvedType() == EntryType.INCOME }
            .sumOf { it.amount }
        val baseIncome = selectedBudget?.monthlyIncome ?: 0.0
        val totalIncome = baseIncome + extraIncome
        val totalExpenses = monthTxs
            .filter { it.resolvedType() == EntryType.EXPENSE }
            .sumOf { it.amount }

        val budgetGoal = selectedBudget?.budgetGoal?.takeIf { it > 0.0 }
            ?: (totalIncome * 0.75).takeIf { it > 0.0 }
            ?: 0.0
        val savingsTarget = selectedBudget?.savingsTarget ?: (totalIncome - budgetGoal).coerceAtLeast(0.0)
        val remaining = budgetGoal - totalExpenses
        val projectedSavings = (totalIncome - totalExpenses).coerceAtLeast(0.0)

        val categoryBreakdown = computeCategoryBreakdown(monthTxs, totalExpenses)
        val currencyCode = profile?.currencyCode ?: "USD"
        val currencySymbol = profile?.currencySymbol ?: "$"
        val weekly = computeWeeklyStatement(
            allTransactions = transactions,
            monthlyBudgetGoal = budgetGoal,
            currencyCode = currencyCode,
            currencySymbol = currencySymbol
        )

        val showMonthlyBanner = (profile?.onboardingDone == true) &&
            isFirstWeekOfMonth() &&
            (currentBudget?.incomeConfirmed != true) &&
            !dismissed

        UiState.Success(
            WallyDashboardData(
                profile = profile,
                selectedMonthKey = monthKey,
                monthBudget = selectedBudget,
                currentMonthBudget = currentBudget,
                allTransactions = transactions,
                monthTransactions = monthTxs,
                baseMonthlyIncome = baseIncome,
                extraMonthIncome = extraIncome,
                totalMonthlyIncome = totalIncome,
                totalMonthExpenses = totalExpenses,
                budgetGoal = budgetGoal,
                savingsTarget = savingsTarget,
                remainingBudget = remaining,
                projectedSavings = projectedSavings,
                monthCategoryBreakdown = categoryBreakdown,
                weeklyStatement = weekly,
                showMonthlyCheckInBanner = showMonthlyBanner
            )
        ) as UiState<WallyDashboardData>
    }.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.e(TAG, "Error observing Wally dashboard data", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load your financial data."))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = UiState.Loading
    )

    init {
        viewModelScope.launch {
            dashboardState.collect { state ->
                if (state is UiState.Success) {
                    val data = state.data
                    val profile = data.profile
                    if (profile != null) {
                        prefsStore.updateSettings(
                            reminderEnabled = profile.reminderEnabled,
                            reminderIntervalHours = profile.reminderIntervalHours,
                            weeklyStatementEnabled = profile.weeklyStatementEnabled,
                            monthlyPromptEnabled = profile.monthlyPromptEnabled,
                            currencyCode = profile.currencyCode,
                            currencySymbol = profile.currencySymbol
                        )
                        val spentFmt = SupportedCurrencies.format(
                            data.weeklyStatement.weekSpent,
                            profile.currencyCode,
                            profile.currencySymbol
                        )
                        val topCat = data.weeklyStatement.topCategory ?: "daily essentials"
                        prefsStore.updateWeeklyDigest(
                            summaryLine = "Spent $spentFmt this week (top: $topCat).",
                            goalTip = data.weeklyStatement.actionGuidance
                        )
                    }
                }
            }
        }
    }

    fun selectPreviousMonth() {
        _selectedMonthKey.value = shiftMonthKey(_selectedMonthKey.value, -1)
    }

    fun selectNextMonth() {
        _selectedMonthKey.value = shiftMonthKey(_selectedMonthKey.value, 1)
    }

    fun resetToCurrentMonth() {
        _selectedMonthKey.value = currentMonthKey()
    }

    fun dismissMonthlyBannerForSession() {
        _monthlyPromptDismissed.value = true
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun completeOnboarding(
        appContext: Context,
        displayName: String,
        currency: CurrencyOption,
        monthlyIncome: Double,
        budgetGoal: Double,
        reminderIntervalHours: Int
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val savingsTarget = (monthlyIncome - budgetGoal).coerceAtLeast(0.0)
            val result = repository.saveInitialOnboarding(
                userId = currentUserId,
                displayName = displayName,
                currencyCode = currency.code,
                currencySymbol = currency.symbol,
                monthlyIncome = monthlyIncome,
                budgetGoal = budgetGoal,
                savingsTarget = savingsTarget,
                reminderIntervalHours = reminderIntervalHours
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    prefsStore.updateSettings(
                        reminderEnabled = true,
                        reminderIntervalHours = reminderIntervalHours,
                        weeklyStatementEnabled = true,
                        monthlyPromptEnabled = true,
                        currencyCode = currency.code,
                        currencySymbol = currency.symbol
                    )
                    WallyNotificationHelper.scheduleAll(
                        context = appContext,
                        reminderEnabled = true,
                        reminderIntervalHours = reminderIntervalHours,
                        weeklyStatementEnabled = true,
                        monthlyPromptEnabled = true
                    )
                    _actionMessage.value = "Welcome to Wally! Your monthly workspace is ready."
                },
                onFailure = { e ->
                    _actionMessage.value = e.localizedMessage ?: "Could not save onboarding setup."
                }
            )
        }
    }

    fun updateCurrency(currency: CurrencyOption) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateCurrency(currentUserId, currency.code, currency.symbol)
            _isSaving.value = false
            result.fold(
                onSuccess = { _actionMessage.value = "Currency updated to ${currency.code}." },
                onFailure = { e -> _actionMessage.value = e.localizedMessage ?: "Failed to update currency." }
            )
        }
    }

    fun saveMonthlyIncomeAndGoal(
        monthKey: String,
        monthlyIncome: Double,
        budgetGoal: Double
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val savingsTarget = (monthlyIncome - budgetGoal).coerceAtLeast(0.0)
            val result = repository.saveMonthlyBudget(
                userId = currentUserId,
                monthKey = monthKey,
                monthlyIncome = monthlyIncome,
                budgetGoal = budgetGoal,
                savingsTarget = savingsTarget,
                incomeConfirmed = true
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _actionMessage.value = "${formatMonthLabel(monthKey)} income & budget goal saved."
                },
                onFailure = { e ->
                    _actionMessage.value = e.localizedMessage ?: "Could not save monthly goal."
                }
            )
        }
    }

    fun saveTransaction(
        existingId: String?,
        title: String,
        amount: Double,
        entryType: EntryType,
        category: WallyCategory,
        note: String,
        occurredAtMillis: Long = System.currentTimeMillis()
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (existingId.isNullOrBlank()) {
                repository.addTransaction(
                    userId = currentUserId,
                    title = title,
                    amount = amount,
                    entryType = entryType,
                    category = category.displayName,
                    note = note,
                    occurredAtMillis = occurredAtMillis
                )
            } else {
                repository.updateTransaction(
                    userId = currentUserId,
                    transactionId = existingId,
                    title = title,
                    amount = amount,
                    entryType = entryType,
                    category = category.displayName,
                    note = note,
                    occurredAtMillis = occurredAtMillis
                )
            }
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _actionMessage.value = if (existingId == null) {
                        "${if (entryType == EntryType.EXPENSE) "Expense" else "Income"} logged!"
                    } else {
                        "Entry updated!"
                    }
                },
                onFailure = { e ->
                    _actionMessage.value = e.localizedMessage ?: "Failed to save transaction."
                }
            )
        }
    }

    fun deleteTransaction(transactionId: String) {
        viewModelScope.launch {
            val result = repository.deleteTransaction(currentUserId, transactionId)
            result.fold(
                onSuccess = { _actionMessage.value = "Entry removed." },
                onFailure = { e -> _actionMessage.value = e.localizedMessage ?: "Could not delete entry." }
            )
        }
    }

    fun updateNotificationSettings(
        appContext: Context,
        reminderEnabled: Boolean,
        reminderIntervalHours: Int,
        weeklyStatementEnabled: Boolean,
        monthlyPromptEnabled: Boolean
    ) {
        viewModelScope.launch {
            val result = repository.updateNotificationPreferences(
                userId = currentUserId,
                reminderEnabled = reminderEnabled,
                reminderIntervalHours = reminderIntervalHours,
                weeklyStatementEnabled = weeklyStatementEnabled,
                monthlyPromptEnabled = monthlyPromptEnabled
            )
            result.fold(
                onSuccess = {
                    val data = (dashboardState.value as? UiState.Success)?.data
                    val code = data?.profile?.currencyCode ?: "USD"
                    val symbol = data?.profile?.currencySymbol ?: "$"
                    prefsStore.updateSettings(
                        reminderEnabled = reminderEnabled,
                        reminderIntervalHours = reminderIntervalHours,
                        weeklyStatementEnabled = weeklyStatementEnabled,
                        monthlyPromptEnabled = monthlyPromptEnabled,
                        currencyCode = code,
                        currencySymbol = symbol
                    )
                    WallyNotificationHelper.scheduleAll(
                        context = appContext,
                        reminderEnabled = reminderEnabled,
                        reminderIntervalHours = reminderIntervalHours,
                        weeklyStatementEnabled = weeklyStatementEnabled,
                        monthlyPromptEnabled = monthlyPromptEnabled
                    )
                    _actionMessage.value = "Notification schedule updated."
                },
                onFailure = { e ->
                    _actionMessage.value = e.localizedMessage ?: "Could not update reminder settings."
                }
            )
        }
    }

    fun sendChatMessage(prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() || _isChatSending.value) return

        val historySnapshot = _chatMessages.value
            .filter { !it.isStreaming && it.id != "welcome" }
            .map { ChatTurn(isUser = it.isUser, text = it.text) }

        val userMsgId = "u_${System.currentTimeMillis()}"
        val botMsgId = "a_${System.currentTimeMillis() + 1}"

        _chatError.value = null
        _isChatSending.value = true
        _chatMessages.value = _chatMessages.value +
            ChatMessage(id = userMsgId, isUser = true, text = trimmed) +
            ChatMessage(id = botMsgId, isUser = false, text = "", isStreaming = true)

        val financialContext = buildFinancialContextString()

        viewModelScope.launch {
            try {
                var lastText = ""
                aiService.streamFinancialChat(
                    history = historySnapshot,
                    userMessage = trimmed,
                    financialContext = financialContext
                ).collect { partial ->
                    lastText = partial
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == botMsgId) msg.copy(text = partial, isStreaming = true) else msg
                    }
                }
                if (lastText.isBlank()) {
                    _chatMessages.value = _chatMessages.value.filterNot { it.id == botMsgId }
                    _chatError.value = "Wally AI returned an empty response. Please try again."
                } else {
                    _chatMessages.value = _chatMessages.value.map { msg ->
                        if (msg.id == botMsgId) msg.copy(text = lastText, isStreaming = false) else msg
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI chat timed out", e)
                _chatMessages.value = _chatMessages.value.filterNot { it.id == botMsgId }
                _chatError.value = "Wally took too long to reply. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI chat failed", e)
                _chatMessages.value = _chatMessages.value.filterNot { it.id == botMsgId }
                _chatError.value = e.localizedMessage ?: "Unable to reach Wally AI right now."
            } finally {
                _isChatSending.value = false
            }
        }
    }

    fun generateAiSavingsTips() {
        if (_savingsTipsState.value is AiStreamState.Loading ||
            _savingsTipsState.value is AiStreamState.Streaming
        ) return

        _savingsTipsState.value = AiStreamState.Loading
        val financialContext = buildFinancialContextString()

        viewModelScope.launch {
            try {
                var fullText = ""
                aiService.streamSavingsOptimizationTips(financialContext).collect { partial ->
                    fullText = partial
                    _savingsTipsState.value = AiStreamState.Streaming(partial)
                }
                _savingsTipsState.value = if (fullText.isNotBlank()) {
                    AiStreamState.Success(fullText)
                } else {
                    AiStreamState.Error("No tips were returned. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI savings tips timed out", e)
                _savingsTipsState.value = AiStreamState.Error(
                    "Request timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI savings tips generation failed", e)
                _savingsTipsState.value = AiStreamState.Error(
                    e.localizedMessage ?: "Unable to generate AI savings tips."
                )
            }
        }
    }

    private fun buildFinancialContextString(): String {
        val data = (dashboardState.value as? UiState.Success)?.data
            ?: return "No financial data loaded yet."
        val code = data.profile?.currencyCode ?: "USD"
        val symbol = data.profile?.currencySymbol ?: "$"
        fun fmt(v: Double) = SupportedCurrencies.format(v, code, symbol)

        return buildString {
            appendLine("Month: ${formatMonthLabel(data.selectedMonthKey)}")
            appendLine("Currency: $code ($symbol)")
            appendLine("Total Monthly Income: ${fmt(data.totalMonthlyIncome)}")
            appendLine("Monthly Budget Goal (Spending Cap): ${fmt(data.budgetGoal)}")
            appendLine("Total Expenses This Month: ${fmt(data.totalMonthExpenses)}")
            appendLine("Remaining Budget: ${fmt(data.remainingBudget)}")
            appendLine("Projected Monthly Savings: ${fmt(data.projectedSavings)}")
            appendLine("Last 7 Days Spending: ${fmt(data.weeklyStatement.weekSpent)} vs Weekly Allowance: ${fmt(data.weeklyStatement.weeklyAllowance)}")
            if (data.monthCategoryBreakdown.isNotEmpty()) {
                appendLine("Top Monthly Spending Categories:")
                data.monthCategoryBreakdown.take(5).forEach { cat ->
                    appendLine("- ${cat.category}: ${fmt(cat.total)} (${(cat.percentage * 100).toInt()}%)")
                }
            } else {
                appendLine("No expense entries logged this month yet.")
            }
        }
    }

    private fun computeCategoryBreakdown(
        monthTransactions: List<WallyTransaction>,
        totalExpenses: Double
    ): List<CategoryBreakdown> {
        val expenses = monthTransactions.filter { it.resolvedType() == EntryType.EXPENSE }
        if (expenses.isEmpty() || totalExpenses <= 0.0) return emptyList()
        return expenses.groupBy { it.category }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                CategoryBreakdown(
                    category = cat,
                    total = sum,
                    percentage = (sum / totalExpenses).toFloat().coerceIn(0f, 1f)
                )
            }
            .sortedByDescending { it.total }
    }

    private fun computeWeeklyStatement(
        allTransactions: List<WallyTransaction>,
        monthlyBudgetGoal: Double,
        currencyCode: String,
        currencySymbol: String
    ): WeeklyStatementSummary {
        val now = System.currentTimeMillis()
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -6)
        }
        val sevenDaysAgoStart = cal.timeInMillis

        val weeklyExpenses = allTransactions.filter {
            it.resolvedType() == EntryType.EXPENSE && it.occurredAtMillis >= sevenDaysAgoStart
        }
        val weekSpent = weeklyExpenses.sumOf { it.amount }
        val weeklyAllowance = if (monthlyBudgetGoal > 0.0) monthlyBudgetGoal / 4.33 else 0.0
        val breakdown = computeCategoryBreakdown(weeklyExpenses, weekSpent)
        val top = breakdown.firstOrNull()

        val dayFormat = SimpleDateFormat("EEE", Locale.US)
        val dailyTotals = (0..6).map { offset ->
            val dayStart = Calendar.getInstance().apply {
                timeInMillis = sevenDaysAgoStart
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val startMs = dayStart.timeInMillis
            val endMs = startMs + 24L * 60L * 60L * 1000L
            val dayTotal = weeklyExpenses
                .filter { it.occurredAtMillis in startMs until endMs }
                .sumOf { it.amount }
            dayFormat.format(Date(startMs)) to dayTotal
        }

        val onTrack = weeklyAllowance <= 0.0 || weekSpent <= weeklyAllowance
        val fmt = { amount: Double -> SupportedCurrencies.format(amount, currencyCode, currencySymbol) }

        val actionGuidance = when {
            weeklyExpenses.isEmpty() ->
                "Log your daily purchases every few hours so Wally can build a sharp weekly plan."
            weeklyAllowance <= 0.0 ->
                "Set a monthly budget goal to unlock personalized weekly spending limits."
            onTrack -> {
                val cushion = (weeklyAllowance - weekSpent).coerceAtLeast(0.0)
                "Nice pace! You're ${fmt(cushion)} under your weekly limit. Keep ${top?.category ?: "essentials"} steady to lock in your savings goal."
            }
            else -> {
                val over = weekSpent - weeklyAllowance
                val topName = top?.category ?: "discretionary spending"
                "You're ${fmt(over)} above this week's target, led by $topName (${fmt(top?.total ?: 0.0)}). Trim $topName by 20% next week to get back on goal."
            }
        }

        val savingsTip = when (top?.category) {
            WallyCategory.FOOD.displayName ->
                "Batch-prepping 2 lunches this week can easily cut Food & Dining spend by 20%."
            WallyCategory.SHOPPING.displayName ->
                "Use a 48-hour pause rule on non-essential Shopping items to boost monthly savings."
            WallyCategory.TRANSPORT.displayName ->
                "Combine errands into fewer trips or use transit passes to shave weekly transport costs."
            WallyCategory.ENTERTAINMENT.displayName ->
                "Audit recurring subscriptions and swap one paid outing for a free local activity."
            else ->
                "Automate moving 10% of your monthly income to savings right after payday."
        }

        return WeeklyStatementSummary(
            weekSpent = weekSpent,
            weeklyAllowance = weeklyAllowance,
            topCategory = top?.category,
            topCategoryAmount = top?.total ?: 0.0,
            categoryBreakdown = breakdown,
            dailyTotals = dailyTotals,
            onTrack = onTrack,
            actionGuidance = actionGuidance,
            savingsTip = savingsTip
        )
    }
}
