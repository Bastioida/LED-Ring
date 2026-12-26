package com.ledring.controller.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ledring.controller.model.AfterBootTarget
import com.ledring.controller.model.ConnectionState
import com.ledring.controller.model.EffectCategory
import com.ledring.controller.model.LedCatalog
import com.ledring.controller.model.LogDirection
import com.ledring.controller.model.RgbColor
import com.ledring.controller.ui.components.BluetoothDeviceDialog
import com.ledring.controller.ui.components.ColorWheelPicker
import com.ledring.controller.ui.components.PixelRingPainter
import com.ledring.controller.ui.theme.AppColors
import com.ledring.controller.viewmodel.LedControllerViewModel
import com.ledring.controller.viewmodel.LedUiState
import kotlin.math.roundToInt

private val CardinalStopLabels = listOf("0", "II", "IV", "VI", "VIII", "X")

@Composable
fun MainScreen(
    viewModel: LedControllerViewModel,
    onRequestDevicePicker: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val isConnected = state.connectionState is ConnectionState.Connected

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Column {
                AppHeader(
                    connectionState = state.connectionState,
                    onDeviceButtonClick = onRequestDevicePicker
                )

                val tabLabels = listOf("Steuerung", "Feintuning", "Start-Effekte")
                TabRow(
                    selectedTabIndex = state.selectedTab,
                    containerColor = AppColors.HeaderBg,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    indicator = { tabPositions ->
                        if (state.selectedTab < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[state.selectedTab]),
                                height = 2.5.dp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    },
                    divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) }
                ) {
                    tabLabels.forEachIndexed { idx, label ->
                        Tab(
                            selected = state.selectedTab == idx,
                            onClick = { viewModel.selectTab(idx) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            text = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (state.selectedTab == idx) MaterialTheme.colorScheme.onSurface else AppColors.TextDim,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }

                AnimatedVisibility(
                    visible = !isConnected,
                    enter = fadeIn(tween(180)) + expandVertically(tween(180)),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
                ) {
                    Surface(
                        color = AppColors.DisconnectBannerBg,
                        border = BorderStroke(1.dp, AppColors.LegalRedBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "HC-05 getrennt — Befehle werden nicht gesendet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = onRequestDevicePicker,
                                modifier = Modifier.heightIn(min = 48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AppColors.LegalRedDeep,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Verbinden", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            DebugLogDrawer(
                state = state,
                onToggle = { viewModel.toggleDebugDrawer() },
                onClear = { viewModel.clearDebugLogs() }
            )
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = state.selectedTab,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "TabContentTransition",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { tabIndex ->
            when (tabIndex) {
                0 -> ControlAndEffectsTab(state = state, viewModel = viewModel)
                1 -> FineTuningTab(state = state, viewModel = viewModel)
                else -> BootEffectsTab(state = state, viewModel = viewModel)
            }
        }
    }

    if (state.showDeviceDialog) {
        BluetoothDeviceDialog(
            pairedDevices = state.pairedDevices,
            discoveredDevices = state.discoveredDevices,
            isScanning = state.isScanning,
            initialMac = state.lastDeviceAddress,
            connectionState = state.connectionState,
            onConnect = { viewModel.connectToDevice(it) },
            onConnectByMac = { viewModel.connectByMac(it) },
            onDisconnect = { viewModel.disconnectDevice() },
            onStartScan = { viewModel.startBluetoothScan() },
            onStopScan = { viewModel.stopBluetoothScan() },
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
        is ConnectionState.Connecting -> MaterialTheme.colorScheme.primary to "Verbinde mit ${connectionState.deviceName}…"
        is ConnectionState.Error -> MaterialTheme.colorScheme.secondary to "Getrennt (${connectionState.message})"
        ConnectionState.Disconnected -> MaterialTheme.colorScheme.secondary to "Getrennt"
    }

    Surface(
        color = AppColors.HeaderBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "LED Ring Controller",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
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
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            OutlinedButton(
                onClick = onDeviceButtonClick,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                border = BorderStroke(1.dp, AppColors.OchreBorder),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bluetooth,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Gerät wählen", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ControlAndEffectsTab(
    state: LedUiState,
    viewModel: LedControllerViewModel
) {
    val scrollState = rememberScrollState()
    val haptics = LocalHapticFeedback.current
    val isLegalActive = state.activeMode == "LEGAL"
    val isOffActive = state.activeMode == "OFF"
    val filteredEffects = remember(state.selectedCategory) {
        if (state.selectedCategory == EffectCategory.ALL) LedCatalog.showEffects
        else LedCatalog.showEffects.filter { it.category == state.selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // HERO: LEGALER MODUS – DAUER-ROT
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(
                width = if (isLegalActive) 1.5.dp else 1.dp,
                color = if (isLegalActive) AppColors.LegalRedBright else AppColors.LegalRedBorder
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.activateLegalMode()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 84.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.LegalRedDeep,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    border = BorderStroke(1.5.dp, AppColors.LegalRedBright),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 16.dp, horizontal = 16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "LEGALER MODUS – ROT",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSecondary
                            )
                            Surface(
                                color = if (isLegalActive) AppColors.LegalRed else AppColors.LegalRedBadgeIdle,
                                border = BorderStroke(
                                    1.dp,
                                    if (isLegalActive) AppColors.LegalOnFill else AppColors.LegalRedBorder
                                ),
                                shape = RoundedCornerShape(99.dp)
                            ) {
                                Text(
                                    text = if (isLegalActive) "AKTIV" else "BEREIT",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isLegalActive) AppColors.LegalOnFill else AppColors.LegalRedText,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "Alle 24 LEDs sofort auf reines Dauer-Rot (LEGAL)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                val redPct = ((state.redBrightness / 255f) * 100f).roundToInt()
                val activeStop = (((state.redBrightness - 10) / 245f) * 10f).roundToInt().coerceIn(0, 10)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Rot-Helligkeit (Legaler Modus)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$redPct % · ${state.redBrightness}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Slider(
                        value = state.redBrightness.toFloat(),
                        onValueChange = { viewModel.setRedBrightness(it.roundToInt(), immediate = false) },
                        valueRange = 10f..255f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.secondary,
                            activeTrackColor = MaterialTheme.colorScheme.secondary,
                            inactiveTrackColor = AppColors.SliderTrackInactive
                        )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "Kalibrierte Helligkeitsstufe $activeStop von 10" },
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (idx in 0..10) {
                            val isPeak = idx == activeStop
                            val isLit = idx < activeStop
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        when {
                                            isPeak -> MaterialTheme.colorScheme.secondary
                                            isLit -> AppColors.StopLitBg
                                            else -> AppColors.StopIdleBg
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        when {
                                            isPeak -> AppColors.LegalRedBright
                                            isLit -> AppColors.LegalRedBorder
                                            else -> AppColors.StopIdleBorder
                                        },
                                        RoundedCornerShape(2.dp)
                                    )
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CardinalStopLabels.forEach { stop ->
                            Text(text = stop, style = MaterialTheme.typography.labelSmall, color = AppColors.TextDim)
                        }
                    }
                }

                val presets = listOf("25 %" to 64, "50 %" to 128, "75 %" to 191, "100 % MAX" to 255)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { (label, rbVal) ->
                        val selected = state.redBrightness == rbVal
                        Surface(
                            onClick = { viewModel.setRedBrightness(rbVal, immediate = true) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            color = if (selected) MaterialTheme.colorScheme.secondary else AppColors.PresetIdleBg,
                            border = BorderStroke(
                                1.dp,
                                if (selected) AppColors.LegalRedBright else AppColors.PresetIdleBorder
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                OutlinedButton(
                    onClick = { viewModel.turnAllOff() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isOffActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (isOffActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    border = BorderStroke(1.dp, if (isOffActive) MaterialTheme.colorScheme.primary else AppColors.OchreBorder),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Alles Aus (OFF)", style = MaterialTheme.typography.titleSmall)
                }
            }
        }

        // SEKTION 2: EINFARBIGES LICHT (DAUERFARBE – DIREKT AM RING ÜBERNEHMEN)
        val isSolidActive = state.activeMode == "COLOR"
        val primaryName = LedCatalog.colorDisplayName(state.primaryColor)
        val editCol = state.activeEditColor
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (isSolidActive) 1.5.dp else 1.dp,
                color = if (isSolidActive) state.primaryColor.composeColor.copy(alpha = 0.85f) else MaterialTheme.colorScheme.outlineVariant
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Kopfzeile mit Live-Farbvorschau & Status
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(state.primaryColor.composeColor)
                                .border(1.5.dp, AppColors.SwatchRing, CircleShape)
                        )
                        Column {
                            Text(
                                text = "Eigene Dauerfarbe",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Nur eine Wunschfarbe auf allen 24 LEDs",
                                style = MaterialTheme.typography.labelSmall,
                                color = AppColors.TextDim
                            )
                        }
                    }
                    Surface(
                        color = if (isSolidActive) AppColors.ConnectedBg else AppColors.Surface2,
                        border = BorderStroke(
                            1.dp,
                            if (isSolidActive) AppColors.ConnectedBorder else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(
                            text = if (isSolidActive) "AKTIV" else "AUS",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSolidActive) AppColors.ConnectedGreen else AppColors.TextDim,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                // Schalter: Direkt am Ring übernehmen (Live-Schalter!)
                Surface(
                    color = AppColors.Surface2,
                    border = BorderStroke(
                        1.dp,
                        if (state.solidColorLiveEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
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
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Direkt am Ring übernehmen",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (state.solidColorLiveEnabled) {
                                    "An: Jede gewählte Farbe leuchtet sofort auf allen 24 LEDs"
                                } else {
                                    "Aus: Farben werden nur für Show-Effekte vorbereitet"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = AppColors.TextDim
                            )
                        }
                        Switch(
                            checked = state.solidColorLiveEnabled,
                            onCheckedChange = { viewModel.setSolidColorLiveEnabled(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = AppColors.TextMuted,
                                uncheckedTrackColor = AppColors.Surface3
                            )
                        )
                    }
                }

                // Großer Haupt-Button: Jetzt genau diese Farbe am Ring anzeigen!
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.activateSolidColor(state.primaryColor)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSolidActive) AppColors.Surface3 else MaterialTheme.colorScheme.primary,
                        contentColor = if (isSolidActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
                    ),
                    border = BorderStroke(
                        1.5.dp,
                        state.primaryColor.composeColor.copy(alpha = 0.9f)
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(state.primaryColor.composeColor)
                            .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isSolidActive) {
                            "Aktiv: Alle 24 LEDs in $primaryName"
                        } else {
                            "Jetzt alle 24 LEDs in $primaryName schalten"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 9 Schnellfarben im übersichtlichen 3×3 Raster
                LedCatalog.quickColors.chunked(3).forEach { rowColors ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowColors.forEach { qc ->
                            val active = editCol.r == qc.r && editCol.g == qc.g && editCol.b == qc.b
                            Surface(
                                onClick = { viewModel.setTargetColor(qc.r, qc.g, qc.b, immediate = true) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                color = if (active) AppColors.Surface3 else AppColors.Surface2,
                                border = BorderStroke(
                                    if (active) 1.5.dp else 1.dp,
                                    if (active) qc.composeColor else MaterialTheme.colorScheme.outlineVariant
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(15.dp)
                                            .clip(CircleShape)
                                            .background(qc.composeColor)
                                            .border(1.dp, AppColors.SwatchRing, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = qc.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Farbrad + RGB-Feinwahl + optionaler Umschalter für 2. Effekt-Farbe
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SegmentedToggleChip(
                        label = "Hauptfarbe",
                        active = !state.editingSecondaryColor,
                        onClick = { viewModel.setEditingSecondaryColor(false) },
                        modifier = Modifier.weight(1f)
                    )
                    SegmentedToggleChip(
                        label = "2. Effekt-Farbe",
                        active = state.editingSecondaryColor,
                        onClick = { viewModel.setEditingSecondaryColor(true) },
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = { viewModel.swapPrimarySecondaryColors() },
                        modifier = Modifier.size(48.dp),
                        color = AppColors.Surface2,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = "Farben tauschen",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Surface(
                    color = AppColors.Surface2,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ColorWheelPicker(
                            selectedR = editCol.r,
                            selectedG = editCol.g,
                            selectedB = editCol.b,
                            size = 104.dp,
                            onColorSelected = { r, g, b -> viewModel.setTargetColor(r, g, b, immediate = false) }
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            RgbSliderRow("R", editCol.r, AppColors.ChannelRed, MaterialTheme.colorScheme.secondary) {
                                viewModel.setTargetColor(it, editCol.g, editCol.b, immediate = false)
                            }
                            RgbSliderRow("G", editCol.g, AppColors.ChannelGreen, MaterialTheme.colorScheme.primary) {
                                viewModel.setTargetColor(editCol.r, it, editCol.b, immediate = false)
                            }
                            RgbSliderRow("B", editCol.b, AppColors.ChannelBlue, MaterialTheme.colorScheme.primary) {
                                viewModel.setTargetColor(editCol.r, editCol.g, it, immediate = false)
                            }
                        }
                    }
                }

                // Helligkeit direkt hier griffbereit für Dauerfarbe & Show-Effekte
                val genPct = ((state.generalBrightness / 255f) * 100f).roundToInt()
                LabeledOchreSlider(
                    label = "Helligkeit (Farben & Show-Effekte)",
                    valueText = "$genPct %",
                    value = state.generalBrightness.toFloat(),
                    range = 0f..255f,
                    onValueChange = { viewModel.setGeneralBrightness(it.roundToInt()) }
                )
            }
        }

        // SEKTION 3: 32 SHOW- & LICHTEFFEKTE MIT KATEGORIE-FILTER
        HairlineSection(
            title = "Show- & Lichteffekte",
            badge = "${filteredEffects.size} von ${LedCatalog.showEffects.size} Modi"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LabeledOchreSlider(
                    label = "Effekt-Geschwindigkeit",
                    valueText = "${state.effectSpeed} %",
                    value = state.effectSpeed.toFloat(),
                    range = 1f..100f,
                    onValueChange = { viewModel.setEffectSpeed(it.roundToInt()) }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EffectCategory.entries.forEach { cat ->
                        val active = state.selectedCategory == cat
                        Surface(
                            onClick = { viewModel.selectCategory(cat) },
                            modifier = Modifier.heightIn(min = 44.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                val rows = filteredEffects.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { effect ->
                                val active = state.activeMode == effect.command
                                Surface(
                                    onClick = { viewModel.selectShowEffect(effect.command) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 54.dp),
                                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = effect.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            color = if (active) MaterialTheme.colorScheme.primary else AppColors.OchreCodeBg,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = effect.command,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FineTuningTab(
    state: LedUiState,
    viewModel: LedControllerViewModel
) {
    val scrollState = rememberScrollState()
    val subTabs = listOf(
        Triple(0, "Effekt", Icons.Rounded.Tune),
        Triple(1, "LED-Maler", Icons.Rounded.Brush),
        Triple(2, "Favoriten", Icons.Rounded.Bookmark),
        Triple(3, "Timer", Icons.Rounded.Timer)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Übersichtliche 4er Unter-Navigation – immer nur 1 klarer Bereich auf dem Bildschirm
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            subTabs.forEach { (idx, label, icon) ->
                val active = state.fineTuningSubTab == idx
                Surface(
                    onClick = { viewModel.selectFineTuningSubTab(idx) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        if (active) 1.5.dp else 1.dp,
                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (active) MaterialTheme.colorScheme.primary else AppColors.TextDim,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) MaterialTheme.colorScheme.onSurface else AppColors.TextDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        when (state.fineTuningSubTab) {
            0 -> FineTuningEffectPanel(state = state, viewModel = viewModel)
            1 -> FineTuningPainterPanel(state = state, viewModel = viewModel)
            2 -> FineTuningFavoritesPanel(state = state, viewModel = viewModel)
            else -> FineTuningTimerResetPanel(state = state, viewModel = viewModel)
        }
    }
}

@Composable
private fun FineTuningEffectPanel(
    state: LedUiState,
    viewModel: LedControllerViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Klares Kontext-Banner: Welcher Modus läuft gerade?
        Surface(
            color = AppColors.Surface2,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Aktiver Modus: ${state.getActiveModeDisplayName()}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (state.activeMode == "COLOR" || state.activeMode == "LEGAL" || state.activeMode == "OFF") {
                            "Tipp: Wähle im Tab „Steuerung“ einen Show-Effekt, um Bewegung & Schweif live zu sehen."
                        } else {
                            "Alle Änderungen hier werden sofort live an deinen LED-Ring gesendet."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.TextDim
                    )
                }
            }
        }

        // Karte 1: Bewegung & Ausrichtung
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Bewegung & Ausrichtung",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Drehrichtung", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SegmentedToggleChip(
                            label = "↻ Vorwärts",
                            active = state.direction == 0,
                            onClick = { viewModel.setDirection(0) },
                            modifier = Modifier.weight(1f)
                        )
                        SegmentedToggleChip(
                            label = "↺ Rückwärts",
                            active = state.direction == 1,
                            onClick = { viewModel.setDirection(1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Ring-Aufteilung", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SegmentedToggleChip(
                            label = "Ganzer Ring (360°)",
                            active = state.mirror == 0,
                            onClick = { viewModel.setMirror(0) },
                            modifier = Modifier.weight(1f)
                        )
                        SegmentedToggleChip(
                            label = "Gespiegelt (2× 180°)",
                            active = state.mirror == 1,
                            onClick = { viewModel.setMirror(1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                DescribedSlider(
                    label = "Startpunkt drehen (12-Uhr-Position)",
                    helper = "Verschiebt oben/unten, falls dein Ring leicht gedreht montiert ist.",
                    valueText = "LED ${state.rotOffset}",
                    value = state.rotOffset.toFloat(),
                    range = 0f..23f,
                    onValueChange = { viewModel.setRotOffset(it.roundToInt()) }
                )
            }
        }

        // Karte 2: Optik & Tempo
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Optik & Geschwindigkeit",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                val genPct = ((state.generalBrightness / 255f) * 100f).roundToInt()
                DescribedSlider(
                    label = "Helligkeit",
                    helper = "Gesamthelligkeit für Effekte und eigene Farben.",
                    valueText = "$genPct %",
                    value = state.generalBrightness.toFloat(),
                    range = 0f..255f,
                    onValueChange = { viewModel.setGeneralBrightness(it.roundToInt()) }
                )

                DescribedSlider(
                    label = "Effekt-Tempo",
                    helper = "Wie schnell die Animationen über den Ring laufen.",
                    valueText = "${state.effectSpeed} %",
                    value = state.effectSpeed.toFloat(),
                    range = 1f..100f,
                    onValueChange = { viewModel.setEffectSpeed(it.roundToInt()) }
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                DescribedSlider(
                    label = "Punkt-Breite",
                    helper = "Wie viele LEDs beim Umlauf-Spot gleichzeitig hell leuchten.",
                    valueText = "${state.spotWidth} LED${if (state.spotWidth > 1) "s" else ""}",
                    value = state.spotWidth.toFloat(),
                    range = 1f..6f,
                    onValueChange = { viewModel.setSpotWidth(it.roundToInt()) }
                )

                DescribedSlider(
                    label = "Schweif / Nachleuchten",
                    helper = "Wie lang der Lichtschweif hinter einem laufenden Punkt zieht.",
                    valueText = "${state.trail} %",
                    value = state.trail.toFloat(),
                    range = 0f..100f,
                    onValueChange = { viewModel.setTrail(it.roundToInt()) }
                )

                DescribedSlider(
                    label = "Grund-Leuchten (Glow)",
                    helper = "Helligkeit der übrigen LEDs bei Weiß-Glow, Rot-Glow und Farb-Glow.",
                    valueText = "${state.bgGlow} %",
                    value = state.bgGlow.toFloat(),
                    range = 0f..80f,
                    onValueChange = { viewModel.setBgGlow(it.roundToInt()) }
                )

                DescribedSlider(
                    label = "Auto-Show Wechselzeit",
                    helper = "Nach wie vielen Sekunden die Auto-Show zum nächsten Effekt springt.",
                    valueText = "${state.autoTime} Sek.",
                    value = state.autoTime.toFloat(),
                    range = 2f..30f,
                    onValueChange = { viewModel.setAutoTime(it.roundToInt()) }
                )
            }
        }

        OutlinedButton(
            onClick = { viewModel.resetLookDefaults() },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Optik-Regler auf Standard zurücksetzen", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun FineTuningPainterPanel(
    state: LedUiState,
    viewModel: LedControllerViewModel
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Einzel-LED-Maler",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Wähle eine Pinsel-Farbe und tippe einzelne LEDs im Ring an – jede Änderung erscheint sofort am Ring.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextDim
                )
            }

            // Pinsel-Palette direkt im Maler (kein Tab-Wechsel mehr nötig!)
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.painterEraserMode) "Werkzeug: Radierer (LED aus)" else "Pinsel: ${LedCatalog.colorDisplayName(state.painterBrushColor)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        onClick = { viewModel.setPainterEraserMode(!state.painterEraserMode) },
                        color = if (state.painterEraserMode) MaterialTheme.colorScheme.secondaryContainer else AppColors.Surface2,
                        border = BorderStroke(
                            1.dp,
                            if (state.painterEraserMode) AppColors.LegalRedBright else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (state.painterEraserMode) "Radierer AN" else "Radierer",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.painterEraserMode) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val brushColors = listOf(RgbColor(255, 0, 0)) + LedCatalog.quickColors.map { RgbColor(it.r, it.g, it.b) }
                    brushColors.forEach { col ->
                        val selected = !state.painterEraserMode && state.painterBrushColor == col
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(col.composeColor)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) Color.White else AppColors.SwatchRing,
                                    shape = CircleShape
                                )
                                .selectable(
                                    selected = selected,
                                    onClick = { viewModel.setPainterBrushColor(col) }
                                )
                        )
                    }
                }
            }

            PixelRingPainter(
                pixels = state.customPixels,
                rotOffset = state.rotOffset,
                onPixelTapped = { idx, toggle -> viewModel.paintPixel(idx, toggle) }
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.fillAllPixelsWithBrush() },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Alle 24 füllen", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = { viewModel.clearAllPixels() },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = AppColors.Surface2,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Ring leeren", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun FineTuningFavoritesPanel(
    state: LedUiState,
    viewModel: LedControllerViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Speichere bis zu 6 Lieblings-Kombinationen (Modus, Farbe, Helligkeit & Tempo) zum schnellen Abrufen.",
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.TextDim
        )

        state.presets.forEachIndexed { slotIndex, preset ->
            val modeLabel = if (preset != null) {
                LedCatalog.modeDisplayName(preset.mode, preset.primaryColor)
            } else {
                "Noch nicht belegt"
            }
            val detailLabel = if (preset != null) {
                val bPct = ((preset.generalBrightness / 255f) * 100f).roundToInt()
                "Helligkeit $bPct % · Tempo ${preset.speed} %"
            } else {
                "Aktuelle Einstellung mit „Speichern“ ablegen"
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (preset != null) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        preset == null -> AppColors.Surface3
                                        preset.mode == "LEGAL" -> AppColors.LegalRed
                                        else -> preset.primaryColor.composeColor
                                    }
                                )
                                .border(1.dp, AppColors.SwatchRing, CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Favorit ${slotIndex + 1} · $modeLabel",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = detailLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = AppColors.TextDim
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.loadPreset(slotIndex) },
                            enabled = preset != null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(imageVector = Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Laden", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = { viewModel.savePreset(slotIndex) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = AppColors.Surface2,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Speichern", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FineTuningTimerResetPanel(
    state: LedUiState,
    viewModel: LedControllerViewModel
) {
    val timerText = if (state.sleepTimerRemainingSec > 0) {
        val m = state.sleepTimerRemainingSec / 60
        val s = state.sleepTimerRemainingSec % 60
        "Aktiv · %02d:%02d verbleibend".format(m, s)
    } else {
        "Ausgeschaltet"
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Abschalt-Timer",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = timerText,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.sleepTimerRemainingSec > 0) MaterialTheme.colorScheme.primary else AppColors.TextDim
                    )
                }
                Text(
                    text = "Schaltet den LED-Ring nach Ablauf der gewählten Zeit automatisch komplett aus.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextDim
                )

                val options = listOf("Aus" to 0, "5 Min" to 5, "15 Min" to 15, "30 Min" to 30, "60 Min" to 60)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { (lbl, mins) ->
                        val active = state.sleepTimerMinutes == mins
                        Surface(
                            onClick = { viewModel.setSleepTimer(mins) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else AppColors.Surface2,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, AppColors.LegalRedBorder),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Werkseinstellungen",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Setzt alle im Arduino gespeicherten Einstellungen (inkl. Einschalt-Effekt) auf die Standardwerte zurück.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { viewModel.requestFactoryReset() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (state.resetConfirmArmed) AppColors.LegalRedBright else AppColors.LegalRedBorder
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.resetConfirmArmed) "Nochmal tippen zum Bestätigen" else "Alles auf Werkseinstellungen zurücksetzen",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun DescribedSlider(
    label: String,
    helper: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(text = valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Text(text = helper, style = MaterialTheme.typography.labelSmall, color = AppColors.TextDim)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = AppColors.SliderTrackInactive
            )
        )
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Wähle aus 16 Einschalt-Animationen (inkl. 9 mehrstufiger Multi-Effekt-Sequenzen). Auswahl, Helligkeit, Tempo und Zielmodus werden lokal gespeichert und im Arduino-EEPROM abgelegt.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp)
            )
        }

        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LedCatalog.bootEffects.forEach { boot ->
                val selected = state.selectedBootEffect == boot.command
                Surface(
                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) AppColors.LegalRedBright else MaterialTheme.colorScheme.outlineVariant
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .selectable(
                            selected = selected,
                            onClick = { viewModel.selectBootEffect(boot.command) },
                            role = Role.RadioButton
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = AppColors.LegalRedBright,
                                unselectedColor = AppColors.TextDim
                            ),
                            modifier = Modifier.padding(top = 1.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = boot.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = boot.durationLabel, style = MaterialTheme.typography.labelSmall, color = AppColors.TextDim)
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.primary else AppColors.OchreCodeBg,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = boot.command,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = boot.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (boot.phases.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    boot.phases.forEach { seg ->
                                        Box(
                                            modifier = Modifier
                                                .weight(seg.weight)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(seg.color.copy(alpha = if (selected) 0.92f else 0.55f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        HairlineSection(title = "Einschalt-Optionen", badge = "BOOTB · BOOTS · EEPROM") {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val bootPct = ((state.bootBrightness / 255f) * 100f).roundToInt()
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Helligkeit des Einschalt-Effekts", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        Text("$bootPct % · ${state.bootBrightness}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Slider(
                        value = state.bootBrightness.toFloat(),
                        onValueChange = { viewModel.setBootBrightness(it.roundToInt()) },
                        valueRange = 10f..255f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.secondary,
                            activeTrackColor = MaterialTheme.colorScheme.secondary,
                            inactiveTrackColor = AppColors.SliderTrackInactive
                        )
                    )
                }

                LabeledOchreSlider(
                    label = "Tempo des Einschalt-Effekts",
                    valueText = "${state.bootSpeed} % · BOOTS${state.bootSpeed}",
                    value = state.bootSpeed.toFloat(),
                    range = 1f..100f,
                    onValueChange = { viewModel.setBootSpeed(it.roundToInt()) }
                )

                Button(
                    onClick = { viewModel.testBootEffect() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 13.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Start-Effekt jetzt testen (Vorschau)", style = MaterialTheme.typography.titleSmall)
                }

                Column {
                    Text(
                        text = "Nach dem Einschalt-Effekt wechseln zu:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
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
                            textStyle = MaterialTheme.typography.bodyLarge,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            AfterBootTarget.entries.forEach { target ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = targetLabel(target),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface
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

    Surface(
        color = AppColors.DrawerBg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Surface(
                onClick = onToggle,
                color = AppColors.DrawerBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Debug-Log (Bluetooth) · ${state.debugLogs.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.isDebugOpen) {
                            IconButton(onClick = onClear, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Log leeren",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = if (state.isDebugOpen) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                            contentDescription = if (state.isDebugOpen) "Log schließen" else "Log öffnen",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = state.isDebugOpen,
                enter = fadeIn(tween(180)) + expandVertically(tween(180)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(140))
            ) {
                Column {
                    Surface(
                        color = AppColors.LogTerminalBg,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(136.dp)
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            items(state.debugLogs) { entry ->
                                val (prefix, color) = when (entry.direction) {
                                    LogDirection.TX -> "TX " to MaterialTheme.colorScheme.onPrimaryContainer
                                    LogDirection.RX -> "RX " to AppColors.ConnectedGreen
                                    LogDirection.SYS -> "SYS " to AppColors.TextDim
                                }
                                Text(
                                    text = "[${entry.timestamp}] $prefix${entry.message}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = color
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun SegmentedToggleChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LabeledOchreSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(text = valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = AppColors.SliderTrackInactive
            )
        )
    }
}

@Composable
private fun HairlineSection(
    title: String,
    badge: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(text = badge, style = MaterialTheme.typography.labelSmall, color = AppColors.TextDim)
        }
        content()
    }
}

@Composable
private fun RgbSliderRow(
    label: String,
    value: Int,
    labelColor: Color,
    sliderAccent: Color,
    onChange: (Int) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
            modifier = Modifier.width(16.dp)
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = 0f..255f,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp),
            colors = SliderDefaults.colors(
                thumbColor = sliderAccent,
                activeTrackColor = sliderAccent,
                inactiveTrackColor = AppColors.SliderTrackInactive
            )
        )
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(30.dp)
        )
    }
}
