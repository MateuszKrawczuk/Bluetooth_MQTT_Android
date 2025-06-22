package org.pw.mateuszkrawczuk.bluetoothmqttproxy.viewmodel


import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.polidea.rxandroidble3.RxBleClient
import com.polidea.rxandroidble3.scan.ScanFilter
import com.polidea.rxandroidble3.scan.ScanSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.data.MqttConfigDataStore
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.BluetoothDevice
import timber.log.Timber
import javax.inject.Inject


class MainActivityViewModel @Inject constructor (
    val rxBleClient: RxBleClient,
    private val mqttConfigDataStore: MqttConfigDataStore
) : ViewModel() {

    val deviceList = mutableStateListOf<BluetoothDevice>()
    val scanCounter = mutableStateOf(0)
    val isSavingDevices = mutableStateOf(false)
    val saveDevicesSuccess = mutableStateOf(false)

    init {
        loadSelectedDevices()
    }

    private fun loadSelectedDevices() {
        mqttConfigDataStore.selectedDevicesFlow
            .onEach { selectedAddresses ->
                // Update existing devices with selection state
                val updatedDevices = deviceList.map { device ->
                    val deviceKey = "${device.name}|${device.address}"
                    device.copy(isSelected = selectedAddresses.contains(deviceKey))
                }
                deviceList.clear()
                deviceList.addAll(updatedDevices)
                Timber.d("Loaded selected devices: $selectedAddresses")
            }
            .launchIn(viewModelScope)
    }

    fun scan() {
        viewModelScope.launch {
            _scan()
        }
    }

    fun toggleDeviceSelection(device: BluetoothDevice) {
        val index = deviceList.indexOf(device)
        if (index != -1) {
            deviceList[index] = device.copy(isSelected = !device.isSelected)
        }
    }

    fun saveSelectedDevices() {
        viewModelScope.launch {
            try {
                isSavingDevices.value = true
                saveDevicesSuccess.value = false
                
                mqttConfigDataStore.saveSelectedDevices(deviceList.toList())
                
                saveDevicesSuccess.value = true
                Timber.d("Selected devices saved successfully")
            } catch (e: Exception) {
                Timber.e(e, "Failed to save selected devices")
                saveDevicesSuccess.value = false
            } finally {
                isSavingDevices.value = false
            }
        }
    }

    fun clearSaveDevicesSuccess() {
        saveDevicesSuccess.value = false
    }

    fun removeDevice(device: BluetoothDevice) {
        deviceList.remove(device)
    }

    fun cleanDeviceList() {
        deviceList.clear()
    }

    /**
     * Scans for BLE devices
     *
     */
    suspend fun _scan() {
        Timber.i("Prepare to scan...")
        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        val scanFilter: ScanFilter = ScanFilter.Builder().build()
        val x = rxBleClient.scanBleDevices(scanSettings, scanFilter)
        Timber.i( "scan: $x")
        val result = x.subscribe(
            { scanResult ->
                // Process scan result here.
                Timber.i("scan: $scanResult")
                Log.i("", "scan: $scanResult")
                val newDevice = BluetoothDevice(
                    scanResult.bleDevice.name ?: "Unknown",
                    scanResult.bleDevice.macAddress
                )
                val existingDevice = deviceList.find { it.address == newDevice.address }

                if (existingDevice == null) {
                    // If the device does not exist in the list, add it
                    deviceList.add(newDevice)
                } else if (existingDevice.name == "Unknown" && newDevice.name != "Unknown") {
                    // If the device exists and its name is "Unknown", update the name
                    val updatedDevice = existingDevice.copy(name = newDevice.name)
                    deviceList[deviceList.indexOf(existingDevice)] = updatedDevice
                }
            },
            { throwable ->
                // Handle an error here.
                Timber.i( "scan: $throwable")
            }
        )
        scanCounter.value = 5
        while (scanCounter.value > 0) {
            delay(1000)
            scanCounter.value -= 1
        }
        result.dispose()

    }
}
