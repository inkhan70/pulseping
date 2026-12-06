package com.example.ping

import android.content.Context
import android.net.ConnectivityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet6Address
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class ResolvedTarget(
    val host: String,
    val ipAddress: String,
    val isIpv6: Boolean
)

class PingEngine {

    private val hostRegex = Regex("^[a-zA-Z0-9.\\-:]+$")

    private val replyLineRegex = Regex(
        pattern = """(\d+)\s+bytes\s+from\s+([^:]+):\s+(?:icmp_seq|seq)=\d+\s+(?:ttl|hlim)=(\d+)\s+time=([0-9.]+)\s*ms""",
        option = RegexOption.IGNORE_CASE
    )

    private val replyWithoutBytesRegex = Regex(
        pattern = """from\s+([^:]+):\s+(?:icmp_seq|seq)=\d+\s+(?:ttl|hlim)=(\d+)\s+time=([0-9.]+)\s*ms""",
        option = RegexOption.IGNORE_CASE
    )

    fun validateHost(rawHost: String): String? {
        val trimmed = rawHost.trim()
        if (trimmed.isEmpty()) {
            return "Enter a valid hostname or IP address"
        }
        if (trimmed.length > 253 || !hostRegex.matches(trimmed)) {
            return "Host contains unsupported characters"
        }
        return null
    }

