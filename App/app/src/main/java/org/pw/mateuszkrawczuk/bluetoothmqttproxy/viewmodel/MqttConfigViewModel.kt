package org.pw.mateuszkrawczuk.bluetoothmqttproxy.viewmodel

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.eclipse.paho.client.mqttv3.MqttClient
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.data.MqttConfigDataStore
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.MqttConfig
import timber.log.Timber
import javax.inject.Inject

class MqttConfigViewModel @Inject constructor(
    private val mqttConfigDataStore: MqttConfigDataStore
) : ViewModel() {
    
    val mqttConfig = mutableStateOf(MqttConfig())
    val isConfigValid = mutableStateOf(false)
    val isSaving = mutableStateOf(false)
    val saveSuccess = mutableStateOf(false)
    val isTestingConnection = mutableStateOf(false)
    val testResult = mutableStateOf<String?>(null)
    
    init {
        loadConfig()
    }
    
    private fun loadConfig() {
        mqttConfigDataStore.mqttConfigFlow
            .onEach { config ->
                mqttConfig.value = config
                validateConfig()
                Timber.d("Loaded MQTT config: $config")
            }
            .launchIn(viewModelScope)
    }
    
    fun updateHost(host: String) {
        mqttConfig.value = mqttConfig.value.copy(host = host)
        validateConfig()
    }
    
    fun updatePort(port: String) {
        mqttConfig.value = mqttConfig.value.copy(port = port)
        validateConfig()
    }
    
    fun updateUsername(username: String) {
        mqttConfig.value = mqttConfig.value.copy(username = username)
        validateConfig()
    }
    
    fun updatePassword(password: String) {
        mqttConfig.value = mqttConfig.value.copy(password = password)
        validateConfig()
    }
    
    fun updateClientId(clientId: String) {
        mqttConfig.value = mqttConfig.value.copy(clientId = clientId)
        validateConfig()
    }
    
    fun updateTopic(topic: String) {
        mqttConfig.value = mqttConfig.value.copy(topic = topic)
        validateConfig()
    }
    
    fun updateIsSecure(isSecure: Boolean) {
        mqttConfig.value = mqttConfig.value.copy(isSecure = isSecure)
        validateConfig()
    }
    
    private fun validateConfig() {
        val config = mqttConfig.value
        isConfigValid.value = config.host.isNotBlank() && 
                             config.port.isNotBlank() && 
                             config.topic.isNotBlank() &&
                             config.port.toIntOrNull() != null &&
                             config.port.toInt() in 1..65535
    }
    
    fun saveConfig() {
        if (!isConfigValid.value) return
        
        viewModelScope.launch {
            try {
                isSaving.value = true
                saveSuccess.value = false
                
                mqttConfigDataStore.saveMqttConfig(mqttConfig.value)
                
                saveSuccess.value = true
                Timber.d("MQTT config saved successfully")
            } catch (e: Exception) {
                Timber.e(e, "Failed to save MQTT config")
                saveSuccess.value = false
            } finally {
                isSaving.value = false
            }
        }
    }
    
    fun testConnection() {
        if (!isConfigValid.value) return
        
        viewModelScope.launch {
            try {
                isTestingConnection.value = true
                testResult.value = null
                
                val result = withContext(Dispatchers.IO) {
                    testMqttConnection(mqttConfig.value)
                }
                
                testResult.value = result
                Timber.d("MQTT connection test result: $result")
            } catch (e: Exception) {
                testResult.value = "Błąd: ${e.message}"
                Timber.e(e, "MQTT connection test failed")
            } finally {
                isTestingConnection.value = false
            }
        }
    }
    
    private suspend fun testMqttConnection(config: MqttConfig): String {
        return try {
            val protocol = if (config.isSecure) "ssl" else "tcp"
            val serverUri = "$protocol://${config.host}:${config.port}"
            val clientId = config.clientId.ifBlank { "test_client_${System.currentTimeMillis()}" }
            
            val client = MqttClient(serverUri, clientId, MemoryPersistence())
            val options = MqttConnectOptions().apply {
                isCleanSession = true
                connectionTimeout = 10
                keepAliveInterval = 20
                
                if (config.username.isNotBlank()) {
                    userName = config.username
                    password = config.password.toCharArray()
                }
            }
            
            client.connect(options)
            
            // Test publikacji wiadomości
            val testMessage = MqttMessage("test".toByteArray())
            testMessage.qos = 0
            client.publish(config.topic, testMessage)
            
            client.disconnect()
            client.close()
            
            "Połączenie udane! Wiadomość testowa została wysłana."
        } catch (e: Exception) {
            "Błąd połączenia: ${e.message}"
        }
    }
    
    fun clearSaveSuccess() {
        saveSuccess.value = false
    }
    
    fun clearTestResult() {
        testResult.value = null
    }
}
