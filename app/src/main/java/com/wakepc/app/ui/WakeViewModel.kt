package com.wakepc.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wakepc.app.data.DeviceJsonCodec
import com.wakepc.app.data.DeviceRepository
import com.wakepc.app.data.ImportParseResult
import com.wakepc.app.model.ComputerDevice
import com.wakepc.app.model.DeviceStatus
import com.wakepc.app.model.DiscoveredHost
import com.wakepc.app.model.NetworkInfo
import com.wakepc.app.network.HostStatusChecker
import com.wakepc.app.network.NetworkInspector
import com.wakepc.app.widget.WakeWidgetProvider
import com.wakepc.app.wol.WolPacket
import com.wakepc.app.wol.WolSender
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WakeUiState(
    val devices: List<ComputerDevice> = emptyList(),
    val statuses: Map<String, DeviceStatus> = emptyMap(),
    val sendingIds: Set<String> = emptySet(),
    val networkInfo: NetworkInfo = NetworkInfo(),
    val isRefreshingAll: Boolean = false,
    val isScanningLan: Boolean = false,
    val scanProgress: Float = 0f,
    val discoveredHosts: List<DiscoveredHost> = emptyList(),
    val snackbarMessage: String? = null
)

class WakeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DeviceRepository.getInstance(application)
    private val _uiState = MutableStateFlow(WakeUiState())
    val uiState: StateFlow<WakeUiState> = _uiState.asStateFlow()

    private val wakePollJobs = mutableMapOf<String, Job>()
    private var scanJob: Job? = null

    init {
        viewModelScope.launch {
            repository.devices.collect { list ->
                _uiState.update { it.copy(devices = list) }
            }
        }
        refreshNetworkAndStatuses()
    }

    fun refreshNetworkAndStatuses() {
        viewModelScope.launch {
            val info = NetworkInspector.inspect(getApplication())
            _uiState.update { it.copy(networkInfo = info, isRefreshingAll = true) }

            val devices = repository.getAll()
            val jobs = devices.mapNotNull { device ->
                val host = device.effectiveStatusHost() ?: return@mapNotNull null
                launch {
                    updateStatus(device.id, DeviceStatus.Checking)
                    val status = HostStatusChecker.checkHost(host, device.statusPort)
                    updateStatus(device.id, status)
                }
            }
            jobs.forEach { it.join() }
            _uiState.update { it.copy(isRefreshingAll = false) }
        }
    }

    fun checkSingleStatus(device: ComputerDevice) {
        val host = device.effectiveStatusHost() ?: return
        viewModelScope.launch {
            updateStatus(device.id, DeviceStatus.Checking)
            val status = HostStatusChecker.checkHost(host, device.statusPort)
            updateStatus(device.id, status)
        }
    }

    fun wakeDevice(device: ComputerDevice) {
        if (device.id in _uiState.value.sendingIds) return

        viewModelScope.launch {
            val info = NetworkInspector.inspect(getApplication())
            _uiState.update {
                it.copy(
                    networkInfo = info,
                    sendingIds = it.sendingIds + device.id
                )
            }

            val result = WolSender.wake(device, info)

            _uiState.update { it.copy(sendingIds = it.sendingIds - device.id) }

            if (result.success) {
                repository.markWoken(device.id)
                WakeWidgetProvider.updateAll(getApplication())
                val primaryTarget = result.targets.firstOrNull() ?: "broadcast"
                val extraCount = (result.targets.size - 1).coerceAtLeast(0)
                val targetSummary = if (extraCount > 0) "$primaryTarget (+$extraCount)" else primaryTarget
                val prefix = if (result.usedRemote) "Remote wake sent" else "Magic packet sent"
                showSnackbar("$prefix to ${device.name} via $targetSummary")

                val statusHost = device.effectiveStatusHost()
                if (statusHost != null && info.isLocalLan) {
                    startWakePolling(device, statusHost)
                }
            } else {
                showSnackbar(result.errorMessage ?: "Could not send Magic Packet")
            }
        }
    }

    private fun startWakePolling(device: ComputerDevice, host: String) {
        wakePollJobs[device.id]?.cancel()
        wakePollJobs[device.id] = viewModelScope.launch {
            val startTime = System.currentTimeMillis()
            val maxDurationMs = 35_000L
            while (System.currentTimeMillis() - startTime < maxDurationMs) {
                val elapsedSec = ((System.currentTimeMillis() - startTime) / 1000L).toInt()
                updateStatus(device.id, DeviceStatus.Waking(elapsedSeconds = elapsedSec))
                val check = HostStatusChecker.checkHost(host, device.statusPort)
                if (check is DeviceStatus.Online) {
                    updateStatus(device.id, check)
                    showSnackbar("${device.name} is now awake!")
                    return@launch
                }
                delay(2000L)
            }
            val finalStatus = HostStatusChecker.checkHost(host, device.statusPort)
            updateStatus(device.id, finalStatus)
        }
    }

    fun saveDevice(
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
    ) {
        val existing = existingId?.let { repository.getById(it) }
        val normalizedMac = WolPacket.normalizeMacAddress(macAddress)
        val device = ComputerDevice(
            id = existing?.id ?: java.util.UUID.randomUUID().toString(),
            name = name.trim(),
            macAddress = normalizedMac,
            broadcastAddress = broadcastAddress.trim(),
            port = port,
            hostIp = hostIp.trim(),
            statusPort = statusPort,
            secureOnPassword = secureOnPassword.trim().uppercase(),
            remoteHost = remoteHost.trim(),
            remotePort = remotePort,
            remoteRelayUrl = remoteRelayUrl.trim(),
            remoteRelayToken = remoteRelayToken.trim(),
            isDefault = isDefault,
            lastWokenAt = existing?.lastWokenAt
        )
        repository.save(device)
        WakeWidgetProvider.updateAll(getApplication())
        showSnackbar(if (existing == null) "Added ${device.name}" else "Updated ${device.name}")

        if (device.effectiveStatusHost() != null) {
            checkSingleStatus(device)
        } else {
            updateStatus(device.id, DeviceStatus.Unknown)
        }
    }

    fun deleteDevice(device: ComputerDevice) {
        wakePollJobs.remove(device.id)?.cancel()
        repository.delete(device.id)
        _uiState.update { it.copy(statuses = it.statuses - device.id) }
        WakeWidgetProvider.updateAll(getApplication())
        showSnackbar("Removed ${device.name}")
    }

    fun setDefaultDevice(device: ComputerDevice) {
        repository.setDefault(device.id)
        WakeWidgetProvider.updateAll(getApplication())
        showSnackbar("${device.name} set as default for Widget & Quick Tile")
    }

    fun buildExportJson(): String = repository.exportBackupJson()

    fun importSettingsJson(rawJson: String, replaceExisting: Boolean): String? {
        return when (val parsed = DeviceJsonCodec.decodeBackup(rawJson)) {
            is ImportParseResult.Error -> parsed.message
            is ImportParseResult.Success -> {
                val count = repository.importDevices(parsed.devices, replaceExisting)
                WakeWidgetProvider.updateAll(getApplication())
                val plural = if (count == 1) "computer" else "computers"
                val verb = if (replaceExisting) "Restored" else "Imported"
                showSnackbar("$verb $count $plural")
                refreshNetworkAndStatuses()
                null
            }
        }
    }

    fun showMessage(message: String) {
        showSnackbar(message)
    }

    fun startLanScan() {
        val info = NetworkInspector.inspect(getApplication())
        _uiState.update { it.copy(networkInfo = info) }
        val localIp = info.localIp
        if (localIp == null || !info.isLocalLan) {
            showSnackbar("Connect to Wi-Fi to scan your local network")
            return
        }

        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isScanningLan = true,
                    scanProgress = 0.02f,
                    discoveredHosts = emptyList()
                )
            }
            val hosts = HostStatusChecker.scanLocalSubnet(localIp) { progress ->
                _uiState.update { it.copy(scanProgress = progress) }
            }
            _uiState.update {
                it.copy(
                    isScanningLan = false,
                    scanProgress = 1f,
                    discoveredHosts = hosts
                )
            }
        }
    }

    fun stopLanScan() {
        scanJob?.cancel()
        _uiState.update { it.copy(isScanningLan = false) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    private fun updateStatus(deviceId: String, status: DeviceStatus) {
        _uiState.update { state ->
            state.copy(statuses = state.statuses + (deviceId to status))
        }
    }
}
