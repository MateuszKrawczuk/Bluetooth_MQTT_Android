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
fun DeviceScannerScreen(
    viewModel: MainActivityViewModel,
    onBackClick: () -> Unit,
    onNavigateToMqttConfig: () -> Unit,
    onShowDeviceDetails: (BluetoothDevice) -> Unit = {}
) {
    val deviceList by remember { derivedStateOf { viewModel.deviceList.toList() } }
    val detectedDevices by viewModel.detectedDevices.collectAsState()
    val savedDevices by viewModel.savedDevices.collectAsState()
    val pairingDevices by viewModel.pairingDevices.collectAsState()
    val pairingResults by viewModel.pairingResults.collectAsState()
    val isDetecting by viewModel.isDetecting.collectAsState()
    val scanCounter by viewModel.scanCounter
    val isPairingDevices by viewModel.isPairingDevices.collectAsState()
    val pairingProgress by viewModel.pairingProgress.collectAsState()
    
    // Pokazuj popup z wynikami parowania
    var showPairingResults by remember { mutableStateOf(false) }
    
    // Obserwuj zakończenie parowania
    LaunchedEffect(isPairingDevices) {
        if (!isPairingDevices && pairingResults.isNotEmpty()) {
            showPairingResults = true
        }
    }
    
    // Automatyczne skanowanie przy wejściu
    LaunchedEffect(Unit) {
        viewModel.performInitialScan()
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        
        Text(
            text = "Skaner urządzeń Bluetooth",
            style = MaterialTheme.typography.headlineMedium
        )
        
        // Kontrole skanowania
        ScanControlCard(
            isDetecting = isDetecting,
            scanCounter = scanCounter,
            isAutoScanning = viewModel.isAutoScanning.value,
            hasPerformedInitialScan = viewModel.hasPerformedInitialScan.value,
            onStartScan = { viewModel.scan() },
            onCleanDeviceList = { viewModel.cleanDeviceList() }
        )
        
        // Progress bar parowania
        if (isPairingDevices) {
            PairingProgressCard(
                progress = pairingProgress,
                pairingDevices = pairingDevices,
                pairingResults = pairingResults
            )
        }
        
        // Lista urządzeń
        DeviceListCard(
            deviceList = deviceList,
            detectedDevices = detectedDevices,
            savedDevices = savedDevices,
            pairingDevices = pairingDevices,
            pairingResults = pairingResults,
            hasPerformedInitialScan = viewModel.hasPerformedInitialScan.value,
            onToggleSelection = { device -> viewModel.toggleDeviceSelection(device) },
            onShowDetails = onShowDeviceDetails,
            onRemoveDevice = { device -> viewModel.removeDevice(device) }
        )
        
        // Przyciski akcji
        ActionButtons(
            deviceList = deviceList,
            isPairingDevices = isPairingDevices,
            onPairSelectedDevices = { viewModel.pairSelectedDevices() },
            onNavigateToMqttConfig = onNavigateToMqttConfig,
            onBackClick = onBackClick
        )
    }
    
    // Popup z wynikami parowania
    if (showPairingResults) {
        PairingResultsDialog(
            pairingResults = pairingResults,
            onDismiss = { 
                showPairingResults = false
                viewModel.clearAllPairingResults()
            }
        )
    }
}

