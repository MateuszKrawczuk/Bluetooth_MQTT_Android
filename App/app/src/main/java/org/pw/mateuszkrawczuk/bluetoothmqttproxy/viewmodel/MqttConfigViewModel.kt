package org.pw.mateuszkrawczuk.bluetoothmqttproxy.viewmodel

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.MqttConfig
import javax.inject.Inject

class MqttConfigViewModel @Inject constructor() : ViewModel() {
    
    val mqttConfig = mutableStateOf(MqttConfig())
    val isConfigValid = mutableStateOf(false)
    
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
                             config.port.toIntOrNull() != null
    }
    
    fun saveConfig() {
        // TODO: Implement saving to SharedPreferences or DataStore
    }
    
    fun testConnection() {
        // TODO: Implement MQTT connection test
    }
}
