package com.wakepc.app.network

import com.wakepc.app.model.DeviceStatus
import com.wakepc.app.model.DiscoveredHost
import com.wakepc.app.wol.WolPacket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.ConnectException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Checks whether a target computer is currently awake/reachable and can scan the local /24 subnet
 * to help users find their PC's IP address and hostname.
 */
object HostStatusChecker {

    private val COMMON_PC_PORTS = listOf(445, 135, 3389, 22, 80, 5357)
    private const val PROBE_TIMEOUT_MS = 950

    suspend fun checkHost(host: String, customPort: Int? = null): DeviceStatus = withContext(Dispatchers.IO) {
        val address = runCatching { InetAddress.getByName(host.trim()) }.getOrNull()
            ?: return@withContext DeviceStatus.Offline

        val hostIp = address.hostAddress ?: host
        val isLan = address is Inet4Address && WolPacket.isPrivateIpv4(hostIp)

        // 1. If the user configured a specific TCP port, check it first
        if (customPort != null && WolPacket.isValidPort(customPort)) {
            val result = probeTcpPort(address, customPort, timeoutMs = 1200, treatRefusedAsAlive = isLan)
            if (result != null) {
                return@withContext DeviceStatus.Online(
                    latencyMs = result.latencyMs,
                    detail = if (result.open) "Port $customPort open" else "Host responded"
                )
            }
        }

        // 2. Run ICMP/echo reachability + common desktop ports concurrently
        val probes = coroutineScope {
            val icmpDeferred = async {
                val start = System.currentTimeMillis()
                val reachable = runCatching { address.isReachable(PROBE_TIMEOUT_MS) }.getOrDefault(false)
                if (reachable) {
                    ProbeResult(open = true, latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1), label = "Ping")
                } else {
                    null
                }
            }
            val tcpDeferreds = COMMON_PC_PORTS.map { port ->
                async {
                    probeTcpPort(address, port, timeoutMs = PROBE_TIMEOUT_MS, treatRefusedAsAlive = isLan)
                }
            }
            (listOf(icmpDeferred) + tcpDeferreds).awaitAll().filterNotNull()
        }

        val best = probes.minByOrNull { it.latencyMs }
        if (best != null) {
            DeviceStatus.Online(latencyMs = best.latencyMs, detail = best.label)
        } else {
            DeviceStatus.Offline
        }
    }

    /**
     * Scans the local /24 subnet around [localIp] to discover awake hosts.
     */
    suspend fun scanLocalSubnet(
        localIp: String,
        onProgress: (Float) -> Unit = {}
    ): List<DiscoveredHost> = withContext(Dispatchers.IO) {
        val parts = localIp.split(".")
        if (parts.size != 4) return@withContext emptyList()
        val prefix = "${parts[0]}.${parts[1]}.${parts[2]}"
        val selfLastOctet = parts[3].toIntOrNull()
        val candidates = (1..254).filter { it != selfLastOctet }
        val semaphore = Semaphore(48)
        var completed = 0
        val lock = Any()

        val found = coroutineScope {
            candidates.map { octet ->
                async {
                    semaphore.withPermit {
                        val ip = "$prefix.$octet"
                        val discovered = quickProbeForScan(ip)
                        val progress = synchronized(lock) {
                            completed++
                            completed.toFloat() / candidates.size
                        }
                        if (completed % 8 == 0 || completed == candidates.size) {
                            onProgress(progress)
                        }
                        discovered
                    }
                }
            }.awaitAll().filterNotNull()
        }

        found.sortedBy { it.ip.substringAfterLast('.').toIntOrNull() ?: 999 }
    }

    private fun quickProbeForScan(ip: String): DiscoveredHost? {
        val address = runCatching { InetAddress.getByName(ip) }.getOrNull() ?: return null
        val start = System.currentTimeMillis()

        // Try ICMP/echo first (fast on LAN)
        val icmpOk = runCatching { address.isReachable(280) }.getOrDefault(false)
        val alive = if (icmpOk) {
            true
        } else {
            // Fall back to a fast TCP connect probe on SMB (445) / SSH (22) where even RST means awake
            probeTcpPort(address, 445, timeoutMs = 250, treatRefusedAsAlive = true) != null ||
                probeTcpPort(address, 22, timeoutMs = 200, treatRefusedAsAlive = true) != null
        }

        if (!alive) return null

        val latency = (System.currentTimeMillis() - start).coerceAtLeast(1)
        val rawHost = runCatching { address.canonicalHostName }.getOrNull()
        val hostname = rawHost?.takeIf { it.isNotBlank() && it != ip }
        return DiscoveredHost(ip = ip, hostname = hostname, latencyMs = latency)
    }

    private data class ProbeResult(
        val open: Boolean,
        val latencyMs: Long,
        val label: String
    )

    private fun probeTcpPort(
        address: InetAddress,
        port: Int,
        timeoutMs: Int,
        treatRefusedAsAlive: Boolean
    ): ProbeResult? {
        val start = System.currentTimeMillis()
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(address, port), timeoutMs)
                ProbeResult(
                    open = true,
                    latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1),
                    label = "TCP :$port"
                )
            }
        } catch (e: ConnectException) {
            // On a local LAN, an active TCP RST ("Connection refused") proves the PC's OS network stack is awake.
            if (treatRefusedAsAlive && e.message?.contains("ECONNREFUSED", ignoreCase = true) == true ||
                (treatRefusedAsAlive && e.message?.contains("refused", ignoreCase = true) == true)
            ) {
                ProbeResult(
                    open = false,
                    latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1),
                    label = "LAN response"
                )
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
