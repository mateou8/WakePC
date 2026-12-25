package com.wakepc.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews
import android.widget.Toast
import com.wakepc.app.MainActivity
import com.wakepc.app.R
import com.wakepc.app.data.DeviceRepository
import com.wakepc.app.network.NetworkInspector
import com.wakepc.app.wol.WolSender
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WakeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val defaultDevice = DeviceRepository.getInstance(context).getDefaultDevice()
        appWidgetIds.forEach { widgetId ->
            val views = buildViews(context, defaultDevice?.name, defaultDevice?.macAddress, null)
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WAKE_WIDGET) {
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val repo = DeviceRepository.getInstance(appContext)
                    val device = repo.getDefaultDevice()
                    if (device == null) {
                        val openApp = Intent(appContext, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        appContext.startActivity(openApp)
                        showToast(appContext, "Add a computer in WakePC first")
                    } else {
                        val netInfo = NetworkInspector.inspect(appContext)
                        val result = WolSender.wake(device, netInfo)
                        if (result.success) {
                            repo.markWoken(device.id)
                            val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                            val mode = if (result.usedRemote) "Remote sent" else "Packet sent"
                            updateAll(appContext, statusOverride = "$mode • $time")
                            showToast(appContext, "Waking ${device.name}…")
                        } else {
                            updateAll(appContext, statusOverride = "Failed • check network")
                            showToast(appContext, result.errorMessage ?: "Failed to wake ${device.name}")
                        }
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private fun showToast(context: Context, message: String) {
        Handler(Looper.getMainLooper()).post {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        const val ACTION_WAKE_WIDGET = "com.wakepc.app.ACTION_WAKE_WIDGET"

        fun updateAll(context: Context, statusOverride: String? = null) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, WakeWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            val defaultDevice = DeviceRepository.getInstance(context).getDefaultDevice()
            ids.forEach { widgetId ->
                val views = buildViews(
                    context = context,
                    deviceName = defaultDevice?.name,
                    macAddress = defaultDevice?.macAddress,
                    statusOverride = statusOverride
                )
                manager.updateAppWidget(widgetId, views)
            }
        }

        private fun buildViews(
            context: Context,
            deviceName: String?,
            macAddress: String?,
            statusOverride: String?
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_wake_pc)

            if (deviceName != null) {
                views.setTextViewText(R.id.widget_title, deviceName)
                views.setTextViewText(
                    R.id.widget_subtitle,
                    statusOverride ?: (macAddress ?: "Tap Wake to power on")
                )
            } else {
                views.setTextViewText(R.id.widget_title, "WakePC")
                views.setTextViewText(R.id.widget_subtitle, "Tap to add a computer")
            }

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                100,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_info_area, openAppPending)

            val wakeIntent = Intent(context, WakeWidgetProvider::class.java).apply {
                action = ACTION_WAKE_WIDGET
            }
            val wakePending = PendingIntent.getBroadcast(
                context,
                101,
                wakeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_wake_button, wakePending)
            return views
        }
    }
}
