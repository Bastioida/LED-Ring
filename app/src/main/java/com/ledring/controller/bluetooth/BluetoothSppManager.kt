package com.ledring.controller.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.ledring.controller.model.BluetoothDeviceUi
import com.ledring.controller.model.ConnectionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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

    private var readerJob: Job? = null
    private var connectJob: Job? = null

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _incomingLines = MutableSharedFlow<String>(extraBufferCapacity = 64)
    val incomingLines: SharedFlow<String> = _incomingLines.asSharedFlow()

    private val _systemEvents = MutableSharedFlow<String>(extraBufferCapacity = 64)
    val systemEvents: SharedFlow<String> = _systemEvents.asSharedFlow()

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

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDeviceUi> {
        if (!hasConnectPermission()) return emptyList()
        val adapter = bluetoothAdapter ?: return emptyList()
        val bonded = adapter.bondedDevices ?: return emptyList()

        return bonded
            .map { dev ->
                BluetoothDeviceUi(
                    name = dev.name?.takeIf { it.isNotBlank() } ?: "Unbekanntes Gerät",
                    address = dev.address
                )
            }
            .sortedWith(
                compareByDescending<BluetoothDeviceUi> {
                    it.name.contains("HC-05", ignoreCase = true) ||
                        it.name.contains("HC-06", ignoreCase = true) ||
                        it.name.contains("Arduino", ignoreCase = true)
                }.thenBy { it.name.lowercase() }
            )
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

        connectJob?.cancel()
        connectJob = scope.launch {
            closeSocketInternal()

            val device: BluetoothDevice = try {
                adapter.getRemoteDevice(deviceAddress)
            } catch (e: IllegalArgumentException) {
                _connectionState.value = ConnectionState.Error("Ungültige MAC-Adresse")
                _systemEvents.tryEmit("Ungültige Geräteadresse: $deviceAddress")
                return@launch
            }

            val deviceName = device.name?.takeIf { it.isNotBlank() } ?: deviceAddress
            _connectionState.value = ConnectionState.Connecting(deviceName)
            _systemEvents.tryEmit("Verbinde über SPP mit $deviceName ($deviceAddress)…")

            try {
                // Laufende Suche abbrechen, da sie den Verbindungsaufbau stark verlangsamt
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
                ) {
                    if (adapter.isDiscovering) adapter.cancelDiscovery()
                }

                val btSocket = createAndConnectSocket(device)
                socket = btSocket
                outputStream = btSocket.outputStream

                _connectionState.value = ConnectionState.Connected(deviceName, deviceAddress)
                _systemEvents.tryEmit("Verbunden mit $deviceName (SPP UUID 00001101-...)")

                startReaderLoop(btSocket)

                // Kurzes grünes Aufleuchten am LED-Ring auslösen
                sendCommandInternal("BTCONN")
                onConnectedCallback?.invoke()
            } catch (e: IOException) {
                closeSocketInternal()
                val msg = e.message ?: "Verbindung fehlgeschlagen"
                _connectionState.value = ConnectionState.Error(msg)
                _systemEvents.tryEmit("Verbindungsfehler ($deviceName): $msg")
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun createAndConnectSocket(device: BluetoothDevice): BluetoothSocket {
        return try {
            val secureSocket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            secureSocket.connect()
            secureSocket
        } catch (firstError: IOException) {
            // Fallback für manche HC-05 Module / Android-Versionen
            val insecureSocket = device.createInsecureRfcommSocketToServiceRecord(SPP_UUID)
            insecureSocket.connect()
            insecureSocket
        }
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
        closeSocketInternal()
        scope.cancel()
    }
}
