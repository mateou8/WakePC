package com.wakepc.app

import com.wakepc.app.model.ComputerDevice
import com.wakepc.app.model.NetworkInfo
import com.wakepc.app.wol.WakeRoute
import com.wakepc.app.wol.WolPacket
import com.wakepc.app.wol.WolSender
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WolPacketTest {

    @Test
    fun parseMacAddress_acceptsCommonFormats() {
        val expected = byteArrayOf(
            0xAA.toByte(), 0xBB.toByte(), 0xCC.toByte(),
            0xDD.toByte(), 0xEE.toByte(), 0xFF.toByte()
        )
        assertArrayEquals(expected, WolPacket.parseMacAddress("AA:BB:CC:DD:EE:FF"))
        assertArrayEquals(expected, WolPacket.parseMacAddress("aa-bb-cc-dd-ee-ff"))
        assertArrayEquals(expected, WolPacket.parseMacAddress("aabbccddeeff"))
        assertArrayEquals(expected, WolPacket.parseMacAddress("AABB.CCDD.EEFF"))
        assertArrayEquals(expected, WolPacket.parseMacAddress("  AA:bb:CC:dd:EE:ff  "))
    }

    @Test
    fun normalizeAndFormatMacAddress_worksCleanly() {
        assertEquals("00:1A:2B:3C:4D:5E", WolPacket.normalizeMacAddress("00-1a-2b-3c-4d-5e"))
        assertEquals("AA:BB:CC:DD:EE:FF", WolPacket.formatMacInput("aabbccddeeff99"))
        assertEquals("AA:BB:C", WolPacket.formatMacInput("aa-bb-c"))
    }

    @Test
    fun isValidMacAddress_rejectsMalformedInputs() {
        assertFalse(WolPacket.isValidMacAddress(""))
        assertFalse(WolPacket.isValidMacAddress("AA:BB:CC:DD:EE"))
        assertFalse(WolPacket.isValidMacAddress("AA:BB:CC:DD:EE:FF:00"))
        assertFalse(WolPacket.isValidMacAddress("GG:BB:CC:DD:EE:FF"))
        assertFalse(WolPacket.isValidMacAddress("AA:BB:CC:DD:EE:F"))
    }

    @Test
    fun buildMagicPacket_standard102BytesStructure() {
        val packet = WolPacket.buildMagicPacket("01:23:45:67:89:AB")
        assertEquals(102, packet.size)

        // First 6 bytes must be 0xFF
        for (i in 0 until 6) {
            assertEquals("Byte $i should be 0xFF", 0xFF.toByte(), packet[i])
        }

        // Next 16 repetitions of the 6-byte MAC address
        val expectedMac = byteArrayOf(0x01, 0x23, 0x45, 0x67, 0x89.toByte(), 0xAB.toByte())
        for (rep in 0 until 16) {
            val offset = 6 + rep * 6
            val slice = packet.copyOfRange(offset, offset + 6)
            assertArrayEquals("Repetition $rep mismatch", expectedMac, slice)
        }
    }

    @Test
    fun buildMagicPacket_withSecureOnPasswords() {
        val packet4 = WolPacket.buildMagicPacket("AA:BB:CC:DD:EE:FF", "11:22:33:44")
        assertEquals(106, packet4.size)
        assertArrayEquals(
            byteArrayOf(0x11, 0x22, 0x33, 0x44),
            packet4.copyOfRange(102, 106)
        )

        val packet6 = WolPacket.buildMagicPacket("AA:BB:CC:DD:EE:FF", "11-22-33-44-55-66")
        assertEquals(108, packet6.size)
        assertArrayEquals(
            byteArrayOf(0x11, 0x22, 0x33, 0x44, 0x55, 0x66),
            packet6.copyOfRange(102, 108)
        )

        assertFalse(WolPacket.isValidSecureOnPassword("11:22"))
        assertFalse(WolPacket.isValidSecureOnPassword("ZZ:22:33:44"))
        assertTrue(WolPacket.isValidSecureOnPassword(""))
    }

    @Test
    fun computeIpv4Broadcast_calculatesSubnetsAccurately() {
        assertEquals("192.168.1.255", WolPacket.computeIpv4Broadcast("192.168.1.42", 24))
        assertEquals("10.0.255.255", WolPacket.computeIpv4Broadcast("10.0.12.5", 16))
        assertEquals("192.168.1.127", WolPacket.computeIpv4Broadcast("192.168.1.65", 25))
        assertNull(WolPacket.computeIpv4Broadcast("999.168.1.1", 24))
        assertNull(WolPacket.computeIpv4Broadcast("192.168.1.1", 40))
    }

    @Test
    fun isPrivateIpv4_distinguishesLanAndPublic() {
        assertTrue(WolPacket.isPrivateIpv4("192.168.1.10"))
        assertTrue(WolPacket.isPrivateIpv4("10.0.0.5"))
        assertTrue(WolPacket.isPrivateIpv4("172.16.0.1"))
        assertTrue(WolPacket.isPrivateIpv4("100.64.1.2"))
        assertFalse(WolPacket.isPrivateIpv4("8.8.8.8"))
        assertFalse(WolPacket.isPrivateIpv4("172.32.0.1"))
    }

    @Test
    fun effectiveStatusHost_ignoresBroadcastAddresses() {
        val autoBroadcast = ComputerDevice(name = "PC", macAddress = "AA:BB:CC:DD:EE:FF")
        assertNull(autoBroadcast.effectiveStatusHost())

        val subnetBroadcast = ComputerDevice(
            name = "PC",
            macAddress = "AA:BB:CC:DD:EE:FF",
            broadcastAddress = "192.168.1.255"
        )
        assertNull(subnetBroadcast.effectiveStatusHost())

        val explicitIp = ComputerDevice(
            name = "PC",
            macAddress = "AA:BB:CC:DD:EE:FF",
            broadcastAddress = "192.168.1.255",
            hostIp = "192.168.1.50"
        )
        assertEquals("192.168.1.50", explicitIp.effectiveStatusHost())

        val remoteDdns = ComputerDevice(
            name = "PC",
            macAddress = "AA:BB:CC:DD:EE:FF",
            broadcastAddress = "home.example.com"
        )
        assertEquals("home.example.com", remoteDdns.effectiveStatusHost())
    }

    @Test
    fun chooseRoute_switchesBetweenLocalAndRemoteAutomatically() {
        val device = ComputerDevice(
            name = "PCMati",
            macAddress = "AA:BB:CC:DD:EE:FF",
            hostIp = "192.168.0.49",
            remoteHost = "mypc.duckdns.org",
            remotePort = 9
        )

        val homeWifi = NetworkInfo(isConnected = true, isLocalLan = true, localIp = "192.168.0.80")
        assertEquals(WakeRoute.LOCAL_ONLY, WolSender.chooseRoute(device, homeWifi))

        val awayWifi = NetworkInfo(isConnected = true, isLocalLan = true, localIp = "192.168.1.25")
        assertEquals(WakeRoute.REMOTE_ONLY, WolSender.chooseRoute(device, awayWifi))

        val cellular = NetworkInfo(isConnected = true, isLocalLan = false, transportLabel = "Cellular")
        assertEquals(WakeRoute.REMOTE_ONLY, WolSender.chooseRoute(device, cellular))

        val noHostIpDevice = device.copy(hostIp = "")
        assertEquals(WakeRoute.BOTH, WolSender.chooseRoute(noHostIpDevice, homeWifi))
    }
}
