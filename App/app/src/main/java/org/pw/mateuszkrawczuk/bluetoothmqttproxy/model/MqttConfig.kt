package org.pw.mateuszkrawczuk.bluetoothmqttproxy.model

data class MqttConfig(
    val host: String = "",
    val port: String = "1883",
    val username: String = "",
    val password: String = "",
    val clientId: String = "",
    val topic: String = "",
    val isSecure: Boolean = false
)
