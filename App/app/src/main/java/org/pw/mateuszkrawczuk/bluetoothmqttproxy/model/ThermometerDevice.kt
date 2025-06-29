package org.pw.mateuszkrawczuk.bluetoothmqttproxy.model

data class ThermometerDevice(
    val bluetoothDevice: BluetoothDevice,
    val temperature: Double? = null,
    val humidity: Double? = null,
    val batteryLevel: Int? = null,
    val batteryVoltage: Double? = null,
    val firmwareVersion: String? = null,
    val advertisingFormat: String? = null
) {
    val name: String get() = bluetoothDevice.name
    val address: String get() = bluetoothDevice.address
    val rssi: Int? get() = bluetoothDevice.rssi
    val lastUpdateTime: Long get() = bluetoothDevice.lastUpdateTime
    
    fun isXiaomiThermometer(): Boolean {
        return name.contains("LYWSD03MMC", ignoreCase = true) ||
               name.contains("MHO-C401", ignoreCase = true) ||
               name.contains("CGG1", ignoreCase = true) ||
               name.contains("CGDK2", ignoreCase = true) ||
               name.contains("MJWSD05MMC", ignoreCase = true) ||
               name.startsWith("ATC_")
    }
    
    fun getTemperatureString(): String {
        return temperature?.let { "%.1f°C".format(it) } ?: "N/A"
    }
    
    fun getHumidityString(): String {
        return humidity?.let { "%.1f%%".format(it) } ?: "N/A"
    }
    
    fun getBatteryString(): String {
        return when {
            batteryLevel != null -> "$batteryLevel%"
            batteryVoltage != null -> "%.2fV".format(batteryVoltage)
            else -> "N/A"
        }
    }
    
    fun getLastUpdateString(): String {
        val now = System.currentTimeMillis()
        val diff = now - lastUpdateTime
        return when {
            diff < 60000 -> "Teraz"
            diff < 3600000 -> "${diff / 60000} min temu"
            diff < 86400000 -> "${diff / 3600000} godz. temu"
            else -> "${diff / 86400000} dni temu"
        }
    }
    
    fun hasValidData(): Boolean {
        return temperature != null || humidity != null
    }
    
    fun getDataAge(): Long {
        return System.currentTimeMillis() - lastUpdateTime
    }
    
    fun isDataFresh(maxAgeMs: Long = 300000): Boolean { // 5 minut domyślnie
        return getDataAge() < maxAgeMs
    }
    
    companion object {
        fun fromBluetoothDevice(device: BluetoothDevice): ThermometerDevice? {
            return if (device.isThermometerDevice()) {
                ThermometerDevice(
                    bluetoothDevice = device,
                    temperature = device.temperature,
                    humidity = device.humidity,
                    batteryLevel = device.batteryLevel,
                    batteryVoltage = device.batteryVoltage,
                    firmwareVersion = device.firmwareVersion,
                    advertisingFormat = device.advertisingFormat
                )
            } else null
        }
    }
}
