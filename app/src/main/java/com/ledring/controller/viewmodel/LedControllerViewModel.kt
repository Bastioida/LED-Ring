package com.ledring.controller.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ledring.controller.bluetooth.BluetoothSppManager
import com.ledring.controller.data.AppPreferences
import com.ledring.controller.model.AfterBootTarget
import com.ledring.controller.model.BluetoothDeviceUi
import com.ledring.controller.model.ConnectionState
import com.ledring.controller.model.LedCatalog
import com.ledring.controller.model.LogDirection
import com.ledring.controller.model.LogEntry
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LedUiState(
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val pairedDevices: List<BluetoothDeviceUi> = emptyList(),
    val showDeviceDialog: Boolean = false,
    val selectedTab: Int = 0, // 0 = Steuerung & Effekte, 1 = Einschalt-Effekte
    val activeMode: String = "LEGAL", // LEGAL | OFF | M0..M15 | COLOR
    val lastNonBootMode: String = "LEGAL",
    val redBrightness: Int = 255,
    val generalBrightness: Int = 180,
    val effectSpeed: Int = 50,
    val customR: Int = 0,
    val customG: Int = 255,
    val customB: Int = 220,
    val selectedBootEffect: String = "BOOT1",
    val bootBrightness: Int = 255,
    val afterBootTarget: AfterBootTarget = AfterBootTarget.LEGAL,
    val debugLogs: List<LogEntry> = emptyList(),
    val isDebugOpen: Boolean = false
) {
    fun getLastModeDisplayName(): String {
        return when (lastNonBootMode) {
            "LEGAL" -> "Legaler Modus"
            "OFF" -> "Alles Aus"
            "COLOR" -> "Farbe RGB($customR,$customG,$customB)"
            else -> LedCatalog.showEffects.firstOrNull { it.command == lastNonBootMode }?.name
                ?: lastNonBootMode
        }
    }
}

class LedControllerViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreferences(application)
    val bluetoothManager = BluetoothSppManager(application)

    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.GERMANY)

    private val _uiState = MutableStateFlow(
        LedUiState(
            redBrightness = prefs.redBrightness,
            generalBrightness = prefs.generalBrightness,
            effectSpeed = prefs.effectSpeed,
            selectedBootEffect = prefs.bootEffectCommand,
            bootBrightness = prefs.bootBrightness,
            afterBootTarget = prefs.afterBootTarget
        )
    )
    val uiState: StateFlow<LedUiState> = _uiState.asStateFlow()

    // 80 ms Drosselung für Slider
    private val lastSentMap = mutableMapOf<String, Long>()
    private val pendingThrottleJobs = mutableMapOf<String, Job>()

    init {
        appendLog(LogDirection.SYS, "App gestartet (100 % Offline · Bluetooth Classic SPP)")

        viewModelScope.launch {
            bluetoothManager.connectionState.collect { conn ->
                _uiState.update { it.copy(connectionState = conn) }
            }
        }
        viewModelScope.launch {
            bluetoothManager.incomingLines.collect { line ->
                appendLog(LogDirection.RX, line)
            }
        }
        viewModelScope.launch {
            bluetoothManager.systemEvents.collect { msg ->
                appendLog(LogDirection.SYS, msg)
            }
        }
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    fun openDeviceDialog() {
        val devices = bluetoothManager.getPairedDevices()
        _uiState.update { it.copy(pairedDevices = devices, showDeviceDialog = true) }
    }

    fun closeDeviceDialog() {
        _uiState.update { it.copy(showDeviceDialog = false) }
    }

    fun refreshPairedDevices() {
        val devices = bluetoothManager.getPairedDevices()
        _uiState.update { it.copy(pairedDevices = devices) }
    }

    fun connectToDevice(device: BluetoothDeviceUi) {
        prefs.lastDeviceAddress = device.address
        closeDeviceDialog()
        bluetoothManager.connect(device.address) {
            appendLog(LogDirection.TX, "BTCONN\\n (Grün-Bestätigung)")
        }
    }

    fun disconnectDevice() {
        bluetoothManager.disconnect()
    }

    fun activateLegalMode() {
        _uiState.update { it.copy(activeMode = "LEGAL", lastNonBootMode = "LEGAL") }
        sendImmediate("LEGAL")
    }

    fun turnAllOff() {
        _uiState.update { it.copy(activeMode = "OFF") }
        sendImmediate("OFF")
    }

    fun setRedBrightness(value: Int, immediate: Boolean = false) {
        val clamped = value.coerceIn(10, 255)
        prefs.redBrightness = clamped
        _uiState.update { it.copy(redBrightness = clamped) }
        if (immediate) sendImmediate("RB$clamped")
        else sendThrottled("RB", "RB$clamped")
    }

    fun selectShowEffect(command: String) {
        _uiState.update { it.copy(activeMode = command, lastNonBootMode = command) }
        sendImmediate(command)
    }

    fun setCustomColor(r: Int, g: Int, b: Int, immediate: Boolean = false) {
        val rr = r.coerceIn(0, 255)
        val gg = g.coerceIn(0, 255)
        val bb = b.coerceIn(0, 255)
        _uiState.update {
            it.copy(
                activeMode = "COLOR",
                lastNonBootMode = "COLOR",
                customR = rr,
                customG = gg,
                customB = bb
            )
        }
        val cmd = "C$rr,$gg,$bb"
        if (immediate) sendImmediate(cmd)
        else sendThrottled("COLOR", cmd)
    }

    fun setGeneralBrightness(value: Int) {
        val clamped = value.coerceIn(0, 255)
        prefs.generalBrightness = clamped
        _uiState.update { it.copy(generalBrightness = clamped) }
        sendThrottled("B", "B$clamped")
    }

    fun setEffectSpeed(value: Int) {
        val clamped = value.coerceIn(1, 100)
        prefs.effectSpeed = clamped
        _uiState.update { it.copy(effectSpeed = clamped) }
        sendThrottled("S", "S$clamped")
    }

    fun selectBootEffect(command: String) {
        prefs.bootEffectCommand = command
        _uiState.update { it.copy(selectedBootEffect = command) }
        sendImmediate(command)
    }

    fun setBootBrightness(value: Int) {
        val clamped = value.coerceIn(10, 255)
        prefs.bootBrightness = clamped
        _uiState.update { it.copy(bootBrightness = clamped) }
        sendThrottled("BOOTB", "BOOTB$clamped")
    }

    fun testBootEffect() {
        sendImmediate("BOOTTEST")
    }

    fun setAfterBootTarget(target: AfterBootTarget) {
        prefs.afterBootTarget = target
        _uiState.update { it.copy(afterBootTarget = target) }
        sendImmediate(target.command)
    }

    fun toggleDebugDrawer() {
        _uiState.update { it.copy(isDebugOpen = !it.isDebugOpen) }
    }

    fun clearDebugLogs() {
        _uiState.update { it.copy(debugLogs = emptyList()) }
        appendLog(LogDirection.SYS, "Debug-Log geleert.")
    }

    private fun sendThrottled(channel: String, command: String, intervalMs: Long = 80L) {
        val now = SystemClock.elapsedRealtime()
        val last = lastSentMap[channel] ?: 0L
        val elapsed = now - last
        pendingThrottleJobs[channel]?.cancel()

        if (elapsed >= intervalMs) {
            lastSentMap[channel] = now
            sendImmediate(command)
        } else {
            val wait = intervalMs - elapsed
            pendingThrottleJobs[channel] = viewModelScope.launch {
                delay(wait)
                lastSentMap[channel] = SystemClock.elapsedRealtime()
                sendImmediate(command)
            }
        }
    }

    private fun sendImmediate(command: String) {
        val connected = _uiState.value.connectionState is ConnectionState.Connected
        if (!connected) {
            appendLog(LogDirection.SYS, "Nicht verbunden – Befehl verworfen: $command\\n")
            return
        }
        bluetoothManager.sendCommand(command) { success ->
            if (success) {
                appendLog(LogDirection.TX, "$command\\n")
            }
        }
    }

    private fun appendLog(direction: LogDirection, message: String) {
        val ts = timeFormatter.format(Date())
        val entry = LogEntry(ts, direction, message)
        _uiState.update { state ->
            val updated = (state.debugLogs + entry).takeLast(120)
            state.copy(debugLogs = updated)
        }
    }

    override fun onCleared() {
        super.onCleared()
        bluetoothManager.release()
    }
}
