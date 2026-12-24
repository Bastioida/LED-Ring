package com.ledring.controller.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.ledring.controller.model.BluetoothDeviceUi
import com.ledring.controller.model.ConnectionState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.UUID

class BluetoothSppManager(private val context: Context) {

    companion object {
        /** Standard Serial Port Profile (SPP) UUID für HC-05 / HC-06 Bluetooth Classic */
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        manager?.adapter
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()

    @Volatile
    private var socket: BluetoothSocket? = null

    @Volatile
    private var outputStream: OutputStream? = null

    @Volatile
    private var pendingBondAddress: String? = null

    @Volatile
    private var pendingBondDeferred: CompletableDeferred<Boolean>? = null

    private var readerJob: Job? = null
    private var connectJob: Job? = null
    private var isReceiverRegistered: Boolean = false

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _incomingLines = MutableSharedFlow<String>(extraBufferCapacity = 64)
    val incomingLines: SharedFlow<String> = _incomingLines.asSharedFlow()

    private val _systemEvents = MutableSharedFlow<String>(extraBufferCapacity = 64)
    val systemEvents: SharedFlow<String> = _systemEvents.asSharedFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<BluetoothDeviceUi>>(emptyList())
    val discoveredDevices: StateFlow<List<BluetoothDeviceUi>> = _discoveredDevices.asStateFlow()

    private val _bondRefreshTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 16)
    val bondRefreshTrigger: SharedFlow<Unit> = _bondRefreshTrigger.asSharedFlow()

