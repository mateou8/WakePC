package com.wakepc.app.tile

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import com.wakepc.app.MainActivity
import com.wakepc.app.data.DeviceRepository
import com.wakepc.app.network.NetworkInspector
import com.wakepc.app.widget.WakeWidgetProvider
import com.wakepc.app.wol.WolSender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class WakeTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val repo = DeviceRepository.getInstance(applicationContext)
        val device = repo.getDefaultDevice()

        if (device == null) {
            openMainApp()
            return
        }

        val tile = qsTile
        if (tile != null) {
            tile.state = Tile.STATE_ACTIVE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = "Waking ${device.name}…"
            }
            tile.updateTile()
        }

        scope.launch {
            val netInfo = NetworkInspector.inspect(applicationContext)
            val result = WolSender.wake(device, netInfo)
            if (result.success) {
                repo.markWoken(device.id)
                val via = if (result.usedRemote) "Sent remotely via Tile" else "Sent via Quick Tile"
                WakeWidgetProvider.updateAll(applicationContext, statusOverride = via)
                showToast("Wake packet sent to ${device.name}")
                if (tile != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = if (result.usedRemote) "Sent remotely!" else "Sent!"
                    tile.updateTile()
                }
            } else {
                showToast(result.errorMessage ?: "Failed to wake ${device.name}")
            }
            delay(1800)
            refreshTile()
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val device = DeviceRepository.getInstance(applicationContext).getDefaultDevice()
        tile.label = "Wake PC"
        tile.state = Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = device?.name ?: "Add a PC"
        }
        tile.updateTile()
    }

    @Suppress("DEPRECATION")
    private fun openMainApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                200,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            startActivityAndCollapse(intent)
        }
    }

    private fun showToast(text: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(applicationContext, text, Toast.LENGTH_SHORT).show()
        }
    }
}
