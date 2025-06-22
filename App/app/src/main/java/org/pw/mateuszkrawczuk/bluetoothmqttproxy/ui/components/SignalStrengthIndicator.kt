package org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp

@Composable
fun SignalStrengthIndicator(
    rssi: Int?,
    modifier: Modifier = Modifier
) {
    val signalColor = when {
        rssi == null -> Color.Gray
        rssi >= -50 -> Color(0xFF4CAF50) // Zielony - bardzo silny
        rssi >= -60 -> Color(0xFF8BC34A) // Jasnozielony - silny
        rssi >= -70 -> Color(0xFFFF9800) // Pomarańczowy - średni
        rssi >= -80 -> Color(0xFFFF5722) // Czerwono-pomarańczowy - słaby
        else -> Color(0xFFF44336) // Czerwony - bardzo słaby
    }
    
    val signalStrength = when {
        rssi == null -> 0
        rssi >= -50 -> 5
        rssi >= -60 -> 4
        rssi >= -70 -> 3
        rssi >= -80 -> 2
        else -> 1
    }
    
    Canvas(
        modifier = modifier.size(width = 24.dp, height = 16.dp)
    ) {
        drawSignalBars(signalStrength, signalColor)
    }
}

private fun DrawScope.drawSignalBars(strength: Int, color: Color) {
    val barWidth = size.width / 6
    val barSpacing = barWidth * 0.3f
    val maxHeight = size.height
    
    for (i in 1..5) {
        val barHeight = (maxHeight / 5) * i
        val x = (i - 1) * (barWidth + barSpacing)
        val barColor = if (i <= strength) color else Color.Gray.copy(alpha = 0.2f)
        
        drawRect(
            color = barColor,
            topLeft = androidx.compose.ui.geometry.Offset(x, maxHeight - barHeight),
            size = androidx.compose.ui.geometry.Size(barWidth, barHeight)
        )
    }
}
