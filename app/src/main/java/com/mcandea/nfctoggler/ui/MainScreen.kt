package com.mcandea.nfctoggler.ui

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mcandea.nfctoggler.BluetoothMonitorService
import com.mcandea.nfctoggler.NfcController
import com.mcandea.nfctoggler.Settings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(context: Context) {
    val settings = remember { Settings(context) }
    var enabled by remember { mutableStateOf(settings.enabled) }
    var selectedAddress by remember { mutableStateOf(settings.targetDeviceAddress) }
    var selectedName by remember { mutableStateOf(settings.targetDeviceName ?: "Select a device") }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val hasBluetoothPermission = remember {
        context.checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
    }

    val nfcToggleSupported = remember { NfcController.isSupported() }

    val pairedDevices: List<BluetoothDevice> = remember {
        if (!hasBluetoothPermission) return@remember emptyList()
        try {
            context.getSystemService(BluetoothManager::class.java)
                ?.adapter?.bondedDevices?.toList() ?: emptyList()
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    val canEnable = hasBluetoothPermission && selectedAddress != null

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("NFC Toggler") })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            if (!nfcToggleSupported) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = "NFC toggle not available. Grant permission via ADB first (see below).",
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            if (!hasBluetoothPermission) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = "Bluetooth permission not granted. Restart the app and accept the permission.",
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Enable automation", style = MaterialTheme.typography.titleMedium)
                Switch(
                    checked = enabled,
                    enabled = canEnable && nfcToggleSupported,
                    onCheckedChange = { newValue ->
                        enabled = newValue
                        settings.enabled = newValue
                        if (newValue) {
                            BluetoothMonitorService.start(context)
                        } else {
                            BluetoothMonitorService.stop(context)
                        }
                    }
                )
            }

            Text("Bluetooth device to monitor:", style = MaterialTheme.typography.titleMedium)

            ExposedDropdownMenuBox(
                expanded = dropdownExpanded,
                onExpandedChange = { if (hasBluetoothPermission) dropdownExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedName,
                    onValueChange = {},
                    readOnly = true,
                    enabled = hasBluetoothPermission,
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth(),
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                    }
                )

                ExposedDropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false }
                ) {
                    pairedDevices.forEach { device ->
                        val deviceName = try {
                            device.name ?: device.address
                        } catch (_: SecurityException) {
                            device.address
                        }
                        DropdownMenuItem(
                            text = { Text(deviceName) },
                            onClick = {
                                selectedAddress = device.address
                                selectedName = deviceName
                                settings.targetDeviceAddress = device.address
                                settings.targetDeviceName = deviceName
                                dropdownExpanded = false
                            }
                        )
                    }
                }
            }

            @Suppress("DEPRECATION")
            Divider()

            val nfcStatus = if (NfcController.isNfcEnabled(context)) "ON" else "OFF"
            Text(
                "Current NFC status: $nfcStatus",
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                "NFC turns OFF when connected to car, ON when disconnected",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.weight(1f))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Text(
                    text = "One-time setup via ADB:\nadb shell pm grant\n  com.mcandea.nfctoggler\n  android.permission.WRITE_SECURE_SETTINGS",
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
    }
}
