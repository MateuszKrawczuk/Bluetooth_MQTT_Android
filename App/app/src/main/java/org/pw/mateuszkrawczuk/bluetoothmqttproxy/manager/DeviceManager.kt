package org.pw.mateuszkrawczuk.bluetoothmqttproxy.manager

import androidx.compose.runtime.mutableStateListOf
import io.reactivex.rxjava3.disposables.Disposable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.BluetoothDevice
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.service.BluetoothConnectionService
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.service.BluetoothScanService
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceManager @Inject constructor(
    private val bluetoothScanService: BluetoothScanService,
    private val bluetoothConnectionService: BluetoothConnectionService
) {
    
    val deviceList = mutableStateListOf<BluetoothDevice>()
    
    private val _detectedDevices = MutableStateFlow<Map<String, BluetoothDevice>>(emptyMap())
    val detectedDevices: StateFlow<Map<String, BluetoothDevice>> = _detectedDevices.asStateFlow()
    
    private val _pairingDevices = MutableStateFlow<Set<String>>(emptySet())
    val pairingDevices: StateFlow<Set<String>> = _pairingDevices.asStateFlow()
    
    private val _pairingResults = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val pairingResults: StateFlow<Map<String, Boolean>> = _pairingResults.asStateFlow()
    
    private val _isDetecting = MutableStateFlow(false)
    val isDetecting: StateFlow<Boolean> = _isDetecting.asStateFlow()
    
    private var detectionDisposable: Disposable? = null
    private var connectionDisposables = mutableMapOf<String, Disposable>()
    
    fun updateDeviceInList(newDevice: BluetoothDevice) {
        val existingDeviceIndex = deviceList.indexOfFirst { it.address == newDevice.address }
        
        if (existingDeviceIndex == -1) {
            deviceList.add(newDevice)
        } else {
            val existingDevice = deviceList[existingDeviceIndex]
            val updatedDevice = existingDevice.copy(
                name = if (existingDevice.name == "Unknown" && newDevice.name != "Unknown") 
                    newDevice.name else existingDevice.name,
                rssi = newDevice.rssi,
                isSelected = existingDevice.isSelected,
                txPowerLevel = newDevice.txPowerLevel,
                services = newDevice.services,
                manufacturerData = newDevice.manufacturerData
            )
            deviceList[existingDeviceIndex] = updatedDevice
        }
    }
    
    fun startDetection() {
        if (_isDetecting.value) return
        
        _isDetecting.value = true
        _detectedDevices.value = emptyMap()
        
        detectionDisposable = bluetoothScanService.startScan(
            onDeviceFound = { device ->
                val detectedDevice = device.copy(isDetected = true)
                val currentDetected = _detectedDevices.value.toMutableMap()
                currentDetected[device.address] = detectedDevice
                _detectedDevices.value = currentDetected
                
                Timber.d("Detected device: ${device.address}")
            },
            onError = { throwable ->
                Timber.e(throwable, "Detection error")
                _isDetecting.value = false
            }
        )
        
        Timber.d("Started device detection")
    }
    
    fun stopDetection() {
        detectionDisposable?.dispose()
        detectionDisposable = null
        _isDetecting.value = false
        Timber.d("Stopped device detection")
    }
    
    fun pairDevice(device: BluetoothDevice, coroutineScope: CoroutineScope) {
        coroutineScope.launch {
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
                
                val connectionDisposable = bluetoothConnectionService.pairDevice(
                    device = device,
                    onSuccess = {
                        coroutineScope.launch {
                            // Usuń z listy parujących się
                            val updatedPairing = _pairingDevices.value.toMutableSet()
                            updatedPairing.remove(device.address)
                            _pairingDevices.value = updatedPairing
                            
                            // Dodaj wynik parowania
                            val updatedResults = _pairingResults.value.toMutableMap()
                            updatedResults[device.address] = true
                            _pairingResults.value = updatedResults
                            
                            connectionDisposables.remove(device.address)
                            Timber.d("Pairing successful for device: ${device.address}")
                        }
                    },
                    onError = { throwable ->
                        coroutineScope.launch {
                            // Usuń z listy parujących się
                            val updatedPairing = _pairingDevices.value.toMutableSet()
                            updatedPairing.remove(device.address)
                            _pairingDevices.value = updatedPairing
                            
                            // Dodaj wynik parowania (niepowodzenie)
                            val updatedResults = _pairingResults.value.toMutableMap()
                            updatedResults[device.address] = false
                            _pairingResults.value = updatedResults
                            
                            connectionDisposables.remove(device.address)
                        }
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
    
    fun toggleDeviceSelection(device: BluetoothDevice) {
        val index = deviceList.indexOf(device)
        if (index != -1) {
            deviceList[index] = device.copy(isSelected = !device.isSelected)
        }
    }
    
    fun removeDevice(device: BluetoothDevice) {
        deviceList.remove(device)
    }
    
    fun cleanDeviceList() {
        deviceList.clear()
    }
    
    suspend fun performTimedScan(durationMs: Long) {
        bluetoothScanService.performTimedScan(
            durationMs = durationMs,
            onDeviceFound = { device -> updateDeviceInList(device) },
            onError = { throwable -> Timber.e(throwable, "Timed scan error") }
        )
    }
    
    fun dispose() {
        stopDetection()
        connectionDisposables.values.forEach { it.dispose() }
        connectionDisposables.clear()
    }
}