    private val discoveryReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device = extractBluetoothDevice(intent)
                    if (device != null && !device.address.isNullOrBlank()) {
                        val address = device.address
                        val rawName = if (hasConnectPermission()) device.name else null
                        val name = rawName?.takeIf { it.isNotBlank() } ?: "Unbekanntes Gerät"
                        val isPaired = if (hasConnectPermission()) {
                            device.bondState == BluetoothDevice.BOND_BONDED
                        } else {
                            false
                        }
                        val ui = BluetoothDeviceUi(name = name, address = address, isPaired = isPaired)
                        val current = _discoveredDevices.value.toMutableList()
                        val existingIdx = current.indexOfFirst { it.address.equals(address, ignoreCase = true) }
                        if (existingIdx >= 0) {
                            if (current[existingIdx].name == "Unbekanntes Gerät" && name != "Unbekanntes Gerät") {
                                current[existingIdx] = ui
                            } else {
                                current[existingIdx] = current[existingIdx].copy(isPaired = isPaired)
                            }
                        } else {
                            current.add(ui)
                        }
                        _discoveredDevices.value = sortDevices(current)
                    }
                }

                BluetoothAdapter.ACTION_DISCOVERY_STARTED -> {
                    _isScanning.value = true
                }

                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _isScanning.value = false
                }

                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                    val device = extractBluetoothDevice(intent)
                    val state = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.ERROR)
                    val prevState = intent.getIntExtra(BluetoothDevice.EXTRA_PREVIOUS_BOND_STATE, BluetoothDevice.ERROR)

                    if (state == BluetoothDevice.BOND_BONDED) {
                        _systemEvents.tryEmit("Bluetooth-Kopplung erfolgreich! Verbinde über SPP…")
                        _bondRefreshTrigger.tryEmit(Unit)
                        val target = pendingBondAddress
                        if (target != null && device?.address.equals(target, ignoreCase = true)) {
                            pendingBondDeferred?.complete(true)
                        }
                    } else if (state == BluetoothDevice.BOND_NONE && prevState == BluetoothDevice.BOND_BONDING) {
                        _systemEvents.tryEmit("Bluetooth-Kopplung wurde abgebrochen oder PIN war falsch.")
                        val target = pendingBondAddress
                        if (target != null && device?.address.equals(target, ignoreCase = true)) {
                            pendingBondDeferred?.complete(false)
                        }
                    }
                }
            }
        }
    }

    private fun extractBluetoothDevice(intent: Intent): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasScanPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_SCAN
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    private fun sortDevices(list: List<BluetoothDeviceUi>): List<BluetoothDeviceUi> {
        return list.sortedWith(
            compareByDescending<BluetoothDeviceUi> {
                it.name.contains("HC-05", ignoreCase = true) ||
                    it.name.contains("HC-06", ignoreCase = true) ||
                    it.name.contains("Arduino", ignoreCase = true)
            }.thenByDescending {
                it.name != "Unbekanntes Gerät"
            }.thenBy { it.name.lowercase() }
        )
    }

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDeviceUi> {
        if (!hasConnectPermission()) return emptyList()
        val adapter = bluetoothAdapter ?: return emptyList()
        val bonded = adapter.bondedDevices ?: return emptyList()

        return sortDevices(
            bonded.map { dev ->
                BluetoothDeviceUi(
                    name = dev.name?.takeIf { it.isNotBlank() } ?: "Unbekanntes Gerät",
                    address = dev.address,
                    isPaired = true
                )
            }
        )
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery() {
        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _systemEvents.tryEmit("Bluetooth ist ausgeschaltet – bitte zuerst aktivieren.")
            return
        }
        if (!hasScanPermission()) {
            _systemEvents.tryEmit("Scan-Berechtigung fehlt – bitte Bluetooth-Suche erlauben.")
            return
        }

        ensureReceiverRegistered()
        _discoveredDevices.value = emptyList()

        if (adapter.isDiscovering) {
            adapter.cancelDiscovery()
        }
        val started = adapter.startDiscovery()
        _isScanning.value = started
        if (started) {
            _systemEvents.tryEmit("Bluetooth Classic Suche gestartet (HC-05 wird gesucht)…")
        } else {
            _systemEvents.tryEmit("Bluetooth-Suche konnte nicht gestartet werden (ggf. Standort kurz einschalten).")
        }
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        val adapter = bluetoothAdapter
        if (adapter != null && hasScanPermission()) {
            try {
                if (adapter.isDiscovering) {
                    adapter.cancelDiscovery()
                }
            } catch (_: SecurityException) {
            }
        }
        _isScanning.value = false
    }

    private fun ensureReceiverRegistered() {
        if (isReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            discoveryReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
        isReceiverRegistered = true
    }

    private fun unregisterReceiverSafe() {
        if (!isReceiverRegistered) return
        try {
            context.unregisterReceiver(discoveryReceiver)
        } catch (_: IllegalArgumentException) {
        }
        isReceiverRegistered = false
    }

    @SuppressLint("MissingPermission")
    fun connect(deviceAddress: String, onConnectedCallback: (() -> Unit)? = null) {
        if (!hasConnectPermission()) {
            _connectionState.value = ConnectionState.Error("Bluetooth-Berechtigung fehlt")
            _systemEvents.tryEmit("Fehler: BLUETOOTH_CONNECT Berechtigung nicht erteilt.")
            return
        }

        val adapter = bluetoothAdapter
        if (adapter == null || !adapter.isEnabled) {
            _connectionState.value = ConnectionState.Error("Bluetooth ist deaktiviert")
            _systemEvents.tryEmit("Fehler: Bluetooth ist am Smartphone ausgeschaltet.")
            return
        }

        val normalized = deviceAddress.trim().uppercase().replace('-', ':')
        if (!BluetoothAdapter.checkBluetoothAddress(normalized)) {
            _connectionState.value = ConnectionState.Error("Ungültige MAC-Adresse")
            _systemEvents.tryEmit("Ungültige MAC-Adresse: $deviceAddress (Format: XX:XX:XX:XX:XX:XX)")
            return
        }

        ensureReceiverRegistered()
        stopDiscovery()
        connectJob?.cancel()
        connectJob = scope.launch {
            closeSocketInternal()

            val device: BluetoothDevice = try {
                adapter.getRemoteDevice(normalized)
            } catch (e: IllegalArgumentException) {
                _connectionState.value = ConnectionState.Error("Ungültige MAC-Adresse")
                _systemEvents.tryEmit("Ungültige Geräteadresse: $normalized")
                return@launch
            }

            val deviceName = device.name?.takeIf { it.isNotBlank() } ?: normalized

            // Falls Gerät noch nicht gekoppelt ist (wichtig auf Samsung One UI 7 / Android 15!):
            // Zuerst sauber koppeln (System-PIN-Dialog 1234 erscheint), dann erst SPP-Socket öffnen.
            if (device.bondState != BluetoothDevice.BOND_BONDED) {
                _connectionState.value = ConnectionState.Connecting("$deviceName (PIN 1234)")
                _systemEvents.tryEmit("Starte Kopplung mit $deviceName ($normalized) – bitte PIN 1234 bestätigen!")

                val deferred = CompletableDeferred<Boolean>()
                pendingBondAddress = normalized
                pendingBondDeferred = deferred

                val initiated = if (device.bondState == BluetoothDevice.BOND_NONE) {
                    device.createBond()
                } else {
                    true
                }

                if (!initiated) {
                    pendingBondAddress = null
                    pendingBondDeferred = null
                    _connectionState.value = ConnectionState.Error("Kopplung fehlgeschlagen")
                    _systemEvents.tryEmit("createBond() für $normalized konnte nicht gestartet werden.")
                    return@launch
                }

                val bonded = withTimeoutOrNull(35_000L) { deferred.await() } == true ||
                    device.bondState == BluetoothDevice.BOND_BONDED
                pendingBondAddress = null
                pendingBondDeferred = null

                if (!bonded) {
                    _connectionState.value = ConnectionState.Error("Kopplung nicht abgeschlossen")
                    _systemEvents.tryEmit("Kopplung mit $normalized nicht abgeschlossen (PIN 1234 oder 0000 prüfen).")
                    return@launch
                }

                // Kurze Pause, damit Android den SDP/RFCOMM-Stack nach dem Koppeln fertig initialisiert
                delay(600L)
            }

            val resolvedName = device.name?.takeIf { it.isNotBlank() } ?: deviceName
            val typeLabel = when (device.type) {
                BluetoothDevice.DEVICE_TYPE_CLASSIC -> "Classic"
                BluetoothDevice.DEVICE_TYPE_LE -> "BLE"
                BluetoothDevice.DEVICE_TYPE_DUAL -> "Dual"
                else -> "Unbekannt"
            }
            val bondLabel = when (device.bondState) {
                BluetoothDevice.BOND_BONDED -> "Gekoppelt"
                BluetoothDevice.BOND_BONDING -> "Koppelt"
                else -> "Ungekoppelt"
            }
            _connectionState.value = ConnectionState.Connecting(resolvedName)
            _systemEvents.tryEmit("Verbinde über SPP mit $resolvedName ($normalized · Typ=$typeLabel · $bondLabel)…")

            try {
                if (hasScanPermission() && adapter.isDiscovering) {
                    adapter.cancelDiscovery()
                }
                // Kurze Pause nach Discovery-Abbruch (wichtig auf Samsung One UI 7 / Android 15)
                delay(400L)

                val btSocket = createAndConnectSocket(device)
                socket = btSocket
                outputStream = btSocket.outputStream

                val finalName = device.name?.takeIf { it.isNotBlank() } ?: resolvedName
                _connectionState.value = ConnectionState.Connected(finalName, normalized)
                _systemEvents.tryEmit("Verbunden mit $finalName (SPP bereit)")
                _bondRefreshTrigger.tryEmit(Unit)

                startReaderLoop(btSocket)

                // Kurzes grünes Aufleuchten am LED-Ring auslösen
                sendCommandInternal("BTCONN")
                onConnectedCallback?.invoke()
            } catch (e: IOException) {
                closeSocketInternal()
                val msg = e.message ?: "Verbindung fehlgeschlagen"
                _connectionState.value = ConnectionState.Error(msg)
                _systemEvents.tryEmit("Verbindungsfehler ($resolvedName): $msg")
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun createAndConnectSocket(device: BluetoothDevice): BluetoothSocket {
        val attempts: List<Pair<String, () -> BluetoothSocket>> = listOf(
            "SPP-Secure" to { device.createRfcommSocketToServiceRecord(SPP_UUID) },
            "SPP-Insecure" to { device.createInsecureRfcommSocketToServiceRecord(SPP_UUID) },
            "RFCOMM-Ch1" to {
                val m = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                m.invoke(device, 1) as BluetoothSocket
            },
            "RFCOMM-Ch1-Insecure" to {
                val m = device.javaClass.getMethod("createInsecureRfcommSocket", Int::class.javaPrimitiveType)
                m.invoke(device, 1) as BluetoothSocket
            }
        )

        var lastError: IOException? = null
        for ((label, factory) in attempts) {
            var candidate: BluetoothSocket? = null
            try {
                candidate = factory()
                candidate.connect()
                _systemEvents.tryEmit("Socket verbunden über Methode: $label")
                return candidate
            } catch (e: Exception) {
                try {
                    candidate?.close()
                } catch (_: IOException) {
                }
                lastError = (e as? IOException) ?: IOException(e.message ?: "Fehler bei $label", e)
                _systemEvents.tryEmit("$label fehlgeschlagen (${lastError.message ?: "Timeout"}) – probiere Fallback…")
            }
        }
        throw lastError ?: IOException("Alle SPP/RFCOMM-Verbindungsversuche fehlgeschlagen")
    }

    private fun startReaderLoop(btSocket: BluetoothSocket) {
        readerJob?.cancel()
        readerJob = scope.launch {
            try {
                val reader = BufferedReader(
                    InputStreamReader(btSocket.inputStream, StandardCharsets.US_ASCII)
                )
                while (isActive && btSocket.isConnected) {
                    val line = reader.readLine() ?: break
                    val trimmed = line.trim()
                    if (trimmed.isNotEmpty()) {
                        _incomingLines.tryEmit(trimmed)
                    }
                }
            } catch (e: IOException) {
                if (isActive) {
                    _systemEvents.tryEmit("Verbindung getrennt: ${e.message ?: "Socket geschlossen"}")
                }
            } finally {
                if (socket === btSocket) {
                    closeSocketInternal()
                    _connectionState.value = ConnectionState.Disconnected
                }
            }
        }
    }

    fun sendCommand(command: String, onSent: ((Boolean) -> Unit)? = null) {
        scope.launch {
            val ok = sendCommandInternal(command)
            onSent?.invoke(ok)
        }
    }

    private suspend fun sendCommandInternal(command: String): Boolean {
        return writeMutex.withLock {
            val stream = outputStream ?: return@withLock false
            try {
                val payload = "$command\n".toByteArray(StandardCharsets.US_ASCII)
                stream.write(payload)
                stream.flush()
                true
            } catch (e: IOException) {
                _systemEvents.tryEmit("Sendefehler ($command): ${e.message}")
                closeSocketInternal()
                _connectionState.value = ConnectionState.Disconnected
                false
            }
        }
    }

    fun disconnect() {
        connectJob?.cancel()
        pendingBondDeferred?.cancel()
        pendingBondAddress = null
        pendingBondDeferred = null
        scope.launch {
            closeSocketInternal()
            _connectionState.value = ConnectionState.Disconnected
            _systemEvents.tryEmit("Bluetooth-Verbindung getrennt.")
        }
    }

    private fun closeSocketInternal() {
        readerJob?.cancel()
        readerJob = null
        try {
            outputStream?.close()
        } catch (_: IOException) {
        }
        outputStream = null
        try {
            socket?.close()
        } catch (_: IOException) {
        }
        socket = null
    }

    fun release() {
        stopDiscovery()
        unregisterReceiverSafe()
        closeSocketInternal()
        scope.cancel()
    }
}
