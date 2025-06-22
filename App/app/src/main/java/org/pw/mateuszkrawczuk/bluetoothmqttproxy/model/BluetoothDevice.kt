package org.pw.mateuszkrawczuk.bluetoothmqttproxy.model

data class BluetoothDevice(
    val name: String,
    val address: String,
    val isSelected: Boolean = false,
    val rssi: Int? = null,
    val isDetected: Boolean = false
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
}
