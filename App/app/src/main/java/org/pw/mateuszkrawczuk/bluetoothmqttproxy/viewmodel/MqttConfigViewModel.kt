package org.pw.mateuszkrawczuk.bluetoothmqttproxy.viewmodel

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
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
        // TODO: Implement MQTT connection test
        Timber.d("Testing MQTT connection with config: ${mqttConfig.value}")
    }
    
    fun clearSaveSuccess() {
        saveSuccess.value = false
    }
}
