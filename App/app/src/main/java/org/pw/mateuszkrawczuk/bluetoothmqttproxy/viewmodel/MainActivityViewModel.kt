package org.pw.mateuszkrawczuk.bluetoothmqttproxy.viewmodel


import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.polidea.rxandroidble3.RxBleClient
import com.polidea.rxandroidble3.scan.ScanFilter
import com.polidea.rxandroidble3.scan.ScanSettings
import io.reactivex.rxjava3.disposables.Disposable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val isDetecting = mutableStateOf(false)
    val hasPerformedInitialScan = mutableStateOf(false)
    val isAutoScanning = mutableStateOf(false)
    
    private val _savedDevices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    val savedDevices: StateFlow<List<BluetoothDevice>> = _savedDevices.asStateFlow()
    
    private val _detectedDevices = MutableStateFlow<Map<String, BluetoothDevice>>(emptyMap())
    val detectedDevices: StateFlow<Map<String, BluetoothDevice>> = _detectedDevices.asStateFlow()
    
    private var detectionDisposable: Disposable? = null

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
                
                // Update saved devices list
                val savedDevicesList = selectedAddresses.map { deviceKey ->
                    val parts = deviceKey.split("|")
                    if (parts.size == 2) {
                        BluetoothDevice(name = parts[0], address = parts[1], isSelected = true)
                    } else {
                        BluetoothDevice(name = "Unknown", address = deviceKey, isSelected = true)
                    }
                }
                _savedDevices.value = savedDevicesList
                
                Timber.d("Loaded selected devices: $selectedAddresses")
            }
            .launchIn(viewModelScope)
    }

    fun scan() {
        viewModelScope.launch {
            _scan()
        }
    }

    fun performInitialScan() {
        if (!hasPerformedInitialScan.value && !isAutoScanning.value) {
            viewModelScope.launch {
                isAutoScanning.value = true
                _autoScan()
                hasPerformedInitialScan.value = true
                isAutoScanning.value = false
            }
        }
    }

    private suspend fun _autoScan() {
        Timber.i("Starting automatic initial scan...")
        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        val scanFilter: ScanFilter = ScanFilter.Builder().build()
        val scanSubscription = rxBleClient.scanBleDevices(scanSettings, scanFilter)
        
        val result = scanSubscription.subscribe(
            { scanResult ->
                Timber.i("Auto scan result: $scanResult")
                val newDevice = BluetoothDevice(
                    name = scanResult.bleDevice.name ?: "Unknown",
                    address = scanResult.bleDevice.macAddress,
                    rssi = scanResult.rssi,
                    txPowerLevel = scanResult.scanRecord?.txPowerLevel,
                    services = scanResult.scanRecord?.serviceUuids?.map { it.toString() } ?: emptyList(),
                    manufacturerData = scanResult.scanRecord?.manufacturerSpecificData?.let { data ->
                        if (data.size() > 0) {
                            data.keyAt(0).toString() + ": " + data.valueAt(0).joinToString(" ") { "%02x".format(it) }
                        } else null
                    }
                )
                val existingDeviceIndex = deviceList.indexOfFirst { it.address == newDevice.address }

                if (existingDeviceIndex == -1) {
                    // Device doesn't exist, add it
                    deviceList.add(newDevice)
                } else {
                    // Device exists, update it with new RSSI and name if better
                    val existingDevice = deviceList[existingDeviceIndex]
                    val updatedDevice = existingDevice.copy(
                        name = if (existingDevice.name == "Unknown" && newDevice.name != "Unknown") 
                            newDevice.name else existingDevice.name,
                        rssi = newDevice.rssi
                    )
                    deviceList[existingDeviceIndex] = updatedDevice
                }
            },
            { throwable ->
                Timber.e(throwable, "Auto scan error")
            }
        )
        
        // Scan for 3 seconds
        delay(3000)
        result.dispose()
        Timber.i("Auto scan completed")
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
    
    fun startDetection() {
        if (isDetecting.value) return
        
        viewModelScope.launch {
            try {
                isDetecting.value = true
                _detectedDevices.value = emptyMap()
                
                val scanSettings = ScanSettings.Builder()
                    .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                    .build()
                val scanFilter: ScanFilter = ScanFilter.Builder().build()
                
                detectionDisposable = rxBleClient.scanBleDevices(scanSettings, scanFilter)
                    .subscribe(
                        { scanResult ->
                            val detectedDevice = BluetoothDevice(
                                name = scanResult.bleDevice.name ?: "Nieznane urządzenie",
                                address = scanResult.bleDevice.macAddress,
                                rssi = scanResult.rssi,
                                isDetected = true,
                                txPowerLevel = scanResult.scanRecord?.txPowerLevel,
                                services = scanResult.scanRecord?.serviceUuids?.map { it.toString() } ?: emptyList(),
                                manufacturerData = scanResult.scanRecord?.manufacturerSpecificData?.let { data ->
                                    if (data.size() > 0) {
                                        data.keyAt(0).toString() + ": " + data.valueAt(0).joinToString(" ") { "%02x".format(it) }
                                    } else null
                                }
                            )
                            val currentDetected = _detectedDevices.value.toMutableMap()
                            currentDetected[scanResult.bleDevice.macAddress] = detectedDevice
                            _detectedDevices.value = currentDetected
                            
                            Timber.d("Detected device: ${scanResult.bleDevice.macAddress}")
                        },
                        { throwable ->
                            Timber.e(throwable, "Detection error")
                            isDetecting.value = false
                        }
                    )
                
                Timber.d("Started device detection")
            } catch (e: Exception) {
                Timber.e(e, "Failed to start detection")
                isDetecting.value = false
            }
        }
    }
    
    fun stopDetection() {
        detectionDisposable?.dispose()
        detectionDisposable = null
        isDetecting.value = false
        Timber.d("Stopped device detection")
    }
    
    fun removeSavedDevice(device: BluetoothDevice) {
        viewModelScope.launch {
            try {
                val currentSaved = _savedDevices.value.toMutableList()
                currentSaved.remove(device)
                _savedDevices.value = currentSaved
                
                // Update datastore
                mqttConfigDataStore.saveSelectedDevices(currentSaved)
                
                Timber.d("Removed saved device: ${device.address}")
            } catch (e: Exception) {
                Timber.e(e, "Failed to remove saved device")
            }
        }
    }
    
    fun refreshDeviceInfo(deviceAddress: String) {
        viewModelScope.launch {
            try {
                val scanSettings = ScanSettings.Builder()
                    .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                    .build()
                val scanFilter: ScanFilter = ScanFilter.Builder().build()
                
                val scanSubscription = rxBleClient.scanBleDevices(scanSettings, scanFilter)
                
                val result = scanSubscription.subscribe(
                    { scanResult ->
                        if (scanResult.bleDevice.macAddress == deviceAddress) {
                            val updatedDevice = BluetoothDevice(
                                name = scanResult.bleDevice.name ?: "Unknown",
                                address = scanResult.bleDevice.macAddress,
                                rssi = scanResult.rssi,
                                txPowerLevel = scanResult.scanRecord?.txPowerLevel,
                                services = scanResult.scanRecord?.serviceUuids?.map { it.toString() } ?: emptyList(),
                                manufacturerData = scanResult.scanRecord?.manufacturerSpecificData?.let { data ->
                                    if (data.size() > 0) {
                                        data.keyAt(0).toString() + ": " + data.valueAt(0).joinToString(" ") { "%02x".format(it) }
                                    } else null
                                }
                            )
                            
                            val existingDeviceIndex = deviceList.indexOfFirst { it.address == deviceAddress }
                            if (existingDeviceIndex != -1) {
                                val existingDevice = deviceList[existingDeviceIndex]
                                deviceList[existingDeviceIndex] = existingDevice.copy(
                                    name = if (existingDevice.name == "Unknown" && updatedDevice.name != "Unknown") 
                                        updatedDevice.name else existingDevice.name,
                                    rssi = updatedDevice.rssi,
                                    txPowerLevel = updatedDevice.txPowerLevel,
                                    services = updatedDevice.services,
                                    manufacturerData = updatedDevice.manufacturerData
                                )
                            }
                        }
                    },
                    { throwable ->
                        Timber.e(throwable, "Device refresh error")
                    }
                )
                
                // Skanuj przez 1 sekundę
                delay(1000)
                result.dispose()
            } catch (e: Exception) {
                Timber.e(e, "Failed to refresh device info")
            }
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        stopDetection()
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
                    name = scanResult.bleDevice.name ?: "Unknown",
                    address = scanResult.bleDevice.macAddress,
                    rssi = scanResult.rssi,
                    txPowerLevel = scanResult.scanRecord?.txPowerLevel,
                    services = scanResult.scanRecord?.serviceUuids?.map { it.toString() } ?: emptyList(),
                    manufacturerData = scanResult.scanRecord?.manufacturerSpecificData?.let { data ->
                        if (data.size() > 0) {
                            data.keyAt(0).toString() + ": " + data.valueAt(0).joinToString(" ") { "%02x".format(it) }
                        } else null
                    }
                )
                val existingDeviceIndex = deviceList.indexOfFirst { it.address == newDevice.address }

                if (existingDeviceIndex == -1) {
                    // If the device does not exist in the list, add it
                    deviceList.add(newDevice)
                } else {
                    // If the device exists, update it with new RSSI and name if better
                    val existingDevice = deviceList[existingDeviceIndex]
                    val updatedDevice = existingDevice.copy(
                        name = if (existingDevice.name == "Unknown" && newDevice.name != "Unknown") 
                            newDevice.name else existingDevice.name,
                        rssi = newDevice.rssi,
                        isSelected = existingDevice.isSelected, // Preserve selection state
                        txPowerLevel = newDevice.txPowerLevel,
                        services = newDevice.services,
                        manufacturerData = newDevice.manufacturerData
                    )
                    deviceList[existingDeviceIndex] = updatedDevice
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