@Composable
private fun ScanControlCard(
    isDetecting: Boolean,
    scanCounter: Int,
    isAutoScanning: Boolean,
    hasPerformedInitialScan: Boolean,
    onStartScan: () -> Unit,
    onCleanDeviceList: () -> Unit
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
                text = "Kontrola skanowania",
                style = MaterialTheme.typography.titleMedium
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val isScanning = scanCounter > 0 || isAutoScanning
                
                Button(
                    onClick = onStartScan,
                    modifier = Modifier.weight(1f),
                    enabled = !isScanning
                ) {
                    Text("Skanuj (5s)")
                }
                
                OutlinedButton(
                    onClick = onCleanDeviceList,
                    modifier = Modifier.weight(1f),
                    enabled = !isScanning
                ) {
                    Text("Wyczyść listę")
                }
            }
            
            // Status skanowania
            when {
                isAutoScanning -> {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        text = "Automatyczne skanowanie urządzeń...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                scanCounter > 0 -> {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        text = "Skanowanie: $scanCounter sekund pozostało",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                hasPerformedInitialScan -> {
                    Text(
                        text = "Skanowanie zakończone. Naciśnij 'Skanuj' aby ponownie przeskanować.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PairingProgressCard(
    progress: Float,
    pairingDevices: Set<String>,
    pairingResults: Map<String, Boolean>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Parowanie urządzeń w toku...",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                )
            )
            
            LinearProgressIndicator(
                progress = progress,
                modifier = Modifier.fillMaxWidth()
            )
            
            Text(
                text = "Postęp: ${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Parowane: ${pairingDevices.size}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Zakończone: ${pairingResults.size}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun DeviceListCard(
    deviceList: List<BluetoothDevice>,
    detectedDevices: Map<String, BluetoothDevice>,
    savedDevices: List<BluetoothDevice>,
    pairingDevices: Set<String>,
    pairingResults: Map<String, Boolean>,
    hasPerformedInitialScan: Boolean,
    onToggleSelection: (BluetoothDevice) -> Unit,
    onShowDetails: (BluetoothDevice) -> Unit,
    onRemoveDevice: (BluetoothDevice) -> Unit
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
                text = "Znalezione urządzenia (${deviceList.size})",
                style = MaterialTheme.typography.titleMedium
            )
            
            if (deviceList.isEmpty()) {
                Text(
                    text = if (hasPerformedInitialScan) 
                        "Nie znaleziono urządzeń. Spróbuj ponownie skanowania." 
                    else 
                        "Trwa automatyczne skanowanie...",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    deviceList.forEach { device ->
                        val detectedDevice = detectedDevices[device.address]
                        val isAlreadySaved = savedDevices.any { it.address == device.address }
                        val isPairing = pairingDevices.contains(device.address)
                        val pairingResult = pairingResults[device.address]
                        
                        BleDeviceCard(
                            device = device,
                            detectedDevice = detectedDevice,
                            isAlreadySaved = isAlreadySaved,
                            isPairing = isPairing,
                            pairingResult = pairingResult,
                            onToggleSelection = { onToggleSelection(device) },
                            onShowDetails = { onShowDetails(device) },
                            onRemoveDevice = { onRemoveDevice(device) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BleDeviceCard(
    device: BluetoothDevice,
    detectedDevice: BluetoothDevice?,
    isAlreadySaved: Boolean,
    isPairing: Boolean,
    pairingResult: Boolean?,
    onToggleSelection: () -> Unit,
    onShowDetails: () -> Unit,
    onRemoveDevice: () -> Unit
) {
    val displayDevice = detectedDevice ?: device
    val isDevicePaired = isAlreadySaved || pairingResult == true
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isDevicePaired) 0.6f else 1.0f),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                pairingResult == true -> MaterialTheme.colorScheme.primaryContainer
                pairingResult == false -> MaterialTheme.colorScheme.errorContainer
                isPairing -> MaterialTheme.colorScheme.secondaryContainer
                detectedDevice != null -> MaterialTheme.colorScheme.surfaceVariant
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
            // Checkbox (wyłączony dla sparowanych urządzeń)
            Checkbox(
                checked = device.isSelected,
                onCheckedChange = { if (!isDevicePaired) onToggleSelection() },
                enabled = !isDevicePaired && !isPairing
            )
            
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
            ) {
                Text(
                    text = displayDevice.name,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Medium
                    )
                )
                Text(
                    text = displayDevice.address,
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
                        isAlreadySaved -> {
                            Text(
                                text = "✓ Już zapisane",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        detectedDevice != null -> {
                            Text(
                                text = "● Wykryte",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    
                    SignalStrengthIndicator(
                        rssi = displayDevice.rssi,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            
            // Przyciski akcji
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
                
                if (!isAlreadySaved && pairingResult != true) {
                    IconButton(
                        onClick = onRemoveDevice,
                        enabled = !isPairing,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Usuń",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionButtons(
    deviceList: List<BluetoothDevice>,
    isPairingDevices: Boolean,
    onPairSelectedDevices: () -> Unit,
    onNavigateToMqttConfig: () -> Unit,
    onBackClick: () -> Unit
) {
    val selectedDevices = deviceList.filter { it.isSelected }
    
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Przycisk parowania
        Button(
            onClick = onPairSelectedDevices,
            enabled = selectedDevices.isNotEmpty() && !isPairingDevices,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isPairingDevices) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                if (isPairingDevices) 
                    "Parowanie..." 
                else 
                    "Paruj wybrane urządzenia (${selectedDevices.size})"
            )
        }
        
        // Pozostałe przyciski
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
private fun PairingResultsDialog(
    pairingResults: Map<String, Boolean>,
    onDismiss: () -> Unit
) {
    val successfulPairings = pairingResults.filter { it.value }
    val failedPairings = pairingResults.filter { !it.value }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Wyniki parowania")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Podsumowanie:",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Udane: ${successfulPairings.size}")
                    Text("Nieudane: ${failedPairings.size}")
                }
                
                if (successfulPairings.isNotEmpty()) {
                    Text(
                        text = "Sparowane pomyślnie:",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                    successfulPairings.keys.forEach { address ->
                        Text(
                            text = "✓ $address",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                
                if (failedPairings.isNotEmpty()) {
                    Text(
                        text = "Błędy parowania:",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    )
                    failedPairings.keys.forEach { address ->
                        Text(
                            text = "✗ $address",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("OK")
            }
        }
    )
}
