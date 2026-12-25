package com.wakepc.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wakepc.app.model.ComputerDevice
import com.wakepc.app.model.DeviceStatus
import com.wakepc.app.model.NetworkInfo
import com.wakepc.app.ui.WakeUiState
import com.wakepc.app.ui.components.DeviceEditorSheet
import com.wakepc.app.ui.components.ImportExportDialog
import com.wakepc.app.ui.components.SetupGuideDialog
import com.wakepc.app.ui.components.WakeIcons

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WakeHomeScreen(
    uiState: WakeUiState,
    onRefresh: () -> Unit,
    onWakeDevice: (ComputerDevice) -> Unit,
    onCheckStatus: (ComputerDevice) -> Unit,
    onSaveDevice: (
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
    ) -> Unit,
    onDeleteDevice: (ComputerDevice) -> Unit,
    onSetDefaultDevice: (ComputerDevice) -> Unit,
    onStartLanScan: () -> Unit,
    onStopLanScan: () -> Unit,
    onBuildExportJson: () -> String,
    onImportSettingsJson: (rawJson: String, replaceExisting: Boolean) -> String?,
    onShowMessage: (String) -> Unit,
    onConsumeSnackbar: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingDevice by remember { mutableStateOf<ComputerDevice?>(null) }
    var pendingDeleteDevice by remember { mutableStateOf<ComputerDevice?>(null) }
    var showGuideDialog by remember { mutableStateOf(false) }
    var showImportExportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onConsumeSnackbar()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = WakeIcons.Power,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "WakePC",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Wake-on-LAN Controller",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        if (uiState.isRefreshingAll) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = WakeIcons.Refresh,
                                contentDescription = "Refresh network and status"
                            )
                        }
                    }
                    IconButton(onClick = { showImportExportDialog = true }) {
                        Icon(
                            imageVector = WakeIcons.ImportExport,
                            contentDescription = "Import or export settings"
                        )
                    }
                    IconButton(onClick = { showGuideDialog = true }) {
                        Icon(
                            imageVector = WakeIcons.Help,
                            contentDescription = "Wake-on-LAN setup guide"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingDevice = null
                    showEditorSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = {
                    Icon(
                        imageVector = WakeIcons.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                text = { Text("Add PC") }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "network_banner") {
                NetworkStatusCard(
                    info = uiState.networkInfo,
                    hasAnyRemoteDevice = uiState.devices.any { it.hasRemoteWake },
                    onRefresh = onRefresh
                )
            }

            if (uiState.devices.isEmpty()) {
                item(key = "empty_state") {
                    EmptyDevicesCard(
                        onAddClick = {
                            editingDevice = null
                            showEditorSheet = true
                        },
                        onImportClick = { showImportExportDialog = true },
                        onGuideClick = { showGuideDialog = true }
                    )
                }
            } else {
                items(
                    items = uiState.devices,
                    key = { it.id }
                ) { device ->
                    val status = uiState.statuses[device.id] ?: DeviceStatus.Unknown
                    val isSending = device.id in uiState.sendingIds
                    ComputerDeviceCard(
                        device = device,
                        status = status,
                        isSending = isSending,
                        detectedBroadcast = uiState.networkInfo.broadcastAddress,
                        onWake = { onWakeDevice(device) },
                        onCheckStatus = { onCheckStatus(device) },
                        onSetDefault = { onSetDefaultDevice(device) },
                        onEdit = {
                            editingDevice = device
                            showEditorSheet = true
                        },
                        onDelete = { pendingDeleteDevice = device }
                    )
                }
            }
        }
    }

    if (showEditorSheet) {
        DeviceEditorSheet(
            editingDevice = editingDevice,
            networkInfo = uiState.networkInfo,
            isScanningLan = uiState.isScanningLan,
            scanProgress = uiState.scanProgress,
            discoveredHosts = uiState.discoveredHosts,
            onStartLanScan = onStartLanScan,
            onStopLanScan = onStopLanScan,
            onDismiss = { showEditorSheet = false },
            onSave = { id, name, mac, broadcast, port, hostIp, statusPort, secureOn, remoteHost, remotePort, remoteRelayUrl, remoteRelayToken, isDefault ->
                onSaveDevice(
                    id,
                    name,
                    mac,
                    broadcast,
                    port,
                    hostIp,
                    statusPort,
                    secureOn,
                    remoteHost,
                    remotePort,
                    remoteRelayUrl,
                    remoteRelayToken,
                    isDefault
                )
                showEditorSheet = false
            }
        )
    }

    if (showGuideDialog) {
        SetupGuideDialog(onDismiss = { showGuideDialog = false })
    }

    if (showImportExportDialog) {
        ImportExportDialog(
            deviceCount = uiState.devices.size,
            onBuildExportJson = onBuildExportJson,
            onImportJson = onImportSettingsJson,
            onShowMessage = onShowMessage,
            onDismiss = { showImportExportDialog = false }
        )
    }

    pendingDeleteDevice?.let { device ->
        AlertDialog(
            onDismissRequest = { pendingDeleteDevice = null },
            title = { Text("Remove ${device.name}?") },
            text = {
                Text("This removes ${device.macAddress} from your saved computers list.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDevice(device)
                        pendingDeleteDevice = null
                    }
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDevice = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun NetworkStatusCard(
    info: NetworkInfo,
    hasAnyRemoteDevice: Boolean,
    onRefresh: () -> Unit
) {
    val isGoodLan = info.isConnected && info.isLocalLan
    val isRemoteReady = info.isConnected && !info.isLocalLan && hasAnyRemoteDevice
    val accentColor = when {
        isGoodLan || isRemoteReady -> MaterialTheme.colorScheme.secondary
        info.isConnected -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = accentColor.copy(alpha = 0.14f),
                shape = CircleShape,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (info.isConnected) WakeIcons.Wifi else WakeIcons.WifiOff,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = info.transportLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (info.localIp != null) {
                        Text(
                            text = "• ${info.localIp}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = when {
                        isGoodLan && info.broadcastAddress != null ->
                            "Auto broadcast: ${info.broadcastAddress}"
                        isRemoteReady ->
                            "Remote Wake ready — using DDNS / Relay over ${info.transportLabel}"
                        info.isConnected && !info.isLocalLan ->
                            "On ${info.transportLabel} — add a Remote Host in Edit PC to wake from anywhere"
                        else ->
                            "No network detected. Connect to Wi-Fi or mobile data."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TextButton(onClick = onRefresh) {
                Text("Check")
            }
        }
    }
}

@Composable
private fun EmptyDevicesCard(
    onAddClick: () -> Unit,
    onImportClick: () -> Unit,
    onGuideClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(76.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = WakeIcons.Power,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Text(
                text = "Wake your PC with one tap",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Add your computer's MAC address to send Wake-on-LAN Magic Packets over Wi-Fi, from a home screen widget, or Quick Settings.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = onAddClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Icon(
                    imageVector = WakeIcons.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Add Your First Computer")
            }

            OutlinedButton(
                onClick = onImportClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = WakeIcons.Download,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Import Settings (.json)")
            }

            OutlinedButton(
                onClick = onGuideClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = WakeIcons.Help,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("How to Enable Wake-on-LAN")
            }
        }
    }
}

@Composable
private fun ComputerDeviceCard(
    device: ComputerDevice,
    status: DeviceStatus,
    isSending: Boolean,
    detectedBroadcast: String?,
    onWake: () -> Unit,
    onCheckStatus: () -> Unit,
    onSetDefault: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val isPulsing = isSending || status is DeviceStatus.Waking

    val infiniteTransition = rememberInfiniteTransition(label = "wake_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isPulsing) 1.07f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val statusDotColor by animateColorAsState(
        targetValue = when (status) {
            is DeviceStatus.Online -> MaterialTheme.colorScheme.secondary
            is DeviceStatus.Waking -> MaterialTheme.colorScheme.tertiary
            is DeviceStatus.Checking -> MaterialTheme.colorScheme.primary
            is DeviceStatus.Offline -> MaterialTheme.colorScheme.outline
            is DeviceStatus.Unknown -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        },
        label = "status_color"
    )

    val statusLabel = when (status) {
        is DeviceStatus.Online -> {
            val ms = status.latencyMs?.let { " • ${it}ms" }.orEmpty()
            "Awake$ms"
        }
        is DeviceStatus.Waking -> "Waking… ${status.elapsedSeconds}s"
        is DeviceStatus.Checking -> "Checking…"
        is DeviceStatus.Offline -> "Asleep / Offline"
        is DeviceStatus.Unknown -> "Ready"
    }

    val targetDisplay = buildString {
        if (device.broadcastAddress.isBlank()) {
            append("Auto (${detectedBroadcast ?: "255.255.255.255"})")
        } else {
            append(device.broadcastAddress)
        }
        append(":${device.port}")
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        border = BorderStroke(
            width = if (device.isDefault) 1.5.dp else 1.dp,
            color = if (device.isDefault) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top row: PC Info + Prominent Wake Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Status pill & default badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = statusDotColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(statusDotColor)
                                )
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (status is DeviceStatus.Offline || status is DeviceStatus.Unknown) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        statusDotColor
                                    }
                                )
                            }
                        }

                        if (device.isDefault) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Text(
                                    text = "Default",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        if (device.hasRemoteWake) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Text(
                                    text = "Anywhere",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    Text(
                        text = device.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = device.macAddress,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = buildString {
                            append(targetDisplay)
                            device.remoteHost.takeIf { it.isNotBlank() }?.let {
                                append("  •  Remote $it:${device.remotePort}")
                            }
                            if (device.remoteHost.isBlank() && device.remoteRelayUrl.isNotBlank()) {
                                append("  •  HTTPS Relay")
                            }
                            device.hostIp.takeIf { it.isNotBlank() }?.let {
                                append("  •  IP $it")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    device.lastWokenAt?.let { ts ->
                        Text(
                            text = "Last wake sent ${formatRelativeTime(ts)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }

                // Big tactile Wake button
                val buttonBg = when {
                    status is DeviceStatus.Online -> MaterialTheme.colorScheme.secondaryContainer
                    isPulsing -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.primary
                }
                val buttonFg = when {
                    status is DeviceStatus.Online -> MaterialTheme.colorScheme.onSecondaryContainer
                    isPulsing -> MaterialTheme.colorScheme.onTertiary
                    else -> MaterialTheme.colorScheme.onPrimary
                }

                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onWake()
                    },
                    enabled = !isSending,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = buttonBg,
                        contentColor = buttonFg,
                        disabledContainerColor = buttonBg.copy(alpha = 0.7f),
                        disabledContentColor = buttonFg
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier.scale(pulseScale)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isSending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.4.dp,
                                color = buttonFg
                            )
                        } else {
                            Icon(
                                imageVector = WakeIcons.Power,
                                contentDescription = "Wake ${device.name}",
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = when {
                                isSending -> "Sending"
                                status is DeviceStatus.Waking -> "Waking"
                                status is DeviceStatus.Online -> "Wake"
                                else -> "Wake"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Bottom action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onSetDefault) {
                        Icon(
                            imageVector = if (device.isDefault) WakeIcons.StarFilled else WakeIcons.StarOutline,
                            contentDescription = "Set as default PC",
                            tint = if (device.isDefault) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (device.effectiveStatusHost() != null) {
                        IconButton(onClick = onCheckStatus) {
                            Icon(
                                imageVector = WakeIcons.Refresh,
                                contentDescription = "Check status",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = WakeIcons.Edit,
                            contentDescription = "Edit computer",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = WakeIcons.Delete,
                            contentDescription = "Delete computer",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatRelativeTime(timestampMillis: Long): String {
    val diffSeconds = ((System.currentTimeMillis() - timestampMillis) / 1000L).coerceAtLeast(0L)
    return when {
        diffSeconds < 10 -> "just now"
        diffSeconds < 60 -> "${diffSeconds}s ago"
        diffSeconds < 3600 -> "${diffSeconds / 60}m ago"
        diffSeconds < 86_400 -> "${diffSeconds / 3600}h ago"
        else -> "${diffSeconds / 86_400}d ago"
    }
}
