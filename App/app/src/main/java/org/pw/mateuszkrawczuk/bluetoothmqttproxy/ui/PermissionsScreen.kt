package org.pw.mateuszkrawczuk.bluetoothmqttproxy.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.MultiplePermissionsState

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun PermissionsScreen(
    permissionsState: MultiplePermissionsState,
    onPermissionsGranted: () -> Unit
) {
    if (permissionsState.allPermissionsGranted) {
        onPermissionsGranted()
        return
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "Wymagane uprawnienia",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        val allPermissionsRevoked = permissionsState.permissions.size == permissionsState.revokedPermissions.size
        
        val textToShow = if (!allPermissionsRevoked) {
            "Dziękujemy za przyznanie uprawnień do przybliżonej lokalizacji. " +
                    "Aby w pełni korzystać z aplikacji, potrzebujemy również dostępu do dokładnej lokalizacji."
        } else if (permissionsState.shouldShowRationale) {
            "Dostęp do lokalizacji jest wymagany do skanowania urządzeń Bluetooth. " +
                    "Proszę przyznać uprawnienia do lokalizacji."
        } else {
            "Ta funkcja wymaga uprawnień do lokalizacji i Bluetooth"
        }
        
        Text(
            text = textToShow,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        val buttonText = if (!allPermissionsRevoked) {
            "Zezwól na dokładną lokalizację"
        } else {
            "Przyznaj uprawnienia"
        }
        
        Button(
            onClick = { permissionsState.launchMultiplePermissionRequest() },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(buttonText)
        }
    }
}
