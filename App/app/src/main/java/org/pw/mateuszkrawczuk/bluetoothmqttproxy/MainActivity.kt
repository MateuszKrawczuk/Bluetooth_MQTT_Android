package org.pw.mateuszkrawczuk.bluetoothmqttproxy

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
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
    
    private val navigationStack = mutableListOf<String>()
    private var currentScreen = mutableStateOf("start")
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize navigation stack
        navigationStack.add("start")
        
        // Handle back button press
        val backCallback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (navigationStack.size > 1) {
                    // Remove current screen from stack
                    navigationStack.removeLastOrNull()
                    // Navigate to previous screen
                    val previousScreen = navigationStack.lastOrNull() ?: "start"
                    currentScreen.value = previousScreen
                } else {
                    // If we're at the start screen, exit the app
                    finish()
                }
            }
        }
        onBackPressedDispatcher.addCallback(this, backCallback)

        setContent {
            BluetoothMQTTProxyTheme {
                // A surface container using the 'background' color from the theme
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Sample(viewModel, mqttConfigViewModel, currentScreen) { newScreen ->
                        navigateToScreen(newScreen)
                    }
                }
            }
        }
    }
    
    private fun navigateToScreen(screen: String) {
        if (currentScreen.value != screen) {
            navigationStack.add(screen)
            currentScreen.value = screen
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
private fun Sample(
    mainViewModel: MainActivityViewModel, 
    mqttConfigViewModel: MqttConfigViewModel,
    currentScreen: MutableState<String>,
    onNavigate: (String) -> Unit
) {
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
    
    when (currentScreen.value) {
        "start" -> {
            StartScreen(
                onNavigateToDeviceScanner = {
                    if (locationPermissionsState.allPermissionsGranted) {
                        onNavigate("scanner")
                    } else {
                        onNavigate("permissions")
                    }
                },
                onNavigateToMqttConfig = {
                    onNavigate("mqtt_config")
                },
                onNavigateToSavedDevices = {
                    if (locationPermissionsState.allPermissionsGranted) {
                        onNavigate("saved_devices")
                    } else {
                        onNavigate("permissions")
                    }
                }
            )
        }
        
        "permissions" -> {
            PermissionsScreen(
                permissionsState = locationPermissionsState,
                onPermissionsGranted = {
                    onNavigate("scanner")
                }
            )
        }
        
        "scanner" -> {
            DeviceScannerScreen(
                viewModel = mainViewModel,
                onBackClick = { onNavigate("start") },
                onNavigateToMqttConfig = { onNavigate("mqtt_config") },
                onShowDeviceDetails = { device -> 
                    selectedDeviceForDetails = device
                    onNavigate("device_details")
                }
            )
        }
        
        "mqtt_config" -> {
            MqttConfigScreen(
                viewModel = mqttConfigViewModel,
                onBackClick = { onNavigate("start") }
            )
        }
        
        "saved_devices" -> {
            SavedDevicesScreen(
                viewModel = mainViewModel,
                onBackClick = { onNavigate("start") },
                onNavigateToDeviceScanner = { onNavigate("scanner") },
                onShowDeviceDetails = { device -> 
                    selectedDeviceForDetails = device
                    onNavigate("device_details")
                }
            )
        }
        
        "device_details" -> {
            selectedDeviceForDetails?.let { device ->
                DeviceDetailsScreen(
                    device = device,
                    viewModel = mainViewModel,
                    onBackClick = { 
                        selectedDeviceForDetails = null
                        onNavigate("scanner") 
                    }
                )
            }
        }
    }
}

