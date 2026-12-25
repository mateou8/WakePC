package com.wakepc.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun SetupGuideDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Wake-on-LAN Setup Guide",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Wake-on-LAN sends a special UDP Magic Packet over your Wi-Fi/LAN to power on a sleeping or shut-down PC.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                GuideStep(
                    step = "1",
                    title = "Find your computer's MAC address",
                    body = "On Windows, open Command Prompt or PowerShell and run:"
                )
                CodeChip("ipconfig /all")
                Text(
                    text = "Copy the Physical Address (e.g. AA-BB-CC-DD-EE-FF) of your Ethernet adapter (wired Ethernet is most reliable).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                GuideStep(
                    step = "2",
                    title = "Enable Wake-on-LAN in BIOS / UEFI",
                    body = "Restart your PC into BIOS/UEFI (usually Del, F2, or F10) and enable \"Wake on LAN\", \"Power On By PCI-E\", or \"Resume by PCI-E Device\". Disable ErP / Deep Sleep if present."
                )

                GuideStep(
                    step = "3",
                    title = "Enable Magic Packet in Windows",
                    body = "Open Device Manager → Network adapters → double-click your Ethernet adapter:\n" +
                        "• Power Management tab: check \"Allow this device to wake the computer\" and \"Only allow a magic packet to wake the computer\".\n" +
                        "• Advanced tab: enable \"Wake on Magic Packet\" and \"Shutdown Wake-On-Lan\"."
                )

                GuideStep(
                    step = "4",
                    title = "Tip for waking from Shut Down",
                    body = "If Wake-on-LAN works from Sleep but not Shut Down, turn off \"Fast Startup\" in Windows Control Panel → Power Options → Choose what the power buttons do."
                )

                GuideStep(
                    step = "5",
                    title = "Wake from anywhere (4G/5G or away Wi-Fi)",
                    body = "Open Edit PC → Wake From Anywhere and add a free DDNS hostname (e.g. DuckDNS) plus your forwarded UDP port. On your home router:\n" +
                        "• Reserve a static LAN IP (DHCP Reservation) for your PC.\n" +
                        "• Add a Static ARP binding for your PC's IP + MAC (or forward UDP port 9 to your subnet broadcast .255).\n" +
                        "• If your ISP uses CGNAT, use a router VPN (WireGuard/OpenVPN) or an always-on HTTPS Relay webhook (e.g. Raspberry Pi / Home Assistant)."
                )

                GuideStep(
                    step = "6",
                    title = "One-tap Widget & Quick Settings",
                    body = "Star your primary computer to wake it directly from your Android home screen widget or Quick Settings tile — automatically using LAN at home and Remote Wake when away!"
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Got it")
            }
        }
    )
}

@Composable
private fun GuideStep(step: String, title: String, body: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = step,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CodeChip(command: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = command,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
