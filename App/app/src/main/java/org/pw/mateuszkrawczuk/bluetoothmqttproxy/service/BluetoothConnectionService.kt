package org.pw.mateuszkrawczuk.bluetoothmqttproxy.service

import com.polidea.rxandroidble3.RxBleClient
import io.reactivex.rxjava3.disposables.Disposable
import kotlinx.coroutines.delay
import org.pw.mateuszkrawczuk.bluetoothmqttproxy.model.BluetoothDevice
import timber.log.Timber
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BluetoothConnectionService @Inject constructor(
    private val rxBleClient: RxBleClient
) {
    
    fun pairDevice(
        device: BluetoothDevice,
        onSuccess: () -> Unit,
        onError: (Throwable) -> Unit
    ): Disposable {
        val bleDevice = rxBleClient.getBleDevice(device.address)
        
        return bleDevice.establishConnection(false)
            .subscribe(
                { connection ->
                    Timber.d("Successfully connected to device: ${device.address}")
                    
                    // Sprawdź czy to urządzenie z custom firmware
                    if (device.name.startsWith("ATC_") || device.name.startsWith("LYWSD03MMC")) {
                        try {
                            val configServiceUuid = UUID.fromString("0000181a-0000-1000-8000-00805f9b34fb")
                            val configCharUuid = UUID.fromString("00002a1f-0000-1000-8000-00805f9b34fb")
                            
                            val characteristic = connection.readCharacteristic(configCharUuid)
                                .blockingGet()
                            Timber.d("Successfully read characteristic from ATC device: ${device.address}")
                        } catch (e: Exception) {
                            Timber.w("Could not read ATC characteristic: ${e.message}")
                        }
                    }
                    
                    onSuccess()
                },
                { throwable ->
                    Timber.e(throwable, "Failed to connect/pair with device: ${device.address}")
                    onError(throwable)
                }
            )
    }
}
