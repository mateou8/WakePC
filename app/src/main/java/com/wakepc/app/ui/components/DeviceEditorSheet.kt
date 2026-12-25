package com.wakepc.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wakepc.app.model.ComputerDevice
import com.wakepc.app.model.DiscoveredHost
import com.wakepc.app.model.NetworkInfo
import com.wakepc.app.wol.WolPacket

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DeviceEditorSheet(
    editingDevice: ComputerDevice?,
    networkInfo: NetworkInfo,
    isScanningLan: Boolean,
    scanProgress: Float,
    discoveredHosts: List<DiscoveredHost>,
    onStartLanScan: () -> Unit,
    onStopLanScan: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        name: String,
        macAddress: String,
        broadcastAddress: String,
        port: Int,
        hostIp: String,
        statusPort: Int?,
        secureOnPassword: String,
        remoteHost: String,
        remotePort: Int,
        remoteRelayUrl: String,
        remoteRelayToken: String,
        isDefault: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(editingDevice) { mutableStateOf(editingDevice?.name.orEmpty()) }
    var macInput by remember(editingDevice) { mutableStateOf(editingDevice?.macAddress.orEmpty()) }
    var broadcastAddress by remember(editingDevice) { mutableStateOf(editingDevice?.broadcastAddress.orEmpty()) }
    var portText by remember(editingDevice) {
        mutableStateOf((editingDevice?.port ?: ComputerDevice.DEFAULT_WOL_PORT).toString())
    }
    var hostIp by remember(editingDevice) { mutableStateOf(editingDevice?.hostIp.orEmpty()) }
    var statusPortText by remember(editingDevice) {
        mutableStateOf(editingDevice?.statusPort?.toString().orEmpty())
    }
    var secureOn by remember(editingDevice) { mutableStateOf(editingDevice?.secureOnPassword.orEmpty()) }
    var remoteHost by remember(editingDevice) { mutableStateOf(editingDevice?.remoteHost.orEmpty()) }
    var remotePortText by remember(editingDevice) {
        mutableStateOf((editingDevice?.remotePort ?: ComputerDevice.DEFAULT_WOL_PORT).toString())
    }
    var remoteRelayUrl by remember(editingDevice) { mutableStateOf(editingDevice?.remoteRelayUrl.orEmpty()) }
    var remoteRelayToken by remember(editingDevice) { mutableStateOf(editingDevice?.remoteRelayToken.orEmpty()) }
    var isDefault by remember(editingDevice) { mutableStateOf(editingDevice?.isDefault ?: false) }

    var showRemote by remember(editingDevice) {
        mutableStateOf(
            editingDevice != null && (
                editingDevice.remoteHost.isNotBlank() || editingDevice.remoteRelayUrl.isNotBlank()
                )
        )
    }
    var showAdvanced by remember(editingDevice) {
        mutableStateOf(
            editingDevice != null && (
                editingDevice.hostIp.isNotBlank() ||
                    editingDevice.statusPort != null ||
                    editingDevice.secureOnPassword.isNotBlank()
                )
        )
    }
    var showScanner by remember { mutableStateOf(false) }
    var attemptedSubmit by remember { mutableStateOf(false) }

    val nameValid = name.trim().isNotEmpty()
    val macValid = WolPacket.isValidMacAddress(macInput)
    val parsedPort = portText.trim().toIntOrNull()
    val portValid = parsedPort != null && WolPacket.isValidPort(parsedPort)
    val parsedRemotePort = remotePortText.trim().toIntOrNull()
    val remotePortValid = remoteHost.isBlank() || (parsedRemotePort != null && WolPacket.isValidPort(parsedRemotePort))
    val relayUrlTrimmed = remoteRelayUrl.trim()
    val relayUrlValid = relayUrlTrimmed.isEmpty() ||
        relayUrlTrimmed.startsWith("https://", ignoreCase = true) ||
        relayUrlTrimmed.startsWith("http://", ignoreCase = true)
    val parsedStatusPort = statusPortText.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
    val statusPortValid = statusPortText.isBlank() || (parsedStatusPort != null && WolPacket.isValidPort(parsedStatusPort))
    val secureOnValid = WolPacket.isValidSecureOnPassword(secureOn)

    val canSave = nameValid && macValid && portValid && remotePortValid && relayUrlValid && statusPortValid && secureOnValid

    ModalBottomSheet(
        onDismissRequest = {
            onStopLanScan()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (editingDevice == null) "Add Computer" else "Edit Computer",
                style = MaterialTheme.typography.headlineMedium
            )

            // Computer Name
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Computer Name") },
                placeholder = { Text("e.g. Gaming PC") },
                singleLine = true,
                isError = attemptedSubmit && !nameValid,
                supportingText = if (attemptedSubmit && !nameValid) {
                    { Text("Please enter a name for this computer") }
                } else null,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )

            if (editingDevice == null && name.isBlank()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Desktop PC", "Gaming PC", "Workstation", "Home Server").forEach { preset ->
                        FilterChip(
                            selected = false,
                            onClick = { name = preset },
                            label = { Text(preset) }
                        )
                    }
                }
            }

            // MAC Address
            OutlinedTextField(
                value = macInput,
                onValueChange = { raw ->
                    macInput = if (raw.length < macInput.length) {
                        raw.uppercase()
                    } else {
                        WolPacket.formatMacInput(raw)
                    }
                },
                label = { Text("MAC Address") },
                placeholder = { Text("AA:BB:CC:DD:EE:FF") },
                singleLine = true,
                isError = (attemptedSubmit || macInput.length >= 17) && !macValid,
                supportingText = {
                    val error = (attemptedSubmit || macInput.length >= 17) && !macValid
                    Text(
                        if (error) {
                            "Enter 12 hex characters (e.g. AA:BB:CC:DD:EE:FF)"
                        } else {
                            "Find on Windows with: ipconfig /all (Physical Address)"
                        }
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // LAN Discovery Helper (helps fill PC IP & hostname when awake)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = WakeIcons.Radar,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Find awake PC on Wi-Fi",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "Auto-fills IP & hostname for live status",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                showScanner = true
                                if (isScanningLan) onStopLanScan() else onStartLanScan()
                            }
                        ) {
                            Text(if (isScanningLan) "Stop" else "Scan")
                        }
                    }

                    AnimatedVisibility(visible = showScanner) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isScanningLan) {
                                LinearProgressIndicator(
                                    progress = { scanProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "Scanning subnet… ${(scanProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (discoveredHosts.isEmpty()) {
                                Text(
                                    text = "No awake devices found yet. Make sure Wi-Fi is connected and your PC is on.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            discoveredHosts.take(8).forEach { host ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            hostIp = host.ip
                                            showAdvanced = true
                                            if (name.isBlank() && !host.hostname.isNullOrBlank()) {
                                                name = host.hostname.substringBefore(".")
                                            }
                                            showScanner = false
                                            onStopLanScan()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = host.hostname ?: host.ip,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium
                                            )
                                            if (host.hostname != null) {
                                                Text(
                                                    text = host.ip,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${host.latencyMs} ms",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Broadcast / Target IP + Port
            OutlinedTextField(
                value = broadcastAddress,
                onValueChange = { broadcastAddress = it },
                label = { Text("Broadcast IP or Hostname (Optional)") },
                placeholder = { Text("Auto (${networkInfo.broadcastAddress ?: "255.255.255.255"})") },
                singleLine = true,
                supportingText = {
                    Text(
                        "Leave blank for automatic local Wi-Fi broadcast, or enter a custom IP / DDNS hostname for remote wake."
                    )
                },
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                modifier = Modifier.fillMaxWidth()
            )

            // Port selection
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = portText,
                    onValueChange = { input -> portText = input.filter { it.isDigit() }.take(5) },
                    label = { Text("UDP Port") },
                    singleLine = true,
                    isError = attemptedSubmit && !portValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = portText == "9",
                    onClick = { portText = "9" },
                    label = { Text("Port 9") }
                )
                FilterChip(
                    selected = portText == "7",
                    onClick = { portText = "7" },
                    label = { Text("Port 7") }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Expandable Wake From Anywhere (Remote Internet) section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showRemote = !showRemote }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Wake From Anywhere (Remote / Cellular)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Auto-switches when away from home Wi-Fi",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (showRemote) WakeIcons.ChevronUp else WakeIcons.ChevronDown,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = showRemote) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = remoteHost,
                        onValueChange = { remoteHost = it },
                        label = { Text("Remote DDNS Hostname or Public IP") },
                        placeholder = { Text("e.g. mypc.duckdns.org") },
                        singleLine = true,
                        supportingText = {
                            Text("Used automatically on 4G/5G or away Wi-Fi. Forward UDP port on your router.")
                        },
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = remotePortText,
                            onValueChange = { input -> remotePortText = input.filter { it.isDigit() }.take(5) },
                            label = { Text("Remote UDP Port") },
                            singleLine = true,
                            isError = attemptedSubmit && !remotePortValid,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = remotePortText == "9",
                            onClick = { remotePortText = "9" },
                            label = { Text("9") }
                        )
                        FilterChip(
                            selected = remotePortText == "40009",
                            onClick = { remotePortText = "40009" },
                            label = { Text("40009") }
                        )
                    }

                    OutlinedTextField(
                        value = remoteRelayUrl,
                        onValueChange = { remoteRelayUrl = it },
                        label = { Text("HTTPS Relay Webhook URL (Optional)") },
                        placeholder = { Text("https://wake.yourdomain.com/wake") },
                        singleLine = true,
                        isError = (attemptedSubmit || remoteRelayUrl.isNotBlank()) && !relayUrlValid,
                        supportingText = {
                            Text("Optional alternative for CGNAT ISPs (e.g. Home Assistant, Raspberry Pi, or Cloudflare Tunnel).")
                        },
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (remoteRelayUrl.isNotBlank()) {
                        OutlinedTextField(
                            value = remoteRelayToken,
                            onValueChange = { remoteRelayToken = it },
                            label = { Text("Relay Bearer Token (Optional)") },
                            placeholder = { Text("Sent as Authorization: Bearer <token>") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Expandable Advanced section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showAdvanced = !showAdvanced }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Status Check & Advanced Options",
                    style = MaterialTheme.typography.titleMedium
                )
                Icon(
                    imageVector = if (showAdvanced) WakeIcons.ChevronUp else WakeIcons.ChevronDown,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = showAdvanced) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = hostIp,
                        onValueChange = { hostIp = it },
                        label = { Text("PC IP Address / Hostname (for Awake status)") },
                        placeholder = { Text("e.g. 192.168.1.100") },
                        singleLine = true,
                        supportingText = {
                            Text("Optional. Shows live Online/Offline indicator and notifies when PC finishes booting.")
                        },
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = statusPortText,
                        onValueChange = { input -> statusPortText = input.filter { it.isDigit() }.take(5) },
                        label = { Text("Custom Status TCP Port (Optional)") },
                        placeholder = { Text("Auto (Ping + SMB/RDP/SSH)") },
                        singleLine = true,
                        isError = attemptedSubmit && !statusPortValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = secureOn,
                        onValueChange = { secureOn = it.uppercase() },
                        label = { Text("SecureON Password (Optional)") },
                        placeholder = { Text("4 or 6 hex bytes, e.g. 11:22:33:44:55:66") },
                        singleLine = true,
                        isError = (attemptedSubmit || secureOn.isNotBlank()) && !secureOnValid,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            autoCorrectEnabled = false
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Default toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Default computer",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Used by the Home Screen Widget & Quick Settings tile",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = isDefault,
                    onCheckedChange = { isDefault = it }
                )
            }

            // Action Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onStopLanScan()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        attemptedSubmit = true
                        if (canSave) {
                            onStopLanScan()
                            onSave(
                                editingDevice?.id,
                                name,
                                macInput,
                                broadcastAddress,
                                parsedPort,
                                hostIp,
                                parsedStatusPort,
                                secureOn,
                                remoteHost,
                                parsedRemotePort ?: ComputerDevice.DEFAULT_WOL_PORT,
                                remoteRelayUrl,
                                remoteRelayToken,
                                isDefault
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (editingDevice == null) "Save PC" else "Update PC")
                }
            }

            Spacer(Modifier.height(4.dp))
        }
    }
}
