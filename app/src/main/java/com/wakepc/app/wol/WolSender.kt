package com.wakepc.app.wol

import com.wakepc.app.model.ComputerDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

data class WakeResult(
    val success: Boolean,
    val targets: List<String> = emptyList(),
    val packetSizeBytes: Int = 0,
    val packetsSent: Int = 0,
    val errorMessage: String? = null
)

/**
 * Transmits Wake-on-LAN UDP Magic Packets across the local LAN or to a specific remote host/DDNS.
 */
object WolSender {

    private const val LIMITED_BROADCAST = "255.255.255.255"
    private const val BURST_COUNT = 3
    private const val BURST_DELAY_MS = 100L

    suspend fun wake(device: ComputerDevice): WakeResult = withContext(Dispatchers.IO) {
        val packetBytes = try {
            WolPacket.buildMagicPacket(device.macAddress, device.secureOnPassword)
        } catch (e: IllegalArgumentException) {
            return@withContext WakeResult(
                success = false,
                errorMessage = e.message ?: "Invalid MAC address"
            )
        }

        val port = device.port
        if (!WolPacket.isValidPort(port)) {
            return@withContext WakeResult(
                success = false,
                errorMessage = "Port must be between 1 and 65535"
            )
        }

        val targetAddresses = resolveTargetAddresses(device.broadcastAddress)
        if (targetAddresses.isEmpty()) {
            return@withContext WakeResult(
                success = false,
                errorMessage = "Could not resolve any target address. Check Wi-Fi or host name."
            )
        }

        val succeededTargets = linkedSetOf<String>()
        var totalPacketsSent = 0
        var lastError: String? = null

        try {
            DatagramSocket().use { socket ->
                socket.broadcast = true
                socket.soTimeout = 3000

                for (attempt in 1..BURST_COUNT) {
                    for (address in targetAddresses) {
                        try {
                            val datagram = DatagramPacket(packetBytes, packetBytes.size, address, port)
                            socket.send(datagram)
                            totalPacketsSent++
                            succeededTargets.add("${address.hostAddress}:$port")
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
            return@withContext WakeResult(
                success = false,
                errorMessage = "Failed to open UDP socket: ${e.message ?: e.javaClass.simpleName}"
            )
        }

        if (totalPacketsSent > 0) {
            WakeResult(
                success = true,
                targets = succeededTargets.toList(),
                packetSizeBytes = packetBytes.size,
                packetsSent = totalPacketsSent
            )
        } else {
            WakeResult(
                success = false,
                errorMessage = lastError ?: "Failed to send Magic Packet. Are you connected to Wi-Fi?"
            )
        }
    }

    private fun resolveTargetAddresses(broadcastAddress: String): List<InetAddress> {
        val trimmed = broadcastAddress.trim()
        val addresses = linkedMapOf<String, InetAddress>()

        val useAuto = trimmed.isEmpty() ||
            trimmed.equals("auto", ignoreCase = true) ||
            trimmed == LIMITED_BROADCAST

        if (useAuto) {
            // Send to every active subnet directed broadcast (e.g. 192.168.1.255) first,
            // because many Android Wi-Fi stacks & routers drop 255.255.255.255.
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
