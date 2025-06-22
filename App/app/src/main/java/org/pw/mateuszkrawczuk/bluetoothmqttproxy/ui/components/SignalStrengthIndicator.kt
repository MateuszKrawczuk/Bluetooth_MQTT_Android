package org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SignalStrengthIndicator(
    rssi: Int?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Wskaźnik graficzny
        SignalBarsIndicator(rssi = rssi)
        
        // Wartość numeryczna z kolorowym tłem
        rssi?.let { rssiValue ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(getSignalColor(rssiValue).copy(alpha = 0.2f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${rssiValue} dBm",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = getSignalColor(rssiValue)
                )
            }
        } ?: Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Gray.copy(alpha = 0.2f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = "? dBm",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = Color.Gray
            )
        }
        
        // Opis tekstowy
        Text(
            text = getSignalStrengthDescription(rssi),
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.sp
            ),
            color = rssi?.let { getSignalColor(it) } ?: Color.Gray
        )
    }
}

@Composable
private fun SignalBarsIndicator(
    rssi: Int?,
    modifier: Modifier = Modifier
) {
    val signalColor = getSignalColor(rssi)
    val signalStrength = getSignalStrength(rssi)
    
    Canvas(
        modifier = modifier.size(width = 20.dp, height = 14.dp)
    ) {
        drawSignalBars(signalStrength, signalColor)
    }
}

private fun getSignalColor(rssi: Int?): Color {
    return when {
        rssi == null -> Color.Gray
        rssi >= -50 -> Color(0xFF4CAF50) // Zielony - bardzo silny
        rssi >= -60 -> Color(0xFF8BC34A) // Jasnozielony - silny
        rssi >= -70 -> Color(0xFFFF9800) // Pomarańczowy - średni
        rssi >= -80 -> Color(0xFFFF5722) // Czerwono-pomarańczowy - słaby
        else -> Color(0xFFF44336) // Czerwony - bardzo słaby
    }
}

private fun getSignalStrength(rssi: Int?): Int {
    return when {
        rssi == null -> 0
        rssi >= -50 -> 5
        rssi >= -60 -> 4
        rssi >= -70 -> 3
        rssi >= -80 -> 2
        else -> 1
    }
}

private fun getSignalStrengthDescription(rssi: Int?): String {
    return when {
        rssi == null -> "Nieznana"
        rssi >= -50 -> "Bardzo silny"
        rssi >= -60 -> "Silny"
        rssi >= -70 -> "Średni"
        rssi >= -80 -> "Słaby"
        else -> "Bardzo słaby"
    }
}

private fun DrawScope.drawSignalBars(strength: Int, color: Color) {
    val barWidth = size.width / 7
    val barSpacing = barWidth * 0.4f
    val maxHeight = size.height
    
    for (i in 1..5) {
        val barHeight = (maxHeight / 5) * i
        val x = (i - 1) * (barWidth + barSpacing)
        val barColor = if (i <= strength) color else Color.Gray.copy(alpha = 0.3f)
        
        drawRect(
            color = barColor,
            topLeft = androidx.compose.ui.geometry.Offset(x, maxHeight - barHeight),
            size = androidx.compose.ui.geometry.Size(barWidth, barHeight)
        )
    }
}
