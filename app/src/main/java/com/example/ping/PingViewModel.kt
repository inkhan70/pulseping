package com.example.ping

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

class PingViewModel(application: Application) : AndroidViewModel(application) {

    private val pingEngine = PingEngine()
    private val _uiState = MutableStateFlow(PingUiState())
    val uiState: StateFlow<PingUiState> = _uiState.asStateFlow()

    private var pingJob: Job? = null

    init {
        refreshGateway()
    }

    fun refreshGateway() {
        val gw = PingEngine.detectDefaultGateway(getApplication())
        _uiState.update { it.copy(gatewayIp = gw) }
    }

    fun onTargetHostChanged(newValue: String) {
        _uiState.update {
            it.copy(
                targetHost = newValue,
                hostError = null
            )
        }
    }

    fun selectQuickTarget(host: String) {
        _uiState.update {
            it.copy(
                targetHost = host,
                hostError = null
            )
        }
    }

    fun increasePacketSize() {
        _uiState.update { state ->
            val updated = (state.packetSizeBytes + state.stepIncrementBytes)
                .coerceIn(PingUiState.MIN_PACKET_SIZE, PingUiState.MAX_PACKET_SIZE)
            state.copy(
                packetSizeBytes = updated,
                packetSizeInputText = updated.toString()
            )
        }
    }

    fun decreasePacketSize() {
        _uiState.update { state ->
            val updated = (state.packetSizeBytes - state.stepIncrementBytes)
                .coerceIn(PingUiState.MIN_PACKET_SIZE, PingUiState.MAX_PACKET_SIZE)
            state.copy(
                packetSizeBytes = updated,
                packetSizeInputText = updated.toString()
            )
        }
    }

    fun setPacketSizePreset(bytes: Int) {
        val clamped = bytes.coerceIn(PingUiState.MIN_PACKET_SIZE, PingUiState.MAX_PACKET_SIZE)
        _uiState.update {
            it.copy(
                packetSizeBytes = clamped,
                packetSizeInputText = clamped.toString()
            )
        }
    }

    fun onPacketSizeInputChanged(rawText: String) {
        val digitsOnly = rawText.filter { it.isDigit() }.take(5)
        if (digitsOnly.isEmpty()) {
            _uiState.update { it.copy(packetSizeInputText = "") }
            return
        }
        val parsed = digitsOnly.toIntOrNull() ?: return
        val clamped = parsed.coerceIn(PingUiState.MIN_PACKET_SIZE, PingUiState.MAX_PACKET_SIZE)
        _uiState.update {
            it.copy(
                packetSizeInputText = digitsOnly,
                packetSizeBytes = clamped
            )
        }
    }

    fun commitPacketSizeInput() {
        _uiState.update { state ->
            val parsed = state.packetSizeInputText.toIntOrNull() ?: state.packetSizeBytes
            val clamped = parsed.coerceIn(PingUiState.MIN_PACKET_SIZE, PingUiState.MAX_PACKET_SIZE)
            state.copy(
                packetSizeBytes = clamped,
                packetSizeInputText = clamped.toString()
            )
        }
    }

    fun setStepIncrement(stepBytes: Int) {
        _uiState.update { it.copy(stepIncrementBytes = stepBytes) }
    }

    fun setCountOption(option: PingCountOption) {
        _uiState.update { it.copy(countOption = option) }
    }

    fun setIntervalOption(option: PingIntervalOption) {
        _uiState.update { it.copy(intervalOption = option) }
    }

    fun setTimeoutOption(option: PingTimeoutOption) {
        _uiState.update { it.copy(timeoutOption = option) }
    }

    fun toggleTheme() {
        _uiState.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    }

    fun toggleStartStop() {
        if (_uiState.value.isRunning) {
            stopPing()
        } else {
            startPing()
        }
    }

    fun clearResults() {
        if (_uiState.value.isRunning) return
        _uiState.update {
            it.copy(
                results = emptyList(),
                stats = PingStats(),
                activeProbeStatus = null,
                hostError = null
            )
        }
    }

