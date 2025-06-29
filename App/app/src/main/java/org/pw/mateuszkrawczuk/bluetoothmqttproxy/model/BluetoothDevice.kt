package org.pw.mateuszkrawczuk.bluetoothmqttproxy.model

data class BluetoothDevice(
    val name: String,
    val address: String,
    val isSelected: Boolean = false,
    val rssi: Int? = null,
    val isDetected: Boolean = false,
    val txPowerLevel: Int? = null,
    val bondState: Int? = null,
    val deviceType: Int? = null,
    val services: List<String> = emptyList(),
    val manufacturerData: String? = null,
    val temperature: Double? = null,
    val humidity: Double? = null,
    val batteryLevel: Int? = null,
    val batteryVoltage: Double? = null,
    val lastUpdateTime: Long = System.currentTimeMillis(),
    val isThermometer: Boolean = false,
    val firmwareVersion: String? = null,
    val advertisingFormat: String? = null
) {
    override fun toString(): String {
        return "BluetoothDevice(name='$name', address='$address', isSelected=$isSelected, rssi=$rssi, isDetected=$isDetected)"
    }
    
    fun getSignalStrengthDescription(): String {
        return when {
            rssi == null -> "Nieznana"
            rssi >= -50 -> "Bardzo silny"
            rssi >= -60 -> "Silny"
            rssi >= -70 -> "Średni"
            rssi >= -80 -> "Słaby"
            else -> "Bardzo słaby"
        }
    }
    
    fun getBondStateDescription(): String {
        return when (bondState) {
            10 -> "Niepołączony" // BOND_NONE
            11 -> "Łączenie..." // BOND_BONDING
            12 -> "Połączony" // BOND_BONDED
            else -> "Nieznany"
        }
    }
    
    fun getDeviceTypeDescription(): String {
        return when (deviceType) {
            1 -> "Classic" // DEVICE_TYPE_CLASSIC
            2 -> "Low Energy" // DEVICE_TYPE_LE
            3 -> "Dual Mode" // DEVICE_TYPE_DUAL
            else -> "Nieznany"
        }
    }
    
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
}
