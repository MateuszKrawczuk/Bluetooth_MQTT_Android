package org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.BluetoothDevice
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui.components.SignalStrengthIndicator
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.viewmodel.MainActivityViewModel

@Composable
fun SavedDevicesScreen(
    viewModel: MainActivityViewModel,
    onBackClick: () -> Unit,
    onNavigateToDeviceScanner: () -> Unit
) {
    val savedDevices by viewModel.savedDevices.collectAsState()
    val detectedDevicesMap by viewModel.detectedDevices.collectAsState()
    
    // Automatyczne wykrywanie przez 5 sekund przy wejściu na ekran
    LaunchedEffect(Unit) {
        viewModel.startDetection()
        kotlinx.coroutines.delay(5000)
        viewModel.stopDetection()
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        
        Text(
            text = "Zapisane urządzenia",
            style = MaterialTheme.typography.headlineMedium
        )
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Kontrola wykrywania",
                    style = MaterialTheme.typography.titleMedium
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.startDetection() },
                        modifier = Modifier.weight(1f),
                        enabled = !viewModel.isDetecting.value
                    ) {
                        Text("Rozpocznij wykrywanie")
                    }
                    
                    OutlinedButton(
                        onClick = { viewModel.stopDetection() },
                        modifier = Modifier.weight(1f),
                        enabled = viewModel.isDetecting.value
                    ) {
                        Text("Zatrzymaj")
                    }
                }
                
                if (viewModel.isDetecting.value) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Wykrywanie urządzeń w toku...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Zapisane urządzenia (${savedDevices.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                
                if (savedDevices.isEmpty()) {
                    Text(
                        text = "Brak zapisanych urządzeń. Przejdź do skanera, aby dodać urządzenia.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    SavedDevicesList(
                        savedDevices = savedDevices,
                        detectedDevicesMap = detectedDevicesMap,
                        onRemoveDevice = { device -> viewModel.removeSavedDevice(device) }
                    )
                }
            }
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onNavigateToDeviceScanner,
                modifier = Modifier.weight(1f)
            ) {
                Text("Dodaj urządzenia")
            }
            
            OutlinedButton(
                onClick = onBackClick,
                modifier = Modifier.weight(1f)
            ) {
                Text("Powrót")
            }
        }
    }
}

@Composable
private fun SavedDevicesList(
    savedDevices: List<BluetoothDevice>,
    detectedDevicesMap: Map<String, BluetoothDevice>,
    onRemoveDevice: (BluetoothDevice) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        savedDevices.forEach { device ->
            val detectedDevice = detectedDevicesMap[device.address]
            val updatedDevice = detectedDevice ?: device
            
            SavedDeviceCard(
                device = updatedDevice,
                isDetected = detectedDevice != null,
                onRemoveDevice = { onRemoveDevice(device) }
            )
        }
    }
}

@Composable
private fun SavedDeviceCard(
    device: BluetoothDevice,
    isDetected: Boolean,
    onRemoveDevice: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDetected) 
                MaterialTheme.colorScheme.primaryContainer 
            else 
                MaterialTheme.colorScheme.surfaceVariant,
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Nazwa: ${device.name}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Adres: ${device.address}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .padding(end = 4.dp)
                    ) {
                        androidx.compose.foundation.Canvas(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            drawCircle(
                                color = if (isDetected) Color.Green else Color.Red
                            )
                        }
                    }
                    Text(
                        text = if (isDetected) "Wykryte" else "Nie wykryte",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDetected) Color.Green else Color.Red
                    )

                    SignalStrengthIndicator(
                        rssi = device.rssi,
                        modifier = Modifier.padding(top = 4.dp)
                    )

                    OutlinedButton(
                        onClick = onRemoveDevice
                    ) {
                        Text("Usuń")
                    }
                }

                org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui.components.BluetoothAttributesCard(
                    device = device,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            

        }
    }
}
