package org.pw.mateuszkrawczuk.bluetoothmqttproxy.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.data.MqttConfigDataStore
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.BluetoothDevice
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.ThermometerDevice
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.isThermometerDevice
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.toThermometerDevice
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceRepository @Inject constructor(
    private val mqttConfigDataStore: MqttConfigDataStore
) {
    
    val savedDevicesFlow: Flow<List<BluetoothDevice>> = mqttConfigDataStore.selectedDevicesFlow
        .map { selectedAddresses ->
            selectedAddresses.map { deviceKey ->
                val parts = deviceKey.split("|")
                if (parts.size == 2) {
                    BluetoothDevice(name = parts[0], address = parts[1], isSelected = true)
                } else {
                    BluetoothDevice(name = "Unknown", address = deviceKey, isSelected = true)
                }
            }
        }
    
    val thermometerDevicesFlow: Flow<Map<String, ThermometerDevice>> = savedDevicesFlow
        .map { devices ->
            devices
                .filter { it.isThermometerDevice() }
                .mapNotNull { device ->
                    device.toThermometerDevice()?.let { thermometer ->
                        device.address to thermometer
                    }
                }
                .toMap()
        }
    
    suspend fun saveSelectedDevices(devices: List<BluetoothDevice>) {
        try {
            mqttConfigDataStore.saveSelectedDevices(devices)
            Timber.d("Selected devices saved successfully")
        } catch (e: Exception) {
            Timber.e(e, "Failed to save selected devices")
            throw e
        }
    }
    
    suspend fun removeSavedDevice(device: BluetoothDevice) {
        try {
            mqttConfigDataStore.removeSelectedDevice(device)
            Timber.d("Removed saved device: ${device.address}")
        } catch (e: Exception) {
            Timber.e(e, "Failed to remove saved device")
            throw e
        }
    }
}
