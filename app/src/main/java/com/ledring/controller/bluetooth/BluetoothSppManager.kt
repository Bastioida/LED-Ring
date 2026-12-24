package com.ledring.controller.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.BluetoothSocket
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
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
import java.util.Collections
import java.util.UUID

class BluetoothSppManager(private val context: Context) {

    companion object {
        /** Standard Serial Port Profile (SPP) UUID für klassische HC-05 / HC-06 Module */
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

        /** Standard BLE Client Characteristic Configuration Descriptor (CCCD) */
        private val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

        /** Bekannte BLE-UART Services (HM-10 / HC05-V3.0 BLE / MLT-BT05 / JDY / DX-BT24 / NUS) */
        private val STANDARD_IGNORED_PREFIXES = setOf("00001800", "00001801", "0000180a", "0000180f")
    }

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        manager?.adapter
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()
    private val knownBleAddresses: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    // --- Classic SPP State ---
    @Volatile
    private var socket: BluetoothSocket? = null

    @Volatile
    private var outputStream: OutputStream? = null

    // --- BLE GATT UART State ---
    @Volatile
    private var bluetoothGatt: BluetoothGatt? = null

    @Volatile
    private var bleWriteChar: BluetoothGattCharacteristic? = null

    @Volatile
    private var bleWriteType: Int = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT

    @Volatile
    private var bleConnectDeferred: CompletableDeferred<Boolean>? = null

    @Volatile
    private var bleDescriptorDeferred: CompletableDeferred<Unit>? = null

    @Volatile
    private var bleWriteDeferred: CompletableDeferred<Boolean>? = null

    private val bleRxLock = Any()
    private val bleRxBuffer = StringBuilder()

    // --- Pairing & Discovery State ---
    @Volatile
    private var pendingBondAddress: String? = null

    @Volatile
    private var pendingBondDeferred: CompletableDeferred<Boolean>? = null

    private var readerJob: Job? = null
    private var connectJob: Job? = null
    private var bleScanStopJob: Job? = null
    private var isReceiverRegistered: Boolean = false
    private var isBleScanning: Boolean = false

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

