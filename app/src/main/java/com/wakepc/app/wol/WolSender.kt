package com.wakepc.app.wol

import com.wakepc.app.model.ComputerDevice
import com.wakepc.app.model.NetworkInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.URL

data class WakeResult(
    val success: Boolean,
    val targets: List<String> = emptyList(),
    val packetSizeBytes: Int = 0,
    val packetsSent: Int = 0,
    val usedRemote: Boolean = false,
    val errorMessage: String? = null
)

enum class WakeRoute {
    LOCAL_ONLY,
    REMOTE_ONLY,
    BOTH
}

/**
 * Transmits Wake-on-LAN UDP Magic Packets over local Wi-Fi/LAN and/or remotely over the Internet
 * via DDNS/public IP UDP forwarding or an optional HTTPS relay webhook.
 */
object WolSender {

    private const val LIMITED_BROADCAST = "255.255.255.255"
    private const val BURST_COUNT = 3
    private const val BURST_DELAY_MS = 100L
    private const val RELAY_TIMEOUT_MS = 8000

    /**
     * Decides whether to send via local LAN, remote Internet, or both based on current [networkInfo]
     * and the [device]'s configured LAN IP and remote settings.
     */
    fun chooseRoute(device: ComputerDevice, networkInfo: NetworkInfo?): WakeRoute {
        val hasRemote = device.remoteHost.isNotBlank() || device.remoteRelayUrl.isNotBlank()
        if (networkInfo == null) {
            return if (hasRemote) WakeRoute.BOTH else WakeRoute.LOCAL_ONLY
        }
        if (!networkInfo.isLocalLan) {
            return if (hasRemote) WakeRoute.REMOTE_ONLY else WakeRoute.LOCAL_ONLY
        }
        if (!hasRemote) {
            return WakeRoute.LOCAL_ONLY
        }
        // We are on Wi-Fi/Ethernet AND the device has remote wake configured.
        // If we know the PC's LAN IP and our phone's LAN IP, check if we're on the same /24 subnet.
        val pcLanIp = device.hostIp.trim()
        val phoneIp = networkInfo.localIp?.trim()
        if (pcLanIp.isNotEmpty() && !phoneIp.isNullOrEmpty() &&
            WolPacket.isPrivateIpv4(pcLanIp) && WolPacket.isPrivateIpv4(phoneIp)
        ) {
            return if (isSameIpv4Slash24(pcLanIp, phoneIp)) {
                WakeRoute.LOCAL_ONLY
            } else {
                // On a different Wi-Fi network (work, café, friend's house) -> use remote wake!
                WakeRoute.REMOTE_ONLY
            }
        }
        return WakeRoute.BOTH
    }

    internal fun isSameIpv4Slash24(ipA: String, ipB: String): Boolean {
        val a = ipA.split(".")
        val b = ipB.split(".")
        if (a.size != 4 || b.size != 4) return false
        return a[0] == b[0] && a[1] == b[1] && a[2] == b[2]
    }

