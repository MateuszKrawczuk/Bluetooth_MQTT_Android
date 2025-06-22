package org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.BluetoothDevice

@Composable
fun BluetoothAttributesCard(
    device: BluetoothDevice,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    
    Card(
        modifier = modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Atrybuty Bluetooth",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = { isExpanded = !isExpanded },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = if (isExpanded) "Zwiń" else "Rozwiń",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            
            if (isExpanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    device.txPowerLevel?.let { txPower ->
                        AttributeRow("TX Power", "$txPower dBm")
                    }
                    
                    device.bondState?.let { bondState ->
                        AttributeRow("Stan połączenia", device.getBondStateDescription())
                    }
                    
                    device.deviceType?.let { deviceType ->
                        AttributeRow("Typ urządzenia", device.getDeviceTypeDescription())
                    }
                    
                    if (device.services.isNotEmpty()) {
                        AttributeRow("Usługi", "${device.services.size} dostępnych")
                        device.services.take(3).forEach { service ->
                            Text(
                                text = "  • ${service.take(8)}...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                        if (device.services.size > 3) {
                            Text(
                                text = "  • i ${device.services.size - 3} więcej...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                    
                    device.manufacturerData?.let { data ->
                        AttributeRow("Dane producenta", data.take(20) + if (data.length > 20) "..." else "")
                    }
                }
            }
        }
    }
}

@Composable
private fun AttributeRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
