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
    val manufacturerData: String? = null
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
}
