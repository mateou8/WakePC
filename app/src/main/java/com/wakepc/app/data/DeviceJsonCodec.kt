package com.wakepc.app.data

import com.wakepc.app.model.ComputerDevice
import com.wakepc.app.wol.WolPacket
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

sealed interface ImportParseResult {
    data class Success(val devices: List<ComputerDevice>) : ImportParseResult
    data class Error(val message: String) : ImportParseResult
}

/**
 * Pure JSON serialization codec for [ComputerDevice] lists and user-facing backup import/export files.
 */
object DeviceJsonCodec {

    private const val BACKUP_APP_NAME = "WakePC"
    private const val BACKUP_SCHEMA_VERSION = 1

    fun encode(devices: List<ComputerDevice>): String {
        return toJsonArray(devices).toString()
    }

    /**
     * Produces a formatted, human-readable JSON backup document suitable for exporting to a `.json` file.
     */
    fun encodeBackup(
        devices: List<ComputerDevice>,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject().apply {
            put("app", BACKUP_APP_NAME)
            put("version", BACKUP_SCHEMA_VERSION)
            put("exportedAt", exportedAtMillis)
            put("devices", toJsonArray(devices))
        }
        return root.toString(2)
    }

    fun decode(rawJson: String?): List<ComputerDevice> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return when (val result = decodeBackup(rawJson)) {
            is ImportParseResult.Success -> result.devices
            is ImportParseResult.Error -> emptyList()
        }
    }

    /**
     * Parses a WakePC settings JSON string. Supports:
     * - Full backup object: `{ "app": "WakePC", "version": 1, "devices": [ ... ] }`
     * - Bare JSON array of devices: `[ { ... } ]`
     * - Single device JSON object: `{ "name": "...", "macAddress": "..." }`
     */
    fun decodeBackup(rawJson: String?): ImportParseResult {
        val trimmed = rawJson?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            return ImportParseResult.Error("Settings JSON is empty.")
        }

        return try {
            val deviceArray: JSONArray = when {
                trimmed.startsWith("[") -> JSONArray(trimmed)
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    if (obj.has("devices") && !obj.isNull("devices")) {
                        obj.getJSONArray("devices")
                    } else if (obj.has("macAddress") || obj.has("mac")) {
                        JSONArray().put(obj)
                    } else {
                        return ImportParseResult.Error("JSON must contain a \"devices\" array or a device with \"macAddress\".")
                    }
                }
                else -> return ImportParseResult.Error("Invalid JSON format.")
            }

            val parsed = mutableListOf<ComputerDevice>()
            for (i in 0 until deviceArray.length()) {
                val obj = deviceArray.optJSONObject(i)
                    ?: return ImportParseResult.Error("Entry #${i + 1} is not a valid JSON object.")

                val name = obj.optString("name").trim()
                if (name.isEmpty()) {
                    return ImportParseResult.Error("Device #${i + 1} is missing a \"name\".")
                }

                val rawMac = obj.optString("macAddress").ifBlank { obj.optString("mac") }.trim()
                val normalizedMac = runCatching { WolPacket.normalizeMacAddress(rawMac) }.getOrNull()
                    ?: return ImportParseResult.Error("Device \"$name\" has an invalid MAC address: \"$rawMac\".")

                val port = obj.optInt("port", ComputerDevice.DEFAULT_WOL_PORT)
                if (!WolPacket.isValidPort(port)) {
                    return ImportParseResult.Error("Device \"$name\" has an invalid UDP port: $port.")
                }

                val remoteHost = obj.optString("remoteHost", "").trim()
                val remotePort = obj.optInt("remotePort", ComputerDevice.DEFAULT_WOL_PORT)
                if (remoteHost.isNotEmpty() && !WolPacket.isValidPort(remotePort)) {
                    return ImportParseResult.Error("Device \"$name\" has an invalid remote port: $remotePort.")
                }

                val statusPort = if (obj.has("statusPort") && !obj.isNull("statusPort")) {
                    obj.optInt("statusPort").takeIf { WolPacket.isValidPort(it) }
                } else {
                    null
                }

                val secureOn = obj.optString("secureOnPassword", "").trim().uppercase()
                if (!WolPacket.isValidSecureOnPassword(secureOn)) {
                    return ImportParseResult.Error("Device \"$name\" has an invalid SecureON password.")
                }

                val id = obj.optString("id").trim().ifEmpty { UUID.randomUUID().toString() }

                parsed.add(
                    ComputerDevice(
                        id = id,
                        name = name,
                        macAddress = normalizedMac,
                        broadcastAddress = obj.optString("broadcastAddress", "").trim(),
                        port = port,
                        hostIp = obj.optString("hostIp", "").trim(),
                        statusPort = statusPort,
                        secureOnPassword = secureOn,
                        remoteHost = remoteHost,
                        remotePort = remotePort,
                        remoteRelayUrl = obj.optString("remoteRelayUrl", "").trim(),
                        remoteRelayToken = obj.optString("remoteRelayToken", "").trim(),
                        isDefault = obj.optBoolean("isDefault", false),
                        lastWokenAt = if (obj.has("lastWokenAt") && !obj.isNull("lastWokenAt")) {
                            obj.optLong("lastWokenAt")
                        } else {
                            null
                        }
                    )
                )
            }

            if (parsed.isEmpty()) {
                ImportParseResult.Error("No computers found in settings JSON.")
            } else {
                ImportParseResult.Success(parsed)
            }
        } catch (e: Exception) {
            ImportParseResult.Error("Invalid JSON: ${e.message ?: "parse error"}")
        }
    }

    private fun toJsonArray(devices: List<ComputerDevice>): JSONArray {
        val array = JSONArray()
        devices.forEach { device ->
            val obj = JSONObject().apply {
                put("id", device.id)
                put("name", device.name)
                put("macAddress", device.macAddress)
                put("broadcastAddress", device.broadcastAddress)
                put("port", device.port)
                put("hostIp", device.hostIp)
                if (device.statusPort != null) {
                    put("statusPort", device.statusPort)
                }
                if (device.secureOnPassword.isNotBlank()) {
                    put("secureOnPassword", device.secureOnPassword)
                }
                put("remoteHost", device.remoteHost)
                put("remotePort", device.remotePort)
                if (device.remoteRelayUrl.isNotBlank()) {
                    put("remoteRelayUrl", device.remoteRelayUrl)
                }
                if (device.remoteRelayToken.isNotBlank()) {
                    put("remoteRelayToken", device.remoteRelayToken)
                }
                put("isDefault", device.isDefault)
                if (device.lastWokenAt != null) {
                    put("lastWokenAt", device.lastWokenAt)
                }
            }
            array.put(obj)
        }
        return array
    }
}
