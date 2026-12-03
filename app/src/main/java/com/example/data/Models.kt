package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CoreState(val label: String) {
    IDLE("Idle"),
    LISTENING("Listening"),
    THINKING("Thinking"),
    SPEAKING("Speaking"),
    SLEEPING("Sleeping"),
    ERROR("Error")
}

enum class ThemeAccent(val label: String) {
    ELECTRIC_BLUE("Electric Blue"),
    ICY_CYAN("Icy Cyan"),
    ROYAL_VIOLET("Royal Violet");

    companion object {
        fun fromRaw(raw: String?): ThemeAccent =
            entries.firstOrNull { it.name == raw } ?: ELECTRIC_BLUE
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "NUETRON User",
    val email: String = "",
    val languageCode: String = "en-IN",
    val uttaraKannadaDialect: Boolean = false,
    val maleVoice: Boolean = true,
    val wakePhraseEnabled: Boolean = false,
    val premiumStatus: String = "FREE",
    val themeAccent: String = ThemeAccent.ELECTRIC_BLUE.name,
    val ageConfirmed: Boolean = true,
    val guardianConsent: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessageDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val languageCode: String = "en-IN",
    val commandAction: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReminderDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val timeLabel: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransactionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txRef: String = "",
    val type: String = "UPI_CHECKOUT_INITIATED",
    val category: String = "PREMIUM",
    val amountInr: Double = 0.0,
    val status: String = "PENDING_VERIFICATION",
    val payoutMethod: String = "GATEWAY",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConsentRecordDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topic: String = "",
    val purpose: String = "",
    val recipient: String = "",
    val retentionDays: Long = 30L,
    val consentGranted: Boolean = true,
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchlistItemDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val coinId: String = "",
    val symbol: String = "",
    val name: String = "",
    val entryPriceInr: Double = 0.0,
    val quantity: Double = 0.0,
    val paperTrade: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class MarketCoin(
    val id: String,
    val symbol: String,
    val name: String,
    val currentPriceInr: Double,
    val priceChange24hPct: Double,
    val high24hInr: Double,
    val low24hInr: Double,
    val sparkline: List<Double>,
    val lastUpdatedIso: String
)

data class UpiAppInfo(
    val packageName: String,
    val appName: String
)
