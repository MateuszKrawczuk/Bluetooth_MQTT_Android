package org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.BluetoothDevice
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui.components.SignalStrengthIndicator
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.viewmodel.MainActivityViewModel

@Composable
fun DeviceScannerScreen(
    viewModel: MainActivityViewModel,
    onBackClick: () -> Unit,
    onNavigateToMqttConfig: () -> Unit
) {
    // Automatyczne skanowanie przy pierwszym otwarciu ekranu
    LaunchedEffect(Unit) {
        viewModel.performInitialScan()
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        
        Text(
            text = "Skanowanie urządzeń Bluetooth",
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
                    text = "Kontrola skanowania",
                    style = MaterialTheme.typography.titleMedium
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isScanning = viewModel.scanCounter.value > 0 || viewModel.isAutoScanning.value
                    
                    Button(
                        onClick = { viewModel.scan() },
                        modifier = Modifier.weight(1f),
                        enabled = !isScanning
                    ) {
                        Text("Skanuj")
                    }
                    
                    OutlinedButton(
                        onClick = { viewModel.cleanDeviceList() },
                        modifier = Modifier.weight(1f),
                        enabled = !isScanning
                    ) {
                        Text("Wyczyść")
                    }
                }

                val isSavingDevices by viewModel.isSavingDevices
                val saveDevicesSuccess by viewModel.saveDevicesSuccess
                val selectedCount = viewModel.deviceList.count { it.isSelected }

                Button(
                    onClick = { viewModel.saveSelectedDevices() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = selectedCount > 0 && !isSavingDevices && !(viewModel.scanCounter.value > 0 || viewModel.isAutoScanning.value)
                ) {
                    if (isSavingDevices) {
                        Text("Zapisywanie...")
                    } else {
                        Text("Zapisz wybrane urządzenia ($selectedCount)")
                    }
                }

                if (saveDevicesSuccess) {
                    Text(
                        text = "Urządzenia zostały zapisane pomyślnie!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    LaunchedEffect(saveDevicesSuccess) {
                        kotlinx.coroutines.delay(3000)
                        viewModel.clearSaveDevicesSuccess()
                    }
                }
                
                // Pokaż status skanowania
                when {
                    viewModel.isAutoScanning.value -> {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Automatyczne skanowanie...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    viewModel.scanCounter.value > 0 -> {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Skanowanie: ${viewModel.scanCounter.value} sekund",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    viewModel.hasPerformedInitialScan.value -> {
                        Text(
                            text = "Skanowanie zakończone. Naciśnij 'Skanuj' aby odświeżyć listę.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
                    text = "Znalezione urządzenia (${viewModel.deviceList.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                
                if (viewModel.deviceList.isEmpty()) {
                    Text(
                        text = if (viewModel.hasPerformedInitialScan.value) 
                            "Nie znaleziono urządzeń. Spróbuj ponownie skanowania." 
                        else 
                            "Trwa automatyczne skanowanie...",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    DeviceList(viewModel)
                }
            }
        }
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onNavigateToMqttConfig,
                modifier = Modifier.weight(1f)
            ) {
                Text("Konfiguracja MQTT")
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
private fun DeviceList(viewModel: MainActivityViewModel) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        viewModel.deviceList.forEach { device ->
            BleDeviceCard(
                device = device,
                onSelectionToggle = { viewModel.toggleDeviceSelection(device) }
            )
        }
    }
}

@Composable
private fun BleDeviceCard(
    device: BluetoothDevice,
    onSelectionToggle: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (device.isSelected) 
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
                
                // Informacje o sile sygnału
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Sygnał:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    SignalStrengthIndicator(rssi = device.rssi)
                    
                    device.rssi?.let { rssi ->
                        Text(
                            text = "${rssi} dBm",
                            style = MaterialTheme.typography.bodySmall,
                            color = when {
                                rssi >= -50 -> androidx.compose.ui.graphics.Color(0xFF4CAF50) // Zielony
                                rssi >= -70 -> androidx.compose.ui.graphics.Color(0xFFFF9800) // Pomarańczowy
                                else -> androidx.compose.ui.graphics.Color(0xFFF44336) // Czerwony
                            }
                        )
                        
                        Text(
                            text = "(${device.getSignalStrengthDescription()})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } ?: Text(
                        text = "Nieznana",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Checkbox(
                checked = device.isSelected,
                onCheckedChange = { onSelectionToggle() }
            )
        }
    }
}
