package com.wakepc.app

import com.wakepc.app.data.DeviceJsonCodec
import com.wakepc.app.model.ComputerDevice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceJsonCodecTest {

    @Test
    fun encodeAndDecode_roundTripsAllFields() {
        val original = listOf(
            ComputerDevice(
                id = "pc-1",
                name = "Gaming PC",
                macAddress = "00:11:22:33:44:55",
                broadcastAddress = "192.168.1.255",
                port = 9,
                hostIp = "192.168.1.50",
                statusPort = 3389,
                secureOnPassword = "11:22:33:44:55:66",
                remoteHost = "mypc.duckdns.org",
                remotePort = 40009,
                remoteRelayUrl = "https://wake.example.com/wake",
                remoteRelayToken = "secret-token",
                isDefault = true,
                lastWokenAt = 1_766_664_000_000L
            ),
            ComputerDevice(
                id = "pc-2",
                name = "Home Server",
                macAddress = "AA:BB:CC:DD:EE:FF",
                broadcastAddress = "",
                port = 7,
                hostIp = "",
                statusPort = null,
                secureOnPassword = "",
                isDefault = false,
                lastWokenAt = null
            )
        )

        val json = DeviceJsonCodec.encode(original)
        val restored = DeviceJsonCodec.decode(json)

        assertEquals(original, restored)
    }

    @Test
    fun decode_handlesInvalidOrEmptyJsonGracefully() {
        assertTrue(DeviceJsonCodec.decode(null).isEmpty())
        assertTrue(DeviceJsonCodec.decode("").isEmpty())
        assertTrue(DeviceJsonCodec.decode("not valid json").isEmpty())
    }
}
