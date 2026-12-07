package com.ledring.controller

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.ledring.controller.ui.screens.MainScreen
import com.ledring.controller.ui.theme.LedRingControllerTheme
import com.ledring.controller.viewmodel.LedControllerViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: LedControllerViewModel by viewModels()

    private val bluetoothPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val allGranted = grants.values.all { it }
        if (allGranted) {
            viewModel.openDeviceDialog()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Beim ersten Start direkt Berechtigungen für Android 12+ anfragen
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !viewModel.bluetoothManager.hasConnectPermission()) {
            requestBluetoothPermissions()
        }

        setContent {
            LedRingControllerTheme {
                MainScreen(
                    viewModel = viewModel,
                    onRequestDevicePicker = {
                        if (viewModel.bluetoothManager.hasConnectPermission()) {
                            viewModel.openDeviceDialog()
                        } else {
                            requestBluetoothPermissions()
                        }
                    }
                )
            }
        }
    }

    private fun requestBluetoothPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            bluetoothPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN
                )
            )
        } else {
            viewModel.openDeviceDialog()
        }
    }
}
