package com.wakepc.app.data

import com.wakepc.app.model.ComputerDevice
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure JSON serialization codec for [ComputerDevice] lists.
 */
object DeviceJsonCodec {

    fun encode(devices: List<ComputerDevice>): String {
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
                put("secureOnPassword", device.secureOnPassword)
                put("remoteHost", device.remoteHost)
                put("remotePort", device.remotePort)
                put("remoteRelayUrl", device.remoteRelayUrl)
                put("remoteRelayToken", device.remoteRelayToken)
                put("isDefault", device.isDefault)
                if (device.lastWokenAt != null) {
                    put("lastWokenAt", device.lastWokenAt)
                }
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun decode(rawJson: String?): List<ComputerDevice> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(rawJson)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val mac = obj.optString("macAddress").takeIf { it.isNotBlank() } ?: continue
                    add(
                        ComputerDevice(
                            id = id,
                            name = name,
                            macAddress = mac,
                            broadcastAddress = obj.optString("broadcastAddress", ""),
                            port = obj.optInt("port", ComputerDevice.DEFAULT_WOL_PORT),
                            hostIp = obj.optString("hostIp", ""),
                            statusPort = if (obj.has("statusPort") && !obj.isNull("statusPort")) {
                                obj.optInt("statusPort")
                            } else {
                                null
                            },
                            secureOnPassword = obj.optString("secureOnPassword", ""),
                            remoteHost = obj.optString("remoteHost", ""),
                            remotePort = obj.optInt("remotePort", ComputerDevice.DEFAULT_WOL_PORT),
                            remoteRelayUrl = obj.optString("remoteRelayUrl", ""),
                            remoteRelayToken = obj.optString("remoteRelayToken", ""),
                            isDefault = obj.optBoolean("isDefault", false),
                            lastWokenAt = if (obj.has("lastWokenAt") && !obj.isNull("lastWokenAt")) {
                                obj.optLong("lastWokenAt")
                            } else {
                                null
                            }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
