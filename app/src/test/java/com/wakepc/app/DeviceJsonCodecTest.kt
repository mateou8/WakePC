package com.wakepc.app

import com.wakepc.app.data.DeviceJsonCodec
import com.wakepc.app.data.ImportParseResult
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
    fun encodeBackupAndDecodeBackup_roundTripsWrappedDocument() {
        val original = listOf(
            ComputerDevice(
                id = "pc-1",
                name = "Desktop",
                macAddress = "00:11:22:33:44:55",
                hostIp = "192.168.0.49",
                remoteHost = "home.example.com",
                remotePort = 40009,
                isDefault = true
            )
        )

        val backupJson = DeviceJsonCodec.encodeBackup(original, exportedAtMillis = 123456789L)
        assertTrue(backupJson.contains("\"app\": \"WakePC\""))
        assertTrue(backupJson.contains("\"version\": 1"))

        val parsed = DeviceJsonCodec.decodeBackup(backupJson)
        assertTrue(parsed is ImportParseResult.Success)
        assertEquals(original, (parsed as ImportParseResult.Success).devices)
    }

    @Test
    fun decodeBackup_acceptsSingleDeviceAndNormalizesMac() {
        val singleJson = """
            {
              "name": "My PC",
              "macAddress": "aa-bb-cc-dd-ee-ff",
              "hostIp": "192.168.0.49",
              "remoteHost": "example.org",
              "remotePort": 40009,
              "isDefault": true
            }
        """.trimIndent()

        val parsed = DeviceJsonCodec.decodeBackup(singleJson)
        assertTrue(parsed is ImportParseResult.Success)
        val devices = (parsed as ImportParseResult.Success).devices
        assertEquals(1, devices.size)
        assertEquals("AA:BB:CC:DD:EE:FF", devices[0].macAddress)
        assertEquals(40009, devices[0].remotePort)
        assertTrue(devices[0].id.isNotBlank())
    }

    @Test
    fun decodeBackup_reportsClearErrorsForMalformedInput() {
        assertTrue(DeviceJsonCodec.decodeBackup("") is ImportParseResult.Error)
        assertTrue(DeviceJsonCodec.decodeBackup("not json") is ImportParseResult.Error)
        assertTrue(DeviceJsonCodec.decodeBackup("""{"devices":[]}""") is ImportParseResult.Error)
        assertTrue(
            DeviceJsonCodec.decodeBackup("""{"devices":[{"name":"PC","macAddress":"INVALID"}]}""") is ImportParseResult.Error
        )
    }

    @Test
    fun decode_handlesInvalidOrEmptyJsonGracefully() {
        assertTrue(DeviceJsonCodec.decode(null).isEmpty())
        assertTrue(DeviceJsonCodec.decode("").isEmpty())
        assertTrue(DeviceJsonCodec.decode("not valid json").isEmpty())
    }
}
