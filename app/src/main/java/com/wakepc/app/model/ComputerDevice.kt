package com.wakepc.app.model

import java.util.UUID

data class ComputerDevice(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val macAddress: String,
    /** Empty string means automatic subnet broadcast + 255.255.255.255 */
    val broadcastAddress: String = "",
    val port: Int = DEFAULT_WOL_PORT,
    /** Optional unicast IP or hostname used to check whether the computer is awake */
    val hostIp: String = "",
    /** Optional custom TCP port for reachability checks */
    val statusPort: Int? = null,
    /** Optional 4-byte (8 hex) or 6-byte (12 hex) SecureON password */
    val secureOnPassword: String = "",
    val isDefault: Boolean = false,
    val lastWokenAt: Long? = null
) {
    companion object {
        const val DEFAULT_WOL_PORT = 9
    }

    /**
     * Returns the host to probe for online status: explicit [hostIp] if set,
     * otherwise [broadcastAddress] if it looks like a unicast IP or hostname.
     */
    fun effectiveStatusHost(): String? {
        val explicit = hostIp.trim()
        if (explicit.isNotEmpty()) return explicit
        val target = broadcastAddress.trim()
        if (target.isEmpty() || target.equals("auto", ignoreCase = true)) return null
        if (target == "255.255.255.255" || target.endsWith(".255")) return null
        return target
    }
}

sealed interface DeviceStatus {
    data object Unknown : DeviceStatus
    data object Checking : DeviceStatus
    data class Online(val latencyMs: Long? = null, val detail: String = "Reachable") : DeviceStatus
    data object Offline : DeviceStatus
    data class Waking(val elapsedSeconds: Int = 0) : DeviceStatus
}

data class DiscoveredHost(
    val ip: String,
    val hostname: String?,
    val latencyMs: Long
)

data class NetworkInfo(
    val isConnected: Boolean = false,
    val isLocalLan: Boolean = false,
    val transportLabel: String = "Offline",
    val localIp: String? = null,
    val subnetPrefixLength: Int? = null,
    val broadcastAddress: String? = null,
    val interfaceName: String? = null
)
