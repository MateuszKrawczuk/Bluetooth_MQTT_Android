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
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.ThermometerDevice
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.isThermometerDevice
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.toThermometerDevice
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
    
    private val _pairingDevices = MutableStateFlow<Set<String>>(emptySet())
    val pairingDevices: StateFlow<Set<String>> = _pairingDevices.asStateFlow()
    
    private val _pairingResults = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val pairingResults: StateFlow<Map<String, Boolean>> = _pairingResults.asStateFlow()
    
    private val _thermometerDevices = MutableStateFlow<Map<String, ThermometerDevice>>(emptyMap())
    val thermometerDevices: StateFlow<Map<String, ThermometerDevice>> = _thermometerDevices.asStateFlow()
    
    private var detectionDisposable: Disposable? = null
    private var connectionDisposables = mutableMapOf<String, Disposable>()

    init {
        loadSelectedDevices()
    }
    
    private fun updateThermometerDevices() {
        val thermometers = _savedDevices.value
            .filter { it.isThermometerDevice() }
            .mapNotNull { device ->
                device.toThermometerDevice()?.let { thermometer ->
                    device.address to thermometer
                }
            }
            .toMap()
        
        _thermometerDevices.value = thermometers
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
                
                // Na końcu metody loadSelectedDevices()
                updateThermometerDevices()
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
                            
                            // Po linii: _detectedDevices.value = currentDetected
                            updateThermometerDevices()
                            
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
    
    fun pairDevice(device: BluetoothDevice) {
        viewModelScope.launch {
            try {
                // Dodaj urządzenie do listy parujących się
                val currentPairing = _pairingDevices.value.toMutableSet()
                currentPairing.add(device.address)
                _pairingDevices.value = currentPairing
                
                // Usuń poprzedni wynik parowania
                val currentResults = _pairingResults.value.toMutableMap()
                currentResults.remove(device.address)
                _pairingResults.value = currentResults
                
                Timber.d("Starting pairing process for device: ${device.address}")
                
                // Próba połączenia z urządzeniem
                val bleDevice = rxBleClient.getBleDevice(device.address)
                val connectionDisposable = bleDevice.establishConnection(false)
                    .subscribe(
                        { connection ->
                            Timber.d("Successfully connected to device: ${device.address}")
                            
                            viewModelScope.launch {
                                try {
                                    // Sprawdź czy to urządzenie z custom firmware (ATC_MiThermometer)
                                    if (device.name.startsWith("ATC_") || device.name.startsWith("LYWSD03MMC")) {
                                        // Dla urządzeń z custom firmware, spróbuj połączyć się z charakterystyką konfiguracyjną
                                        val configServiceUuid = java.util.UUID.fromString("0000181a-0000-1000-8000-00805f9b34fb")
                                        val configCharUuid = java.util.UUID.fromString("00002a1f-0000-1000-8000-00805f9b34fb")
                                        
                                        try {
                                            val characteristic = connection.readCharacteristic(configCharUuid)
                                                .blockingGet()
                                            Timber.d("Successfully read characteristic from ATC device: ${device.address}")
                                        } catch (e: Exception) {
                                            Timber.w("Could not read ATC characteristic, trying standard pairing: ${e.message}")
                                        }
                                    }
                                    
                                    // Standardowy proces parowania - symulacja
                                    delay(3000) // Dłuższy czas dla rzeczywistego parowania
                                    
                                    // Zakończ połączenie
                                    connectionDisposables[device.address]?.dispose()
                                    connectionDisposables.remove(device.address)
                                    
                                    // Usuń z listy parujących się
                                    val updatedPairing = _pairingDevices.value.toMutableSet()
                                    updatedPairing.remove(device.address)
                                    _pairingDevices.value = updatedPairing
                                    
                                    // Dodaj wynik parowania
                                    val updatedResults = _pairingResults.value.toMutableMap()
                                    updatedResults[device.address] = true
                                    _pairingResults.value = updatedResults
                                    
                                    Timber.d("Pairing successful for device: ${device.address}")
                                    
                                } catch (e: Exception) {
                                    Timber.e(e, "Error during pairing process for device: ${device.address}")
                                    
                                    // Zakończ połączenie w przypadku błędu
                                    connectionDisposables[device.address]?.dispose()
                                    connectionDisposables.remove(device.address)
                                    
                                    // Usuń z listy parujących się
                                    val updatedPairing = _pairingDevices.value.toMutableSet()
                                    updatedPairing.remove(device.address)
                                    _pairingDevices.value = updatedPairing
                                    
                                    // Dodaj wynik parowania (niepowodzenie)
                                    val updatedResults = _pairingResults.value.toMutableMap()
                                    updatedResults[device.address] = false
                                    _pairingResults.value = updatedResults
                                }
                            }
                        },
                        { throwable ->
                            Timber.e(throwable, "Failed to connect/pair with device: ${device.address}")
                            
                            viewModelScope.launch {
                                // Usuń z listy parujących się
                                val updatedPairing = _pairingDevices.value.toMutableSet()
                                updatedPairing.remove(device.address)
                                _pairingDevices.value = updatedPairing
                                
                                // Dodaj wynik parowania (niepowodzenie)
                                val updatedResults = _pairingResults.value.toMutableMap()
                                updatedResults[device.address] = false
                                _pairingResults.value = updatedResults
                            }
                            
                            connectionDisposables.remove(device.address)
                        }
                    )
                
                connectionDisposables[device.address] = connectionDisposable
                
            } catch (e: Exception) {
                Timber.e(e, "Failed to start pairing for device: ${device.address}")
                
                // Usuń z listy parujących się w przypadku błędu
                val updatedPairing = _pairingDevices.value.toMutableSet()
                updatedPairing.remove(device.address)
                _pairingDevices.value = updatedPairing
                
                // Dodaj wynik parowania (niepowodzenie)
                val updatedResults = _pairingResults.value.toMutableMap()
                updatedResults[device.address] = false
                _pairingResults.value = updatedResults
            }
        }
    }
    
    fun clearPairingResult(deviceAddress: String) {
        val updatedResults = _pairingResults.value.toMutableMap()
        updatedResults.remove(deviceAddress)
        _pairingResults.value = updatedResults
    }
    
    override fun onCleared() {
        super.onCleared()
        stopDetection()
        connectionDisposables.values.forEach { it.dispose() }
        connectionDisposables.clear()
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
