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
import com.ledring.controller.model.EffectCategory
import com.ledring.controller.model.FavoritePreset
import com.ledring.controller.model.LedCatalog
import com.ledring.controller.model.LogDirection
import com.ledring.controller.model.LogEntry
import com.ledring.controller.model.RgbColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LedUiState(
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val pairedDevices: List<BluetoothDeviceUi> = emptyList(),
    val discoveredDevices: List<BluetoothDeviceUi> = emptyList(),
    val isScanning: Boolean = false,
    val lastDeviceAddress: String = "",
    val showDeviceDialog: Boolean = false,
    val selectedTab: Int = 0, // 0 = Steuerung, 1 = Anpassen, 2 = Start-Effekte
    val controlSubMode: Int = 0, // Option C 3-way switcher: 0 = Legaler Modus, 1 = Dauerfarbe, 2 = Show-Effekte
    val fineTuningSubTab: Int = 0, // 0 = Effekt, 1 = LED-Maler, 2 = Favoriten, 3 = Timer
    val selectedCategory: EffectCategory = EffectCategory.ALL,
    val activeMode: String = "LEGAL", // LEGAL | OFF | M0..M31 | COLOR | CUSTOM_PIX
    val lastNonBootMode: String = "LEGAL",
    val redBrightness: Int = 255,
    val generalBrightness: Int = 180,
    val effectSpeed: Int = 50,
    val solidColorLiveEnabled: Boolean = true,
    val editingSecondaryColor: Boolean = false,
    val primaryColor: RgbColor = RgbColor(0, 255, 220),
    val secondaryColor: RgbColor = RgbColor(255, 60, 0),
    val painterBrushColor: RgbColor = RgbColor(0, 255, 220),
    val painterEraserMode: Boolean = false,
    val direction: Int = 0, // 0 = CW, 1 = CCW
    val mirror: Int = 0, // 0 = 360, 1 = 2x180
    val spotWidth: Int = 1, // 1..6
    val trail: Int = 45, // 0..100
    val bgGlow: Int = 30, // 0..80
    val autoTime: Int = 4, // 2..30
    val rotOffset: Int = 0, // 0..23
    val customPixels: List<RgbColor> = List(24) { RgbColor(0, 0, 0) },
    val presets: List<FavoritePreset?> = List(6) { null },
    val sleepTimerMinutes: Int = 0,
    val sleepTimerRemainingSec: Int = 0,
    val resetConfirmArmed: Boolean = false,
    val selectedBootEffect: String = "BOOT1",
    val bootBrightness: Int = 255,
    val bootSpeed: Int = 50,
    val afterBootTarget: AfterBootTarget = AfterBootTarget.LEGAL,
    val debugLogs: List<LogEntry> = emptyList(),
    val isDebugOpen: Boolean = false
) {
    val activeEditColor: RgbColor get() = if (editingSecondaryColor) secondaryColor else primaryColor

    fun getLastModeDisplayName(): String = LedCatalog.modeDisplayName(lastNonBootMode, primaryColor)
    fun getActiveModeDisplayName(): String = LedCatalog.modeDisplayName(activeMode, primaryColor)
}

class LedControllerViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreferences(application)
    val bluetoothManager = BluetoothSppManager(application)

    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.GERMANY)

    private val _uiState = MutableStateFlow(
        LedUiState(
            lastDeviceAddress = prefs.lastDeviceAddress ?: "",
            redBrightness = prefs.redBrightness,
            generalBrightness = prefs.generalBrightness,
            effectSpeed = prefs.effectSpeed,
            direction = prefs.direction,
            mirror = prefs.mirror,
            spotWidth = prefs.spotWidth,
            trail = prefs.trail,
            bgGlow = prefs.bgGlow,
            autoTime = prefs.autoTime,
            rotOffset = prefs.rotOffset,
            presets = prefs.loadPresets(),
            selectedBootEffect = prefs.bootEffectCommand,
            bootBrightness = prefs.bootBrightness,
            bootSpeed = prefs.bootSpeed,
            afterBootTarget = prefs.afterBootTarget
        )
    )
    val uiState: StateFlow<LedUiState> = _uiState.asStateFlow()

    private val lastSentMap = mutableMapOf<String, Long>()
    private val pendingThrottleJobs = mutableMapOf<String, Job>()
    private var sleepTimerJob: Job? = null
    private var resetArmJob: Job? = null
    private var sequenceJob: Job? = null
    private var lastNonZeroBgGlow: Int = prefs.bgGlow.takeIf { it > 0 } ?: 30

    init {
        appendLog(LogDirection.SYS, "App gestartet (100 % Offline · 32 Modi · 16 Start-Effekte)")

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
        viewModelScope.launch {
            bluetoothManager.isScanning.collect { scanning ->
                _uiState.update { it.copy(isScanning = scanning) }
            }
        }
        viewModelScope.launch {
            bluetoothManager.discoveredDevices.collect { found ->
                _uiState.update { it.copy(discoveredDevices = found) }
            }
        }
        viewModelScope.launch {
            bluetoothManager.bondRefreshTrigger.collect {
                refreshPairedDevices()
            }
        }
    }

    fun selectTab(index: Int) { _uiState.update { it.copy(selectedTab = index) } }
    fun selectControlSubMode(index: Int) { _uiState.update { it.copy(controlSubMode = index.coerceIn(0, 2)) } }
    fun selectFineTuningSubTab(index: Int) { _uiState.update { it.copy(fineTuningSubTab = index.coerceIn(0, 3)) } }
    fun selectCategory(cat: EffectCategory) { _uiState.update { it.copy(selectedCategory = cat) } }

    fun openDeviceDialog() {
        val devices = bluetoothManager.getPairedDevices()
        _uiState.update { it.copy(pairedDevices = devices, showDeviceDialog = true) }
        if (bluetoothManager.hasScanPermission() && bluetoothManager.isBluetoothEnabled()) {
            bluetoothManager.startDiscovery()
        }
    }
    fun closeDeviceDialog() {
        bluetoothManager.stopDiscovery()
        _uiState.update { it.copy(showDeviceDialog = false) }
    }
    fun refreshPairedDevices() {
        val devices = bluetoothManager.getPairedDevices()
        _uiState.update { it.copy(pairedDevices = devices) }
    }
    fun startBluetoothScan() {
        refreshPairedDevices()
        bluetoothManager.startDiscovery()
    }
    fun stopBluetoothScan() {
        bluetoothManager.stopDiscovery()
    }

    fun connectToDevice(device: BluetoothDeviceUi) {
        prefs.lastDeviceAddress = device.address
        _uiState.update { it.copy(lastDeviceAddress = device.address) }
        closeDeviceDialog()
        bluetoothManager.connect(device.address) {
            appendLog(LogDirection.TX, "BTCONN\\n (Grün-Bestätigung)")
        }
    }

    fun connectByMac(macAddress: String) {
        val normalized = macAddress.trim().uppercase().replace('-', ':')
        prefs.lastDeviceAddress = normalized
        _uiState.update { it.copy(lastDeviceAddress = normalized) }
        closeDeviceDialog()
        bluetoothManager.connect(normalized) {
            appendLog(LogDirection.TX, "BTCONN\\n (Grün-Bestätigung)")
        }
    }
    fun disconnectDevice() { bluetoothManager.disconnect() }

    fun activateLegalMode() {
        _uiState.update { it.copy(activeMode = "LEGAL", lastNonBootMode = "LEGAL", controlSubMode = 0) }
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
        _uiState.update { it.copy(activeMode = command, lastNonBootMode = command, controlSubMode = 2) }
        sendImmediate(command)
    }

    fun setSolidColorLiveEnabled(enabled: Boolean) {
        _uiState.update {
            it.copy(
                solidColorLiveEnabled = enabled,
                editingSecondaryColor = if (enabled) false else it.editingSecondaryColor
            )
        }
        if (enabled) {
            activateSolidColor(_uiState.value.primaryColor)
        }
    }

    fun activateSolidColor(color: RgbColor = _uiState.value.primaryColor) {
        val col = RgbColor(color.r.coerceIn(0, 255), color.g.coerceIn(0, 255), color.b.coerceIn(0, 255))
        val prevMode = _uiState.value.activeMode
        val prevBrightness = _uiState.value.generalBrightness
        val effectiveBrightness = if (prevBrightness < 25) 180 else prevBrightness
        val needBrightnessBump = effectiveBrightness != prevBrightness

        if (needBrightnessBump) {
            prefs.generalBrightness = effectiveBrightness
        }

        pendingThrottleJobs["COLOR"]?.cancel()
        sequenceJob?.cancel()

        _uiState.update {
            it.copy(
                primaryColor = col,
                activeMode = "COLOR",
                lastNonBootMode = "COLOR",
                controlSubMode = 1,
                editingSecondaryColor = false,
                generalBrightness = effectiveBrightness
            )
        }

        // Arduino-kompatibler Sofortwechsel:
        // Wenn vorher ein Show-Effekt (M0..M31) oder Pixel-Maler aktiv war, schaltet OFF -> C<R>,<G>,<B>
        // den bereits geflashten Arduino garantiert sofort in den reinen Dauerfarbe-Modus (MODE_COLOR)!
        val needsOffPrefix = prevMode != "COLOR" && prevMode != "OFF" && prevMode != "LEGAL"
        val cmds = buildList {
            if (needsOffPrefix) add("OFF")
            add("C${col.r},${col.g},${col.b}")
            if (needBrightnessBump) add("B$effectiveBrightness")
        }

        if (cmds.size == 1) {
            sendImmediate(cmds.first())
        } else {
            sendSequence(cmds, delayMs = 60L)
        }
    }

    fun setEditingSecondaryColor(secondary: Boolean) {
        _uiState.update {
            it.copy(
                editingSecondaryColor = secondary,
                solidColorLiveEnabled = if (secondary) false else it.solidColorLiveEnabled
            )
        }
    }

    fun swapPrimarySecondaryColors() {
        val st = _uiState.value
        val newPrimary = st.secondaryColor
        val newSecondary = st.primaryColor
        _uiState.update { it.copy(primaryColor = newPrimary, secondaryColor = newSecondary) }
        sendSequence(
            listOf(
                "C${newPrimary.r},${newPrimary.g},${newPrimary.b}",
                "C2${newSecondary.r},${newSecondary.g},${newSecondary.b}"
            ),
            delayMs = 50L
        )
    }

    fun setTargetColor(r: Int, g: Int, b: Int, immediate: Boolean = false) {
        val col = RgbColor(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
        val st = _uiState.value
        if (st.editingSecondaryColor) {
            _uiState.update { it.copy(secondaryColor = col) }
            val cmd = "C2${col.r},${col.g},${col.b}"
            if (immediate) sendImmediate(cmd) else sendThrottled("COLOR2", cmd)
            return
        }

        if (st.solidColorLiveEnabled) {
            if (st.activeMode != "COLOR") {
                activateSolidColor(col)
            } else {
                _uiState.update { it.copy(primaryColor = col, lastNonBootMode = "COLOR") }
                val cmd = "C${col.r},${col.g},${col.b}"
                if (immediate) sendImmediate(cmd) else sendThrottled("COLOR", cmd)
            }
        } else {
            _uiState.update { it.copy(primaryColor = col) }
            val cmd = "C${col.r},${col.g},${col.b}"
            if (immediate) sendImmediate(cmd) else sendThrottled("COLOR", cmd)
        }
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

    // Fine-tuning parameters
    fun setDirection(dir: Int) {
        val d = dir.coerceIn(0, 1)
        prefs.direction = d
        _uiState.update { it.copy(direction = d) }
        sendImmediate("DIR$d")
    }

    fun setMirror(mir: Int) {
        val m = mir.coerceIn(0, 1)
        prefs.mirror = m
        _uiState.update { it.copy(mirror = m) }
        sendImmediate("MIR$m")
    }

    fun setSpotWidth(w: Int) {
        val clamped = w.coerceIn(1, 6)
        prefs.spotWidth = clamped
        _uiState.update { it.copy(spotWidth = clamped) }
        sendThrottled("W", "W$clamped")
    }

    fun setTrail(f: Int) {
        val clamped = f.coerceIn(0, 100)
        prefs.trail = clamped
        _uiState.update { it.copy(trail = clamped) }
        sendThrottled("F", "F$clamped")
    }

    fun setBgGlow(bg: Int) {
        val clamped = bg.coerceIn(0, 80)
        if (clamped > 0) lastNonZeroBgGlow = clamped
        prefs.bgGlow = clamped
        _uiState.update { it.copy(bgGlow = clamped) }
        sendThrottled("BG", "BG$clamped")
    }

    fun toggleBgGlowEnabled(enabled: Boolean) {
        val next = if (enabled) lastNonZeroBgGlow.coerceIn(5, 80) else 0
        prefs.bgGlow = next
        _uiState.update { it.copy(bgGlow = next) }
        sendImmediate("BG$next")
    }

    fun setAutoTime(sec: Int) {
        val clamped = sec.coerceIn(2, 30)
        prefs.autoTime = clamped
        _uiState.update { it.copy(autoTime = clamped) }
        sendThrottled("AT", "AT$clamped")
    }

    fun setRotOffset(offset: Int) {
        val clamped = offset.coerceIn(0, 23)
        prefs.rotOffset = clamped
        _uiState.update { it.copy(rotOffset = clamped) }
        sendThrottled("ROT", "ROT$clamped")
    }

    fun resetLookDefaults() {
        prefs.direction = 0
        prefs.mirror = 0
        prefs.spotWidth = 1
        prefs.trail = 45
        prefs.bgGlow = 30
        prefs.autoTime = 4
        prefs.rotOffset = 0
        _uiState.update {
            it.copy(
                direction = 0,
                mirror = 0,
                spotWidth = 1,
                trail = 45,
                bgGlow = 30,
                autoTime = 4,
                rotOffset = 0
            )
        }
        sendSequence(listOf("DIR0", "MIR0", "W1", "F45", "BG30", "AT4", "ROT0"), delayMs = 45L)
    }

    // 24-LED Pixel Painter
    fun setPainterBrushColor(color: RgbColor) {
        _uiState.update { it.copy(painterBrushColor = color, painterEraserMode = false) }
    }

    fun setPainterEraserMode(enabled: Boolean) {
        _uiState.update { it.copy(painterEraserMode = enabled) }
    }

    fun paintPixel(index: Int, toggle: Boolean) {
        if (index !in 0..23) return
        val st = _uiState.value
        val cur = st.customPixels[index]
        val paintCol = if (st.painterEraserMode) RgbColor(0, 0, 0) else st.painterBrushColor
        val nextCol = if (!st.painterEraserMode && toggle && cur == paintCol) RgbColor(0, 0, 0) else paintCol
        if (!toggle && cur == nextCol) return
        val updated = st.customPixels.toMutableList()
        updated[index] = nextCol
        _uiState.update {
            it.copy(customPixels = updated, activeMode = "CUSTOM_PIX", lastNonBootMode = "CUSTOM_PIX")
        }
        sendImmediate("PIX$index,${nextCol.r},${nextCol.g},${nextCol.b}")
    }

    fun fillAllPixelsWithBrush() {
        val col = _uiState.value.painterBrushColor
        _uiState.update {
            it.copy(customPixels = List(24) { col })
        }
        activateSolidColor(col)
    }

    fun clearAllPixels() {
        _uiState.update {
            it.copy(customPixels = List(24) { RgbColor(0, 0, 0) }, activeMode = "CUSTOM_PIX")
        }
        sendImmediate("PIXCLR")
    }

    // 6 Favorite Presets
    fun savePreset(index: Int) {
        if (index !in 0..5) return
        val st = _uiState.value
        val preset = FavoritePreset(
            mode = st.activeMode,
            redBrightness = st.redBrightness,
            generalBrightness = st.generalBrightness,
            speed = st.effectSpeed,
            primaryColor = st.primaryColor,
            secondaryColor = st.secondaryColor,
            direction = st.direction,
            mirror = st.mirror,
            spotWidth = st.spotWidth,
            trail = st.trail,
            bgGlow = st.bgGlow
        )
        prefs.savePreset(index, preset)
        val updated = st.presets.toMutableList()
        updated[index] = preset
        _uiState.update { it.copy(presets = updated) }
        appendLog(LogDirection.SYS, "Aktuelles Setup in Favorit P${index + 1} gespeichert.")
    }

    fun loadPreset(index: Int) {
        val preset = _uiState.value.presets.getOrNull(index) ?: return
        prefs.redBrightness = preset.redBrightness
        prefs.generalBrightness = preset.generalBrightness
        prefs.effectSpeed = preset.speed
        prefs.direction = preset.direction
        prefs.mirror = preset.mirror
        prefs.spotWidth = preset.spotWidth
        prefs.trail = preset.trail
        prefs.bgGlow = preset.bgGlow

        _uiState.update { st ->
            val targetSubMode = when {
                preset.mode == "LEGAL" -> 0
                preset.mode == "COLOR" -> 1
                preset.mode.startsWith("M") -> 2
                else -> st.controlSubMode
            }
            st.copy(
                activeMode = preset.mode,
                lastNonBootMode = if (preset.mode != "OFF") preset.mode else st.lastNonBootMode,
                controlSubMode = targetSubMode,
                redBrightness = preset.redBrightness,
                generalBrightness = preset.generalBrightness,
                effectSpeed = preset.speed,
                primaryColor = preset.primaryColor,
                secondaryColor = preset.secondaryColor,
                direction = preset.direction,
                mirror = preset.mirror,
                spotWidth = preset.spotWidth,
                trail = preset.trail,
                bgGlow = preset.bgGlow
            )
        }
        val cmds = buildList {
            add("C2${preset.secondaryColor.r},${preset.secondaryColor.g},${preset.secondaryColor.b}")
            add("B${preset.generalBrightness}")
            add("S${preset.speed}")
            add("DIR${preset.direction}")
            add("MIR${preset.mirror}")
            add("W${preset.spotWidth}")
            add("F${preset.trail}")
            add("BG${preset.bgGlow}")
            when {
                preset.mode == "LEGAL" -> {
                    add("RB${preset.redBrightness}")
                    add("LEGAL")
                }
                preset.mode == "OFF" -> add("OFF")
                preset.mode == "COLOR" -> {
                    add("OFF")
                    add("C${preset.primaryColor.r},${preset.primaryColor.g},${preset.primaryColor.b}")
                }
                preset.mode.startsWith("M") -> {
                    add("C${preset.primaryColor.r},${preset.primaryColor.g},${preset.primaryColor.b}")
                    add(preset.mode)
                }
                else -> add("C${preset.primaryColor.r},${preset.primaryColor.g},${preset.primaryColor.b}")
            }
        }
        sendSequence(cmds, delayMs = 50L)
    }

    // Sleep Timer
    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        val m = minutes.coerceAtLeast(0)
        sendImmediate("TIMER$m")
        if (m == 0) {
            _uiState.update { it.copy(sleepTimerMinutes = 0, sleepTimerRemainingSec = 0) }
            return
        }
        _uiState.update { it.copy(sleepTimerMinutes = m, sleepTimerRemainingSec = m * 60) }
        sleepTimerJob = viewModelScope.launch {
            var rem = m * 60
            while (isActive && rem > 0) {
                delay(1000L)
                rem -= 1
                _uiState.update { it.copy(sleepTimerRemainingSec = rem) }
            }
            if (isActive && rem == 0) {
                _uiState.update { it.copy(sleepTimerMinutes = 0, sleepTimerRemainingSec = 0, activeMode = "OFF") }
                sendImmediate("OFF")
                appendLog(LogDirection.SYS, "Sleep-Timer abgelaufen → Ring ausgeschaltet.")
            }
        }
    }

    // Safe 2-Tap Factory Reset
    fun requestFactoryReset() {
        if (!_uiState.value.resetConfirmArmed) {
            _uiState.update { it.copy(resetConfirmArmed = true) }
            resetArmJob?.cancel()
            resetArmJob = viewModelScope.launch {
                delay(4000L)
                _uiState.update { it.copy(resetConfirmArmed = false) }
            }
            return
        }
        resetArmJob?.cancel()
        sleepTimerJob?.cancel()
        prefs.redBrightness = 255
        prefs.generalBrightness = 180
        prefs.effectSpeed = 50
        prefs.direction = 0
        prefs.mirror = 0
        prefs.spotWidth = 1
        prefs.trail = 45
        prefs.bgGlow = 30
        prefs.autoTime = 4
        prefs.rotOffset = 0
        prefs.bootEffectCommand = "BOOT1"
        prefs.bootBrightness = 255
        prefs.bootSpeed = 50
        prefs.afterBootTarget = AfterBootTarget.LEGAL

        _uiState.update { st ->
            st.copy(
                activeMode = "LEGAL",
                lastNonBootMode = "LEGAL",
                redBrightness = 255,
                generalBrightness = 180,
                effectSpeed = 50,
                direction = 0,
                mirror = 0,
                spotWidth = 1,
                trail = 45,
                bgGlow = 30,
                autoTime = 4,
                rotOffset = 0,
                selectedBootEffect = "BOOT1",
                bootBrightness = 255,
                bootSpeed = 50,
                afterBootTarget = AfterBootTarget.LEGAL,
                sleepTimerMinutes = 0,
                sleepTimerRemainingSec = 0,
                resetConfirmArmed = false
            )
        }
        sendImmediate("RESET")
    }

    // Boot settings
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

    fun setBootSpeed(value: Int) {
        val clamped = value.coerceIn(1, 100)
        prefs.bootSpeed = clamped
        _uiState.update { it.copy(bootSpeed = clamped) }
        sendThrottled("BOOTS", "BOOTS$clamped")
    }

    fun testBootEffect() { sendImmediate("BOOTTEST") }

    fun setAfterBootTarget(target: AfterBootTarget) {
        prefs.afterBootTarget = target
        _uiState.update { it.copy(afterBootTarget = target) }
        sendImmediate(target.command)
    }

    fun toggleDebugDrawer() { _uiState.update { it.copy(isDebugOpen = !it.isDebugOpen) } }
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

    private fun sendSequence(commands: List<String>, delayMs: Long = 50L) {
        sequenceJob?.cancel()
        sequenceJob = viewModelScope.launch {
            commands.forEachIndexed { idx, cmd ->
                if (idx > 0) delay(delayMs)
                sendImmediate(cmd)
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
            if (success) appendLog(LogDirection.TX, "$command\\n")
        }
    }

    private fun appendLog(direction: LogDirection, message: String) {
        val ts = timeFormatter.format(Date())
        val entry = LogEntry(ts, direction, message)
        _uiState.update { state -> state.copy(debugLogs = (state.debugLogs + entry).takeLast(120)) }
    }

    override fun onCleared() {
        super.onCleared()
        bluetoothManager.release()
    }
}
