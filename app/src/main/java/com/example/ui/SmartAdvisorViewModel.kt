package com.example.ui

import android.app.Application
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.advisor.AdvisorLiveTelemetryContext
import com.example.data.advisor.AiQuotaExceededException
import com.example.data.advisor.AiUsageQuotaManager
import com.example.data.advisor.SmartVehicleAdvisorService
import com.example.data.advisor.SmartVehicleSpecsReport
import com.example.data.advisor.VehicleVinDecoder
import com.example.data.advisor.VinDecodedProfile
import com.google.firebase.ai.type.UnknownException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "SmartAdvisorVM"

sealed interface AdvisorReportUiState {
    data object Idle : AdvisorReportUiState
    data object Loading : AdvisorReportUiState
    data class Success(val report: SmartVehicleSpecsReport) : AdvisorReportUiState
    data class Error(val messageAr: String) : AdvisorReportUiState
}

@Immutable
data class AdvisorChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String
)

@Immutable
data class SmartAdvisorUiState(
    val isDecodingVin: Boolean = false,
    val decodedVinProfile: VinDecodedProfile? = null,
    val reportState: AdvisorReportUiState = AdvisorReportUiState.Idle,
    val chatMessages: List<AdvisorChatMessage> = emptyList(),
    val streamingReplyText: String = "",
    val isChatLoading: Boolean = false,
    val chatErrorAr: String? = null
)

class SmartAdvisorViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val service: SmartVehicleAdvisorService = SmartVehicleAdvisorService(
        quotaManager = AiUsageQuotaManager.getInstance(application)
    )

    private val _uiState = MutableStateFlow(SmartAdvisorUiState())
    val uiState: StateFlow<SmartAdvisorUiState> = _uiState.asStateFlow()

    private var cachedLoadedJson: String = ""

    private fun formatAdvisorError(e: Exception, fallbackAr: String): String {
        if (e is AiQuotaExceededException) {
            return e.quotaMessageAr
        }
        val rootCause = generateSequence<Throwable>(e) { it.cause }.last()
        val detail = when {
            e is UnknownException && !rootCause.localizedMessage.isNullOrBlank() && rootCause !== e ->
                rootCause.localizedMessage
            else -> e.localizedMessage
        }.orEmpty().trim()
        return if (detail.isBlank() || detail.equals("Something unexpected happened.", ignoreCase = true)) {
            fallbackAr
        } else {
            "$fallbackAr ($detail)"
        }
    }

    fun hydrateCachedReportIfNeeded(cachedJson: String, currentVin: String) {
        if (cachedJson.isBlank() || cachedJson == cachedLoadedJson) return
        val parsed = SmartVehicleSpecsReport.fromJsonString(cachedJson, fallbackVin = currentVin) ?: return
        cachedLoadedJson = cachedJson
        if (_uiState.value.reportState is AdvisorReportUiState.Idle) {
            _uiState.update { it.copy(reportState = AdvisorReportUiState.Success(parsed)) }
        }
    }

    fun decodeVinOnline(rawVin: String, verifiedByObd: Boolean = false) {
        val clean = VehicleVinDecoder.normalizeVin(rawVin)
        if (!VehicleVinDecoder.isValidVinFormat(clean)) {
            _uiState.update { it.copy(isDecodingVin = false, decodedVinProfile = null) }
            return
        }
        val instantOffline = VehicleVinDecoder.decodeOffline(clean, verifiedByObd)
        _uiState.update { it.copy(isDecodingVin = true, decodedVinProfile = instantOffline) }
        viewModelScope.launch {
            try {
                val decoded = VehicleVinDecoder.decodeWithOnlineNhtsa(clean, verifiedByObd)
                _uiState.update { it.copy(isDecodingVin = false, decodedVinProfile = decoded) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Online VIN lookup fallback to offline WMI", e)
                _uiState.update { it.copy(isDecodingVin = false, decodedVinProfile = instantOffline) }
            }
        }
    }

    fun clearDecodedVinPreview() {
        _uiState.update { it.copy(isDecodingVin = false, decodedVinProfile = null) }
    }

    fun clearChat() {
        if (_uiState.value.isChatLoading) return
        _uiState.update {
            it.copy(
                chatMessages = emptyList(),
                streamingReplyText = "",
                chatErrorAr = null
            )
        }
    }

    fun analyzeVehicle(
        contextData: AdvisorLiveTelemetryContext,
        isActivatedUser: Boolean = false,
        onPersistReportJson: (String) -> Unit
    ) {
        if (_uiState.value.reportState is AdvisorReportUiState.Loading) return
        _uiState.update { it.copy(reportState = AdvisorReportUiState.Loading) }
        viewModelScope.launch {
            try {
                val report = service.generateVehicleSpecsReport(
                    ctx = contextData,
                    isActivatedUser = isActivatedUser
                )
                val json = report.toCacheJson()
                cachedLoadedJson = json
                onPersistReportJson(json)
                _uiState.update { it.copy(reportState = AdvisorReportUiState.Success(report)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Vehicle specs report timed out", e)
                _uiState.update {
                    it.copy(
                        reportState = AdvisorReportUiState.Error(
                            "انتهت مهلة الاتصال بالمستشار الذكي. تأكد من الإنترنت وحاول مرة أخرى."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val root = generateSequence<Throwable>(e) { it.cause }.last()
                Log.e(
                    TAG,
                    "Vehicle specs generation failed (root=${root::class.java.simpleName}: ${root.message})",
                    e
                )
                _uiState.update {
                    it.copy(
                        reportState = AdvisorReportUiState.Error(
                            formatAdvisorError(
                                e,
                                "تعذر تحليل بيانات السيارة حالياً. تأكد من الاتصال بالإنترنت وحاول مجدداً."
                            )
                        )
                    )
                }
            }
        }
    }

    fun askQuestion(
        question: String,
        contextData: AdvisorLiveTelemetryContext,
        isActivatedUser: Boolean = false
    ) {
        val clean = question.trim()
        if (clean.isEmpty() || _uiState.value.isChatLoading) return

        val priorHistory = _uiState.value.chatMessages.map { it.isUser to it.text }
        val userMsg = AdvisorChatMessage(
            id = System.currentTimeMillis(),
            isUser = true,
            text = clean
        )
        _uiState.update {
            it.copy(
                chatMessages = it.chatMessages + userMsg,
                streamingReplyText = "",
                isChatLoading = true,
                chatErrorAr = null
            )
        }

        viewModelScope.launch {
            try {
                val reply = service.askAdvisorStream(
                    ctx = contextData,
                    history = priorHistory,
                    question = clean,
                    isActivatedUser = isActivatedUser
                ) { partial ->
                    _uiState.update { it.copy(streamingReplyText = partial) }
                }
                if (reply.isNotBlank()) {
                    val botMsg = AdvisorChatMessage(
                        id = System.currentTimeMillis() + 1L,
                        isUser = false,
                        text = reply.trim()
                    )
                    _uiState.update {
                        it.copy(
                            chatMessages = it.chatMessages + botMsg,
                            streamingReplyText = "",
                            isChatLoading = false,
                            chatErrorAr = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            streamingReplyText = "",
                            isChatLoading = false,
                            chatErrorAr = "لم يرد المستشار الذكي بنص واضح، يرجى إعادة المحاولة."
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Advisor chat timed out", e)
                _uiState.update {
                    it.copy(
                        streamingReplyText = "",
                        isChatLoading = false,
                        chatErrorAr = "انتهت مهلة الرد من المستشار الذكي. حاول مرة أخرى."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val root = generateSequence<Throwable>(e) { it.cause }.last()
                Log.e(
                    TAG,
                    "Advisor chat failed (root=${root::class.java.simpleName}: ${root.message})",
                    e
                )
                _uiState.update {
                    it.copy(
                        streamingReplyText = "",
                        isChatLoading = false,
                        chatErrorAr = formatAdvisorError(e, "تعذر الاتصال بالمستشار الذكي حالياً.")
                    )
                }
            }
        }
    }
}
