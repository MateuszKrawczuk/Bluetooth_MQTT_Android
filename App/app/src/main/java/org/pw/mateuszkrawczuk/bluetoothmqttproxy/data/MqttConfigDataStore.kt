package org.pw.mateuszkrawczuk.bluetoothmqttproxy.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.BluetoothDevice
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.MqttConfig
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mqtt_config")

@Singleton
class MqttConfigDataStore @Inject constructor(
    private val context: Context
) {
    companion object {
        private val HOST_KEY = stringPreferencesKey("mqtt_host")
        private val PORT_KEY = stringPreferencesKey("mqtt_port")
        private val USERNAME_KEY = stringPreferencesKey("mqtt_username")
        private val PASSWORD_KEY = stringPreferencesKey("mqtt_password")
        private val CLIENT_ID_KEY = stringPreferencesKey("mqtt_client_id")
        private val TOPIC_KEY = stringPreferencesKey("mqtt_topic")
        private val IS_SECURE_KEY = booleanPreferencesKey("mqtt_is_secure")
        private val SELECTED_DEVICES_KEY = stringSetPreferencesKey("selected_devices")
    }

    val mqttConfigFlow: Flow<MqttConfig> = context.dataStore.data.map { preferences ->
        MqttConfig(
            host = preferences[HOST_KEY] ?: "",
            port = preferences[PORT_KEY] ?: "1883",
            username = preferences[USERNAME_KEY] ?: "",
            password = preferences[PASSWORD_KEY] ?: "",
            clientId = preferences[CLIENT_ID_KEY] ?: "",
            topic = preferences[TOPIC_KEY] ?: "",
            isSecure = preferences[IS_SECURE_KEY] ?: false
        )
    }

    val selectedDevicesFlow: Flow<Set<String>> = context.dataStore.data.map { preferences ->
        preferences[SELECTED_DEVICES_KEY] ?: emptySet()
    }

    suspend fun saveMqttConfig(config: MqttConfig) {
        context.dataStore.edit { preferences ->
            preferences[HOST_KEY] = config.host
            preferences[PORT_KEY] = config.port
            preferences[USERNAME_KEY] = config.username
            preferences[PASSWORD_KEY] = config.password
            preferences[CLIENT_ID_KEY] = config.clientId
            preferences[TOPIC_KEY] = config.topic
            preferences[IS_SECURE_KEY] = config.isSecure
        }
    }

    suspend fun saveSelectedDevices(devices: List<BluetoothDevice>) {
        val selectedAddresses = devices.filter { it.isSelected }.map { "${it.name}|${it.address}" }.toSet()
        context.dataStore.edit { preferences ->
            preferences[SELECTED_DEVICES_KEY] = selectedAddresses
        }
    }
    
    suspend fun removeSelectedDevice(device: BluetoothDevice) {
        context.dataStore.edit { preferences ->
            val currentDevices = preferences[SELECTED_DEVICES_KEY] ?: emptySet()
            val deviceKey = "${device.name}|${device.address}"
            val updatedDevices = currentDevices - deviceKey
            preferences[SELECTED_DEVICES_KEY] = updatedDevices
        }
    }
}
