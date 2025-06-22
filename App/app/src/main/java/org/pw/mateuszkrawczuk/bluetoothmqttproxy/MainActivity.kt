package org.pw.mateuszkrawczuk.bluetoothmqttproxy

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import dagger.hilt.android.AndroidEntryPoint
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.BluetoothDevice
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui.MqttConfigScreen
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui.StartScreen
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui.PermissionsScreen
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui.DeviceScannerScreen
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui.SavedDevicesScreen
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui.DeviceDetailsScreen
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui.theme.BluetoothMQTTProxyTheme
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.viewmodel.MainActivityViewModel
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.viewmodel.MqttConfigViewModel
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var viewModel: MainActivityViewModel
    
    @Inject
    lateinit var mqttConfigViewModel: MqttConfigViewModel
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            BluetoothMQTTProxyTheme {
                // A surface container using the 'background' color from the theme
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Sample(viewModel, mqttConfigViewModel)
                }
            }
        }
    }
}


/**
 * Composable function that displays the main UI of the application.
 * It handles permission requests for location and Bluetooth, and displays
 * a list of discovered Bluetooth devices.
 *
 * @param viewModel The [MainActivityViewModel] used to manage the UI state and data.
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun Sample(mainViewModel: MainActivityViewModel, mqttConfigViewModel: MqttConfigViewModel) {
    var currentScreen by remember { mutableStateOf("start") }
    var selectedDeviceForDetails by remember { mutableStateOf<BluetoothDevice?>(null) }
    
    val permissions = mutableListOf(
        android.Manifest.permission.ACCESS_COARSE_LOCATION,
        android.Manifest.permission.ACCESS_FINE_LOCATION
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        permissions.addAll(
            listOf(
                android.Manifest.permission.BLUETOOTH_SCAN,
                android.Manifest.permission.BLUETOOTH_CONNECT,
            )
        )
    }
    val locationPermissionsState = rememberMultiplePermissionsState(permissions)
    
    when (currentScreen) {
        "start" -> {
            StartScreen(
                onNavigateToDeviceScanner = {
                    if (locationPermissionsState.allPermissionsGranted) {
                        currentScreen = "scanner"
                    } else {
                        currentScreen = "permissions"
                    }
                },
                onNavigateToMqttConfig = {
                    currentScreen = "mqtt_config"
                },
                onNavigateToSavedDevices = {
                    if (locationPermissionsState.allPermissionsGranted) {
                        currentScreen = "saved_devices"
                    } else {
                        currentScreen = "permissions"
                    }
                }
            )
        }
        
        "permissions" -> {
            PermissionsScreen(
                permissionsState = locationPermissionsState,
                onPermissionsGranted = {
                    currentScreen = "scanner"
                }
            )
        }
        
        "scanner" -> {
            DeviceScannerScreen(
                viewModel = mainViewModel,
                onBackClick = { currentScreen = "start" },
                onNavigateToMqttConfig = { currentScreen = "mqtt_config" },
                onShowDeviceDetails = { device -> 
                    selectedDeviceForDetails = device
                    currentScreen = "device_details"
                }
            )
        }
        
        "mqtt_config" -> {
            MqttConfigScreen(
                viewModel = mqttConfigViewModel,
                onBackClick = { currentScreen = "start" }
            )
        }
        
        "saved_devices" -> {
            SavedDevicesScreen(
                viewModel = mainViewModel,
                onBackClick = { currentScreen = "start" },
                onNavigateToDeviceScanner = { currentScreen = "scanner" }
            )
        }
        
        "device_details" -> {
            selectedDeviceForDetails?.let { device ->
                DeviceDetailsScreen(
                    device = device,
                    viewModel = mainViewModel,
                    onBackClick = { 
                        selectedDeviceForDetails = null
                        currentScreen = "scanner" 
                    }
                )
            }
        }
    }
}

