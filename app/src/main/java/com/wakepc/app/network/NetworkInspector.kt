package com.wakepc.app.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.wakepc.app.model.NetworkInfo
import com.wakepc.app.wol.WolPacket
import java.net.Inet4Address
import java.net.NetworkInterface

object NetworkInspector {

    fun inspect(context: Context): NetworkInfo {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }

        val hasWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val hasEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        val hasCellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val hasVpn = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val isConnected = caps != null && (
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ||
                hasWifi || hasEthernet
            )

        val transportLabel = when {
            hasWifi && hasVpn -> "Wi-Fi + VPN"
            hasEthernet && hasVpn -> "Ethernet + VPN"
            hasWifi -> "Wi-Fi"
            hasEthernet -> "Ethernet"
            hasVpn && hasCellular -> "Cellular + VPN"
            hasCellular -> "Cellular"
            hasVpn -> "VPN"
            else -> "Offline"
        }

        val lanCandidate = findBestIpv4Interface()
        val isLocalLan = hasWifi || hasEthernet || (lanCandidate != null && !hasCellular)

        return NetworkInfo(
            isConnected = isConnected || lanCandidate != null,
            isLocalLan = isLocalLan,
            transportLabel = transportLabel,
            localIp = lanCandidate?.ip,
            subnetPrefixLength = lanCandidate?.prefixLength,
            broadcastAddress = lanCandidate?.broadcast,
            interfaceName = lanCandidate?.interfaceName
        )
    }

    private data class Ipv4InterfaceCandidate(
        val interfaceName: String,
        val ip: String,
        val prefixLength: Int,
        val broadcast: String?,
        val priority: Int
    )

    private fun findBestIpv4Interface(): Ipv4InterfaceCandidate? {
        val candidates = mutableListOf<Ipv4InterfaceCandidate>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return null
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                val name = iface.name.lowercase()
                val priority = when {
                    name.startsWith("wlan") || name.startsWith("wifi") -> 100
                    name.startsWith("eth") -> 90
                    name.startsWith("en") -> 80
                    name.startsWith("tun") || name.startsWith("wg") -> 50
                    name.startsWith("rmnet") || name.startsWith("ccmni") -> 10
                    else -> 40
                }
                for (ifaceAddr in iface.interfaceAddresses) {
                    val addr = ifaceAddr.address
                    if (addr !is Inet4Address || addr.isLoopbackAddress) continue
                    val ip = addr.hostAddress ?: continue
                    val prefix = ifaceAddr.networkPrefixLength.toInt().coerceIn(0, 32)
                    val broadcast = ifaceAddr.broadcast?.hostAddress
                        ?: WolPacket.computeIpv4Broadcast(ip, prefix)
                    val privateBonus = if (WolPacket.isPrivateIpv4(ip)) 20 else 0
                    candidates.add(
                        Ipv4InterfaceCandidate(
                            interfaceName = iface.name,
                            ip = ip,
                            prefixLength = prefix,
                            broadcast = broadcast,
                            priority = priority + privateBonus
                        )
                    )
                }
            }
        }
        return candidates.maxByOrNull { it.priority }
    }
}