    suspend fun wake(device: ComputerDevice, networkInfo: NetworkInfo? = null): WakeResult =
        withContext(Dispatchers.IO) {
            val packetBytes = try {
                WolPacket.buildMagicPacket(device.macAddress, device.secureOnPassword)
            } catch (e: IllegalArgumentException) {
                return@withContext WakeResult(
                    success = false,
                    errorMessage = e.message ?: "Invalid MAC address"
                )
            }

            if (!WolPacket.isValidPort(device.port)) {
                return@withContext WakeResult(
                    success = false,
                    errorMessage = "Local UDP port must be between 1 and 65535"
                )
            }

            if (device.remoteHost.isNotBlank() && !WolPacket.isValidPort(device.remotePort)) {
                return@withContext WakeResult(
                    success = false,
                    errorMessage = "Remote UDP port must be between 1 and 65535"
                )
            }

            if (networkInfo != null && !networkInfo.isConnected) {
                return@withContext WakeResult(
                    success = false,
                    errorMessage = "No internet or Wi-Fi connection detected."
                )
            }

            val route = chooseRoute(device, networkInfo)
            val isOnCellularOnly = networkInfo != null && !networkInfo.isLocalLan

            if (isOnCellularOnly && !device.hasRemoteWake) {
                return@withContext WakeResult(
                    success = false,
                    errorMessage = "On ${networkInfo.transportLabel}: add a Remote Host (DDNS) or Relay URL in Edit PC to wake from anywhere."
                )
            }

            val succeededTargets = linkedSetOf<String>()
            var totalPacketsSent = 0
            var usedRemote = false
            var lastError: String? = null

            // 1. Local LAN UDP broadcast / configured broadcastAddress
            if (route == WakeRoute.LOCAL_ONLY || route == WakeRoute.BOTH) {
                val localTargets = resolveTargetAddresses(device.broadcastAddress)
                if (localTargets.isNotEmpty()) {
                    val localSend = sendUdpBurst(packetBytes, localTargets, device.port)
                    totalPacketsSent += localSend.packetsSent
                    succeededTargets.addAll(localSend.targets)
                    if (localSend.error != null) lastError = localSend.error
                } else if (route == WakeRoute.LOCAL_ONLY) {
                    lastError = "Could not resolve local target address. Check Wi-Fi or host name."
                }
            }

            // 2. Remote Internet Wake (DDNS / Public IP UDP + optional HTTPS Relay)
            if (route == WakeRoute.REMOTE_ONLY || route == WakeRoute.BOTH) {
                if (device.remoteHost.isNotBlank()) {
                    val remoteTargets = resolveHostAddresses(device.remoteHost)
                    if (remoteTargets.isNotEmpty()) {
                        val remoteSend = sendUdpBurst(packetBytes, remoteTargets, device.remotePort)
                        totalPacketsSent += remoteSend.packetsSent
                        if (remoteSend.packetsSent > 0) {
                            usedRemote = true
                            succeededTargets.add("${device.remoteHost.trim()}:${device.remotePort}")
                        }
                        if (remoteSend.error != null) lastError = remoteSend.error
                    } else {
                        lastError = "Could not resolve remote host '${device.remoteHost.trim()}'"
                    }
                }

                if (device.remoteRelayUrl.isNotBlank()) {
                    val relayResult = triggerRemoteRelay(device)
                    if (relayResult.first) {
                        usedRemote = true
                        totalPacketsSent++
                        succeededTargets.add(relayResult.second)
                    } else {
                        lastError = relayResult.second
                    }
                }
            }

            if (totalPacketsSent > 0) {
                WakeResult(
                    success = true,
                    targets = succeededTargets.toList(),
                    packetSizeBytes = packetBytes.size,
                    packetsSent = totalPacketsSent,
                    usedRemote = usedRemote
                )
            } else {
                WakeResult(
                    success = false,
                    errorMessage = lastError ?: "Failed to send Magic Packet. Check Wi-Fi or Remote settings."
                )
            }
        }

    private data class UdpSendResult(
        val packetsSent: Int,
        val targets: List<String>,
        val error: String?
    )

    private suspend fun sendUdpBurst(
        packetBytes: ByteArray,
        targets: List<InetAddress>,
        port: Int
    ): UdpSendResult {
        val succeeded = linkedSetOf<String>()
        var sent = 0
        var lastError: String? = null

        try {
            DatagramSocket().use { socket ->
                socket.broadcast = true
                socket.soTimeout = 3000

                for (attempt in 1..BURST_COUNT) {
                    for (address in targets) {
                        try {
                            val datagram = DatagramPacket(packetBytes, packetBytes.size, address, port)
                            socket.send(datagram)
                            sent++
                            succeeded.add("${address.hostAddress}:$port")
                        } catch (e: Exception) {
                            lastError = e.message ?: e.javaClass.simpleName
                        }
                    }
                    if (attempt < BURST_COUNT) {
                        delay(BURST_DELAY_MS)
                    }
                }
            }
        } catch (e: Exception) {
            lastError = "UDP socket error: ${e.message ?: e.javaClass.simpleName}"
        }

        return UdpSendResult(sent, succeeded.toList(), lastError)
    }