    private val bleScanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            val device = result?.device ?: return
            val address = device.address ?: return
            knownBleAddresses.add(address.uppercase())
            val scanName = result.scanRecord?.deviceName
            val rawName = scanName?.takeIf { it.isNotBlank() }
                ?: if (hasConnectPermission()) device.name else null
            val name = rawName?.takeIf { it.isNotBlank() } ?: "Unbekanntes Gerät"
            val isPaired = if (hasConnectPermission()) {
                device.bondState == BluetoothDevice.BOND_BONDED
            } else {
                false
            }
            upsertDiscoveredDevice(
                BluetoothDeviceUi(
                    name = name,
                    address = address,
                    isPaired = isPaired,
                    isBle = true
                )
            )
        }

        override fun onScanFailed(errorCode: Int) {
            isBleScanning = false
            _systemEvents.tryEmit("BLE-Scan Hinweis (Code $errorCode) – Classic-Suche läuft weiter.")
        }
    }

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
                        val isBle = (if (hasConnectPermission()) device.type == BluetoothDevice.DEVICE_TYPE_LE else false) ||
                            address.uppercase() in knownBleAddresses
                        if (isBle) knownBleAddresses.add(address.uppercase())
                        upsertDiscoveredDevice(
                            BluetoothDeviceUi(
                                name = name,
                                address = address,
                                isPaired = isPaired,
                                isBle = isBle
                            )
                        )
                    }
                }

                BluetoothAdapter.ACTION_DISCOVERY_STARTED -> {
                    _isScanning.value = true
                }

                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    if (!isBleScanning) {
                        _isScanning.value = false
                    }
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

    private fun upsertDiscoveredDevice(ui: BluetoothDeviceUi) {
        val current = _discoveredDevices.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.address.equals(ui.address, ignoreCase = true) }
        if (existingIdx >= 0) {
            val prev = current[existingIdx]
            val mergedName = if (prev.name == "Unbekanntes Gerät" && ui.name != "Unbekanntes Gerät") {
                ui.name
            } else {
                prev.name
            }
            current[existingIdx] = prev.copy(
                name = mergedName,
                isPaired = ui.isPaired || prev.isPaired,
                isBle = ui.isBle || prev.isBle
            )
        } else {
            current.add(ui)
        }
        _discoveredDevices.value = sortDevices(current)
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
                    it.name.contains("BT05", ignoreCase = true) ||
                    it.name.contains("HM-10", ignoreCase = true) ||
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
                val isBle = dev.type == BluetoothDevice.DEVICE_TYPE_LE ||
                    dev.address.uppercase() in knownBleAddresses
                if (isBle) knownBleAddresses.add(dev.address.uppercase())
                BluetoothDeviceUi(
                    name = dev.name?.takeIf { it.isNotBlank() } ?: "Unbekanntes Gerät",
                    address = dev.address,
                    isPaired = true,
                    isBle = isBle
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

        // 1) Classic Discovery starten
        if (adapter.isDiscovering) {
            adapter.cancelDiscovery()
        }
        val classicStarted = adapter.startDiscovery()

        // 2) Parallel BLE-Scan starten (findet BLE-HC05-V3.0, HM-10, JDY sofort!)
        val leScanner = adapter.bluetoothLeScanner
        if (leScanner != null) {
            try {
                if (isBleScanning) {
                    leScanner.stopScan(bleScanCallback)
                }
                val settings = ScanSettings.Builder()
                    .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                    .build()
                leScanner.startScan(null, settings, bleScanCallback)
                isBleScanning = true
                bleScanStopJob?.cancel()
                bleScanStopJob = scope.launch {
                    delay(12_000L)
                    stopBleScanOnly()
                    if (bluetoothAdapter?.isDiscovering != true) {
                        _isScanning.value = false
                    }
                }
            } catch (e: Exception) {
                isBleScanning = false
                _systemEvents.tryEmit("BLE-Scan nicht verfügbar: ${e.message}")
            }
        }

        _isScanning.value = classicStarted || isBleScanning
        if (_isScanning.value) {
            _systemEvents.tryEmit("Bluetooth-Suche gestartet (Classic SPP + BLE)…")
        } else {
            _systemEvents.tryEmit("Bluetooth-Suche konnte nicht gestartet werden (ggf. Standort kurz einschalten).")
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopBleScanOnly() {
        bleScanStopJob?.cancel()
        bleScanStopJob = null
        if (isBleScanning && hasScanPermission()) {
            try {
                bluetoothAdapter?.bluetoothLeScanner?.stopScan(bleScanCallback)
            } catch (_: Exception) {
            }
        }
        isBleScanning = false
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        stopBleScanOnly()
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
            closeAllConnectionsInternal()

            val device: BluetoothDevice = try {
                adapter.getRemoteDevice(normalized)
            } catch (e: IllegalArgumentException) {
                _connectionState.value = ConnectionState.Error("Ungültige MAC-Adresse")
                _systemEvents.tryEmit("Ungültige Geräteadresse: $normalized")
                return@launch
            }

            val deviceName = device.name?.takeIf { it.isNotBlank() } ?: normalized
            val devType = device.type
            val typeLabel = when (devType) {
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

            // Kurze Pause nach Scan-Stopp (wichtig auf Samsung One UI 7 / Android 15)
            delay(350L)

            // 1) Direkt BLE GATT nutzen, wenn Gerät als BLE erkannt wurde!
            val preferBle = devType == BluetoothDevice.DEVICE_TYPE_LE ||
                (devType == BluetoothDevice.DEVICE_TYPE_UNKNOWN && normalized in knownBleAddresses)

            if (preferBle) {
                _systemEvents.tryEmit("Erkanntes BLE-Modul: $deviceName ($normalized · Typ=$typeLabel · $bondLabel) → verbinde über BLE UART…")
                var bleOk = connectBleGattInternal(device, normalized, deviceName, onConnectedCallback)
                if (!bleOk) {
                    _systemEvents.tryEmit("BLE Erstversuch fehlgeschlagen – starte 2. Versuch…")
                    delay(600L)
                    bleOk = connectBleGattInternal(device, normalized, deviceName, onConnectedCallback)
                }
                if (!bleOk) {
                    closeAllConnectionsInternal()
                    _connectionState.value = ConnectionState.Error("BLE-Verbindung fehlgeschlagen")
                }
                return@launch
            }

            // 2) Classic SPP (ggf. zuerst Koppeln mit PIN 1234)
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
                    _systemEvents.tryEmit("Classic-Kopplung nicht möglich – probiere BLE UART Fallback…")
                    val bleFallback = connectBleGattInternal(device, normalized, deviceName, onConnectedCallback)
                    if (!bleFallback) {
                        closeAllConnectionsInternal()
                        _connectionState.value = ConnectionState.Error("Kopplung fehlgeschlagen")
                    }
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

                delay(500L)
            }

            val resolvedName = device.name?.takeIf { it.isNotBlank() } ?: deviceName
            _connectionState.value = ConnectionState.Connecting(resolvedName)
            _systemEvents.tryEmit("Verbinde über SPP mit $resolvedName ($normalized · Typ=$typeLabel · $bondLabel)…")

            try {
                if (hasScanPermission() && adapter.isDiscovering) {
                    adapter.cancelDiscovery()
                }

                val btSocket = createAndConnectSocket(device)
                socket = btSocket
                outputStream = btSocket.outputStream

                val finalName = device.name?.takeIf { it.isNotBlank() } ?: resolvedName
                _connectionState.value = ConnectionState.Connected(finalName, normalized)
                _systemEvents.tryEmit("Verbunden mit $finalName (Classic SPP bereit)")
                _bondRefreshTrigger.tryEmit(Unit)

                startReaderLoop(btSocket)

                sendCommandInternal("BTCONN")
                onConnectedCallback?.invoke()
            } catch (e: IOException) {
                closeClassicSocketInternal()
                _systemEvents.tryEmit("Classic SPP fehlgeschlagen (${e.message}) – probiere automatisch BLE GATT Fallback…")
                val bleOk = connectBleGattInternal(device, normalized, resolvedName, onConnectedCallback)
                if (!bleOk) {
                    closeAllConnectionsInternal()
                    val msg = e.message ?: "Verbindung fehlgeschlagen"
                    _connectionState.value = ConnectionState.Error(msg)
                    _systemEvents.tryEmit("Verbindungsfehler ($resolvedName): $msg")
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun connectBleGattInternal(
        device: BluetoothDevice,
        normalizedAddress: String,
        deviceName: String,
        onConnectedCallback: (() -> Unit)?
    ): Boolean {
        _connectionState.value = ConnectionState.Connecting("$deviceName (BLE)")

        val connectDone = CompletableDeferred<Boolean>()
        bleConnectDeferred = connectDone
        bleDescriptorDeferred = null
        bleWriteDeferred = null
        synchronized(bleRxLock) { bleRxBuffer.setLength(0) }

        val gattCallback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                    _systemEvents.tryEmit("BLE verbunden (GATT) – suche UART-Service…")
                    gatt.discoverServices()
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    _systemEvents.tryEmit("BLE getrennt (Status $status).")
                    if (!connectDone.isCompleted) {
                        connectDone.complete(false)
                    }
                    if (bluetoothGatt === gatt) {
                        closeBleGattInternal()
                        _connectionState.value = ConnectionState.Disconnected
                    }
                } else if (status != BluetoothGatt.GATT_SUCCESS) {
                    _systemEvents.tryEmit("BLE GATT-Fehler (Status $status).")
                    if (!connectDone.isCompleted) {
                        connectDone.complete(false)
                    }
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    _systemEvents.tryEmit("BLE Service-Suche fehlgeschlagen (Status $status).")
                    connectDone.complete(false)
                    return
                }

                val pair = findBleUartCharacteristics(gatt)
                if (pair == null) {
                    _systemEvents.tryEmit("Kein beschreibbarer BLE-UART-Kanal auf $deviceName gefunden!")
                    connectDone.complete(false)
                    return
                }

                val (writeCh, notifyCh) = pair
                bleWriteChar = writeCh
                val props = writeCh.properties
                bleWriteType = if ((props and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) {
                    BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                } else {
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                }

                val txShort = writeCh.uuid.toString().substring(4, 8).uppercase()
                val rxShort = notifyCh?.uuid?.toString()?.substring(4, 8)?.uppercase() ?: "—"
                _systemEvents.tryEmit("BLE UART gefunden! TX=0x$txShort · RX=0x$rxShort")

                if (notifyCh != null) {
                    gatt.setCharacteristicNotification(notifyCh, true)
                    val cccd = notifyCh.getDescriptor(CCCD_UUID)
                    if (cccd != null) {
                        val descDone = CompletableDeferred<Unit>()
                        bleDescriptorDeferred = descDone
                        val enableVal = if ((notifyCh.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0) {
                            BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        } else {
                            BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            gatt.writeDescriptor(cccd, enableVal)
                        } else {
                            @Suppress("DEPRECATION")
                            cccd.value = enableVal
                            @Suppress("DEPRECATION")
                            gatt.writeDescriptor(cccd)
                        }
                    }
                }

                connectDone.complete(true)
            }

            override fun onDescriptorWrite(
                gatt: BluetoothGatt,
                descriptor: BluetoothGattDescriptor,
                status: Int
            ) {
                bleDescriptorDeferred?.complete(Unit)
            }

            override fun onCharacteristicWrite(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int
            ) {
                bleWriteDeferred?.complete(status == BluetoothGatt.GATT_SUCCESS)
            }

            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray
            ) {
                handleBleIncomingBytes(value)
            }

            @Suppress("DEPRECATION")
            @Deprecated("Deprecated in Java")
            override fun onCharacteristicChanged(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic
            ) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    handleBleIncomingBytes(characteristic.value)
                }
            }
        }

        val gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        if (gatt == null) {
            _systemEvents.tryEmit("connectGatt() gab null zurück.")
            return false
        }
        bluetoothGatt = gatt

        val ok = withTimeoutOrNull(12_000L) { connectDone.await() } == true
        bleConnectDeferred = null
        if (!ok || bleWriteChar == null) {
            closeBleGattInternal()
            return false
        }

        // Kurz warten, bis CCCD-Notification-Write fertig ist, damit GATT-Queue frei ist
        bleDescriptorDeferred?.let { desc ->
            withTimeoutOrNull(700L) { desc.await() }
        }
        bleDescriptorDeferred = null
        delay(120L)

        val finalName = device.name?.takeIf { it.isNotBlank() } ?: deviceName
        _connectionState.value = ConnectionState.Connected("$finalName (BLE)", normalizedAddress)
        _systemEvents.tryEmit("Verbunden mit $finalName über BLE UART!")

        sendCommandInternal("BTCONN")
        onConnectedCallback?.invoke()
        return true
    }

    private fun findBleUartCharacteristics(
        gatt: BluetoothGatt
    ): Pair<BluetoothGattCharacteristic, BluetoothGattCharacteristic?>? {
        val services = gatt.services.orEmpty()
        val customServices = services.filter { svc ->
            val u = svc.uuid.toString().lowercase()
            STANDARD_IGNORED_PREFIXES.none { u.startsWith(it) }
        }

        if (customServices.isNotEmpty()) {
            val summary = customServices.joinToString(", ") { svc ->
                val sId = svc.uuid.toString().substring(4, 8).uppercase()
                val cIds = svc.characteristics.joinToString("/") { it.uuid.toString().substring(4, 8).uppercase() }
                "0x$sId[$cIds]"
            }
            _systemEvents.tryEmit("BLE Services: $summary")
        }

        fun isWritable(c: BluetoothGattCharacteristic): Boolean =
            (c.properties and (BluetoothGattCharacteristic.PROPERTY_WRITE or BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE)) != 0

        fun isNotifiable(c: BluetoothGattCharacteristic): Boolean =
            (c.properties and (BluetoothGattCharacteristic.PROPERTY_NOTIFY or BluetoothGattCharacteristic.PROPERTY_INDICATE)) != 0

        // Priorität 1: FFE0 (HM-10, HC05-V3.0 BLE, MLT-BT05, JDY-08/23, CC2541)
        customServices.firstOrNull { it.uuid.toString().lowercase().startsWith("0000ffe0") }?.let { svc ->
            val chars = svc.characteristics
            val tx = chars.firstOrNull { it.uuid.toString().lowercase().startsWith("0000ffe2") && isWritable(it) }
                ?: chars.firstOrNull { it.uuid.toString().lowercase().startsWith("0000ffe1") && isWritable(it) }
                ?: chars.firstOrNull { isWritable(it) }
            val rx = chars.firstOrNull { it.uuid.toString().lowercase().startsWith("0000ffe1") && isNotifiable(it) }
                ?: chars.firstOrNull { isNotifiable(it) }
            if (tx != null) return tx to rx
        }

        // Priorität 2: FFF0 (DX-BT24 / FFF0 UART Klone)
        customServices.firstOrNull { it.uuid.toString().lowercase().startsWith("0000fff0") }?.let { svc ->
            val chars = svc.characteristics
            val tx = chars.firstOrNull { it.uuid.toString().lowercase().startsWith("0000fff2") && isWritable(it) }
                ?: chars.firstOrNull { isWritable(it) }
            val rx = chars.firstOrNull { it.uuid.toString().lowercase().startsWith("0000fff1") && isNotifiable(it) }
                ?: chars.firstOrNull { isNotifiable(it) }
            if (tx != null) return tx to rx
        }

        // Priorität 3: Nordic UART Service (NUS 6E400001)
        customServices.firstOrNull { it.uuid.toString().lowercase().startsWith("6e400001") }?.let { svc ->
            val chars = svc.characteristics
            val tx = chars.firstOrNull { it.uuid.toString().lowercase().startsWith("6e400002") && isWritable(it) }
                ?: chars.firstOrNull { isWritable(it) }
            val rx = chars.firstOrNull { it.uuid.toString().lowercase().startsWith("6e400003") && isNotifiable(it) }
                ?: chars.firstOrNull { isNotifiable(it) }
            if (tx != null) return tx to rx
        }

        // Priorität 4: Universeller Fallback – erster benutzerdefinierter Service mit Write-Characteristic
        for (svc in customServices) {
            val tx = svc.characteristics.firstOrNull { isWritable(it) }
            if (tx != null) {
                val rx = svc.characteristics.firstOrNull { isNotifiable(it) }
                return tx to rx
            }
        }
        return null
    }

    private fun handleBleIncomingBytes(bytes: ByteArray?) {
        if (bytes == null || bytes.isEmpty()) return
        val text = String(bytes, StandardCharsets.US_ASCII)
        val linesToEmit = mutableListOf<String>()
        synchronized(bleRxLock) {
            bleRxBuffer.append(text)
            var idx = bleRxBuffer.indexOf("\n")
            while (idx >= 0) {
                val line = bleRxBuffer.substring(0, idx).replace("\r", "").trim()
                bleRxBuffer.delete(0, idx + 1)
                if (line.isNotEmpty()) linesToEmit.add(line)
                idx = bleRxBuffer.indexOf("\n")
            }
            if (bleRxBuffer.length > 256) {
                val leftover = bleRxBuffer.toString().trim()
                bleRxBuffer.setLength(0)
                if (leftover.isNotEmpty()) linesToEmit.add(leftover)
            }
        }
        linesToEmit.forEach { _incomingLines.tryEmit(it) }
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
                val rootMsg = e.cause?.message ?: e.message ?: "Fehler bei $label"
                lastError = (e as? IOException) ?: IOException(rootMsg, e)
                _systemEvents.tryEmit("$label fehlgeschlagen ($rootMsg) – probiere Fallback…")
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
                    closeClassicSocketInternal()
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

    @SuppressLint("MissingPermission")
    private suspend fun sendCommandInternal(command: String): Boolean {
        return writeMutex.withLock {
            val payload = "$command\n".toByteArray(StandardCharsets.US_ASCII)

            // 1) Classic SPP Pfad
            val stream = outputStream
            if (stream != null) {
                return@withLock try {
                    stream.write(payload)
                    stream.flush()
                    true
                } catch (e: IOException) {
                    _systemEvents.tryEmit("Sendefehler ($command): ${e.message}")
                    closeClassicSocketInternal()
                    _connectionState.value = ConnectionState.Disconnected
                    false
                }
            }

            // 2) BLE GATT UART Pfad (in max. 20-Byte Pakete aufteilen)
            val gatt = bluetoothGatt
            val writeChar = bleWriteChar
            if (gatt != null && writeChar != null) {
                return@withLock try {
                    var offset = 0
                    while (offset < payload.size) {
                        val end = minOf(offset + 20, payload.size)
                        val chunk = payload.copyOfRange(offset, end)
                        val writeDeferred = CompletableDeferred<Boolean>()
                        bleWriteDeferred = writeDeferred

                        val startedOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            gatt.writeCharacteristic(writeChar, chunk, bleWriteType) == BluetoothStatusCodes.SUCCESS
                        } else {
                            @Suppress("DEPRECATION")
                            writeChar.writeType = bleWriteType
                            @Suppress("DEPRECATION")
                            writeChar.value = chunk
                            @Suppress("DEPRECATION")
                            gatt.writeCharacteristic(writeChar)
                        }

                        if (!startedOk) {
                            bleWriteDeferred = null
                            _systemEvents.tryEmit("BLE Sendefehler ($command): Write abgelehnt")
                            return@withLock false
                        }

                        if (bleWriteType == BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE) {
                            withTimeoutOrNull(120L) { writeDeferred.await() }
                            delay(20L)
                        } else {
                            val ack = withTimeoutOrNull(1_500L) { writeDeferred.await() } == true
                            if (!ack) {
                                bleWriteDeferred = null
                                _systemEvents.tryEmit("BLE Sendefehler ($command): Kein ACK")
                                return@withLock false
                            }
                        }
                        bleWriteDeferred = null
                        offset = end
                    }
                    true
                } catch (e: Exception) {
                    bleWriteDeferred = null
                    _systemEvents.tryEmit("BLE Sendefehler ($command): ${e.message}")
                    false
                }
            }

            false
        }
    }

    fun disconnect() {
        connectJob?.cancel()
        pendingBondDeferred?.cancel()
        pendingBondAddress = null
        pendingBondDeferred = null
        bleConnectDeferred?.cancel()
        bleConnectDeferred = null
        scope.launch {
            closeAllConnectionsInternal()
            _connectionState.value = ConnectionState.Disconnected
            _systemEvents.tryEmit("Bluetooth-Verbindung getrennt.")
        }
    }

    private fun closeAllConnectionsInternal() {
        closeClassicSocketInternal()
        closeBleGattInternal()
    }

    private fun closeClassicSocketInternal() {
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

    @SuppressLint("MissingPermission")
    private fun closeBleGattInternal() {
        bleWriteChar = null
        bleDescriptorDeferred?.cancel()
        bleDescriptorDeferred = null
        bleWriteDeferred?.cancel()
        bleWriteDeferred = null
        val g = bluetoothGatt
        bluetoothGatt = null
        if (g != null) {
            try {
                g.disconnect()
            } catch (_: Exception) {
            }
            try {
                g.close()
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        stopDiscovery()
        unregisterReceiverSafe()
        closeAllConnectionsInternal()
        scope.cancel()
    }
}
