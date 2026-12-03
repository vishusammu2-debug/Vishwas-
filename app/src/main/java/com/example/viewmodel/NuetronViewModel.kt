package com.example.viewmodel

import android.content.Context
import android.net.TrafficStats
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.NuetronAiRepository
import com.example.data.ChatMessageDoc
import com.example.data.ConsentRecordDoc
import com.example.data.CoreState
import com.example.data.MarketCoin
import com.example.data.NuetronRepository
import com.example.data.ReminderDoc
import com.example.data.ThemeAccent
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WalletTransactionDoc
import com.example.data.WatchlistItemDoc
import com.example.i18n.NuetronLanguages
import com.example.market.MarketRepository
import com.example.payments.UpiPaymentHelper
import com.example.voice.NuetronVoiceEngine
import com.example.voice.VoiceCommandResult
import com.example.voice.VoiceCommandRouter
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "NuetronVM"

data class MobileDataTelemetry(
    val rxMb: Double,
    val txMb: Double
)

class NuetronViewModel(
    private val repository: NuetronRepository,
    private val aiRepository: NuetronAiRepository,
    private val marketRepository: MarketRepository,
    private val currentUserId: String
) : ViewModel() {

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fs == null && error is CancellationException) throw error
            emit(UiState.Error((fs ?: error).message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val chatMessagesState: StateFlow<UiState<List<ChatMessageDoc>>> = repository.observeConversations(currentUserId)
        .map<List<ChatMessageDoc>, UiState<List<ChatMessageDoc>>> { UiState.Success(it) }
        .catch { error ->
            val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fs == null && error is CancellationException) throw error
            emit(UiState.Error((fs ?: error).message ?: "Failed to load chat history"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val remindersState: StateFlow<UiState<List<ReminderDoc>>> = repository.observeReminders(currentUserId)
        .map<List<ReminderDoc>, UiState<List<ReminderDoc>>> { UiState.Success(it) }
        .catch { error ->
            val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fs == null && error is CancellationException) throw error
            emit(UiState.Error((fs ?: error).message ?: "Failed to load reminders"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val walletState: StateFlow<UiState<List<WalletTransactionDoc>>> = repository.observeWalletTransactions(currentUserId)
        .map<List<WalletTransactionDoc>, UiState<List<WalletTransactionDoc>>> { UiState.Success(it) }
        .catch { error ->
            val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fs == null && error is CancellationException) throw error
            emit(UiState.Error((fs ?: error).message ?: "Failed to load wallet ledger"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val consentsState: StateFlow<UiState<List<ConsentRecordDoc>>> = repository.observeConsents(currentUserId)
        .map<List<ConsentRecordDoc>, UiState<List<ConsentRecordDoc>>> { UiState.Success(it) }
        .catch { error ->
            val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fs == null && error is CancellationException) throw error
            emit(UiState.Error((fs ?: error).message ?: "Failed to load consent records"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val watchlistState: StateFlow<UiState<List<WatchlistItemDoc>>> = repository.observeWatchlist(currentUserId)
        .map<List<WatchlistItemDoc>, UiState<List<WatchlistItemDoc>>> { UiState.Success(it) }
        .catch { error ->
            val fs = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fs == null && error is CancellationException) throw error
            emit(UiState.Error((fs ?: error).message ?: "Failed to load watchlist"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _coreState = MutableStateFlow(CoreState.IDLE)
    val coreState: StateFlow<CoreState> = _coreState.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _voiceTranscript = MutableStateFlow("")
    val voiceTranscript: StateFlow<String> = _voiceTranscript.asStateFlow()

    private val _pendingCallNumber = MutableStateFlow<String?>(null)
    val pendingCallNumber: StateFlow<String?> = _pendingCallNumber.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _marketState = MutableStateFlow<UiState<List<MarketCoin>>>(UiState.Loading)
    val marketState: StateFlow<UiState<List<MarketCoin>>> = _marketState.asStateFlow()

    private val _mobileTelemetry = MutableStateFlow(readTrafficTelemetry())
    val mobileTelemetry: StateFlow<MobileDataTelemetry> = _mobileTelemetry.asStateFlow()

    fun ensureProfile(displayName: String, email: String?) {
        viewModelScope.launch {
            repository.ensureUserProfile(displayName, email)
                .onFailure { _statusBanner.value = "Profile sync notice: ${it.localizedMessage}" }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun clearAiError() {
        _aiError.value = null
    }

    fun setCoreSleeping(sleeping: Boolean) {
        _coreState.value = if (sleeping) CoreState.SLEEPING else CoreState.IDLE
    }

    fun updateLanguage(code: String, uttaraKannada: Boolean? = null) {
        viewModelScope.launch {
            val map = mutableMapOf<String, Any>("languageCode" to code)
            if (uttaraKannada != null) map["uttaraKannadaDialect"] = uttaraKannada
            repository.updateProfilePreferences(map)
                .onSuccess {
                    val lang = NuetronLanguages.byCode(code)
                    _statusBanner.value = "Language switched to ${lang.englishName} (${lang.nativeName})"
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update language" }
        }
    }

    fun updateProfileToggle(key: String, value: Any) {
        viewModelScope.launch {
            repository.updateProfilePreferences(mapOf(key to value))
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save setting" }
        }
    }

    fun updateThemeAccent(accent: ThemeAccent) {
        updateProfileToggle("themeAccent", accent.name)
    }

    fun sendPromptOrCommand(
        context: Context,
        rawInput: String,
        voiceEngine: NuetronVoiceEngine? = null,
        speakResult: Boolean = false
    ) {
        val text = rawInput.trim()
        if (text.isBlank()) return

        val profile = (profileState.value as? UiState.Success)?.data
        val langCode = profile?.languageCode ?: "en-IN"
        val uttaraKannada = profile?.uttaraKannadaDialect ?: false
        val maleVoice = profile?.maleVoice ?: true

        when (val cmd = VoiceCommandRouter.route(context, text)) {
            is VoiceCommandResult.LanguageSwitched -> {
                updateLanguage(cmd.language.code)
                viewModelScope.launch {
                    repository.addChatMessage("user", text, langCode, "SWITCH_LANG:${cmd.language.code}")
                    val ack = "Switched NUETRON to ${cmd.language.englishName} (${cmd.language.nativeName})."
                    repository.addChatMessage("model", ack, cmd.language.code, "LANG_ACTIVE")
                    if (speakResult && voiceEngine != null) {
                        speakText(voiceEngine, ack, cmd.language.code, maleVoice)
                    }
                }
            }
            is VoiceCommandResult.NeedsCallConfirmation -> {
                _pendingCallNumber.value = cmd.phoneNumber
                _statusBanner.value = "Confirm phone dial to ${cmd.phoneNumber}"
            }
            is VoiceCommandResult.ReminderCreated -> {
                viewModelScope.launch {
                    repository.addReminder(cmd.title, cmd.timeLabel)
                    repository.addChatMessage("user", text, langCode, "CREATE_REMINDER")
                    val ack = "Reminder saved: \"${cmd.title}\"."
                    repository.addChatMessage("model", ack, langCode, "REMINDER_SAVED")
                    if (speakResult && voiceEngine != null) {
                        speakText(voiceEngine, ack, langCode, maleVoice)
                    }
                }
            }
            is VoiceCommandResult.Executed -> {
                viewModelScope.launch {
                    repository.addChatMessage("user", text, langCode, "ANDROID_CMD")
                    repository.addChatMessage("model", cmd.summary, langCode, "CMD_OK")
                    _statusBanner.value = cmd.summary
                    if (speakResult && voiceEngine != null) {
                        speakText(voiceEngine, cmd.summary, langCode, maleVoice)
                    }
                }
            }
            is VoiceCommandResult.ForwardToAi -> {
                askGemini(cmd.prompt, langCode, uttaraKannada, maleVoice, voiceEngine, speakResult)
            }
        }
    }

    private fun askGemini(
        prompt: String,
        languageCode: String,
        uttaraKannada: Boolean,
        maleVoice: Boolean,
        voiceEngine: NuetronVoiceEngine?,
        speakResult: Boolean
    ) {
        viewModelScope.launch {
            _aiError.value = null
            _coreState.value = CoreState.THINKING
            _streamingReply.value = ""

            val history = (chatMessagesState.value as? UiState.Success)?.data.orEmpty()
            repository.addChatMessage("user", prompt, languageCode)

            try {
                val reply = aiRepository.streamReply(
                    prompt = prompt,
                    historyDocs = history,
                    languageCode = languageCode,
                    uttaraKannadaDialect = uttaraKannada
                ) { partial ->
                    _streamingReply.value = partial
                }
                _streamingReply.value = null
                if (reply.isNotBlank()) {
                    repository.addChatMessage("model", reply, languageCode)
                    if (speakResult && voiceEngine != null) {
                        speakText(voiceEngine, reply, languageCode, maleVoice)
                    } else {
                        _coreState.value = CoreState.IDLE
                    }
                } else {
                    _coreState.value = CoreState.ERROR
                    _aiError.value = "NUETRON received an empty response. Please retry."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini timed out after failover", e)
                _streamingReply.value = null
                _coreState.value = CoreState.ERROR
                _aiError.value = "Request timed out. Please check your connection and retry."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini call failed", e)
                _streamingReply.value = null
                _coreState.value = CoreState.ERROR
                _aiError.value = e.localizedMessage ?: "AI request failed."
            }
        }
    }

    fun speakText(
        voiceEngine: NuetronVoiceEngine,
        text: String,
        languageCode: String,
        maleVoice: Boolean
    ) {
        voiceEngine.speak(
            text = text,
            languageCode = languageCode,
            preferMaleVoice = maleVoice,
            onStart = { _coreState.value = CoreState.SPEAKING },
            onDone = { _coreState.value = CoreState.IDLE }
        )
    }

    fun startVoiceCapture(context: Context, voiceEngine: NuetronVoiceEngine) {
        val profile = (profileState.value as? UiState.Success)?.data
        val langCode = profile?.languageCode ?: "en-IN"
        _coreState.value = CoreState.LISTENING
        _voiceTranscript.value = ""
        voiceEngine.startListening(
            languageCode = langCode,
            onPartial = { _voiceTranscript.value = it },
            onResult = { transcript ->
                _voiceTranscript.value = ""
                sendPromptOrCommand(context, transcript, voiceEngine, speakResult = true)
            },
            onError = { err ->
                _coreState.value = CoreState.ERROR
                _statusBanner.value = err
            }
        )
    }

    fun dismissPendingCall() {
        _pendingCallNumber.value = null
    }

    fun confirmAndOpenDialer(context: Context) {
        val number = _pendingCallNumber.value ?: return
        _pendingCallNumber.value = null
        VoiceCommandRouter.openDialer(context, number)
        _statusBanner.value = "Opened dialer for $number"
    }

    fun deleteMessage(id: String) {
        viewModelScope.launch { repository.deleteChatMessage(id) }
    }

    fun clearAllChats() {
        viewModelScope.launch {
            repository.clearAllConversations()
                .onSuccess { _statusBanner.value = "Conversation history cleared." }
        }
    }

    fun addReminder(title: String, timeLabel: String) {
        viewModelScope.launch {
            repository.addReminder(title, timeLabel)
                .onSuccess { _statusBanner.value = "Reminder added." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to add reminder" }
        }
    }

    fun toggleReminder(id: String, completed: Boolean) {
        viewModelScope.launch { repository.toggleReminder(id, completed) }
    }

    fun deleteReminder(id: String) {
        viewModelScope.launch { repository.deleteReminder(id) }
    }

    fun initiateUpiCheckout(
        txRef: String,
        amountInr: Double,
        note: String,
        category: String = "PREMIUM"
    ) {
        viewModelScope.launch {
            repository.createIdempotentTransaction(
                txRef = txRef,
                type = "UPI_CHECKOUT_INITIATED",
                category = category,
                amountInr = amountInr,
                status = "PENDING_VERIFICATION",
                payoutMethod = "GATEWAY",
                note = note
            ).onSuccess {
                _statusBanner.value = "Checkout $txRef logged (awaiting server-side webhook verification)."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Checkout log failed"
            }
        }
    }

    fun submitWithdrawalRequest(method: String, destination: String, amountInr: Double) {
        viewModelScope.launch {
            val txRef = UpiPaymentHelper.generateTransactionRef()
            repository.createIdempotentTransaction(
                txRef = txRef,
                type = "WITHDRAWAL_REQUEST",
                category = "WITHDRAWAL",
                amountInr = amountInr,
                status = "WITHDRAWAL_REQUESTED",
                payoutMethod = method,
                note = "Payout request to $destination (requires verified funded balance)"
            ).onSuccess {
                _statusBanner.value = "Withdrawal reference $txRef submitted for ledger verification."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to create withdrawal request"
            }
        }
    }

    fun cancelTransaction(txId: String) {
        viewModelScope.launch {
            repository.cancelTransaction(txId, "Cancelled by user")
                .onSuccess { _statusBanner.value = "Transaction cancelled." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Cancel failed" }
        }
    }

    fun addConsentRecord(
        topic: String,
        purpose: String,
        recipient: String,
        retentionDays: Int,
        summary: String
    ) {
        viewModelScope.launch {
            repository.addConsentRecord(topic, purpose, recipient, retentionDays, summary)
                .onSuccess { _statusBanner.value = "Voluntary contribution recorded with explicit consent." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Consent save failed" }
        }
    }

    fun toggleConsentGranted(consentId: String, granted: Boolean, summary: String) {
        viewModelScope.launch {
            repository.updateConsentStatus(consentId, granted, summary)
                .onSuccess {
                    _statusBanner.value = if (granted) "Consent restored." else "Consent withdrawn."
                }
        }
    }

    fun deleteConsentRecord(consentId: String) {
        viewModelScope.launch {
            repository.deleteConsentRecord(consentId)
                .onSuccess { _statusBanner.value = "Contribution & consent deleted." }
        }
    }

    fun refreshMarkets() {
        viewModelScope.launch {
            _marketState.value = UiState.Loading
            try {
                val coins = marketRepository.fetchLiveInrMarkets()
                _marketState.value = UiState.Success(coins)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Market fetch error", e)
                _marketState.value = UiState.Error(e.localizedMessage ?: "Unable to fetch market prices.")
            }
        }
    }

    fun addPaperTrade(coin: MarketCoin, quantity: Double) {
        viewModelScope.launch {
            repository.upsertWatchlistPaperTrade(coin, quantity)
                .onSuccess { _statusBanner.value = "Paper trade saved for ${coin.symbol} @ ₹${coin.currentPriceInr.toInt()}" }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save paper trade" }
        }
    }

    fun removeWatchlistItem(id: String) {
        viewModelScope.launch { repository.removeWatchlistItem(id) }
    }

    fun refreshMobileTelemetry() {
        _mobileTelemetry.value = readTrafficTelemetry()
    }

    private fun readTrafficTelemetry(): MobileDataTelemetry {
        val rx = TrafficStats.getMobileRxBytes().coerceAtLeast(0L) / (1024.0 * 1024.0)
        val tx = TrafficStats.getMobileTxBytes().coerceAtLeast(0L) / (1024.0 * 1024.0)
        return MobileDataTelemetry(rxMb = rx, txMb = tx)
    }

    suspend fun wipeUserDataBeforeSignOut() {
        repository.deleteAllUserData()
    }
}
