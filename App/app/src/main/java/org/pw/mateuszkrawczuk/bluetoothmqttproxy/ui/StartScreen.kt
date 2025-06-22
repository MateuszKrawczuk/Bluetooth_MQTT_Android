package org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun StartScreen(
    onNavigateToDeviceScanner: () -> Unit,
    onNavigateToMqttConfig: () -> Unit,
    onNavigateToSavedDevices: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Bluetooth MQTT Proxy",
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Text(
            text = "Aplikacja do przekazywania danych z urządzeń Bluetooth do serwera MQTT",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        
        Spacer(modifier = Modifier.height(48.dp))
        
        Button(
            onClick = onNavigateToDeviceScanner,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Skanuj urządzenia Bluetooth")
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        OutlinedButton(
            onClick = onNavigateToSavedDevices,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Zapisane urządzenia")
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        OutlinedButton(
            onClick = onNavigateToMqttConfig,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text("Konfiguracja MQTT")
        }
    }
}
