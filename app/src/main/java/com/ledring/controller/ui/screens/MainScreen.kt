package com.ledring.controller.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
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
import com.ledring.controller.ui.components.CompactLiveRing
import com.ledring.controller.ui.components.EffectMiniPreview
import com.ledring.controller.ui.components.PixelRingPainter
import com.ledring.controller.ui.components.rememberEffectPreviewClock
import com.ledring.controller.ui.components.shortCenterModeLabel
import com.ledring.controller.ui.components.tactilePress
import com.ledring.controller.ui.theme.AppColors
import com.ledring.controller.ui.theme.MotionTokens
import com.ledring.controller.viewmodel.LedControllerViewModel
import com.ledring.controller.viewmodel.LedUiState
import kotlin.math.roundToInt

@Composable
fun MainScreen(
    viewModel: LedControllerViewModel,
    onRequestDevicePicker: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val isConnected = state.connectionState is ConnectionState.Connected

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = AppColors.Background,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            Column {
                AppHeader(
                    connectionState = state.connectionState,
                    logCount = state.debugLogs.size,
                    onDeviceButtonClick = onRequestDevicePicker,
                    onOpenDebugLog = { viewModel.toggleDebugDrawer() }
                )

                AnimatedVisibility(
                    visible = !isConnected,
                    enter = fadeIn(tween(MotionTokens.EnterMs, easing = MotionTokens.EaseOutStrong)) +
                        expandVertically(tween(MotionTokens.EnterMs, easing = MotionTokens.EaseOutStrong)),
                    exit = fadeOut(tween(MotionTokens.ExitMs)) +
                        shrinkVertically(tween(MotionTokens.ExitMs))
                ) {
                    Surface(
                        color = AppColors.DisconnectBannerBg,
                        border = BorderStroke(1.dp, AppColors.LegalRedBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Nicht verbunden – bitte HC-05 koppeln",
                                style = MaterialTheme.typography.bodySmall,
                                color = AppColors.LegalRedText,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val btnInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = onRequestDevicePicker,
                                interactionSource = btnInteraction,
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .tactilePress(btnInteraction),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AppColors.LegalRed,
                                    contentColor = AppColors.LegalOnFill
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text("Verbinden", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            NightCockpitBottomNavBar(
                selectedTab = state.selectedTab,
                onSelectTab = { viewModel.selectTab(it) }
            )
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = state.selectedTab,
            transitionSpec = {
                (fadeIn(tween(MotionTokens.EnterMs, easing = MotionTokens.EaseOutStrong)) +
                    scaleIn(
                        initialScale = 0.985f,
                        animationSpec = tween(MotionTokens.EnterMs, easing = MotionTokens.EaseOutStrong)
                    )) togetherWith fadeOut(tween(MotionTokens.ExitMs))
            },
            label = "MainTabTransition",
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

    if (state.isDebugOpen) {
        DebugLogModal(
            state = state,
            onClear = { viewModel.clearDebugLogs() },
            onDismiss = { viewModel.toggleDebugDrawer() }
        )
    }
}

@Composable
private fun AppHeader(
    connectionState: ConnectionState,
    logCount: Int,
    onDeviceButtonClick: () -> Unit,
    onOpenDebugLog: () -> Unit
) {
    val isConnected = connectionState is ConnectionState.Connected
    val targetDotColor = when (connectionState) {
        is ConnectionState.Connected -> AppColors.ConnectedGreen
        is ConnectionState.Connecting -> AppColors.Primary
        is ConnectionState.Error -> AppColors.LegalRedBright
        ConnectionState.Disconnected -> AppColors.TextDim
    }
    val dotColor by animateColorAsState(
        targetValue = targetDotColor,
        animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
        label = "HeaderStatusDot"
    )
    val statusText = when (connectionState) {
        is ConnectionState.Connected -> "Verbunden · ${connectionState.deviceName}"
        is ConnectionState.Connecting -> "Verbinde…"
        is ConnectionState.Error -> "Getrennt"
        ConnectionState.Disconnected -> "Getrennt"
    }

    Surface(
        color = AppColors.Background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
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
                        color = AppColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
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
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isConnected) AppColors.TextMuted else AppColors.TextDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val logInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = onOpenDebugLog,
                        interactionSource = logInteraction,
                        modifier = Modifier
                            .size(42.dp)
                            .tactilePress(logInteraction),
                        color = AppColors.SurfaceLow,
                        border = BorderStroke(1.dp, AppColors.Border),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = "Debug-Log ($logCount)",
                                tint = AppColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    val btInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = onDeviceButtonClick,
                        interactionSource = btInteraction,
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .tactilePress(btInteraction),
                        color = if (isConnected) AppColors.ConnectedBg else AppColors.Surface2,
                        border = BorderStroke(
                            1.dp,
                            if (isConnected) AppColors.ConnectedBorder else AppColors.Border
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bluetooth,
                                contentDescription = null,
                                tint = if (isConnected) AppColors.ConnectedGreen else AppColors.Primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Gerät",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isConnected) AppColors.ConnectedGreen else AppColors.TextPrimary
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = AppColors.Border)
        }
    }
}

@Composable
private fun NightCockpitBottomNavBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val items = listOf(
        Triple(0, "Steuerung", Icons.Rounded.LightMode),
        Triple(1, "Anpassen", Icons.Rounded.Tune),
        Triple(2, "Start-Effekte", Icons.Rounded.RocketLaunch)
    )

    Surface(
        color = AppColors.SurfaceLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            HorizontalDivider(color = AppColors.Border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { (idx, label, icon) ->
                    val selected = selectedTab == idx
                    val interaction = remember { MutableInteractionSource() }
                    val bg by animateColorAsState(
                        targetValue = if (selected) AppColors.PrimaryTint else Color.Transparent,
                        animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                        label = "NavBg_$idx"
                    )
                    val borderCol by animateColorAsState(
                        targetValue = if (selected) AppColors.PrimaryBorder else Color.Transparent,
                        animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                        label = "NavBorder_$idx"
                    )
                    val contentCol by animateColorAsState(
                        targetValue = if (selected) AppColors.Primary else AppColors.TextMuted,
                        animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                        label = "NavContent_$idx"
                    )

                    Surface(
                        onClick = { onSelectTab(idx) },
                        interactionSource = interaction,
                        color = bg,
                        border = BorderStroke(1.dp, borderCol),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .tactilePress(interaction)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = contentCol,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = contentCol,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * STITCH OPTION C — Ultra-Minimal 3-Way Mode Switcher ("Steuerung")
 * Combined with Option A's rich visual effect cards featuring live animated mini LED rings!
 */
@Composable
private fun ControlAndEffectsTab(
    state: LedUiState,
    viewModel: LedControllerViewModel
) {
    val scrollState = rememberScrollState()
    val isOffActive = state.activeMode == "OFF"
    val activeBrightnessPct = when (state.activeMode) {
        "OFF" -> 0
        "LEGAL" -> ((state.redBrightness / 255f) * 100f).roundToInt()
        else -> ((state.generalBrightness / 255f) * 100f).roundToInt()
    }
    val ringTelemetry = if (isOffActive) {
        "Standby · 0 LEDs"
    } else {
        "$activeBrightnessPct % · 24 LEDs aktiv"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. COMPACT LIVE RING STATUS CARD (Option C top bar)
        Surface(
            color = AppColors.SurfaceLow,
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CompactLiveRing(state = state, ringSize = 78.dp)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = shortCenterModeLabel(state),
                        style = MaterialTheme.typography.titleMedium,
                        color = AppColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = ringTelemetry,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isOffActive) AppColors.TextDim else AppColors.TextMuted,
                        maxLines = 1
                    )
                }

                val offInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = { viewModel.turnAllOff() },
                    interactionSource = offInteraction,
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .tactilePress(offInteraction),
                    color = if (isOffActive) AppColors.Surface3 else AppColors.Surface2,
                    border = BorderStroke(
                        1.dp,
                        if (isOffActive) AppColors.Primary else AppColors.Border
                    ),
                    shape = CircleShape
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = null,
                            tint = if (isOffActive) AppColors.Primary else AppColors.TextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Aus",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isOffActive) AppColors.Primary else AppColors.TextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 2. SIGNATURE OPTION C — 3-WAY SEGMENTED MODE SWITCHER PILL
        ModeSwitcherPill(
            selectedSubMode = state.controlSubMode,
            activeHardwareMode = state.activeMode,
            onSelectSubMode = { viewModel.selectControlSubMode(it) }
        )

        // 3. FOCUSED ACTIVE PANEL (ZERO VISUAL CLUTTER)
        AnimatedContent(
            targetState = state.controlSubMode,
            transitionSpec = {
                fadeIn(tween(MotionTokens.EnterMs, easing = MotionTokens.EaseOutStrong)) togetherWith
                    fadeOut(tween(MotionTokens.ExitMs))
            },
            label = "OptionCModePanel"
        ) { panelIndex ->
            when (panelIndex) {
                0 -> OptionCLegalModePanel(state = state, viewModel = viewModel)
                1 -> OptionCSolidColorPanel(state = state, viewModel = viewModel)
                else -> OptionCShowEffectsPanel(state = state, viewModel = viewModel)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun ModeSwitcherPill(
    selectedSubMode: Int,
    activeHardwareMode: String,
    onSelectSubMode: (Int) -> Unit
) {
    val segments = listOf(
        Triple(0, "Legaler Modus", activeHardwareMode == "LEGAL"),
        Triple(1, "Dauerfarbe", activeHardwareMode == "COLOR"),
        Triple(2, "Show-Effekte", activeHardwareMode.startsWith("M"))
    )

    Surface(
        color = AppColors.SurfaceLow,
        border = BorderStroke(1.dp, AppColors.Border),
        shape = CircleShape,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            segments.forEach { (idx, label, isRunningOnRing) ->
                val selected = selectedSubMode == idx
                val interaction = remember { MutableInteractionSource() }
                val targetBg = when {
                    selected && idx == 0 -> AppColors.LegalRed
                    selected -> AppColors.Primary
                    else -> Color.Transparent
                }
                val targetText = when {
                    selected && idx == 0 -> AppColors.LegalOnFill
                    selected -> AppColors.OnPrimary
                    else -> AppColors.TextMuted
                }
                val bg by animateColorAsState(
                    targetValue = targetBg,
                    animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                    label = "ModeSegBg_$idx"
                )
                val fg by animateColorAsState(
                    targetValue = targetText,
                    animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                    label = "ModeSegFg_$idx"
                )

                Surface(
                    onClick = { onSelectSubMode(idx) },
                    interactionSource = interaction,
                    color = bg,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .tactilePress(interaction)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isRunningOnRing && !selected) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == 0) AppColors.LegalRed else AppColors.Primary)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionCLegalModePanel(
    state: LedUiState,
    viewModel: LedControllerViewModel
) {
    val haptics = LocalHapticFeedback.current
    val isLegalActive = state.activeMode == "LEGAL"
    val redPct = ((state.redBrightness / 255f) * 100f).roundToInt()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Prominent Full-Width Legal Red Button
        val legalInteraction = remember { MutableInteractionSource() }
        Button(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                viewModel.activateLegalMode()
            },
            interactionSource = legalInteraction,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 62.dp)
                .tactilePress(legalInteraction),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isLegalActive) AppColors.LegalRed else AppColors.LegalRedDeep,
                contentColor = AppColors.LegalOnFill
            ),
            border = BorderStroke(
                width = if (isLegalActive) 1.5.dp else 1.dp,
                color = if (isLegalActive) AppColors.LegalRedBright else AppColors.LegalRedBorder
            ),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = AppColors.LegalOnFill,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = "LEGALER MODUS – ROT",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.LegalOnFill,
                    maxLines = 1
                )
                Text(
                    text = if (isLegalActive) {
                        "Aktiv · Alle 24 LEDs auf reinem Dauer-Rot"
                    } else {
                        "Sofort alle 24 LEDs auf Dauer-Rot schalten"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = AppColors.LegalRedText.copy(alpha = 0.92f),
                    maxLines = 1
                )
            }
        }

        // Rot-Helligkeit Card
        Surface(
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(AppColors.LegalRed)
                        )
                        Text(
                            text = "Rot-Helligkeit",
                            style = MaterialTheme.typography.titleMedium,
                            color = AppColors.TextPrimary
                        )
                    }
                    Text(
                        text = "$redPct %",
                        style = MaterialTheme.typography.labelMedium,
                        color = AppColors.TextPrimary
                    )
                }

                Slider(
                    value = state.redBrightness.toFloat(),
                    onValueChange = { viewModel.setRedBrightness(it.roundToInt(), immediate = false) },
                    valueRange = 10f..255f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = AppColors.LegalRedBright,
                        activeTrackColor = AppColors.LegalRed,
                        inactiveTrackColor = AppColors.SliderTrackInactive
                    )
                )

                val presets = listOf("25 %" to 64, "50 %" to 128, "75 %" to 191, "100 %" to 255)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presets.forEach { (label, rbVal) ->
                        val selected = state.redBrightness == rbVal
                        val pInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { viewModel.setRedBrightness(rbVal, immediate = true) },
                            interactionSource = pInteraction,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .tactilePress(pInteraction),
                            color = if (selected) AppColors.LegalRed else AppColors.Surface2,
                            border = BorderStroke(
                                1.dp,
                                if (selected) AppColors.LegalRedBright else AppColors.Border
                            ),
                            shape = CircleShape
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) AppColors.LegalOnFill else AppColors.TextPrimary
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
private fun OptionCSolidColorPanel(
    state: LedUiState,
    viewModel: LedControllerViewModel
) {
    val haptics = LocalHapticFeedback.current
    val isSolidActive = state.activeMode == "COLOR"
    val primaryName = LedCatalog.colorDisplayName(state.primaryColor)
    val editCol = state.activeEditColor
    var showAdvancedPicker by remember { mutableStateOf(false) }

    Surface(
        color = AppColors.Surface,
        border = BorderStroke(
            width = if (isSolidActive) 1.5.dp else 1.dp,
            color = if (isSolidActive) AppColors.Primary.copy(alpha = 0.8f) else AppColors.Border
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card Header + Live Toggle Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Eigene Dauerfarbe",
                        style = MaterialTheme.typography.titleMedium,
                        color = AppColors.TextPrimary
                    )
                    Text(
                        text = if (state.solidColorLiveEnabled) {
                            "Direkt am Ring übernehmen"
                        } else {
                            "Farbe erst vorbereiten"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.TextMuted
                    )
                }
                Switch(
                    checked = state.solidColorLiveEnabled,
                    onCheckedChange = { viewModel.setSolidColorLiveEnabled(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AppColors.OnPrimary,
                        checkedTrackColor = AppColors.Primary,
                        uncheckedThumbColor = AppColors.TextMuted,
                        uncheckedTrackColor = AppColors.Surface3
                    )
                )
            }

            // 3x3 Glowing Circular Color Orbs (Stitch NightCockpit)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LedCatalog.quickColors.chunked(3).forEach { rowColors ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowColors.forEach { qc ->
                            val active = editCol.r == qc.r && editCol.g == qc.g && editCol.b == qc.b
                            val orbInteraction = remember { MutableInteractionSource() }
                            Surface(
                                onClick = { viewModel.setTargetColor(qc.r, qc.g, qc.b, immediate = true) },
                                interactionSource = orbInteraction,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 72.dp)
                                    .tactilePress(orbInteraction, pressedScale = 0.95f),
                                color = if (active) AppColors.Surface2 else AppColors.SurfaceLow,
                                border = BorderStroke(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) AppColors.Primary else AppColors.BorderSubtle
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    colors = listOf(
                                                        Color.White.copy(alpha = 0.32f),
                                                        qc.composeColor
                                                    )
                                                )
                                            )
                                            .border(
                                                width = if (active) 2.dp else 1.dp,
                                                color = if (active) Color.White else AppColors.Border,
                                                shape = CircleShape
                                            )
                                    )
                                    Text(
                                        text = qc.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) AppColors.TextPrimary else AppColors.TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = AppColors.Border)

            // Compact R/G/B Sliders
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                RgbSliderRow("R", editCol.r, AppColors.ChannelRed, AppColors.ChannelRed) {
                    viewModel.setTargetColor(it, editCol.g, editCol.b, immediate = false)
                }
                RgbSliderRow("G", editCol.g, AppColors.ChannelGreen, AppColors.ChannelGreen) {
                    viewModel.setTargetColor(editCol.r, it, editCol.b, immediate = false)
                }
                RgbSliderRow("B", editCol.b, AppColors.ChannelBlue, AppColors.ChannelBlue) {
                    viewModel.setTargetColor(editCol.r, editCol.g, it, immediate = false)
                }
            }

            // Clean Collapsible Drawer for Color Wheel & 2nd Effect Color
            Surface(
                onClick = { showAdvancedPicker = !showAdvancedPicker },
                color = AppColors.SurfaceLow,
                border = BorderStroke(1.dp, AppColors.Border),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.editingSecondaryColor) {
                            "Farbrad & 2. Effekt-Farbe (aktiv)"
                        } else {
                            "Farbrad & 2. Effekt-Farbe"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.editingSecondaryColor) AppColors.Primary else AppColors.TextMuted
                    )
                    Icon(
                        imageVector = if (showAdvancedPicker) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = AppColors.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = showAdvancedPicker,
                enter = fadeIn(tween(MotionTokens.EnterMs)) + expandVertically(tween(MotionTokens.EnterMs)),
                exit = fadeOut(tween(MotionTokens.ExitMs)) + shrinkVertically(tween(MotionTokens.ExitMs))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NightCockpitChoiceChip(
                            label = "Hauptfarbe",
                            active = !state.editingSecondaryColor,
                            onClick = { viewModel.setEditingSecondaryColor(false) },
                            modifier = Modifier.weight(1f)
                        )
                        NightCockpitChoiceChip(
                            label = "2. Effekt-Farbe",
                            active = state.editingSecondaryColor,
                            onClick = { viewModel.setEditingSecondaryColor(true) },
                            modifier = Modifier.weight(1f)
                        )
                        val swapInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { viewModel.swapPrimarySecondaryColors() },
                            interactionSource = swapInteraction,
                            modifier = Modifier
                                .size(44.dp)
                                .tactilePress(swapInteraction),
                            color = AppColors.Surface2,
                            border = BorderStroke(1.dp, AppColors.Border),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "Farben tauschen",
                                    tint = AppColors.Primary
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        ColorWheelPicker(
                            selectedR = editCol.r,
                            selectedG = editCol.g,
                            selectedB = editCol.b,
                            size = 136.dp,
                            onColorSelected = { r, g, b ->
                                viewModel.setTargetColor(r, g, b, immediate = false)
                            }
                        )
                    }
                }
            }

            // Brightness Slider
            val genPct = ((state.generalBrightness / 255f) * 100f).roundToInt()
            LabeledPrimarySlider(
                label = "Helligkeit",
                valueText = "$genPct %",
                value = state.generalBrightness.toFloat(),
                range = 0f..255f,
                onValueChange = { viewModel.setGeneralBrightness(it.roundToInt()) }
            )

            // Full-Width Electric Turquoise Primary CTA
            val applyInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.activateSolidColor(state.primaryColor)
                },
                interactionSource = applyInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .tactilePress(applyInteraction),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.Primary,
                    contentColor = AppColors.OnPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LightMode,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSolidActive) {
                        "Aktiv: Alle 24 LEDs in $primaryName"
                    } else {
                        "Jetzt alle 24 LEDs in $primaryName schalten"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OptionCShowEffectsPanel(
    state: LedUiState,
    viewModel: LedControllerViewModel
) {
    // One shared smooth animation clock driving ALL 32 miniature effect previews in the Draw phase (zero recompositions!)
    val sharedPhaseState = rememberEffectPreviewClock()

    val filteredEffects = remember(state.selectedCategory) {
        if (state.selectedCategory == EffectCategory.ALL) {
            LedCatalog.showEffects
        } else {
            LedCatalog.showEffects.filter { it.category == state.selectedCategory }
        }
    }

    Surface(
        color = AppColors.Surface,
        border = BorderStroke(1.dp, AppColors.Border),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Show- & Lichteffekte",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary
                )
                Text(
                    text = "${filteredEffects.size} Programme",
                    style = MaterialTheme.typography.labelMedium,
                    color = AppColors.TextMuted
                )
            }

            LabeledPrimarySlider(
                label = "Effekt-Geschwindigkeit",
                valueText = "${state.effectSpeed} %",
                value = state.effectSpeed.toFloat(),
                range = 1f..100f,
                onValueChange = { viewModel.setEffectSpeed(it.roundToInt()) }
            )

            val genPct = ((state.generalBrightness / 255f) * 100f).roundToInt()
            LabeledPrimarySlider(
                label = "Effekt-Helligkeit",
                valueText = "$genPct %",
                value = state.generalBrightness.toFloat(),
                range = 0f..255f,
                onValueChange = { viewModel.setGeneralBrightness(it.roundToInt()) }
            )

            // Pill Category Filter Chips (Stitch style)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EffectCategory.entries.forEach { cat ->
                    val active = state.selectedCategory == cat
                    val catInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { viewModel.selectCategory(cat) },
                        interactionSource = catInteraction,
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .tactilePress(catInteraction),
                        color = if (active) AppColors.Primary else AppColors.Surface2,
                        border = BorderStroke(
                            1.dp,
                            if (active) AppColors.Primary else AppColors.Border
                        ),
                        shape = CircleShape
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) AppColors.OnPrimary else AppColors.TextPrimary
                            )
                        }
                    }
                }
            }

            // 2-Column Option A Visual Effect Cards with Live Animated Mini Previews!
            val rows = filteredEffects.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { effect ->
                            val active = state.activeMode == effect.command
                            val tileInteraction = remember { MutableInteractionSource() }
                            val tileBg by animateColorAsState(
                                targetValue = if (active) AppColors.PrimaryTint else AppColors.Surface2,
                                animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                                label = "EffectBg_${effect.command}"
                            )
                            val tileBorder by animateColorAsState(
                                targetValue = if (active) AppColors.Primary else AppColors.Border,
                                animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                                label = "EffectBorder_${effect.command}"
                            )

                            Surface(
                                onClick = { viewModel.selectShowEffect(effect.command) },
                                interactionSource = tileInteraction,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 96.dp)
                                    .tactilePress(tileInteraction),
                                color = tileBg,
                                border = BorderStroke(if (active) 1.5.dp else 1.dp, tileBorder),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        EffectMiniPreview(
                                            command = effect.command,
                                            phaseProvider = { sharedPhaseState.value },
                                            active = active,
                                            primaryColor = state.primaryColor,
                                            secondaryColor = state.secondaryColor,
                                            size = 36.dp
                                        )
                                        Text(
                                            text = effect.category.label.uppercase(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) AppColors.Primary else AppColors.TextDim
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = effect.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AppColors.TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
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

/**
 * STITCH ANPASSEN TAB — Geometry Preview + 4 Sub-Tabs + Clean Hardware Controls
 */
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

    val geometrySummary = "${if (state.mirror == 1) "Gespiegelt (2×)" else "Ganzer Ring (360°)"} · Breite ${state.spotWidth} LED${if (state.spotWidth > 1) "s" else ""}"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Stitch Anpassen Compact Ring Geometry Preview Header
        Surface(
            color = AppColors.SurfaceLow,
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CompactLiveRing(
                    state = state,
                    ringSize = 72.dp,
                    showGeometryPreview = true
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Effekt-Feintuning",
                        style = MaterialTheme.typography.titleMedium,
                        color = AppColors.TextPrimary
                    )
                    Text(
                        text = geometrySummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Aktiv: ${shortCenterModeLabel(state)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.Primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 4 Horizontal Sub-Tabs (Stitch NightCockpit Cyan Active Fill)
        Surface(
            color = AppColors.SurfaceLow,
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                subTabs.forEach { (idx, label, icon) ->
                    val active = state.fineTuningSubTab == idx
                    val interaction = remember { MutableInteractionSource() }
                    val bg by animateColorAsState(
                        targetValue = if (active) AppColors.Primary else Color.Transparent,
                        animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                        label = "SubTabBg_$idx"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (active) AppColors.OnPrimary else AppColors.TextMuted,
                        animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                        label = "SubTabFg_$idx"
                    )
                    Surface(
                        onClick = { viewModel.selectFineTuningSubTab(idx) },
                        interactionSource = interaction,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .tactilePress(interaction),
                        color = bg,
                        shape = RoundedCornerShape(9.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = state.fineTuningSubTab,
            transitionSpec = {
                fadeIn(tween(MotionTokens.EnterMs, easing = MotionTokens.EaseOutStrong)) togetherWith
                    fadeOut(tween(MotionTokens.ExitMs))
            },
            label = "FineSubTabTransition"
        ) { sub ->
            when (sub) {
                0 -> FineTuningEffectPanel(state = state, viewModel = viewModel)
                1 -> FineTuningPainterPanel(state = state, viewModel = viewModel)
                2 -> FineTuningFavoritesPanel(state = state, viewModel = viewModel)
                else -> FineTuningTimerResetPanel(state = state, viewModel = viewModel)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun FineTuningEffectPanel(
    state: LedUiState,
    viewModel: LedControllerViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Card 1: Drehrichtung (Stitch Anpassen style)
        Surface(
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Drehrichtung",
                    style = MaterialTheme.typography.titleSmall,
                    color = AppColors.TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NightCockpitChoiceChip(
                        label = "Uhrzeigersinn",
                        icon = Icons.Rounded.RotateRight,
                        active = state.direction == 0,
                        onClick = { viewModel.setDirection(0) },
                        modifier = Modifier.weight(1f)
                    )
                    NightCockpitChoiceChip(
                        label = "Gegenrichtung",
                        icon = Icons.Rounded.RotateLeft,
                        active = state.direction == 1,
                        onClick = { viewModel.setDirection(1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Card 2: Ring-Aufteilung (Hardware-accurate MIR0 / MIR1)
        Surface(
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Ring-Aufteilung",
                    style = MaterialTheme.typography.titleSmall,
                    color = AppColors.TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NightCockpitChoiceChip(
                        label = "Ganzer Ring (360°)",
                        active = state.mirror == 0,
                        onClick = { viewModel.setMirror(0) },
                        modifier = Modifier.weight(1f)
                    )
                    NightCockpitChoiceChip(
                        label = "Gespiegelt (2× 180°)",
                        active = state.mirror == 1,
                        onClick = { viewModel.setMirror(1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Card 3: Geometrie & Tempo Sliders
        Surface(
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DescribedSlider(
                    label = "Startpunkt drehen",
                    helper = "Verschiebt die 12-Uhr-Position bei gedrehter Montage.",
                    valueText = "LED ${state.rotOffset}",
                    value = state.rotOffset.toFloat(),
                    range = 0f..23f,
                    onValueChange = { viewModel.setRotOffset(it.roundToInt()) }
                )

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
                    label = "Auto-Show Wechselzeit",
                    helper = "Nach wie vielen Sekunden die Auto-Show weiterschaltet.",
                    valueText = "${state.autoTime} Sek.",
                    value = state.autoTime.toFloat(),
                    range = 2f..30f,
                    onValueChange = { viewModel.setAutoTime(it.roundToInt()) }
                )
            }
        }

        // Card 4: Grund-Leuchten (Glow) with Toggle Switch + Intensity Slider (Stitch Anpassen)
        Surface(
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Grund-Leuchten (Glow)",
                            style = MaterialTheme.typography.titleSmall,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = "Hintergrund-Helligkeit bei Weiß-, Rot- & Farb-Glow",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppColors.TextDim
                        )
                    }
                    Switch(
                        checked = state.bgGlow > 0,
                        onCheckedChange = { viewModel.toggleBgGlowEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AppColors.OnPrimary,
                            checkedTrackColor = AppColors.Primary,
                            uncheckedThumbColor = AppColors.TextMuted,
                            uncheckedTrackColor = AppColors.Surface3
                        )
                    )
                }

                LabeledPrimarySlider(
                    label = "Glow-Intensität",
                    valueText = "${state.bgGlow} %",
                    value = state.bgGlow.toFloat(),
                    range = 0f..80f,
                    onValueChange = { viewModel.setBgGlow(it.roundToInt()) }
                )
            }
        }

        val resetInteraction = remember { MutableInteractionSource() }
        OutlinedButton(
            onClick = { viewModel.resetLookDefaults() },
            interactionSource = resetInteraction,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .tactilePress(resetInteraction),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = AppColors.SurfaceLow,
                contentColor = AppColors.TextMuted
            ),
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(12.dp)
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
        color = AppColors.Surface,
        border = BorderStroke(1.dp, AppColors.Border),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Einzelne LEDs bemalen",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary
                )
                Text(
                    text = "Wähle eine Pinsel-Farbe und tippe oder wische über einzelne LEDs im Ring.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextMuted
                )
            }

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.painterEraserMode) {
                            "Werkzeug: Radierer (LED aus)"
                        } else {
                            "Pinsel: ${LedCatalog.colorDisplayName(state.painterBrushColor)}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = AppColors.TextPrimary
                    )
                    val eraserInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { viewModel.setPainterEraserMode(!state.painterEraserMode) },
                        interactionSource = eraserInteraction,
                        modifier = Modifier.tactilePress(eraserInteraction),
                        color = if (state.painterEraserMode) AppColors.LegalRedSurface else AppColors.Surface2,
                        border = BorderStroke(
                            1.dp,
                            if (state.painterEraserMode) AppColors.LegalRedBright else AppColors.Border
                        ),
                        shape = CircleShape
                    ) {
                        Text(
                            text = if (state.painterEraserMode) "Radierer AN" else "Radierer",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.painterEraserMode) AppColors.LegalRedText else AppColors.TextMuted,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val brushColors = listOf(RgbColor(255, 0, 0)) +
                        LedCatalog.quickColors.map { RgbColor(it.r, it.g, it.b) }
                    brushColors.forEach { col ->
                        val selected = !state.painterEraserMode && state.painterBrushColor == col
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(col.composeColor)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) AppColors.Primary else AppColors.SwatchRing,
                                    shape = CircleShape
                                )
                                .clickable { viewModel.setPainterBrushColor(col) }
                        )
                    }
                }
            }

            PixelRingPainter(
                pixels = state.customPixels,
                rotOffset = state.rotOffset,
                onPixelTapped = { idx, toggle -> viewModel.paintPixel(idx, toggle) }
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val fillInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { viewModel.fillAllPixelsWithBrush() },
                    interactionSource = fillInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .tactilePress(fillInteraction),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Primary,
                        contentColor = AppColors.OnPrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Alle 24 füllen", style = MaterialTheme.typography.labelLarge)
                }

                val clearInteraction = remember { MutableInteractionSource() }
                OutlinedButton(
                    onClick = { viewModel.clearAllPixels() },
                    interactionSource = clearInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .tactilePress(clearInteraction),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = AppColors.Surface2,
                        contentColor = AppColors.TextPrimary
                    ),
                    border = BorderStroke(1.dp, AppColors.Border),
                    shape = RoundedCornerShape(12.dp)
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
            text = "Speichere bis zu 6 Lieblings-Kombinationen (Modus, Farbe, Helligkeit & Tempo) für den schnellen Zugriff unterwegs.",
            style = MaterialTheme.typography.bodySmall,
            color = AppColors.TextMuted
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
                color = AppColors.Surface,
                border = BorderStroke(1.dp, AppColors.Border),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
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
                                color = AppColors.TextPrimary,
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
                        val loadInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = { viewModel.loadPreset(slotIndex) },
                            enabled = preset != null,
                            interactionSource = loadInteraction,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .tactilePress(loadInteraction),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppColors.Primary,
                                contentColor = AppColors.OnPrimary
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Laden", style = MaterialTheme.typography.labelLarge)
                        }

                        val saveInteraction = remember { MutableInteractionSource() }
                        OutlinedButton(
                            onClick = { viewModel.savePreset(slotIndex) },
                            interactionSource = saveInteraction,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .tactilePress(saveInteraction),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = AppColors.Surface2,
                                contentColor = AppColors.TextPrimary
                            ),
                            border = BorderStroke(1.dp, AppColors.Border),
                            shape = RoundedCornerShape(10.dp)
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
        "Aktiv · %02d:%02d".format(m, s)
    } else {
        "Aus"
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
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
                        color = AppColors.TextPrimary
                    )
                    Text(
                        text = timerText,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.sleepTimerRemainingSec > 0) AppColors.Primary else AppColors.TextDim
                    )
                }
                Text(
                    text = "Schaltet den LED-Ring automatisch nach der gewählten Zeit aus.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextMuted
                )

                val options = listOf("Aus" to 0, "5 Min" to 5, "15 Min" to 15, "30 Min" to 30, "60 Min" to 60)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { (lbl, mins) ->
                        val active = state.sleepTimerMinutes == mins
                        val tInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { viewModel.setSleepTimer(mins) },
                            interactionSource = tInteraction,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp)
                                .tactilePress(tInteraction),
                            color = if (active) AppColors.Primary else AppColors.Surface2,
                            border = BorderStroke(
                                1.dp,
                                if (active) AppColors.Primary else AppColors.Border
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) AppColors.OnPrimary else AppColors.TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = AppColors.LegalRedCardBg,
            border = BorderStroke(1.dp, AppColors.LegalRedBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Werkseinstellungen",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary
                )
                Text(
                    text = "Setzt alle im Arduino gespeicherten Einstellungen (inkl. Einschalt-Effekt) zurück.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.LegalRedText.copy(alpha = 0.85f)
                )
                val resetInteraction = remember { MutableInteractionSource() }
                OutlinedButton(
                    onClick = { viewModel.requestFactoryReset() },
                    interactionSource = resetInteraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .tactilePress(resetInteraction),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = AppColors.LegalRedSurface,
                        contentColor = AppColors.LegalRedText
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (state.resetConfirmArmed) AppColors.LegalRedBright else AppColors.LegalRedBorder
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.resetConfirmArmed) {
                            "Nochmal tippen zum Bestätigen"
                        } else {
                            "Alles auf Werkseinstellungen zurücksetzen"
                        },
                        style = MaterialTheme.typography.labelLarge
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
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Einschalt-Animation",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary
                )
                Text(
                    text = "Wird beim Einschalten automatisch abgespielt und fest im Arduino gespeichert.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextMuted
                )

                val previewInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { viewModel.testBootEffect() },
                    interactionSource = previewInteraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .tactilePress(previewInteraction),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.Primary,
                        contentColor = AppColors.OnPrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Start-Effekt jetzt am Ring testen", style = MaterialTheme.typography.titleSmall)
                }

                val bootPct = ((state.bootBrightness / 255f) * 100f).roundToInt()
                LabeledPrimarySlider(
                    label = "Helligkeit beim Einschalten",
                    valueText = "$bootPct %",
                    value = state.bootBrightness.toFloat(),
                    range = 10f..255f,
                    onValueChange = { viewModel.setBootBrightness(it.roundToInt()) }
                )

                LabeledPrimarySlider(
                    label = "Tempo beim Einschalten",
                    valueText = "${state.bootSpeed} %",
                    value = state.bootSpeed.toFloat(),
                    range = 1f..100f,
                    onValueChange = { viewModel.setBootSpeed(it.roundToInt()) }
                )

                Column {
                    Text(
                        text = "Nach dem Einschalt-Effekt wechseln zu:",
                        style = MaterialTheme.typography.labelLarge,
                        color = AppColors.TextMuted,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    fun targetLabel(target: AfterBootTarget): String {
                        return if (target == AfterBootTarget.LAST) {
                            "Letzter Modus (${state.getLastModeDisplayName()})"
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
                            textStyle = MaterialTheme.typography.bodyMedium,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = AppColors.Surface2,
                                unfocusedContainerColor = AppColors.Surface2,
                                focusedBorderColor = AppColors.Primary,
                                unfocusedBorderColor = AppColors.Border,
                                focusedTextColor = AppColors.TextPrimary,
                                unfocusedTextColor = AppColors.TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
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
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = AppColors.TextPrimary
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

        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LedCatalog.bootEffects.forEach { boot ->
                val selected = state.selectedBootEffect == boot.command
                val cardBg by animateColorAsState(
                    targetValue = if (selected) AppColors.PrimaryTint else AppColors.Surface,
                    animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                    label = "BootBg_${boot.command}"
                )
                val cardBorder by animateColorAsState(
                    targetValue = if (selected) AppColors.Primary else AppColors.Border,
                    animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                    label = "BootBorder_${boot.command}"
                )

                Surface(
                    color = cardBg,
                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, cardBorder),
                    shape = RoundedCornerShape(14.dp),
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
                                selectedColor = AppColors.Primary,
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
                                    color = AppColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = boot.durationLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) AppColors.Primary else AppColors.TextDim
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = boot.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = AppColors.TextMuted
                            )
                            if (boot.phases.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    boot.phases.forEach { seg ->
                                        Box(
                                            modifier = Modifier
                                                .weight(seg.weight)
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(seg.color.copy(alpha = if (selected) 0.95f else 0.55f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun DebugLogModal(
    state: LedUiState,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.debugLogs.size) {
        if (state.debugLogs.isNotEmpty()) {
            listState.animateScrollToItem(state.debugLogs.lastIndex)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.SurfaceLow,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bluetooth Debug-Log",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary
                )
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Log leeren",
                        tint = AppColors.TextMuted
                    )
                }
            }
        },
        text = {
            Surface(
                color = AppColors.LogTerminalBg,
                border = BorderStroke(1.dp, AppColors.Border),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
            ) {
                if (state.debugLogs.isEmpty()) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = "Noch keine Einträge",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppColors.TextDim
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(state.debugLogs) { entry ->
                            val (prefix, color) = when (entry.direction) {
                                LogDirection.TX -> "TX " to AppColors.Primary
                                LogDirection.RX -> "RX " to AppColors.ConnectedGreen
                                LogDirection.SYS -> "SYS " to AppColors.TextMuted
                            }
                            Text(
                                text = "[${entry.timestamp}] $prefix${entry.message}",
                                style = MaterialTheme.typography.labelSmall,
                                color = color
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Schließen", style = MaterialTheme.typography.labelLarge, color = AppColors.Primary)
            }
        }
    )
}

@Composable
private fun NightCockpitChoiceChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (active) AppColors.Primary else AppColors.Surface2,
        animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
        label = "ChoiceBg"
    )
    val borderCol by animateColorAsState(
        targetValue = if (active) AppColors.Primary else AppColors.Border,
        animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
        label = "ChoiceBorder"
    )
    val fg by animateColorAsState(
        targetValue = if (active) AppColors.OnPrimary else AppColors.TextPrimary,
        animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
        label = "ChoiceFg"
    )
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier
            .heightIn(min = 46.dp)
            .tactilePress(interaction),
        color = bg,
        border = BorderStroke(1.dp, borderCol),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LabeledPrimarySlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = AppColors.TextPrimary)
            Text(text = valueText, style = MaterialTheme.typography.labelMedium, color = AppColors.Primary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp),
            colors = SliderDefaults.colors(
                thumbColor = AppColors.Primary,
                activeTrackColor = AppColors.Primary,
                inactiveTrackColor = AppColors.SliderTrackInactive
            )
        )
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
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = AppColors.TextPrimary)
            Text(text = valueText, style = MaterialTheme.typography.labelMedium, color = AppColors.Primary)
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
                thumbColor = AppColors.Primary,
                activeTrackColor = AppColors.Primary,
                inactiveTrackColor = AppColors.SliderTrackInactive
            )
        )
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
                .heightIn(min = 40.dp),
            colors = SliderDefaults.colors(
                thumbColor = sliderAccent,
                activeTrackColor = sliderAccent,
                inactiveTrackColor = AppColors.SliderTrackInactive
            )
        )
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = AppColors.TextMuted,
            modifier = Modifier.width(30.dp),
            textAlign = TextAlign.End
        )
    }
}
