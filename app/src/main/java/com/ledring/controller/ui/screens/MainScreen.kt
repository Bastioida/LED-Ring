package com.ledring.controller.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledring.controller.model.AfterBootTarget
import com.ledring.controller.model.ConnectionState
import com.ledring.controller.model.LedCatalog
import com.ledring.controller.model.LogDirection
import com.ledring.controller.ui.components.BluetoothDeviceDialog
import com.ledring.controller.ui.components.ColorWheelPicker
import com.ledring.controller.ui.theme.AppColors
import com.ledring.controller.viewmodel.LedControllerViewModel
import com.ledring.controller.viewmodel.LedUiState
import kotlin.math.roundToInt

@Composable
fun MainScreen(
    viewModel: LedControllerViewModel,
    onRequestDevicePicker: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .statusBarsPadding()
    ) {
        // 1. IMMER SICHTBARE KOPFZEILE
        AppHeader(
            connectionState = state.connectionState,
            onDeviceButtonClick = onRequestDevicePicker
        )

        // 2. TAB-NAVIGATION (2 HAUPTBEREICHE)
        TabRow(
            selectedTabIndex = state.selectedTab,
            containerColor = AppColors.HeaderBg,
            contentColor = AppColors.TextPrimary,
            indicator = { tabPositions ->
                if (state.selectedTab < tabPositions.size) {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[state.selectedTab]),
                        height = 3.dp,
                        color = AppColors.LegalRed
                    )
                }
            },
            divider = { HorizontalDivider(color = AppColors.Border) }
        ) {
            Tab(
                selected = state.selectedTab == 0,
                onClick = { viewModel.selectTab(0) },
                text = {
                    Text(
                        text = "Steuerung & Effekte",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = if (state.selectedTab == 0) AppColors.TextPrimary else AppColors.TextMuted
                    )
                }
            )
            Tab(
                selected = state.selectedTab == 1,
                onClick = { viewModel.selectTab(1) },
                text = {
                    Text(
                        text = "Einschalt-Effekte",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = if (state.selectedTab == 1) AppColors.TextPrimary else AppColors.TextMuted
                    )
                }
            )
        }

        // 3. HAUPTINHALT
        Box(modifier = Modifier.weight(1f)) {
            if (state.selectedTab == 0) {
                ControlAndEffectsTab(state = state, viewModel = viewModel)
            } else {
                BootEffectsTab(state = state, viewModel = viewModel)
            }
        }

        // 4. EINKLAPPBARER DEBUG-LOG
        DebugLogDrawer(
            state = state,
            onToggle = { viewModel.toggleDebugDrawer() },
            onClear = { viewModel.clearDebugLogs() }
        )
    }

    if (state.showDeviceDialog) {
        BluetoothDeviceDialog(
            devices = state.pairedDevices,
            connectionState = state.connectionState,
            onConnect = { viewModel.connectToDevice(it) },
            onDisconnect = { viewModel.disconnectDevice() },
            onRefresh = { viewModel.refreshPairedDevices() },
            onDismiss = { viewModel.closeDeviceDialog() }
        )
    }
}

