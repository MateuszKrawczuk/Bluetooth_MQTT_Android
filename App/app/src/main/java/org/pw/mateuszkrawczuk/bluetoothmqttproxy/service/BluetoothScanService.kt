package org.pw.mateuszkrawczuk.bluetoothmqttproxy.service

import com.polidea.rxandroidble3.RxBleClient
import com.polidea.rxandroidble3.scan.ScanFilter
import com.polidea.rxandroidble3.scan.ScanSettings
import io.reactivex.rxjava3.disposables.Disposable
import kotlinx.coroutines.delay
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.BluetoothDevice
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BluetoothScanService @Inject constructor(
    private val rxBleClient: RxBleClient
) {
    
    fun startScan(
        onDeviceFound: (BluetoothDevice) -> Unit,
        onError: (Throwable) -> Unit
    ): Disposable {
        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        val scanFilter: ScanFilter = ScanFilter.Builder().build()
        
        return rxBleClient.scanBleDevices(scanSettings, scanFilter)
            .subscribe(
                { scanResult ->
                    val device = BluetoothDevice(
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
                    onDeviceFound(device)
                },
                { throwable ->
                    Timber.e(throwable, "Scan error")
                    onError(throwable)
                }
            )
    }
    
    suspend fun performTimedScan(
        durationMs: Long,
        onDeviceFound: (BluetoothDevice) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        val scanDisposable = startScan(onDeviceFound, onError)
        delay(durationMs)
        scanDisposable.dispose()
    }
}
