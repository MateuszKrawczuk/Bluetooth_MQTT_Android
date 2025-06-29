package org.pw.mateuszkrawczuk.bluetoothmqttproxy.viewmodel

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.manager.DeviceManager
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.BluetoothDevice
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.repository.DeviceRepository
import timber.log.Timber
import javax.inject.Inject

class MainActivityViewModel @Inject constructor(
    private val deviceManager: DeviceManager,
    private val deviceRepository: DeviceRepository
) : ViewModel() {

    // Deleguj właściwości do DeviceManager
    val deviceList = deviceManager.deviceList
    val detectedDevices = deviceManager.detectedDevices
    val pairingDevices = deviceManager.pairingDevices
    val pairingResults = deviceManager.pairingResults
    val isDetecting = deviceManager.isDetecting
    
    // Repository flows
    val savedDevices = deviceRepository.savedDevicesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )
    
    val thermometerDevices = deviceRepository.thermometerDevicesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyMap()
    )
    
    // UI state
    val scanCounter = mutableStateOf(0)
    val isSavingDevices = mutableStateOf(false)
    val saveDevicesSuccess = mutableStateOf(false)
    val hasPerformedInitialScan = mutableStateOf(false)
    val isAutoScanning = mutableStateOf(false)
    
    // Pairing state
    val isPairingDevices = mutableStateOf(false)
    val pairingProgress = mutableStateOf(0f)
    
    // Deleguj metody do DeviceManager
    fun startDetection() = deviceManager.startDetection()
    fun stopDetection() = deviceManager.stopDetection()
    fun toggleDeviceSelection(device: BluetoothDevice) = deviceManager.toggleDeviceSelection(device)
    fun removeDevice(device: BluetoothDevice) = deviceManager.removeDevice(device)
    fun cleanDeviceList() = deviceManager.cleanDeviceList()
    fun pairDevice(device: BluetoothDevice) = deviceManager.pairDevice(device, viewModelScope)
    fun clearPairingResult(deviceAddress: String) = deviceManager.clearPairingResult(deviceAddress)
    
    fun performInitialScan() {
        if (!hasPerformedInitialScan.value && !isAutoScanning.value) {
            viewModelScope.launch {
                isAutoScanning.value = true
                deviceManager.performTimedScan(3000)
                hasPerformedInitialScan.value = true
                isAutoScanning.value = false
            }
        }
    }
    
    fun scan() {
        viewModelScope.launch {
            scanCounter.value = 5
            deviceManager.performTimedScan(5000)
            while (scanCounter.value > 0) {
                delay(1000)
                scanCounter.value -= 1
            }
        }
    }
    
    fun saveSelectedDevices() {
        viewModelScope.launch {
            try {
                isSavingDevices.value = true
                saveDevicesSuccess.value = false
                
                deviceRepository.saveSelectedDevices(deviceList.toList())
                
                saveDevicesSuccess.value = true
            } catch (e: Exception) {
                saveDevicesSuccess.value = false
            } finally {
                isSavingDevices.value = false
            }
        }
    }
    
    fun removeSavedDevice(device: BluetoothDevice) {
        viewModelScope.launch {
            try {
                deviceRepository.removeSavedDevice(device)
            } catch (e: Exception) {
                Timber.e(e, "Failed to remove saved device")
            }
        }
    }
    
    fun clearSaveDevicesSuccess() {
        saveDevicesSuccess.value = false
    }
    
    fun pairSelectedDevices() {
        viewModelScope.launch {
            try {
                isPairingDevices.value = true
                pairingProgress.value = 0f
                
                val selectedDevices = deviceList.filter { it.isSelected }
                val totalDevices = selectedDevices.size
                
                if (totalDevices == 0) {
                    isPairingDevices.value = false
                    return@launch
                }
                
                selectedDevices.forEachIndexed { index, device ->
                    pairDevice(device)
                    pairingProgress.value = (index + 1).toFloat() / totalDevices.toFloat()
                    
                    // Wait a bit between pairing attempts
                    delay(1000)
                }
                
            } catch (e: Exception) {
                Timber.e(e, "Failed to pair selected devices")
            } finally {
                isPairingDevices.value = false
                pairingProgress.value = 0f
            }
        }
    }
    
    fun clearAllPairingResults() {
        viewModelScope.launch {
            deviceManager.clearAllPairingResults()
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        deviceManager.dispose()
    }
}
