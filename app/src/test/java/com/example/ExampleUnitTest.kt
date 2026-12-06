package com.example

import com.example.ping.PingEngine
import com.example.ping.PingUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `ping engine validates hostnames safely`() {
        val engine = PingEngine()
        assertNull(engine.validateHost("8.8.8.8"))
        assertNull(engine.validateHost("example.com"))
        assertNull(engine.validateHost("2001:4860:4860::8888"))
        assertNotNull(engine.validateHost(""))
        assertNotNull(engine.validateHost("8.8.8.8; ls"))
    }

    @Test
    fun `ping ui state computes mtu threshold and header overhead`() {
        val standard = PingUiState(packetSizeBytes = 1472, isIpv6Target = false)
        assertEquals(1500, standard.totalIpPacketBytes)
        assertFalse(standard.exceedsStandardMtu)

        val oversized = PingUiState(packetSizeBytes = 1473, isIpv6Target = false)
        assertEquals(1501, oversized.totalIpPacketBytes)
        assertTrue(oversized.exceedsStandardMtu)

        val ipv6 = PingUiState(packetSizeBytes = 1452, isIpv6Target = true)
        assertEquals(1500, ipv6.totalIpPacketBytes)
        assertFalse(ipv6.exceedsStandardMtu)
    }
}