    fun startPing() {
        commitPacketSizeInput()
        val currentState = _uiState.value
        val hostValidation = pingEngine.validateHost(currentState.targetHost)
        if (hostValidation != null) {
            _uiState.update { it.copy(hostError = hostValidation) }
            return
        }

        pingJob?.cancel()
        _uiState.update {
            it.copy(
                isRunning = true,
                hostError = null,
                results = emptyList(),
                stats = PingStats(),
                activeProbeStatus = "Resolving ${currentState.targetHost.trim()}..."
            )
        }

        pingJob = viewModelScope.launch {
            val resolvedResult = pingEngine.resolveTarget(currentState.targetHost)
            val resolvedTarget = resolvedResult.getOrElse { err ->
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        hostError = err.message ?: "Host resolution failed",
                        activeProbeStatus = null
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    isIpv6Target = resolvedTarget.isIpv6,
                    stats = it.stats.copy(resolvedIp = resolvedTarget.ipAddress),
                    activeProbeStatus = "Probing ${resolvedTarget.ipAddress}..."
                )
            }

            val maxCount = _uiState.value.countOption.count
            var seq = 1

            while (isActive && (maxCount == null || seq <= maxCount)) {
                val snapshot = _uiState.value
                val currentPayloadSize = snapshot.packetSizeBytes
                val currentTimeout = snapshot.timeoutOption.seconds

                _uiState.update {
                    it.copy(
                        activeProbeStatus = "Sending #$seq • ${currentPayloadSize}B payload → ${resolvedTarget.ipAddress}"
                    )
                }

                val packetResult = pingEngine.sendSinglePing(
                    target = resolvedTarget,
                    sequence = seq,
                    payloadBytes = currentPayloadSize,
                    timeoutSeconds = currentTimeout
                )

                _uiState.update { state ->
                    val updatedList = (listOf(packetResult) + state.results).take(MAX_LOG_ENTRIES)
                    state.copy(
                        results = updatedList,
                        stats = computeStats(updatedList, resolvedTarget.ipAddress)
                    )
                }

                if (maxCount != null && seq >= maxCount) {
                    break
                }

                seq++
                delay(_uiState.value.intervalOption.millis)
            }

            _uiState.update {
                it.copy(
                    isRunning = false,
                    activeProbeStatus = null
                )
            }
        }
    }

    fun stopPing() {
        pingJob?.cancel()
        pingJob = null
        _uiState.update {
            it.copy(
                isRunning = false,
                activeProbeStatus = null
            )
        }
    }

    private fun computeStats(results: List<PingPacketResult>, resolvedIp: String): PingStats {
        if (results.isEmpty()) return PingStats(resolvedIp = resolvedIp)
        val sent = results.size
        val rtts = results.asReversed().mapNotNull { it.rttMs }
        val received = rtts.size
        val lost = sent - received
        val lossPct = ((lost.toDouble() / sent.toDouble()) * 1000.0).roundToInt() / 10.0

        val minRtt = rtts.minOrNull()
        val maxRtt = rtts.maxOrNull()
        val avgRtt = if (rtts.isNotEmpty()) {
            (rtts.average() * 10.0).roundToInt() / 10.0
        } else null

        val jitter = if (rtts.size >= 2) {
            var diffSum = 0.0
            for (i in 1 until rtts.size) {
                diffSum += abs(rtts[i] - rtts[i - 1])
            }
            ((diffSum / (rtts.size - 1)) * 10.0).roundToInt() / 10.0
        } else null

        return PingStats(
            sent = sent,
            received = received,
            lost = lost,
            lossPercent = lossPct,
            minRttMs = minRtt,
            avgRttMs = avgRtt,
            maxRttMs = maxRtt,
            jitterMs = jitter,
            lastRttMs = rtts.lastOrNull(),
            resolvedIp = resolvedIp
        )
    }

    override fun onCleared() {
        super.onCleared()
        pingJob?.cancel()
    }

    companion object {
        private const val MAX_LOG_ENTRIES = 250
    }
}
