package com.wakepc.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wakepc.app.ui.WakeViewModel
import com.wakepc.app.ui.screens.WakeHomeScreen
import com.wakepc.app.ui.theme.WakePCTheme

class MainActivity : ComponentActivity() {

    private val viewModel: WakeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WakePCTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                WakeHomeScreen(
                    uiState = uiState,
                    onRefresh = viewModel::refreshNetworkAndStatuses,
                    onWakeDevice = viewModel::wakeDevice,
                    onCheckStatus = viewModel::checkSingleStatus,
                    onSaveDevice = viewModel::saveDevice,
                    onDeleteDevice = viewModel::deleteDevice,
                    onSetDefaultDevice = viewModel::setDefaultDevice,
                    onStartLanScan = viewModel::startLanScan,
                    onStopLanScan = viewModel::stopLanScan,
                    onBuildExportJson = viewModel::buildExportJson,
                    onImportSettingsJson = viewModel::importSettingsJson,
                    onShowMessage = viewModel::showMessage,
                    onConsumeSnackbar = viewModel::consumeSnackbar
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshNetworkAndStatuses()
    }
}
