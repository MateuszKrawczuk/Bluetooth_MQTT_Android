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
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.viewmodel.MainActivityViewModel

@Composable
fun DeviceScannerScreen(
    viewModel: MainActivityViewModel,
    onBackClick: () -> Unit,
    onNavigateToMqttConfig: () -> Unit
) {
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
                    Button(
                        onClick = { viewModel.scan() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Skanuj")
                    }
                    
                    OutlinedButton(
                        onClick = { viewModel.cleanDeviceList() },
                        modifier = Modifier.weight(1f)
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
                    enabled = selectedCount > 0 && !isSavingDevices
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
                
                if (viewModel.scanCounter.value > 0) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Skanowanie: ${viewModel.scanCounter.value} sekund",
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
                    text = "Znalezione urządzenia (${viewModel.deviceList.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                
                if (viewModel.deviceList.isEmpty()) {
                    Text(
                        text = "Nie znaleziono urządzeń. Naciśnij 'Skanuj' aby rozpocząć wyszukiwanie.",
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
            }
            
            Checkbox(
                checked = device.isSelected,
                onCheckedChange = { onSelectionToggle() }
            )
        }
    }
}