    suspend fun resolveTarget(rawHost: String): Result<ResolvedTarget> = withContext(Dispatchers.IO) {
        val host = rawHost.trim()
        val validationError = validateHost(host)
        if (validationError != null) {
            return@withContext Result.failure(IllegalArgumentException(validationError))
        }
        try {
            val addr = InetAddress.getByName(host)
            val ip = addr.hostAddress ?: host
            Result.success(
                ResolvedTarget(
                    host = host,
                    ipAddress = ip,
                    isIpv6 = addr is Inet6Address
                )
            )
        } catch (e: UnknownHostException) {
            Result.failure(UnknownHostException("Unable to resolve host \"$host\""))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendSinglePing(
        target: ResolvedTarget,
        sequence: Int,
        payloadBytes: Int,
        timeoutSeconds: Int
    ): PingPacketResult = withContext(Dispatchers.IO) {
        val clampedPayload = payloadBytes.coerceIn(
            PingUiState.MIN_PACKET_SIZE,
            PingUiState.MAX_PACKET_SIZE
        )
        val headerBytes = if (target.isIpv6) {
            PingUiState.IPV6_ICMP_HEADER_BYTES
        } else {
            PingUiState.IPV4_ICMP_HEADER_BYTES
        }
        val totalFrameBytes = clampedPayload + headerBytes

        val binaryCandidates = if (target.isIpv6) {
            listOf(
                listOf("/system/bin/ping6", "-c", "1", "-s", clampedPayload.toString(), "-W", timeoutSeconds.toString(), target.ipAddress),
                listOf("/system/bin/ping", "-6", "-c", "1", "-s", clampedPayload.toString(), "-W", timeoutSeconds.toString(), target.ipAddress)
            )
        } else {
            listOf(
                listOf("/system/bin/ping", "-c", "1", "-s", clampedPayload.toString(), "-W", timeoutSeconds.toString(), target.ipAddress)
            )
        }

        var lastException: Exception? = null
        for (cmd in binaryCandidates) {
            try {
                val result = executePingCommand(
                    command = cmd,
                    target = target,
                    sequence = sequence,
                    payloadBytes = clampedPayload,
                    totalFrameBytes = totalFrameBytes,
                    timeoutSeconds = timeoutSeconds
                )
                if (result != null) {
                    return@withContext result
                }
            } catch (e: Exception) {
                lastException = e
            }
        }

        // Graceful fallback if /system/bin/ping binary is unavailable on this OS build
        return@withContext fallbackReachabilityProbe(
            target = target,
            sequence = sequence,
            payloadBytes = clampedPayload,
            totalFrameBytes = totalFrameBytes,
            timeoutSeconds = timeoutSeconds,
            cause = lastException
        )
    }

    private fun executePingCommand(
        command: List<String>,
        target: ResolvedTarget,
        sequence: Int,
        payloadBytes: Int,
        totalFrameBytes: Int,
        timeoutSeconds: Int
    ): PingPacketResult? {
        val process = ProcessBuilder(command)
            .redirectErrorStream(true)
            .start()

        val outputLines = mutableListOf<String>()
        BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
            var line = reader.readLine()
            while (line != null) {
                outputLines.add(line)
                line = reader.readLine()
            }
        }

        val finished = process.waitFor((timeoutSeconds + 2).toLong(), TimeUnit.SECONDS)
        if (!finished) {
            process.destroyForcibly()
            return PingPacketResult(
                sequence = sequence,
                targetHost = target.host,
                resolvedIp = target.ipAddress,
                payloadBytes = payloadBytes,
                totalFrameBytes = totalFrameBytes,
                receivedBytes = null,
                ttl = null,
                rttMs = null,
                status = PingStatus.TIMEOUT,
                errorMessage = "Request timed out (${timeoutSeconds}s)",
                rawLine = "seq=$sequence payload=${payloadBytes}B -> Timeout (${timeoutSeconds}s)"
            )
        }

        val combined = outputLines.joinToString("\n")
        // If binary flag is unsupported (e.g. ping -6 on older Android), allow trying next candidate
        if (combined.contains("invalid option", ignoreCase = true) ||
            combined.contains("unknown option", ignoreCase = true)
        ) {
            return null
        }

        for (line in outputLines) {
            val match = replyLineRegex.find(line)
            if (match != null) {
                val recvBytes = match.groupValues[1].toIntOrNull()
                val ttl = match.groupValues[3].toIntOrNull()
                val rtt = match.groupValues[4].toDoubleOrNull()
                return PingPacketResult(
                    sequence = sequence,
                    targetHost = target.host,
                    resolvedIp = target.ipAddress,
                    payloadBytes = payloadBytes,
                    totalFrameBytes = totalFrameBytes,
                    receivedBytes = recvBytes,
                    ttl = ttl,
                    rttMs = rtt,
                    status = PingStatus.SUCCESS,
                    rawLine = line.trim()
                )
            }
            val noBytesMatch = replyWithoutBytesRegex.find(line)
            if (noBytesMatch != null) {
                val ttl = noBytesMatch.groupValues[2].toIntOrNull()
                val rtt = noBytesMatch.groupValues[3].toDoubleOrNull()
                return PingPacketResult(
                    sequence = sequence,
                    targetHost = target.host,
                    resolvedIp = target.ipAddress,
                    payloadBytes = payloadBytes,
                    totalFrameBytes = totalFrameBytes,
                    receivedBytes = payloadBytes + 8,
                    ttl = ttl,
                    rttMs = rtt,
                    status = PingStatus.SUCCESS,
                    rawLine = line.trim()
                )
            }
        }

        // Inspect error / loss conditions
        val lower = combined.lowercase(Locale.US)
        val isMtuError = lower.contains("message too long") ||
            lower.contains("frag needed") ||
            lower.contains("emsgsize") ||
            lower.contains("packet too big")
        val isUnreachable = lower.contains("unreachable") || lower.contains("network is down")
        val isPermissionDenied = lower.contains("operation not permitted") || lower.contains("socket")

        if (isPermissionDenied) {
            return null
        }

        val status = if (isMtuError || isUnreachable) PingStatus.ERROR else PingStatus.TIMEOUT
        val friendlyError = when {
            isMtuError -> "Packet too large for interface MTU (${totalFrameBytes}B)"
            isUnreachable -> "Destination or network unreachable"
            else -> "No ICMP reply within ${timeoutSeconds}s"
        }

        return PingPacketResult(
            sequence = sequence,
            targetHost = target.host,
            resolvedIp = target.ipAddress,
            payloadBytes = payloadBytes,
            totalFrameBytes = totalFrameBytes,
            receivedBytes = null,
            ttl = null,
            rttMs = null,
            status = status,
            errorMessage = friendlyError,
            rawLine = outputLines.lastOrNull { it.isNotBlank() }?.trim() ?: friendlyError
        )
    }

    private fun fallbackReachabilityProbe(
        target: ResolvedTarget,
        sequence: Int,
        payloadBytes: Int,
        totalFrameBytes: Int,
        timeoutSeconds: Int,
        cause: Exception?
    ): PingPacketResult {
        return try {
            val addr = InetAddress.getByName(target.ipAddress)
            val startNs = System.nanoTime()
            val reachable = addr.isReachable(timeoutSeconds * 1000)
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000.0 * 10.0).roundToInt() / 10.0
            if (reachable) {
                PingPacketResult(
                    sequence = sequence,
                    targetHost = target.host,
                    resolvedIp = target.ipAddress,
                    payloadBytes = payloadBytes,
                    totalFrameBytes = totalFrameBytes,
                    receivedBytes = payloadBytes + 8,
                    ttl = null,
                    rttMs = elapsedMs,
                    status = PingStatus.SUCCESS,
                    rawLine = "Reachable probe from ${target.ipAddress}: seq=$sequence size=${payloadBytes}B time=${elapsedMs} ms"
                )
            } else {
                PingPacketResult(
                    sequence = sequence,
                    targetHost = target.host,
                    resolvedIp = target.ipAddress,
                    payloadBytes = payloadBytes,
                    totalFrameBytes = totalFrameBytes,
                    receivedBytes = null,
                    ttl = null,
                    rttMs = null,
                    status = PingStatus.TIMEOUT,
                    errorMessage = "Probe timed out (${timeoutSeconds}s)",
                    rawLine = "Timeout probing ${target.ipAddress} (${cause?.message ?: "ICMP unavailable"})"
                )
            }
        } catch (e: Exception) {
            PingPacketResult(
                sequence = sequence,
                targetHost = target.host,
                resolvedIp = target.ipAddress,
                payloadBytes = payloadBytes,
                totalFrameBytes = totalFrameBytes,
                receivedBytes = null,
                ttl = null,
                rttMs = null,
                status = PingStatus.ERROR,
                errorMessage = e.message ?: "Probe failed",
                rawLine = "Error: ${e.message ?: "Unable to probe target"}"
            )
        }
    }

    companion object {
        fun detectDefaultGateway(context: Context): String? {
            return try {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                    ?: return null
                val activeNetwork = cm.activeNetwork ?: return null
                val linkProps = cm.getLinkProperties(activeNetwork) ?: return null
                linkProps.routes
                    .firstOrNull { route ->
                        route.isDefaultRoute && route.gateway != null && !route.gateway!!.isAnyLocalAddress
                    }
                    ?.gateway
                    ?.hostAddress
            } catch (_: Exception) {
                null
            }
        }
    }
}
