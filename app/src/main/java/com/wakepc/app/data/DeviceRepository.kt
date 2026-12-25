package com.wakepc.app.data

import android.content.Context
import com.wakepc.app.model.ComputerDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persists saved computers in SharedPreferences as JSON so the Main UI, Home Screen Widget,
 * and Quick Settings Tile all share the same source of truth.
 */
class DeviceRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _devices = MutableStateFlow(loadFromPrefs())
    val devices: StateFlow<List<ComputerDevice>> = _devices.asStateFlow()

    fun getAll(): List<ComputerDevice> = loadFromPrefs()

    fun getDefaultDevice(): ComputerDevice? {
        val current = loadFromPrefs()
        return current.firstOrNull { it.isDefault } ?: current.firstOrNull()
    }

    fun getById(id: String): ComputerDevice? = loadFromPrefs().firstOrNull { it.id == id }

    fun save(device: ComputerDevice) {
        val current = loadFromPrefs().toMutableList()
        val existingIndex = current.indexOfFirst { it.id == device.id }
        val shouldBeDefault = device.isDefault || (current.isEmpty())

        val normalizedList = if (shouldBeDefault) {
            current.map { it.copy(isDefault = false) }.toMutableList()
        } else {
            current
        }

        val updatedDevice = device.copy(isDefault = shouldBeDefault)
        if (existingIndex >= 0) {
            normalizedList[existingIndex] = updatedDevice
        } else {
            normalizedList.add(updatedDevice)
        }

        persist(ensureOneDefault(normalizedList))
    }

    fun delete(id: String) {
        val updated = loadFromPrefs().filterNot { it.id == id }
        persist(ensureOneDefault(updated))
    }

    fun setDefault(id: String) {
        val updated = loadFromPrefs().map { it.copy(isDefault = it.id == id) }
        persist(ensureOneDefault(updated))
    }

    fun markWoken(id: String, timestampMillis: Long = System.currentTimeMillis()) {
        val updated = loadFromPrefs().map {
            if (it.id == id) it.copy(lastWokenAt = timestampMillis) else it
        }
        persist(updated)
    }

    fun exportBackupJson(): String {
        return DeviceJsonCodec.encodeBackup(loadFromPrefs())
    }

    /**
     * Imports a list of validated computers. When [replaceExisting] is false, existing entries
     * matching by ID or normalized MAC address are updated in place while new ones are appended.
     */
    fun importDevices(imported: List<ComputerDevice>, replaceExisting: Boolean): Int {
        if (imported.isEmpty()) return 0

        val merged = if (replaceExisting) {
            imported
        } else {
            val current = loadFromPrefs().toMutableList()
            val incomingHasDefault = imported.any { it.isDefault }
            if (incomingHasDefault) {
                for (idx in current.indices) {
                    current[idx] = current[idx].copy(isDefault = false)
                }
            }
            for (device in imported) {
                val matchIndex = current.indexOfFirst {
                    it.id == device.id || it.macAddress.equals(device.macAddress, ignoreCase = true)
                }
                if (matchIndex >= 0) {
                    val existing = current[matchIndex]
                    current[matchIndex] = device.copy(
                        id = existing.id,
                        lastWokenAt = device.lastWokenAt ?: existing.lastWokenAt
                    )
                } else {
                    current.add(device)
                }
            }
            current
        }

        // Guarantee at most one default device
        var seenDefault = false
        val singleDefault = merged.map { device ->
            if (device.isDefault && !seenDefault) {
                seenDefault = true
                device
            } else {
                device.copy(isDefault = false)
            }
        }

        persist(ensureOneDefault(singleDefault))
        return imported.size
    }

    fun refresh() {
        _devices.value = loadFromPrefs()
    }

    private fun ensureOneDefault(list: List<ComputerDevice>): List<ComputerDevice> {
        if (list.isEmpty()) return list
        return if (list.none { it.isDefault }) {
            list.mapIndexed { index, device -> device.copy(isDefault = index == 0) }
        } else {
            list
        }
    }

    private fun loadFromPrefs(): List<ComputerDevice> {
        val decoded = DeviceJsonCodec.decode(prefs.getString(KEY_DEVICES_JSON, null))
        return decoded.sortedWith(compareByDescending<ComputerDevice> { it.isDefault }.thenBy { it.name.lowercase() })
    }

    private fun persist(list: List<ComputerDevice>) {
        val sorted = list.sortedWith(compareByDescending<ComputerDevice> { it.isDefault }.thenBy { it.name.lowercase() })
        prefs.edit().putString(KEY_DEVICES_JSON, DeviceJsonCodec.encode(sorted)).apply()
        _devices.value = sorted
    }

    companion object {
        private const val PREFS_NAME = "wakepc_devices"
        private const val KEY_DEVICES_JSON = "devices_json_v1"

        @Volatile
        private var instance: DeviceRepository? = null

        fun getInstance(context: Context): DeviceRepository {
            return instance ?: synchronized(this) {
                instance ?: DeviceRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
