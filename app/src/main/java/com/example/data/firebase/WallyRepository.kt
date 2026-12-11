package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.EntryType
import com.example.data.model.MonthlyBudget
import com.example.data.model.UserProfile
import com.example.data.model.WallyTransaction
import com.example.data.model.currentMonthKey
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class WallyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireMatchedUserId(expectedUid: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUid) { "Signed-in user changed; refusing cross-user operation." }
        return uid
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireMatchedUserId(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMonthlyBudget(userId: String, monthKey: String): Flow<MonthlyBudget?> = flow {
        val uid = requireMatchedUserId(userId)
        val path = "users/$uid/monthlyBudgets/$monthKey"
        emitAll(
            db.collection("users").document(uid)
                .collection("monthlyBudgets").document(monthKey)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        MonthlyBudget::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<WallyTransaction>> = flow {
        val uid = requireMatchedUserId(userId)
        val path = "users/$uid/transactions"
        emitAll(
            db.collection("users").document(uid)
                .collection("transactions")
                .orderBy("occurredAtMillis", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WallyTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveInitialOnboarding(
        userId: String,
        displayName: String,
        currencyCode: String,
        currencySymbol: String,
        monthlyIncome: Double,
        budgetGoal: Double,
        savingsTarget: Double,
        reminderIntervalHours: Int
    ): Result<Unit> {
        val safeName = displayName.trim().ifBlank { "Wally Friend" }.take(80)
        val safeCode = currencyCode.trim().uppercase().take(3).padEnd(3, 'D')
        val safeSymbol = currencySymbol.trim().ifBlank { "$" }.take(6)
        val safeHours = reminderIntervalHours.coerceIn(1, 168)
        val safeIncome = monthlyIncome.coerceIn(0.0, 1_000_000_000.0)
        val safeGoal = budgetGoal.coerceIn(0.0, 1_000_000_000.0)
        val safeSavings = savingsTarget.coerceIn(0.0, 1_000_000_000.0)
        val monthKey = currentMonthKey()
        val userPath = "users/$userId"

        return try {
            val uid = requireMatchedUserId(userId)
            val userRef = db.collection("users").document(uid)
            val existingUser = userRef.get().await()
            if (existingUser.exists()) {
                userRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "currencyCode" to safeCode,
                        "currencySymbol" to safeSymbol,
                        "onboardingDone" to true,
                        "reminderEnabled" to true,
                        "reminderIntervalHours" to safeHours,
                        "weeklyStatementEnabled" to true,
                        "monthlyPromptEnabled" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "currencyCode" to safeCode,
                        "currencySymbol" to safeSymbol,
                        "onboardingDone" to true,
                        "reminderEnabled" to true,
                        "reminderIntervalHours" to safeHours,
                        "weeklyStatementEnabled" to true,
                        "monthlyPromptEnabled" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            saveMonthlyBudget(
                userId = uid,
                monthKey = monthKey,
                monthlyIncome = safeIncome,
                budgetGoal = safeGoal,
                savingsTarget = safeSavings,
                incomeConfirmed = true
            ).getOrThrow()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun updateCurrency(
        userId: String,
        currencyCode: String,
        currencySymbol: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireMatchedUserId(userId)
            val safeCode = currencyCode.trim().uppercase().take(3)
            val safeSymbol = currencySymbol.trim().ifBlank { "$" }.take(6)
            require(safeCode.length == 3) { "Currency code must be 3 characters." }
            db.collection("users").document(uid).update(
                mapOf(
                    "currencyCode" to safeCode,
                    "currencySymbol" to safeSymbol,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateNotificationPreferences(
        userId: String,
        reminderEnabled: Boolean,
        reminderIntervalHours: Int,
        weeklyStatementEnabled: Boolean,
        monthlyPromptEnabled: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireMatchedUserId(userId)
            val safeHours = reminderIntervalHours.coerceIn(1, 168)
            db.collection("users").document(uid).update(
                mapOf(
                    "reminderEnabled" to reminderEnabled,
                    "reminderIntervalHours" to safeHours,
                    "weeklyStatementEnabled" to weeklyStatementEnabled,
                    "monthlyPromptEnabled" to monthlyPromptEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMonthlyBudget(
        userId: String,
        monthKey: String,
        monthlyIncome: Double,
        budgetGoal: Double,
        savingsTarget: Double,
        incomeConfirmed: Boolean = true
    ): Result<Unit> {
        val path = "users/$userId/monthlyBudgets/$monthKey"
        return try {
            val uid = requireMatchedUserId(userId)
            require(monthKey.matches(Regex("^[0-9]{4}-[0-9]{2}$"))) {
                "Invalid monthKey format."
            }
            val safeIncome = monthlyIncome.coerceIn(0.0, 1_000_000_000.0)
            val safeGoal = budgetGoal.coerceIn(0.0, 1_000_000_000.0)
            val safeSavings = savingsTarget.coerceIn(0.0, 1_000_000_000.0)

            val docRef = db.collection("users").document(uid)
                .collection("monthlyBudgets").document(monthKey)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "monthlyIncome" to safeIncome,
                        "budgetGoal" to safeGoal,
                        "savingsTarget" to safeSavings,
                        "incomeConfirmed" to incomeConfirmed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "monthKey" to monthKey,
                        "monthlyIncome" to safeIncome,
                        "budgetGoal" to safeGoal,
                        "savingsTarget" to safeSavings,
                        "incomeConfirmed" to incomeConfirmed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addTransaction(
        userId: String,
        title: String,
        amount: Double,
        entryType: EntryType,
        category: String,
        note: String,
        occurredAtMillis: Long = System.currentTimeMillis()
    ): Result<Unit> {
        var path = "users/$userId/transactions"
        return try {
            val uid = requireMatchedUserId(userId)
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Please enter a title." }
            require(amount > 0.0 && amount <= 1_000_000_000.0) {
                "Amount must be greater than zero."
            }
            val cleanCategory = category.trim().ifBlank { "Other" }.take(40)
            val cleanNote = note.trim().take(200)
            val safeMillis = occurredAtMillis.coerceAtLeast(1L)
            val monthKey = currentMonthKey(safeMillis)

            val docRef = db.collection("users").document(uid)
                .collection("transactions").document()
            path = docRef.path

            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "amount" to amount,
                    "entryType" to entryType.name,
                    "category" to cleanCategory,
                    "note" to cleanNote,
                    "monthKey" to monthKey,
                    "occurredAtMillis" to safeMillis,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTransaction(
        userId: String,
        transactionId: String,
        title: String,
        amount: Double,
        entryType: EntryType,
        category: String,
        note: String,
        occurredAtMillis: Long
    ): Result<Unit> {
        val path = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireMatchedUserId(userId)
            require(transactionId.isNotBlank()) { "Transaction ID cannot be blank." }
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Please enter a title." }
            require(amount > 0.0 && amount <= 1_000_000_000.0) {
                "Amount must be greater than zero."
            }
            val cleanCategory = category.trim().ifBlank { "Other" }.take(40)
            val cleanNote = note.trim().take(200)
            val safeMillis = occurredAtMillis.coerceAtLeast(1L)
            val monthKey = currentMonthKey(safeMillis)

            db.collection("users").document(uid)
                .collection("transactions").document(transactionId)
                .update(
                    mapOf(
                        "title" to cleanTitle,
                        "amount" to amount,
                        "entryType" to entryType.name,
                        "category" to cleanCategory,
                        "note" to cleanNote,
                        "monthKey" to monthKey,
                        "occurredAtMillis" to safeMillis,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(
        userId: String,
        transactionId: String
    ): Result<Unit> {
        val path = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireMatchedUserId(userId)
            require(transactionId.isNotBlank()) { "Transaction ID cannot be blank." }
            db.collection("users").document(uid)
                .collection("transactions").document(transactionId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
