package com.example.data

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

class NuetronRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.guardFirestoreErrors(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .guardFirestoreErrors(OperationType.GET, path, userId)
        )
    }

    suspend fun ensureUserProfile(displayName: String, email: String?): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val existing = ref.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "NUETRON Explorer" }.take(80)
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "languageCode" to "en-IN",
                    "uttaraKannadaDialect" to false,
                    "maleVoice" to true,
                    "wakePhraseEnabled" to false,
                    "premiumStatus" to "FREE",
                    "themeAccent" to ThemeAccent.ELECTRIC_BLUE.name,
                    "ageConfirmed" to true,
                    "guardianConsent" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                email?.takeIf { it.isNotBlank() }?.let { payload["email"] = it.take(120) }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(updates: Map<String, Any>): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val safeUpdates = updates.toMutableMap()
            safeUpdates["updatedAt"] = FieldValue.serverTimestamp()
            ref.update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeConversations(userId: String): Flow<List<ChatMessageDoc>> = flow {
        val path = "users/$userId/conversations"
        emitAll(
            db.collection("users").document(userId).collection("conversations")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(ChatMessageDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun addChatMessage(
        role: String,
        text: String,
        languageCode: String,
        commandAction: String? = null
    ): Result<String> {
        var path = "users/unknown/conversations"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("conversations").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "role" to role,
                "text" to text.trim().take(12000).ifBlank { "..." },
                "languageCode" to languageCode,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            commandAction?.takeIf { it.isNotBlank() }?.let { payload["commandAction"] = it.take(120) }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChatMessage(messageId: String): Result<Unit> {
        var path = "users/unknown/conversations/$messageId"
        return try {
            val uid = requireUserId()
            require(messageId.isNotBlank()) { "Message ID cannot be blank" }
            val ref = db.collection("users").document(uid).collection("conversations").document(messageId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllConversations(): Result<Unit> {
        var path = "users/unknown/conversations"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("conversations")
            path = col.path
            val docs = col.get().await().documents
            val batch = db.batch()
            docs.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeReminders(userId: String): Flow<List<ReminderDoc>> = flow {
        val path = "users/$userId/reminders"
        emitAll(
            db.collection("users").document(userId).collection("reminders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(ReminderDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun addReminder(title: String, timeLabel: String): Result<Unit> {
        var path = "users/unknown/reminders"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("reminders").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(200).ifBlank { "Reminder" },
                    "timeLabel" to timeLabel.trim().take(60).ifBlank { "Today" },
                    "completed" to false,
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

    suspend fun toggleReminder(reminderId: String, completed: Boolean): Result<Unit> {
        var path = "users/unknown/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("reminders").document(reminderId)
            path = ref.path
            ref.update(
                mapOf(
                    "completed" to completed,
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

    suspend fun deleteReminder(reminderId: String): Result<Unit> {
        var path = "users/unknown/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("reminders").document(reminderId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeWalletTransactions(userId: String): Flow<List<WalletTransactionDoc>> = flow {
        val path = "users/$userId/wallet_transactions"
        emitAll(
            db.collection("users").document(userId).collection("wallet_transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(WalletTransactionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun createIdempotentTransaction(
        txRef: String,
        type: String,
        category: String,
        amountInr: Double,
        status: String,
        payoutMethod: String,
        note: String
    ): Result<Unit> {
        var path = "users/unknown/wallet_transactions/$txRef"
        return try {
            val uid = requireUserId()
            // Use sanitized txRef as document ID to guarantee idempotent duplicate prevention
            val docId = txRef.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64)
            val ref = db.collection("users").document(uid).collection("wallet_transactions").document(docId)
            path = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                return Result.failure(IllegalStateException("Duplicate transaction reference prevented: $docId"))
            }
            ref.set(
                mapOf(
                    "userId" to uid,
                    "txRef" to docId,
                    "type" to type,
                    "category" to category,
                    "amountInr" to amountInr.coerceIn(0.0, 100000.0),
                    "status" to status,
                    "payoutMethod" to payoutMethod,
                    "note" to note.trim().take(240),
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

    suspend fun cancelTransaction(txId: String, reason: String): Result<Unit> {
        var path = "users/unknown/wallet_transactions/$txId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("wallet_transactions").document(txId)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to "CANCELLED",
                    "note" to reason.trim().take(240),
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

    fun observeConsents(userId: String): Flow<List<ConsentRecordDoc>> = flow {
        val path = "users/$userId/consents"
        emitAll(
            db.collection("users").document(userId).collection("consents")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(ConsentRecordDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun addConsentRecord(
        topic: String,
        purpose: String,
        recipient: String,
        retentionDays: Int,
        summary: String
    ): Result<Unit> {
        var path = "users/unknown/consents"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("consents").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "topic" to topic.trim().take(100),
                    "purpose" to purpose.trim().take(200),
                    "recipient" to recipient.trim().take(120),
                    "retentionDays" to retentionDays.coerceIn(1, 3650),
                    "consentGranted" to true,
                    "summary" to summary.trim().take(500),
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

    suspend fun updateConsentStatus(consentId: String, granted: Boolean, summary: String): Result<Unit> {
        var path = "users/unknown/consents/$consentId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("consents").document(consentId)
            path = ref.path
            ref.update(
                mapOf(
                    "consentGranted" to granted,
                    "summary" to summary.trim().take(500),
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

    suspend fun deleteConsentRecord(consentId: String): Result<Unit> {
        var path = "users/unknown/consents/$consentId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("consents").document(consentId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeWatchlist(userId: String): Flow<List<WatchlistItemDoc>> = flow {
        val path = "users/$userId/watchlist"
        emitAll(
            db.collection("users").document(userId).collection("watchlist")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(WatchlistItemDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardFirestoreErrors(OperationType.LIST, path, userId)
        )
    }

    suspend fun upsertWatchlistPaperTrade(coin: MarketCoin, quantity: Double): Result<Unit> {
        val safeDocId = coin.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(60)
        var path = "users/unknown/watchlist/$safeDocId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("watchlist").document(safeDocId)
            path = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "entryPriceInr" to coin.currentPriceInr,
                        "quantity" to quantity.coerceIn(0.0, 10000000.0),
                        "paperTrade" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "coinId" to coin.id.take(60),
                        "symbol" to coin.symbol.uppercase().take(20),
                        "name" to coin.name.take(80),
                        "entryPriceInr" to coin.currentPriceInr,
                        "quantity" to quantity.coerceIn(0.0, 10000000.0),
                        "paperTrade" to true,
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

    suspend fun removeWatchlistItem(itemId: String): Result<Unit> {
        var path = "users/unknown/watchlist/$itemId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("watchlist").document(itemId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            path = userDoc.path
            val subcollections = listOf("conversations", "reminders", "consents", "watchlist")
            for (sub in subcollections) {
                val docs = userDoc.collection(sub).get().await().documents
                if (docs.isNotEmpty()) {
                    val batch = db.batch()
                    docs.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            userDoc.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
