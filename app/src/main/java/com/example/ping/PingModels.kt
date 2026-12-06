package com.example.ping

enum class PingStatus {
    SUCCESS,
    TIMEOUT,
    ERROR
}

enum class PingCountOption(val label: String, val count: Int?) {
    FOUR("4", 4),
    TEN("10", 10),
    TWENTY_FIVE("25", 25),
    CONTINUOUS("∞", null)
}

enum class PingIntervalOption(val label: String, val millis: Long) {
    ONE_SEC("1.0s", 1000L),
    ONE_HALF_SEC("1.5s", 1500L),
    TWO_SEC("2.0s", 2000L)
}

enum class PingTimeoutOption(val label: String, val seconds: Int) {
    ONE_SEC("1s", 1),
    TWO_SEC("2s", 2),
    FIVE_SEC("5s", 5)
}

data class PacketSizePreset(
    val label: String,
    val subtitle: String,
    val payloadBytes: Int
)

data class PingPacketResult(
    val sequence: Int,
    val targetHost: String,
    val resolvedIp: String,
    val payloadBytes: Int,
    val totalFrameBytes: Int,
    val receivedBytes: Int?,
    val ttl: Int?,
    val rttMs: Double?,
    val status: PingStatus,
    val errorMessage: String? = null,
    val rawLine: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class PingStats(
    val sent: Int = 0,
    val received: Int = 0,
    val lost: Int = 0,
    val lossPercent: Double = 0.0,
    val minRttMs: Double? = null,
    val avgRttMs: Double? = null,
    val maxRttMs: Double? = null,
    val jitterMs: Double? = null,
    val lastRttMs: Double? = null,
    val resolvedIp: String? = null
)

data class PingUiState(
    val targetHost: String = "8.8.8.8",
    val hostError: String? = null,
    val packetSizeBytes: Int = DEFAULT_PACKET_SIZE,
    val packetSizeInputText: String = DEFAULT_PACKET_SIZE.toString(),
    val stepIncrementBytes: Int = 64,
    val countOption: PingCountOption = PingCountOption.TEN,
    val intervalOption: PingIntervalOption = PingIntervalOption.ONE_SEC,
    val timeoutOption: PingTimeoutOption = PingTimeoutOption.TWO_SEC,
    val isRunning: Boolean = false,
    val isIpv6Target: Boolean = false,
    val gatewayIp: String? = null,
    val results: List<PingPacketResult> = emptyList(),
    val stats: PingStats = PingStats(),
    val activeProbeStatus: String? = null,
    val isDarkTheme: Boolean = true
) {
    val headerOverheadBytes: Int
        get() = if (isIpv6Target) IPV6_ICMP_HEADER_BYTES else IPV4_ICMP_HEADER_BYTES

    val totalIpPacketBytes: Int
        get() = packetSizeBytes + headerOverheadBytes

    val exceedsStandardMtu: Boolean
        get() = totalIpPacketBytes > STANDARD_ETHERNET_MTU

    companion object {
        const val MIN_PACKET_SIZE = 8
        const val MAX_PACKET_SIZE = 65500
        const val DEFAULT_PACKET_SIZE = 56
        const val IPV4_ICMP_HEADER_BYTES = 28 // 20B IPv4 + 8B ICMP
        const val IPV6_ICMP_HEADER_BYTES = 48 // 40B IPv6 + 8B ICMPv6
        const val STANDARD_ETHERNET_MTU = 1500

        val STEP_OPTIONS = listOf(1, 8, 64, 256)

        val SIZE_PRESETS = listOf(
            PacketSizePreset("32 B", "Tiny", 32),
            PacketSizePreset("56 B", "Std 64B", 56),
            PacketSizePreset("512 B", "Medium", 512),
            PacketSizePreset("1472 B", "1500 MTU", 1472)
        )
    }
}
