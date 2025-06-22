package org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.viewmodel.MqttConfigViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MqttConfigScreen(
    viewModel: MqttConfigViewModel,
    onBackClick: () -> Unit = {}
) {
    val config by viewModel.mqttConfig
    val isValid by viewModel.isConfigValid
    var passwordVisible by remember { mutableStateOf(false) }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        
        Text(
            text = "Konfiguracja MQTT",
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
                    text = "Połączenie",
                    style = MaterialTheme.typography.titleMedium
                )
                
                OutlinedTextField(
                    value = config.host,
                    onValueChange = viewModel::updateHost,
                    label = { Text("Host/Adres IP") },
                    placeholder = { Text("np. 192.168.1.100") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                
                OutlinedTextField(
                    value = config.port,
                    onValueChange = viewModel::updatePort,
                    label = { Text("Port") },
                    placeholder = { Text("1883") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = config.isSecure,
                        onCheckedChange = viewModel::updateIsSecure
                    )
                    Text(
                        text = "Bezpieczne połączenie (SSL/TLS)",
                        modifier = Modifier.padding(start = 8.dp)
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
                    text = "Uwierzytelnianie",
                    style = MaterialTheme.typography.titleMedium
                )
                
                OutlinedTextField(
                    value = config.username,
                    onValueChange = viewModel::updateUsername,
                    label = { Text("Nazwa użytkownika") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                
                OutlinedTextField(
                    value = config.password,
                    onValueChange = viewModel::updatePassword,
                    label = { Text("Hasło") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        TextButton(
                            onClick = { passwordVisible = !passwordVisible }
                        ) {
                            Text(if (passwordVisible) "Ukryj" else "Pokaż")
                        }
                    },
                    singleLine = true
                )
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
                    text = "Konfiguracja MQTT",
                    style = MaterialTheme.typography.titleMedium
                )
                
                OutlinedTextField(
                    value = config.clientId,
                    onValueChange = viewModel::updateClientId,
                    label = { Text("Client ID") },
                    placeholder = { Text("Opcjonalne - zostanie wygenerowane automatycznie") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                
                OutlinedTextField(
                    value = config.topic,
                    onValueChange = viewModel::updateTopic,
                    label = { Text("Topic") },
                    placeholder = { Text("np. bluetooth/data") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }
        
        val isSaving by viewModel.isSaving
        val saveSuccess by viewModel.saveSuccess
        val isTestingConnection by viewModel.isTestingConnection
        val testResult by viewModel.testResult

        // Pokaż komunikat o sukcesie
        if (saveSuccess) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Text(
                    text = "Konfiguracja została zapisana pomyślnie!",
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            
            LaunchedEffect(saveSuccess) {
                kotlinx.coroutines.delay(3000)
                viewModel.clearSaveSuccess()
            }
        }
        
        // Pokaż wynik testu połączenia
        testResult?.let { result ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (result.contains("udane")) 
                        MaterialTheme.colorScheme.primaryContainer 
                    else 
                        MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = result,
                    modifier = Modifier.padding(16.dp),
                    color = if (result.contains("udane")) 
                        MaterialTheme.colorScheme.onPrimaryContainer 
                    else 
                        MaterialTheme.colorScheme.onErrorContainer
                )
            }
            
            LaunchedEffect(testResult) {
                kotlinx.coroutines.delay(5000)
                viewModel.clearTestResult()
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.testConnection() },
                modifier = Modifier.weight(1f),
                enabled = isValid && !isSaving && !isTestingConnection
            ) {
                if (isTestingConnection) {
                    Text("Testowanie...")
                } else {
                    Text("Testuj połączenie")
                }
            }
            
            Button(
                onClick = { viewModel.saveConfig() },
                modifier = Modifier.weight(1f),
                enabled = isValid && !isSaving && !isTestingConnection
            ) {
                if (isSaving) {
                    Text("Zapisywanie...")
                } else {
                    Text("Zapisz")
                }
            }
        }
        
        OutlinedButton(
            onClick = onBackClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Powrót")
        }
    }
}