    private fun triggerRemoteRelay(device: ComputerDevice): Pair<Boolean, String> {
        val urlText = device.remoteRelayUrl.trim()
        return try {
            val url = URL(urlText)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = RELAY_TIMEOUT_MS
                readTimeout = RELAY_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                if (device.remoteRelayToken.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${device.remoteRelayToken.trim()}")
                }
            }
            val payload = JSONObject().apply {
                put("mac", device.macAddress)
                put("name", device.name)
                put("port", device.port)
                if (device.broadcastAddress.isNotBlank()) {
                    put("broadcast", device.broadcastAddress)
                }
            }.toString()

            conn.outputStream.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
            }

            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..299) {
                true to "Relay (${url.host})"
            } else {
                false to "Remote relay returned HTTP $code"
            }
        } catch (e: Exception) {
            false to "Remote relay failed: ${e.message ?: e.javaClass.simpleName}"
        }
    }

    private fun resolveHostAddresses(host: String): List<InetAddress> {
        val trimmed = host.trim()
        if (trimmed.isEmpty()) return emptyList()
        val addresses = linkedMapOf<String, InetAddress>()
        runCatching { InetAddress.getAllByName(trimmed) }.getOrNull()?.forEach { addr ->
            // Prefer IPv4 addresses for UDP Magic Packet forwarding
            if (addr is Inet4Address) {
                addr.hostAddress?.let { addresses[it] = addr }
            }
        }
        if (addresses.isEmpty()) {
            runCatching { InetAddress.getAllByName(trimmed) }.getOrNull()?.forEach { addr ->
                addr.hostAddress?.let { addresses[it] = addr }
            }
        }
        return addresses.values.toList()
    }

    private fun resolveTargetAddresses(broadcastAddress: String): List<InetAddress> {
        val trimmed = broadcastAddress.trim()
        val addresses = linkedMapOf<String, InetAddress>()

        val useAuto = trimmed.isEmpty() ||
            trimmed.equals("auto", ignoreCase = true) ||
            trimmed == LIMITED_BROADCAST

        if (useAuto) {
            collectActiveSubnetBroadcasts().forEach { addr ->
                addr.hostAddress?.let { addresses[it] = addr }
            }
            runCatching { InetAddress.getByName(LIMITED_BROADCAST) }.getOrNull()?.let { addr ->
                addr.hostAddress?.let { addresses.putIfAbsent(it, addr) }
            }
        } else {
            runCatching { InetAddress.getAllByName(trimmed) }.getOrNull()?.forEach { addr ->
                addr.hostAddress?.let { addresses[it] = addr }
            }
        }

        return addresses.values.toList()
    }

    private fun collectActiveSubnetBroadcasts(): List<InetAddress> {
        val result = mutableListOf<InetAddress>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return result
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                for (ifaceAddr in iface.interfaceAddresses) {
                    val addr = ifaceAddr.address
                    if (addr !is Inet4Address || addr.isLoopbackAddress) continue
                    val broadcast = ifaceAddr.broadcast
                    if (broadcast != null && !broadcast.isAnyLocalAddress) {
                        result.add(broadcast)
                    } else {
                        val computed = addr.hostAddress?.let {
                            WolPacket.computeIpv4Broadcast(it, ifaceAddr.networkPrefixLength.toInt())
                        }
                        if (computed != null) {
                            runCatching { InetAddress.getByName(computed) }.getOrNull()?.let {
                                result.add(it)
                            }
                        }
                    }
                }
            }
        }
        return result
    }
}
