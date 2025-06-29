package org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.BluetoothDevice
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.isThermometerDevice
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui.components.SignalStrengthIndicator
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.viewmodel.MainActivityViewModel

@Composable
fun DeviceDetailsScreen(
    device: BluetoothDevice,
    viewModel: MainActivityViewModel,
    onBackClick: () -> Unit
) {
    var currentDevice by remember { mutableStateOf(device) }
    var lastUpdateTime by remember { mutableStateOf(System.currentTimeMillis()) }
    var isRefreshing by remember { mutableStateOf(false) }
    
    // Obserwuj wykryte urządzenia i aktualizuj dane
    val detectedDevices by viewModel.detectedDevices.collectAsState()
    val isDetecting by viewModel.isDetecting.collectAsState()
    
    // Aktualizuj urządzenie gdy zostanie wykryte
    LaunchedEffect(detectedDevices) {
        detectedDevices[device.address]?.let { updatedDevice ->
            currentDevice = updatedDevice
            lastUpdateTime = System.currentTimeMillis()
        }
    }
    
    // Automatyczne skanowanie co 10 sekund
    LaunchedEffect(device.address) {
        while (true) {
            if (!isDetecting) {
                isRefreshing = true
                viewModel.startDetection()
                delay(3000) // Skanuj przez 3 sekundy
                viewModel.stopDetection()
                isRefreshing = false
                delay(7000) // Czekaj 7 sekund do następnego skanowania
            } else {
                delay(1000) // Sprawdzaj co sekundę czy skanowanie się zakończyło
            }
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        
        Text(
            text = "Szczegóły urządzenia",
            style = MaterialTheme.typography.headlineMedium
        )
        
        // Status odświeżania
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = when {
                        isDetecting -> "Skanowanie..."
                        isRefreshing -> "Przygotowywanie skanowania..."
                        else -> "Automatyczne skanowanie co 10s"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                if (isDetecting || isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                }
            }
        }
        
        // Podstawowe informacje
        DeviceBasicInfoCard(currentDevice)
        
        // Informacje o sygnale
        DeviceSignalInfoCard(currentDevice)
        
        // Atrybuty Bluetooth
        DeviceBluetoothAttributesCard(currentDevice)
        
        // Usługi Bluetooth
        if (currentDevice.services.isNotEmpty()) {
            DeviceServicesCard(currentDevice)
        }
        
        // Dane producenta
        currentDevice.manufacturerData?.let { data ->
            DeviceManufacturerDataCard(data)
        }
        
        // Informacje o termometrze (jeśli to termometr)
        if (currentDevice.isThermometerDevice()) {
            DeviceThermometerInfoCard(currentDevice)
        }
        
        // Informacje techniczne
        DeviceTechnicalInfoCard(currentDevice, lastUpdateTime)
        
        // Przyciski akcji
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (!isDetecting) {
                        viewModel.startDetection()
                    }
                },
                enabled = !isDetecting && !isRefreshing,
                modifier = Modifier.weight(1f)
            ) {
                Text("Odśwież teraz")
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
private fun DeviceBasicInfoCard(device: BluetoothDevice) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Podstawowe informacje",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                )
            )
            
            DetailRow("Nazwa", device.name)
            DetailRow("Adres MAC", device.address)
            DetailRow("Status", if (device.isDetected) "Wykryte" else "Nie wykryte")
            DetailRow("Wybrane", if (device.isSelected) "Tak" else "Nie")
        }
    }
}

@Composable
private fun DeviceSignalInfoCard(device: BluetoothDevice) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Informacje o sygnale",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                )
            )
            
            SignalStrengthIndicator(
                rssi = device.rssi,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            
            device.rssi?.let { rssi ->
                DetailRow("RSSI", "$rssi dBm")
                DetailRow("Siła sygnału", device.getSignalStrengthDescription())
            } ?: DetailRow("RSSI", "Nieznana")
            
            device.txPowerLevel?.let { txPower ->
                DetailRow("TX Power", "$txPower dBm")
            }
        }
    }
}

@Composable
private fun DeviceBluetoothAttributesCard(device: BluetoothDevice) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Atrybuty Bluetooth",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                )
            )
            
            device.bondState?.let { bondState ->
                DetailRow("Stan połączenia", device.getBondStateDescription())
            } ?: DetailRow("Stan połączenia", "Nieznany")
            
            device.deviceType?.let { deviceType ->
                DetailRow("Typ urządzenia", device.getDeviceTypeDescription())
            } ?: DetailRow("Typ urządzenia", "Nieznany")
        }
    }
}

@Composable
private fun DeviceServicesCard(device: BluetoothDevice) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Usługi Bluetooth (${device.services.size})",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                )
            )
            
            device.services.forEach { service ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Text(
                        text = service,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceManufacturerDataCard(manufacturerData: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Dane producenta",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                )
            )
            
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Text(
                    text = manufacturerData,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}

@Composable
private fun DeviceThermometerInfoCard(device: BluetoothDevice) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Informacje o termometrze",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                )
            )
            
            DetailRow("Typ termometru", "Xiaomi/ATC")
            
            device.temperature?.let { temp ->
                DetailRow("Temperatura", "%.1f°C".format(temp))
            } ?: DetailRow("Temperatura", "Brak danych")
            
            device.humidity?.let { humidity ->
                DetailRow("Wilgotność", "%.1f%%".format(humidity))
            } ?: DetailRow("Wilgotność", "Brak danych")
            
            device.batteryLevel?.let { battery ->
                DetailRow("Bateria", "$battery%")
            } ?: device.batteryVoltage?.let { voltage ->
                DetailRow("Napięcie baterii", "%.2fV".format(voltage))
            } ?: DetailRow("Bateria", "Brak danych")
            
            device.firmwareVersion?.let { firmware ->
                DetailRow("Firmware", firmware)
            }
            
            device.advertisingFormat?.let { format ->
                DetailRow("Format reklamy", format)
            }
        }
    }
}

@Composable
private fun DeviceTechnicalInfoCard(device: BluetoothDevice, lastUpdateTime: Long) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Informacje techniczne",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                )
            )
            
            DetailRow("Ostatnia aktualizacja", 
                java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
                    .format(java.util.Date(lastUpdateTime))
            )
            DetailRow("Ostatnia aktualizacja urządzenia",
                java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
                    .format(java.util.Date(device.lastUpdateTime))
            )
            DetailRow("Liczba usług", device.services.size.toString())
            DetailRow("Ma dane producenta", if (device.manufacturerData != null) "Tak" else "Nie")
            DetailRow("Jest termometrem", if (device.isThermometerDevice()) "Tak" else "Nie")
            DetailRow("Wiek danych", "${(System.currentTimeMillis() - device.lastUpdateTime) / 1000}s")
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
