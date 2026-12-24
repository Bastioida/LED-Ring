package com.ledring.controller.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ledring.controller.model.BluetoothDeviceUi
import com.ledring.controller.model.ConnectionState
import com.ledring.controller.ui.theme.AppColors

private val MacRegex = Regex("^([0-9A-Fa-f]{2}[:-]){5}[0-9A-Fa-f]{2}$")

@Composable
fun BluetoothDeviceDialog(
    pairedDevices: List<BluetoothDeviceUi>,
    discoveredDevices: List<BluetoothDeviceUi>,
    isScanning: Boolean,
    initialMac: String,
    connectionState: ConnectionState,
    onConnect: (BluetoothDeviceUi) -> Unit,
    onConnectByMac: (String) -> Unit,
    onDisconnect: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    var manualMac by remember(initialMac) { mutableStateOf(initialMac) }
    val normalizedMac = manualMac.trim().uppercase().replace('-', ':')
    val isMacValid = MacRegex.matches(normalizedMac)

    val pairedAddresses = remember(pairedDevices) {
        pairedDevices.map { it.address.uppercase() }.toSet()
    }
    val newDevices = remember(discoveredDevices, pairedAddresses) {
        discoveredDevices.filter { it.address.uppercase() !in pairedAddresses }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.HeaderBg,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = RoundedCornerShape(14.dp),
        title = {
            Column {
                Text(
                    text = "Bluetooth-Gerät wählen (HC-05)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Bluetooth Classic (SPP) & BLE UART · Auto-Erkennung",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.TextDim
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live-Scan Steuerung (umgeht Samsung/Xiaomi Einstellungs-Filter!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = if (isScanning) onStopScan else onStartScan,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isScanning) AppColors.Surface3 else MaterialTheme.colorScheme.primary,
                            contentColor = if (isScanning) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(9.dp)
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Suche läuft… (Stopp)", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Text("Nach HC-05 suchen", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Scrollbare Geräteliste (Gefunden + Gekoppelt)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (newDevices.isNotEmpty()) {
                        item(key = "header_found") {
                            Text(
                                text = "NEU GEFUNDEN (Classic SPP & BLE)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(newDevices, key = { "new_${it.address}" }) { dev ->
                            DeviceRowCard(
                                device = dev,
                                isConnectedToThis = false,
                                actionLabel = if (dev.isBle) "Verbinden" else "Koppeln",
                                onConnect = { onConnect(dev) },
                                onDisconnect = onDisconnect
                            )
                        }
                    }

                    item(key = "header_paired") {
                        Text(
                            text = "GEKOPPELTE GERÄTE",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppColors.TextDim
                        )
                    }

                    if (pairedDevices.isEmpty()) {
                        item(key = "empty_paired") {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isScanning) {
                                        "Suche nach HC-05 läuft… (stelle sicher, dass die rote LED am HC-05 schnell blinkt)."
                                    } else {
                                        "Noch kein HC-05 gekoppelt. Tippe oben auf „Nach HC-05 suchen“ oder gib unten direkt die MAC-Adresse ein."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    } else {
                        items(pairedDevices, key = { "paired_${it.address}" }) { dev ->
                            val isConnectedToThis = connectionState is ConnectionState.Connected &&
                                connectionState.deviceAddress.equals(dev.address, ignoreCase = true)

                            DeviceRowCard(
                                device = dev,
                                isConnectedToThis = isConnectedToThis,
                                actionLabel = "Verbinden",
                                onConnect = { onConnect(dev) },
                                onDisconnect = onDisconnect
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Direkt-Verbindung über MAC-Adresse (100% zuverlässig auch bei strengen Samsung-Filtern)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "DIREKT PER MAC-ADRESSE (z. B. 44:9D:F2:AC:96:3E)",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.TextDim
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = manualMac,
                            onValueChange = { manualMac = it },
                            placeholder = {
                                Text(
                                    text = "XX:XX:XX:XX:XX:XX",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AppColors.TextDim
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        )

                        Button(
                            onClick = { onConnectByMac(normalizedMac) },
                            enabled = isMacValid,
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Go", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onRefresh,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = "Aktualisieren",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.Surface3,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Schließen", style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}

@Composable
private fun DeviceRowCard(
    device: BluetoothDeviceUi,
    isConnectedToThis: Boolean,
    actionLabel: String,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    val isHcModule = device.name.contains("HC-05", ignoreCase = true) ||
        device.name.contains("HC-06", ignoreCase = true)

    Surface(
        color = when {
            isConnectedToThis -> AppColors.ConnectedBg
            isHcModule -> AppColors.Surface2
            else -> MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            when {
                isConnectedToThis -> AppColors.ConnectedBorder
                isHcModule -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${device.address} · ${if (device.isBle) "BLE" else "SPP"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.TextDim
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (isConnectedToThis) {
                OutlinedButton(
                    onClick = onDisconnect,
                    modifier = Modifier.heightIn(min = 44.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    border = BorderStroke(1.dp, AppColors.LegalRedBorder),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Trennen", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Button(
                    onClick = onConnect,
                    modifier = Modifier.heightIn(min = 44.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
