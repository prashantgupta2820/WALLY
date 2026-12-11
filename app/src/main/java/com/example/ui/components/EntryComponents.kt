package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyOption
import com.example.data.model.EntryType
import com.example.data.model.SupportedCurrencies
import com.example.data.model.WallyCategory
import com.example.data.model.WallyTransaction
import com.example.data.model.formatMonthLabel

data class QuickPreset(
    val title: String,
    val category: WallyCategory,
    val type: EntryType
)

val defaultQuickPresets = listOf(
    QuickPreset("Coffee", WallyCategory.FOOD, EntryType.EXPENSE),
    QuickPreset("Groceries", WallyCategory.GROCERIES, EntryType.EXPENSE),
    QuickPreset("Lunch", WallyCategory.FOOD, EntryType.EXPENSE),
    QuickPreset("Transport", WallyCategory.TRANSPORT, EntryType.EXPENSE),
    QuickPreset("Bills", WallyCategory.BILLS, EntryType.EXPENSE),
    QuickPreset("Shopping", WallyCategory.SHOPPING, EntryType.EXPENSE),
    QuickPreset("Salary", WallyCategory.SALARY, EntryType.INCOME),
    QuickPreset("Freelance", WallyCategory.FREELANCE, EntryType.INCOME)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickEntryBottomSheet(
    currencyCode: String,
    currencySymbol: String,
    editingTransaction: WallyTransaction? = null,
    initialPreset: QuickPreset? = null,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        title: String,
        amount: Double,
        entryType: EntryType,
        category: WallyCategory,
        note: String,
        occurredAtMillis: Long
    ) -> Unit,
    onDelete: ((String) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var entryType by remember(editingTransaction, initialPreset) {
        mutableStateOf(
            editingTransaction?.resolvedType()
                ?: initialPreset?.type
                ?: EntryType.EXPENSE
        )
    }
    var amountText by remember(editingTransaction) {
        mutableStateOf(
            editingTransaction?.let {
                if (it.amount % 1.0 == 0.0) it.amount.toLong().toString() else it.amount.toString()
            } ?: ""
        )
    }
    var titleText by remember(editingTransaction, initialPreset) {
        mutableStateOf(editingTransaction?.title ?: initialPreset?.title ?: "")
    }
    var selectedCategory by remember(editingTransaction, initialPreset, entryType) {
        mutableStateOf(
            when {
                editingTransaction != null -> WallyCategory.fromRaw(editingTransaction.category, entryType)
                initialPreset != null && initialPreset.type == entryType -> initialPreset.category
                entryType == EntryType.INCOME -> WallyCategory.SALARY
                else -> WallyCategory.FOOD
            }
        )
    }
    var noteText by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.note ?: "")
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val categories = remember(entryType) {
        if (entryType == EntryType.EXPENSE) WallyCategory.expenseCategories()
        else WallyCategory.incomeCategories()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingTransaction == null) "Easy Entry" else "Edit Entry",
                    style = MaterialTheme.typography.headlineMedium
                )
                if (editingTransaction != null && onDelete != null) {
                    IconButton(
                        onClick = {
                            onDelete(editingTransaction.id)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("delete_transaction_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete entry",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Automatic Date & Time Indicator (zero manual date/time input required)
            val autoTimeLabel = remember(editingTransaction) {
                val ts = editingTransaction?.occurredAtMillis ?: System.currentTimeMillis()
                val formatted = java.text.SimpleDateFormat("MMM d • h:mm a", java.util.Locale.US)
                    .format(java.util.Date(ts))
                if (editingTransaction == null) {
                    "Date & time added automatically ($formatted)"
                } else {
                    "Recorded automatically on $formatted"
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = autoTimeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = entryType == EntryType.EXPENSE,
                    onClick = {
                        entryType = EntryType.EXPENSE
                        selectedCategory = WallyCategory.FOOD
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("entry_type_expense")
                ) {
                    Text("Expense")
                }
                SegmentedButton(
                    selected = entryType == EntryType.INCOME,
                    onClick = {
                        entryType = EntryType.INCOME
                        selectedCategory = WallyCategory.SALARY
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("entry_type_income")
                ) {
                    Text("Income")
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        amountText = input
                        validationError = null
                    }
                },
                label = { Text("Amount ($currencyCode)") },
                prefix = {
                    Text(
                        text = "$currencySymbol ",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                placeholder = { Text("0.00") },
                textStyle = MaterialTheme.typography.headlineMedium,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_amount_input")
            )

            // Quick title suggestions when adding new
            if (editingTransaction == null) {
                val filteredPresets = defaultQuickPresets.filter { it.type == entryType }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    filteredPresets.forEach { preset ->
                        FilterChip(
                            selected = titleText.equals(preset.title, ignoreCase = true),
                            onClick = {
                                titleText = preset.title
                                selectedCategory = preset.category
                                validationError = null
                            },
                            label = { Text(preset.title) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = titleText,
                onValueChange = {
                    titleText = it
                    validationError = null
                },
                label = { Text(if (entryType == EntryType.EXPENSE) "Label (optional)" else "Source (optional)") },
                placeholder = { Text("Defaults to ${selectedCategory.displayName}") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_title_input")
            )

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val style = categoryStyleFor(cat.displayName)
                    val isSelected = selectedCategory == cat
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = cat },
                        leadingIcon = {
                            Icon(
                                imageVector = style.icon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = { Text(cat.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Note (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (!validationError.isNullOrBlank()) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (amount == null || amount <= 0.0) {
                        validationError = "Please enter an amount greater than 0."
                        return@Button
                    }
                    val finalTitle = titleText.trim().ifBlank { selectedCategory.displayName }
                    onSave(
                        editingTransaction?.id,
                        finalTitle,
                        amount,
                        entryType,
                        selectedCategory,
                        noteText,
                        editingTransaction?.occurredAtMillis ?: System.currentTimeMillis()
                    )
                    onDismiss()
                },
                enabled = !isSaving,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("entry_save_button")
            ) {
                Text(
                    text = if (editingTransaction == null) "Save Entry" else "Update Entry",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
fun MonthlyBudgetDialog(
    monthKey: String,
    currencyCode: String,
    currencySymbol: String,
    initialIncome: Double,
    initialBudgetGoal: Double,
    onDismiss: () -> Unit,
    onSave: (monthlyIncome: Double, budgetGoal: Double) -> Unit
) {
    var incomeText by remember {
        mutableStateOf(
            if (initialIncome > 0) {
                if (initialIncome % 1.0 == 0.0) initialIncome.toLong().toString() else initialIncome.toString()
            } else ""
        )
    }
    var goalText by remember {
        mutableStateOf(
            if (initialBudgetGoal > 0) {
                if (initialBudgetGoal % 1.0 == 0.0) initialBudgetGoal.toLong().toString() else initialBudgetGoal.toString()
            } else ""
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedIncome = incomeText.toDoubleOrNull() ?: 0.0
    val parsedGoal = goalText.toDoubleOrNull() ?: (parsedIncome * 0.75)
    val plannedSavings = (parsedIncome - parsedGoal).coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${formatMonthLabel(monthKey)} Plan",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Set your monthly income and spending limit. Wally uses this to track your weekly allowance and savings tips.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = incomeText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            incomeText = input
                            errorMsg = null
                        }
                    },
                    label = { Text("Monthly Income ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_monthly_income_input")
                )

                OutlinedTextField(
                    value = goalText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            goalText = input
                            errorMsg = null
                        }
                    },
                    label = { Text("Monthly Budget Goal ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_budget_goal_input")
                )

                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Monthly Savings Goal: ${
                            SupportedCurrencies.format(plannedSavings, currencyCode, currencySymbol)
                        }",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val inc = incomeText.toDoubleOrNull()
                    if (inc == null || inc < 0.0) {
                        errorMsg = "Enter a valid monthly income."
                        return@Button
                    }
                    val goal = goalText.toDoubleOrNull() ?: (inc * 0.75)
                    onSave(inc, goal)
                    onDismiss()
                },
                modifier = Modifier.testTag("dialog_save_budget_button")
            ) {
                Text("Save Plan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CurrencyPickerDialog(
    selectedCode: String,
    onDismiss: () -> Unit,
    onSelect: (CurrencyOption) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val currencies = remember(query) {
        if (query.isBlank()) SupportedCurrencies.all
        else SupportedCurrencies.all.filter {
            it.code.contains(query, ignoreCase = true) ||
                it.name.contains(query, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Currency", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search currency...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(currencies, key = { it.code }) { option ->
                        val isSelected = option.code == selectedCode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelect(option)
                                    onDismiss()
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(option.flagEmoji)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "${option.code} (${option.symbol})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Text(
                                        text = option.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
