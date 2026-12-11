package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class EntryType {
    EXPENSE,
    INCOME;

    companion object {
        fun fromRaw(raw: String): EntryType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EXPENSE
    }
}

enum class WallyCategory(
    val displayName: String,
    val entryType: EntryType
) {
    FOOD("Food & Dining", EntryType.EXPENSE),
    GROCERIES("Groceries", EntryType.EXPENSE),
    TRANSPORT("Transport", EntryType.EXPENSE),
    BILLS("Bills & Rent", EntryType.EXPENSE),
    SHOPPING("Shopping", EntryType.EXPENSE),
    HEALTH("Health", EntryType.EXPENSE),
    ENTERTAINMENT("Leisure", EntryType.EXPENSE),
    OTHER_EXPENSE("Other", EntryType.EXPENSE),
    SALARY("Monthly Salary", EntryType.INCOME),
    FREELANCE("Freelance", EntryType.INCOME),
    BONUS("Bonus & Gift", EntryType.INCOME),
    OTHER_INCOME("Other Income", EntryType.INCOME);

    companion object {
        fun expenseCategories(): List<WallyCategory> =
            entries.filter { it.entryType == EntryType.EXPENSE }

        fun incomeCategories(): List<WallyCategory> =
            entries.filter { it.entryType == EntryType.INCOME }

        fun fromRaw(raw: String, fallbackType: EntryType = EntryType.EXPENSE): WallyCategory =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) ||
                    it.displayName.equals(raw, ignoreCase = true)
            } ?: if (fallbackType == EntryType.INCOME) SALARY else OTHER_EXPENSE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "",
    val currencyCode: String = "USD",
    val currencySymbol: String = "$",
    val onboardingDone: Boolean = false,
    val reminderEnabled: Boolean = true,
    val reminderIntervalHours: Int = 6,
    val weeklyStatementEnabled: Boolean = true,
    val monthlyPromptEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MonthlyBudget(
    val userId: String = "",
    val monthKey: String = currentMonthKey(),
    val monthlyIncome: Double = 0.0,
    val budgetGoal: Double = 0.0,
    val savingsTarget: Double = 0.0,
    val incomeConfirmed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WallyTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val amount: Double = 0.0,
    val entryType: String = EntryType.EXPENSE.name,
    val category: String = WallyCategory.FOOD.displayName,
    val note: String = "",
    val monthKey: String = currentMonthKey(),
    val occurredAtMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedType(): EntryType = EntryType.fromRaw(entryType)
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CategoryBreakdown(
    val category: String,
    val total: Double,
    val percentage: Float
)

data class WeeklyStatementSummary(
    val weekSpent: Double,
    val weeklyAllowance: Double,
    val topCategory: String?,
    val topCategoryAmount: Double,
    val categoryBreakdown: List<CategoryBreakdown>,
    val dailyTotals: List<Pair<String, Double>>,
    val onTrack: Boolean,
    val actionGuidance: String,
    val savingsTip: String
)

fun currentMonthKey(timeMillis: Long = System.currentTimeMillis()): String {
    val formatter = SimpleDateFormat("yyyy-MM", Locale.US)
    return formatter.format(Date(timeMillis))
}

fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
    val parts = monthKey.split("-")
    val cal = Calendar.getInstance()
    if (parts.size == 2) {
        val year = parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR)
        val month = (parts[1].toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
        cal.set(year, month, 1)
    }
    cal.add(Calendar.MONTH, deltaMonths)
    val formatter = SimpleDateFormat("yyyy-MM", Locale.US)
    return formatter.format(cal.time)
}

fun formatMonthLabel(monthKey: String): String {
    val parts = monthKey.split("-")
    val cal = Calendar.getInstance()
    if (parts.size == 2) {
        val year = parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR)
        val month = (parts[1].toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
        cal.set(year, month, 1)
    }
    return SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
}

fun isFirstWeekOfMonth(timeMillis: Long = System.currentTimeMillis()): Boolean {
    val cal = Calendar.getInstance().apply { timeInMillis = timeMillis }
    return cal.get(Calendar.DAY_OF_MONTH) <= 7
}
