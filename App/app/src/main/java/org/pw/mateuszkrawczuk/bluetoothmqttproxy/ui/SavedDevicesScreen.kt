package org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.BluetoothDevice
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui.components.SignalStrengthIndicator
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.viewmodel.MainActivityViewModel

@Composable
fun SavedDevicesScreen(
    viewModel: MainActivityViewModel,
    onBackClick: () -> Unit,
    onNavigateToDeviceScanner: () -> Unit,
    onShowDeviceDetails: (BluetoothDevice) -> Unit = {}
) {
    val savedDevices by viewModel.savedDevices.collectAsState()
    val detectedDevicesMap by viewModel.detectedDevices.collectAsState()
    val pairingDevices by viewModel.pairingDevices.collectAsState()
    val pairingResults by viewModel.pairingResults.collectAsState()
    val isDetecting by viewModel.isDetecting.collectAsState()
    
    // Automatyczne wykrywanie przez 5 sekund przy wejściu na ekran
    LaunchedEffect(Unit) {
        viewModel.startDetection()
        kotlinx.coroutines.delay(5000)
        viewModel.stopDetection()
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        
        Text(
            text = "Zapisane urządzenia",
            style = MaterialTheme.typography.headlineMedium
        )
        
        // Kontrola wykrywania
        DetectionControlCard(
            isDetecting = isDetecting,
            onStartDetection = { viewModel.startDetection() },
            onStopDetection = { viewModel.stopDetection() }
        )
        
        // Lista zapisanych urządzeń
        SavedDevicesListCard(
            savedDevices = savedDevices,
            detectedDevicesMap = detectedDevicesMap,
            pairingDevices = pairingDevices,
            pairingResults = pairingResults,
            onRemoveDevice = { device -> viewModel.removeSavedDevice(device) },
            onPairDevice = { device -> viewModel.pairDevice(device) },
            onClearPairingResult = { deviceAddress -> viewModel.clearPairingResult(deviceAddress) },
            onShowDetails = onShowDeviceDetails
        )
        
        // Przyciski akcji
        ActionButtons(
            onNavigateToDeviceScanner = onNavigateToDeviceScanner,
            onBackClick = onBackClick
        )
    }
}

@Composable
private fun DetectionControlCard(
    isDetecting: Boolean,
    onStartDetection: () -> Unit,
    onStopDetection: () -> Unit
) {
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
                    onClick = onStartDetection,
                    modifier = Modifier.weight(1f),
                    enabled = !isDetecting
                ) {
                    Text("Rozpocznij wykrywanie")
                }
                
                OutlinedButton(
                    onClick = onStopDetection,
                    modifier = Modifier.weight(1f),
                    enabled = isDetecting
                ) {
                    Text("Zatrzymaj")
                }
            }
            
            if (isDetecting) {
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
}

@Composable
private fun SavedDevicesListCard(
    savedDevices: List<BluetoothDevice>,
    detectedDevicesMap: Map<String, BluetoothDevice>,
    pairingDevices: Set<String>,
    pairingResults: Map<String, Boolean>,
    onRemoveDevice: (BluetoothDevice) -> Unit,
    onPairDevice: (BluetoothDevice) -> Unit,
    onClearPairingResult: (String) -> Unit,
    onShowDetails: (BluetoothDevice) -> Unit
) {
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
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    savedDevices.forEach { device ->
                        val detectedDevice = detectedDevicesMap[device.address]
                        val updatedDevice = detectedDevice ?: device
                        val isPairing = pairingDevices.contains(device.address)
                        val pairingResult = pairingResults[device.address]
                        
                        SavedDeviceCard(
                            device = updatedDevice,
                            isDetected = detectedDevice != null,
                            isPairing = isPairing,
                            pairingResult = pairingResult,
                            onRemoveDevice = { onRemoveDevice(device) },
                            onPairDevice = { onPairDevice(device) },
                            onClearPairingResult = { onClearPairingResult(device.address) },
                            onShowDetails = { onShowDetails(updatedDevice) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedDeviceCard(
    device: BluetoothDevice,
    isDetected: Boolean,
    isPairing: Boolean,
    pairingResult: Boolean?,
    onRemoveDevice: () -> Unit,
    onPairDevice: () -> Unit,
    onClearPairingResult: () -> Unit,
    onShowDetails: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                pairingResult == true -> MaterialTheme.colorScheme.primaryContainer
                pairingResult == false -> MaterialTheme.colorScheme.errorContainer
                isPairing -> MaterialTheme.colorScheme.secondaryContainer
                isDetected -> MaterialTheme.colorScheme.surfaceVariant
                else -> MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium
                    )
                )
                Text(
                    text = device.address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                // Status urządzenia
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    when {
                        isPairing -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.5.dp
                            )
                            Text(
                                text = "Parowanie...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        pairingResult == true -> {
                            Text(
                                text = "✓ Sparowane",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        pairingResult == false -> {
                            Text(
                                text = "✗ Błąd parowania",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        isDetected -> {
                            Text(
                                text = "● Wykryte",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        else -> {
                            Text(
                                text = "○ Nie wykryte",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    
                    SignalStrengthIndicator(
                        rssi = device.rssi,
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                // Przyciski akcji w rzędzie
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Przycisk paruj/status parowania
                    Button(
                        onClick = {
                            if (pairingResult != null) {
                                onClearPairingResult()
                            } else {
                                onPairDevice()
                            }
                        },
                        enabled = !isPairing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when (pairingResult) {
                                true -> MaterialTheme.colorScheme.primary
                                false -> MaterialTheme.colorScheme.error
                                null -> MaterialTheme.colorScheme.secondary
                            }
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        when {
                            isPairing -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onSecondary
                                    )
                                    Text("Parowanie...")
                                }
                            }
                            pairingResult == true -> Text("✓ Sparowano")
                            pairingResult == false -> Text("✗ Błąd parowania")
                            else -> Text("Paruj")
                        }
                    }

                    // Przycisk usuń
                    OutlinedButton(
                        onClick = onRemoveDevice,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Usuń")
                    }
                }
            }
            
            // Przyciski akcji po prawej stronie
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onShowDetails,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Szczegóły",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionButtons(
    onNavigateToDeviceScanner: () -> Unit,
    onBackClick: () -> Unit
) {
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