@Composable
private fun AppHeader(
    connectionState: ConnectionState,
    onDeviceButtonClick: () -> Unit
) {
    val (dotColor, statusText) = when (connectionState) {
        is ConnectionState.Connected -> AppColors.ConnectedGreen to "Verbunden mit ${connectionState.deviceName}"
        is ConnectionState.Connecting -> AppColors.SystemAmber to "Verbinde mit ${connectionState.deviceName}…"
        is ConnectionState.Error -> AppColors.LegalRed to "Getrennt (${connectionState.message})"
        ConnectionState.Disconnected -> AppColors.LegalRed to "Getrennt"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.HeaderBg)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "LED Ring Controller",
                color = AppColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = statusText,
                    color = AppColors.TextMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Button(
            onClick = onDeviceButtonClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = AppColors.AccentBlueSoft,
                contentColor = AppColors.AccentBlueLight
            ),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x663B82F6)),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bluetooth,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "Gerät wählen",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ControlAndEffectsTab(
    state: LedUiState,
    viewModel: LedControllerViewModel
) {
    val scrollState = rememberScrollState()
    val isLegalActive = state.activeMode == "LEGAL"
    val isOffActive = state.activeMode == "OFF"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // HERO-BEREICH: LEGALER MODUS – DAUER-ROT
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF2A1117), AppColors.Surface)
                    )
                )
                .border(
                    width = if (isLegalActive) 2.dp else 1.dp,
                    color = if (isLegalActive) AppColors.LegalRed else Color(0x73FF2A3C),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LEGALER MODUS – DAUER-ROT",
                    color = AppColors.LegalRedText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                if (isLegalActive) {
                    Text(
                        text = "● AKTIV",
                        color = Color(0xFFFF9CA4),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(Color(0x38FF2A3C))
                            .border(1.dp, Color(0x80FF2A3C), RoundedCornerShape(99.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            // Großer Haupt-Button LEGALER MODUS – ROT
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(AppColors.LegalRedBright, AppColors.LegalRedDeep)
                        )
                    )
                    .border(2.dp, Color(0xBFFF505F), RoundedCornerShape(16.dp))
                    .clickable { viewModel.activateLegalMode() }
                    .padding(vertical = 22.dp, horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "LEGALER MODUS – ROT",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Alle 24 LEDs sofort auf reines Dauer-Rot (LEGAL)",
                        color = Color(0xD9FFFFFF),
                        fontSize = 12.sp
                    )
                }
            }

            // Direkte Rot-Helligkeitssteuerung (10–255)
            val redPct = ((state.redBrightness / 255f) * 100f).roundToInt()
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Rot-Helligkeit (Legaler Modus)",
                        color = AppColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$redPct % (${state.redBrightness})",
                        color = AppColors.LegalRedText,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = state.redBrightness.toFloat(),
                    onValueChange = { viewModel.setRedBrightness(it.roundToInt(), immediate = false) },
                    valueRange = 10f..255f,
                    colors = SliderDefaults.colors(
                        thumbColor = AppColors.LegalRed,
                        activeTrackColor = AppColors.LegalRed,
                        inactiveTrackColor = AppColors.Surface3
                    )
                )
            }

            // Schnellwahl-Buttons: 25%, 50%, 75%, 100% MAX
            val presets = listOf(
                "25 %" to 64,
                "50 %" to 128,
                "75 %" to 191,
                "100 % MAX" to 255
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { (label, rbVal) ->
                    val selected = state.redBrightness == rbVal
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) AppColors.LegalRed else Color(0x18FF2A3C))
                            .border(
                                1.dp,
                                if (selected) Color(0xFFFF7B86) else Color(0x40FF2A3C),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { viewModel.setRedBrightness(rbVal, immediate = true) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) Color.White else Color(0xFFFFC2C7),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Alles Aus Button
            Button(
                onClick = { viewModel.turnAllOff() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isOffActive) Color(0xFF273043) else AppColors.Surface2,
                    contentColor = AppColors.TextPrimary
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isOffActive) Color(0xFF94A3B8) else AppColors.BorderStrong
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PowerSettingsNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Alles Aus (OFF)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        // SEKTION 2: SHOW- & LICHTEFFEKTE (2-SPALTIGES RASTER, 16 MODI)
        SectionCard(title = "SHOW- & LICHTEFFEKTE", badge = "${LedCatalog.showEffects.size} Modi") {
            val rows = LedCatalog.showEffects.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { effect ->
                            val active = state.activeMode == effect.command
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) Color(0x2E3B82F6) else AppColors.Surface2)
                                    .border(
                                        1.dp,
                                        if (active) AppColors.AccentBlue else AppColors.Border,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { viewModel.selectShowEffect(effect.command) }
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = effect.name,
                                    color = AppColors.TextPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 16.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = effect.command,
                                    color = if (active) Color(0xFFBFDBFE) else AppColors.TextDim,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (active) Color(0x473B82F6) else Color(0x0DFFFFFF))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // SEKTION 3: WEITERE FARBEN & ALLGEMEINE EFFEKT-REGLER
        SectionCard(title = "WEITERE FARBEN & EFFEKT-REGLER", badge = "RGB + B / S") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // 6 Schnellfarben (2 Reihen à 3)
                LedCatalog.quickColors.chunked(3).forEach { rowColors ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowColors.forEach { qc ->
                            val active = state.activeMode == "COLOR" &&
                                state.customR == qc.r && state.customG == qc.g && state.customB == qc.b
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (active) AppColors.Surface3 else AppColors.Surface2)
                                    .border(
                                        1.dp,
                                        if (active) Color.White else AppColors.Border,
                                        RoundedCornerShape(11.dp)
                                    )
                                    .clickable { viewModel.setCustomColor(qc.r, qc.g, qc.b, immediate = true) }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(qc.composeColor)
                                        .border(1.dp, Color(0x40FFFFFF), CircleShape)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = qc.name,
                                    color = AppColors.TextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Farbrad + RGB-Slider
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppColors.Surface2)
                        .border(1.dp, AppColors.Border, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ColorWheelPicker(
                        size = 108.dp,
                        onColorSelected = { r, g, b ->
                            viewModel.setCustomColor(r, g, b, immediate = false)
                        }
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        RgbSliderRow("R", state.customR, Color(0xFFFF5B69)) {
                            viewModel.setCustomColor(it, state.customG, state.customB, immediate = false)
                        }
                        RgbSliderRow("G", state.customG, Color(0xFF4ADE80)) {
                            viewModel.setCustomColor(state.customR, it, state.customB, immediate = false)
                        }
                        RgbSliderRow("B", state.customB, Color(0xFF60A5FA)) {
                            viewModel.setCustomColor(state.customR, state.customG, it, immediate = false)
                        }
                    }
                }

                // Allgemeine Effekt-Helligkeit (0–255)
                val genPct = ((state.generalBrightness / 255f) * 100f).roundToInt()
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Allgemeine Effekt-Helligkeit",
                            color = AppColors.TextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "$genPct % (${state.generalBrightness})",
                            color = AppColors.AccentBlueLight,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = state.generalBrightness.toFloat(),
                        onValueChange = { viewModel.setGeneralBrightness(it.roundToInt()) },
                        valueRange = 0f..255f,
                        colors = SliderDefaults.colors(
                            thumbColor = AppColors.AccentBlue,
                            activeTrackColor = AppColors.AccentBlue,
                            inactiveTrackColor = AppColors.Surface3
                        )
                    )
                }

                // Effekt-Geschwindigkeit (1–100)
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Effekt-Geschwindigkeit",
                            color = AppColors.TextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${state.effectSpeed} %",
                            color = AppColors.AccentBlueLight,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = state.effectSpeed.toFloat(),
                        onValueChange = { viewModel.setEffectSpeed(it.roundToInt()) },
                        valueRange = 1f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = AppColors.AccentBlue,
                            activeTrackColor = AppColors.AccentBlue,
                            inactiveTrackColor = AppColors.Surface3
                        )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BootEffectsTab(
    state: LedUiState,
    viewModel: LedControllerViewModel
) {
    val scrollState = rememberScrollState()
    var dropdownExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Infotext oben
        Text(
            text = "Wähle aus, welche Animation beim Einschalten des LED-Rings abgespielt werden soll. Die Auswahl wird lokal in der App gespeichert und an den Arduino für das EEPROM gesendet.",
            color = Color(0xFFCBD5E1),
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x1A3B82F6))
                .border(1.dp, Color(0x403B82F6), RoundedCornerShape(12.dp))
                .padding(12.dp)
        )

        // Radio-Cards (BOOT0..BOOT10)
        LedCatalog.bootEffects.forEach { boot ->
            val selected = state.selectedBootEffect == boot.command
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) Color(0x1AFF2A3C) else AppColors.Surface)
                    .border(
                        1.dp,
                        if (selected) AppColors.LegalRed else AppColors.Border,
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { viewModel.selectBootEffect(boot.command) }
                    .padding(13.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .border(
                            2.dp,
                            if (selected) AppColors.LegalRed else AppColors.TextDim,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(AppColors.LegalRed)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = boot.title,
                            color = AppColors.TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = boot.command,
                            color = if (selected) AppColors.LegalRedText else AppColors.TextDim,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0x0DFFFFFF))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = boot.description,
                        color = AppColors.TextMuted,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Zusatz-Steuerung: Helligkeit, Vorschau-Test, Zielmodus-Dropdown
        SectionCard(title = "EINSCHALT-OPTIONEN", badge = "EEPROM") {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val bootPct = ((state.bootBrightness / 255f) * 100f).roundToInt()
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Helligkeit des Einschalt-Effekts",
                            color = AppColors.TextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "$bootPct % (${state.bootBrightness})",
                            color = AppColors.LegalRedText,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = state.bootBrightness.toFloat(),
                        onValueChange = { viewModel.setBootBrightness(it.roundToInt()) },
                        valueRange = 10f..255f,
                        colors = SliderDefaults.colors(
                            thumbColor = AppColors.LegalRed,
                            activeTrackColor = AppColors.LegalRed,
                            inactiveTrackColor = AppColors.Surface3
                        )
                    )
                }

                Button(
                    onClick = { viewModel.testBootEffect() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2563EB),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(13.dp),
                    contentPadding = PaddingValues(vertical = 13.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Start-Effekt jetzt testen (Vorschau)",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Dropdown: Nach dem Einschalt-Effekt wechseln zu
                Column {
                    Text(
                        text = "Nach dem Einschalt-Effekt wechseln zu:",
                        color = AppColors.TextPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    fun targetLabel(target: AfterBootTarget): String {
                        return if (target == AfterBootTarget.LAST) {
                            "Letzter Modus (aktuell: ${state.getLastModeDisplayName()})"
                        } else {
                            target.baseLabel
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = dropdownExpanded,
                        onExpandedChange = { dropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = targetLabel(state.afterBootTarget),
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = AppColors.Surface2,
                                unfocusedContainerColor = AppColors.Surface2,
                                focusedBorderColor = AppColors.AccentBlue,
                                unfocusedBorderColor = AppColors.BorderStrong,
                                focusedTextColor = AppColors.TextPrimary,
                                unfocusedTextColor = AppColors.TextPrimary
                            ),
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier.background(AppColors.Surface2)
                        ) {
                            AfterBootTarget.entries.forEach { target ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = targetLabel(target),
                                            color = AppColors.TextPrimary,
                                            fontSize = 13.sp
                                        )
                                    },
                                    onClick = {
                                        viewModel.setAfterBootTarget(target)
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DebugLogDrawer(
    state: LedUiState,
    onToggle: () -> Unit,
    onClear: () -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.debugLogs.size) {
        if (state.debugLogs.isNotEmpty() && state.isDebugOpen) {
            listState.animateScrollToItem(state.debugLogs.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0C0F16))
            .border(width = 1.dp, color = AppColors.Border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle() }
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Debug-Log (ASCII / HC-05 SPP) · ${state.debugLogs.size}",
                color = AppColors.TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.isDebugOpen) {
                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Log leeren",
                            tint = AppColors.TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Icon(
                    imageVector = if (state.isDebugOpen) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                    contentDescription = null,
                    tint = AppColors.TextMuted
                )
            }
        }

        if (state.isDebugOpen) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF07090E))
                    .border(1.dp, AppColors.Border, RoundedCornerShape(10.dp))
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                items(state.debugLogs) { entry ->
                    val (prefix, color) = when (entry.direction) {
                        LogDirection.TX -> "→ TX " to Color(0xFF60A5FA)
                        LogDirection.RX -> "← RX " to Color(0xFF4ADE80)
                        LogDirection.SYS -> "• SYS " to AppColors.SystemAmber
                    }
                    Text(
                        text = "[${entry.timestamp}] $prefix${entry.message}",
                        color = color,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        lineHeight = 15.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    badge: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(AppColors.Surface)
            .border(1.dp, AppColors.Border, RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = AppColors.TextMuted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp
            )
            Text(
                text = badge,
                color = AppColors.TextDim,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }
        content()
    }
}

@Composable
private fun RgbSliderRow(
    label: String,
    value: Int,
    accent: Color,
    onChange: (Int) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            modifier = Modifier.width(14.dp)
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = 0f..255f,
            modifier = Modifier
                .weight(1f)
                .height(30.dp),
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = AppColors.Surface3
            )
        )
        Text(
            text = value.toString(),
            color = AppColors.TextMuted,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            modifier = Modifier.width(26.dp)
        )
    }
}
