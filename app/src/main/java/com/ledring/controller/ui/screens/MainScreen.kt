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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material.icons.rounded.RotateRight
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
import com.ledring.controller.ui.components.LiveRingHero
import com.ledring.controller.ui.components.PixelRingPainter
import com.ledring.controller.ui.components.computeAmbientGlowColor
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
        containerColor = MaterialTheme.colorScheme.background,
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
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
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
            FloatingBottomNavBar(
                selectedTab = state.selectedTab,
                onSelectTab = { viewModel.selectTab(it) }
            )
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = state.selectedTab,
            transitionSpec = {
                (fadeIn(tween(MotionTokens.EnterMs, easing = MotionTokens.EaseOutStrong)) +
                    scaleIn(initialScale = 0.985f, animationSpec = tween(MotionTokens.EnterMs, easing = MotionTokens.EaseOutStrong))) togetherWith
                    fadeOut(tween(MotionTokens.ExitMs))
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
        is ConnectionState.Connecting -> AppColors.Ochre
        is ConnectionState.Error -> AppColors.LegalRedBright
        ConnectionState.Disconnected -> AppColors.TextDim
    }
    val dotColor by animateColorAsState(
        targetValue = targetDotColor,
        animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
        label = "HeaderStatusDot"
    )
    val statusText = when (connectionState) {
        is ConnectionState.Connected -> connectionState.deviceName
        is ConnectionState.Connecting -> "Verbinde…"
        is ConnectionState.Error -> "Getrennt"
        ConnectionState.Disconnected -> "Getrennt"
    }

    Surface(
        color = AppColors.HeaderBg,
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
                            color = if (isConnected) AppColors.ConnectedGreen else AppColors.TextMuted,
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
                            .size(44.dp)
                            .tactilePress(logInteraction),
                        color = AppColors.Surface,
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
                            .heightIn(min = 44.dp)
                            .tactilePress(btInteraction),
                        color = if (isConnected) AppColors.ConnectedBg else AppColors.Surface2,
                        border = BorderStroke(
                            1.dp,
                            if (isConnected) AppColors.ConnectedBorder else AppColors.BorderStrong
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bluetooth,
                                contentDescription = null,
                                tint = if (isConnected) AppColors.ConnectedGreen else AppColors.Ochre,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isConnected) "Verbunden" else "Gerät",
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
private fun FloatingBottomNavBar(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val items = listOf(
        Triple(0, "Steuerung", Icons.Rounded.LightMode),
        Triple(1, "Anpassen", Icons.Rounded.Tune),
        Triple(2, "Start-Effekte", Icons.Rounded.Bolt)
    )

    Surface(
        color = AppColors.HeaderBg,
        border = BorderStroke(1.dp, AppColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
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
                    targetValue = if (selected) AppColors.Surface2 else Color.Transparent,
                    animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                    label = "NavBg_$idx"
                )
                val borderCol by animateColorAsState(
                    targetValue = if (selected) AppColors.BorderStrong else Color.Transparent,
                    animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                    label = "NavBorder_$idx"
                )
                val contentCol by animateColorAsState(
                    targetValue = if (selected) AppColors.Ochre else AppColors.TextDim,
                    animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                    label = "NavContent_$idx"
                )

                Surface(
                    onClick = { onSelectTab(idx) },
                    interactionSource = interaction,
                    color = bg,
                    border = BorderStroke(1.dp, borderCol),
                    shape = RoundedCornerShape(14.dp),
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
                            color = if (selected) AppColors.TextPrimary else AppColors.TextDim,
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
private fun ControlAndEffectsTab(
    state: LedUiState,
    viewModel: LedControllerViewModel
) {
    val scrollState = rememberScrollState()
    val haptics = LocalHapticFeedback.current
    val isLegalActive = state.activeMode == "LEGAL"
    val isOffActive = state.activeMode == "OFF"
    val isSolidActive = state.activeMode == "COLOR"
    val primaryName = LedCatalog.colorDisplayName(state.primaryColor)
    val editCol = state.activeEditColor

    val filteredEffects = remember(state.selectedCategory) {
        if (state.selectedCategory == EffectCategory.ALL) {
            LedCatalog.showEffects
        } else {
            LedCatalog.showEffects.filter { it.category == state.selectedCategory }
        }
    }

    val ambientGlow by animateColorAsState(
        targetValue = computeAmbientGlowColor(state),
        animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
        label = "ControlHeroGlow"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. LIVE 24-LED RING COCKPIT & LEGALER MODUS HERO
        Surface(
            color = AppColors.Surface,
            border = BorderStroke(
                width = if (isLegalActive) 1.5.dp else 1.dp,
                color = if (isLegalActive) AppColors.LegalRedBright.copy(alpha = 0.85f) else AppColors.Border
            ),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ambientGlow.copy(alpha = if (isOffActive) 0.0f else 0.14f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LiveRingHero(state = state, ringSize = 186.dp)

                // Haupt-Steuerung: Legaler Modus (Rot) & Alles Aus
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val legalInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.activateLegalMode()
                        },
                        interactionSource = legalInteraction,
                        modifier = Modifier
                            .weight(1.45f)
                            .heightIn(min = 54.dp)
                            .tactilePress(legalInteraction),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLegalActive) AppColors.LegalRed else AppColors.LegalRedDeep,
                            contentColor = AppColors.LegalOnFill
                        ),
                        border = BorderStroke(
                            1.5.dp,
                            if (isLegalActive) AppColors.LegalRedBright else AppColors.LegalRedBorder
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "LEGALER MODUS",
                                style = MaterialTheme.typography.titleSmall,
                                color = AppColors.LegalOnFill,
                                maxLines = 1
                            )
                            Text(
                                text = if (isLegalActive) "Aktiv · Dauer-Rot" else "Dauer-Rot",
                                style = MaterialTheme.typography.labelSmall,
                                color = AppColors.LegalRedText.copy(alpha = 0.9f),
                                maxLines = 1
                            )
                        }
                    }

                    val offInteraction = remember { MutableInteractionSource() }
                    OutlinedButton(
                        onClick = { viewModel.turnAllOff() },
                        interactionSource = offInteraction,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .tactilePress(offInteraction),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isOffActive) AppColors.Surface3 else AppColors.Surface2,
                            contentColor = if (isOffActive) AppColors.Ochre else AppColors.TextPrimary
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isOffActive) AppColors.Ochre else AppColors.BorderStrong
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Alles Aus", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }

                // Rot-Helligkeit direkt im Hero steuerbar
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val redPct = ((state.redBrightness / 255f) * 100f).roundToInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rot-Helligkeit (Legaler Modus)",
                            style = MaterialTheme.typography.labelLarge,
                            color = AppColors.TextMuted
                        )
                        Text(
                            text = "$redPct %",
                            style = MaterialTheme.typography.labelMedium,
                            color = AppColors.LegalRedBright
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
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) AppColors.LegalOnFill else AppColors.TextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. EIGENE DAUERFARBE (ALLE 24 LEDS – MIT LEUCHTENDEN FARB-ORBS & LIVE-SCHALTER)
        val solidBorder by animateColorAsState(
            targetValue = if (isSolidActive) state.primaryColor.composeColor.copy(alpha = 0.85f) else AppColors.Border,
            animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
            label = "SolidCardBorder"
        )
        Surface(
            color = AppColors.Surface,
            border = BorderStroke(if (isSolidActive) 1.5.dp else 1.dp, solidBorder),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Eigene Dauerfarbe",
                            style = MaterialTheme.typography.titleMedium,
                            color = AppColors.TextPrimary
                        )
                        Text(
                            text = "Alle 24 LEDs in genau deiner Wunschfarbe",
                            style = MaterialTheme.typography.labelSmall,
                            color = AppColors.TextDim
                        )
                    }
                    Surface(
                        color = if (isSolidActive) AppColors.ConnectedBg else AppColors.Surface2,
                        border = BorderStroke(
                            1.dp,
                            if (isSolidActive) AppColors.ConnectedBorder else AppColors.Border
                        ),
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Text(
                            text = if (isSolidActive) "AKTIV" else "BEREIT",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSolidActive) AppColors.ConnectedGreen else AppColors.TextDim,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Live-Schalter: Sofort am Ring übernehmen
                Surface(
                    color = AppColors.Surface2,
                    border = BorderStroke(
                        1.dp,
                        if (state.solidColorLiveEnabled) AppColors.OchreBorder else AppColors.Border
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "Direkt am Ring übernehmen",
                                style = MaterialTheme.typography.labelLarge,
                                color = AppColors.TextPrimary
                            )
                            Text(
                                text = if (state.solidColorLiveEnabled) {
                                    "Ein Tipp färbt sofort alle 24 LEDs live ein"
                                } else {
                                    "Aus: Farbe nur für Show-Effekte vorbereiten"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = AppColors.TextDim
                            )
                        }
                        Switch(
                            checked = state.solidColorLiveEnabled,
                            onCheckedChange = { viewModel.setSolidColorLiveEnabled(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AppColors.OchreOnFill,
                                checkedTrackColor = AppColors.Ochre,
                                uncheckedThumbColor = AppColors.TextMuted,
                                uncheckedTrackColor = AppColors.Surface3
                            )
                        )
                    }
                }

                // Großer Aktivierungs-Button in der gewählten Farbe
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
                        containerColor = if (isSolidActive) AppColors.Surface3 else AppColors.Ochre,
                        contentColor = if (isSolidActive) AppColors.TextPrimary else AppColors.OchreOnFill
                    ),
                    border = BorderStroke(1.5.dp, state.primaryColor.composeColor.copy(alpha = 0.9f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(state.primaryColor.composeColor)
                            .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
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

                // 9 Leuchtende Farb-Orbs (3×3 Raster – minimalistisch & extrem angenehm antippbar)
                LedCatalog.quickColors.chunked(3).forEach { rowColors ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowColors.forEach { qc ->
                            val active = editCol.r == qc.r && editCol.g == qc.g && editCol.b == qc.b
                            val orbInteraction = remember { MutableInteractionSource() }
                            Surface(
                                onClick = { viewModel.setTargetColor(qc.r, qc.g, qc.b, immediate = true) },
                                interactionSource = orbInteraction,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 68.dp)
                                    .tactilePress(orbInteraction, pressedScale = 0.95f),
                                color = if (active) AppColors.Surface3 else AppColors.Surface2,
                                border = BorderStroke(
                                    if (active) 1.5.dp else 1.dp,
                                    if (active) qc.composeColor else AppColors.Border
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    colors = listOf(
                                                        Color.White.copy(alpha = 0.35f),
                                                        qc.composeColor
                                                    )
                                                )
                                            )
                                            .border(
                                                width = if (active) 2.dp else 1.dp,
                                                color = if (active) Color.White else AppColors.SwatchRing,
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

                // Farbrad & RGB-Feinwahl + optionaler Umschalter für 2. Effekt-Farbe
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                    val swapInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { viewModel.swapPrimarySecondaryColors() },
                        interactionSource = swapInteraction,
                        modifier = Modifier
                            .size(46.dp)
                            .tactilePress(swapInteraction),
                        color = AppColors.Surface2,
                        border = BorderStroke(1.dp, AppColors.Border),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = "Farben tauschen",
                                tint = AppColors.OchreInk
                            )
                        }
                    }
                }

                Surface(
                    color = AppColors.Surface2,
                    border = BorderStroke(1.dp, AppColors.Border),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ColorWheelPicker(
                            selectedR = editCol.r,
                            selectedG = editCol.g,
                            selectedB = editCol.b,
                            size = 108.dp,
                            onColorSelected = { r, g, b -> viewModel.setTargetColor(r, g, b, immediate = false) }
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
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
                    }
                }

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

        // 3. SHOW- & LICHTEFFEKTE (32 MODI MIT KATEGORIE-AKZENTEN)
        Surface(
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(20.dp),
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
                        text = "${filteredEffects.size} Modi",
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.TextDim
                    )
                }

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
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EffectCategory.entries.forEach { cat ->
                        val active = state.selectedCategory == cat
                        val catInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { viewModel.selectCategory(cat) },
                            interactionSource = catInteraction,
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .tactilePress(catInteraction),
                            color = if (active) AppColors.OchreSurface else AppColors.Surface2,
                            border = BorderStroke(
                                1.dp,
                                if (active) AppColors.Ochre else AppColors.Border
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                if (cat != EffectCategory.ALL) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(categoryAccentColor(cat))
                                    )
                                }
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) AppColors.OchreInk else AppColors.TextMuted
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
                                val accent = categoryAccentColor(effect.category)
                                val tileInteraction = remember { MutableInteractionSource() }
                                val tileBg by animateColorAsState(
                                    targetValue = if (active) AppColors.Surface3 else AppColors.Surface2,
                                    animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                                    label = "EffectBg_${effect.command}"
                                )
                                val tileBorder by animateColorAsState(
                                    targetValue = if (active) accent else AppColors.Border,
                                    animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                                    label = "EffectBorder_${effect.command}"
                                )

                                Surface(
                                    onClick = { viewModel.selectShowEffect(effect.command) },
                                    interactionSource = tileInteraction,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 60.dp)
                                        .tactilePress(tileInteraction),
                                    color = tileBg,
                                    border = BorderStroke(if (active) 1.5.dp else 1.dp, tileBorder),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (active) 9.dp else 7.dp)
                                                .clip(CircleShape)
                                                .background(if (active) accent else accent.copy(alpha = 0.55f))
                                        )
                                        Text(
                                            text = effect.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (active) AppColors.TextPrimary else AppColors.TextPrimary.copy(alpha = 0.88f),
                                            modifier = Modifier.weight(1f),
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
        Spacer(modifier = Modifier.height(6.dp))
    }
}

private fun categoryAccentColor(category: EffectCategory): Color = when (category) {
    EffectCategory.ORBIT -> AppColors.CatOrbit
    EffectCategory.GLOW -> AppColors.CatGlow
    EffectCategory.COLOR -> AppColors.CatColor
    EffectCategory.SIGNAL -> AppColors.CatSignal
    EffectCategory.SHOW -> AppColors.CatShow
    EffectCategory.ALL -> AppColors.Ochre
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
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 4er Unter-Navigation in sauberer Obsidian-Pill-Leiste
        Surface(
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                subTabs.forEach { (idx, label, icon) ->
                    val active = state.fineTuningSubTab == idx
                    val interaction = remember { MutableInteractionSource() }
                    val bg by animateColorAsState(
                        targetValue = if (active) AppColors.Surface3 else Color.Transparent,
                        animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                        label = "SubTabBg_$idx"
                    )
                    Surface(
                        onClick = { viewModel.selectFineTuningSubTab(idx) },
                        interactionSource = interaction,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .tactilePress(interaction),
                        color = bg,
                        border = BorderStroke(
                            1.dp,
                            if (active) AppColors.BorderStrong else Color.Transparent
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) AppColors.Ochre else AppColors.TextDim,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) AppColors.TextPrimary else AppColors.TextDim,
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
        Spacer(modifier = Modifier.height(6.dp))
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
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppColors.OchreSurface)
                        .border(1.dp, AppColors.OchreBorder, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = AppColors.Ochre,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Aktiv: ${state.getActiveModeDisplayName()}",
                        style = MaterialTheme.typography.titleSmall,
                        color = AppColors.TextPrimary
                    )
                    Text(
                        text = if (state.activeMode == "COLOR" || state.activeMode == "LEGAL" || state.activeMode == "OFF") {
                            "Wähle unter „Steuerung“ einen Show-Effekt, um Bewegung & Schweif live zu sehen."
                        } else {
                            "Alle Regler hier wirken sofort live am LED-Ring."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = AppColors.TextDim
                    )
                }
            }
        }

        // Karte 1: Bewegung & Ausrichtung
        Surface(
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Bewegung & Ausrichtung",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Drehrichtung", style = MaterialTheme.typography.labelLarge, color = AppColors.TextMuted)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SegmentedToggleChip(
                            label = "Vorwärts",
                            icon = Icons.Rounded.RotateRight,
                            active = state.direction == 0,
                            onClick = { viewModel.setDirection(0) },
                            modifier = Modifier.weight(1f)
                        )
                        SegmentedToggleChip(
                            label = "Rückwärts",
                            icon = Icons.Rounded.RotateLeft,
                            active = state.direction == 1,
                            onClick = { viewModel.setDirection(1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Ring-Aufteilung", style = MaterialTheme.typography.labelLarge, color = AppColors.TextMuted)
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

        // Karte 2: Optik & Geschwindigkeit
        Surface(
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Optik & Geschwindigkeit",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary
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

                HorizontalDivider(color = AppColors.Border)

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

        val resetInteraction = remember { MutableInteractionSource() }
        OutlinedButton(
            onClick = { viewModel.resetLookDefaults() },
            interactionSource = resetInteraction,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .tactilePress(resetInteraction),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = AppColors.Surface,
                contentColor = AppColors.TextMuted
            ),
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(14.dp)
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
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Einzel-LED-Maler",
                    style = MaterialTheme.typography.titleMedium,
                    color = AppColors.TextPrimary
                )
                Text(
                    text = "Wähle eine Pinsel-Farbe und tippe oder wische über einzelne LEDs im Ring.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextDim
                )
            }

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.painterEraserMode) "Werkzeug: Radierer (LED aus)" else "Pinsel: ${LedCatalog.colorDisplayName(state.painterBrushColor)}",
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
                        shape = RoundedCornerShape(10.dp)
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
                    val brushColors = listOf(RgbColor(255, 0, 0)) + LedCatalog.quickColors.map { RgbColor(it.r, it.g, it.b) }
                    brushColors.forEach { col ->
                        val selected = !state.painterEraserMode && state.painterBrushColor == col
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(col.composeColor)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) Color.White else AppColors.SwatchRing,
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
                        containerColor = AppColors.Ochre,
                        contentColor = AppColors.OchreOnFill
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
                    border = BorderStroke(1.dp, AppColors.BorderStrong),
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
            text = "Speichere bis zu 6 Lieblings-Kombinationen (Modus, Farbe, Helligkeit & Tempo) zum sofortigen Abrufen.",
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
                color = AppColors.Surface,
                border = BorderStroke(
                    1.dp,
                    if (preset != null) AppColors.BorderStrong else AppColors.Border
                ),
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
                                .size(20.dp)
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
                                containerColor = AppColors.Ochre,
                                contentColor = AppColors.OchreOnFill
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
                            border = BorderStroke(1.dp, AppColors.BorderStrong),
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

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(18.dp),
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
                        color = if (state.sleepTimerRemainingSec > 0) AppColors.Ochre else AppColors.TextDim
                    )
                }
                Text(
                    text = "Schaltet den LED-Ring nach Ablauf der gewählten Zeit automatisch aus.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppColors.TextDim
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
                                .heightIn(min = 48.dp)
                                .tactilePress(tInteraction),
                            color = if (active) AppColors.OchreSurface else AppColors.Surface2,
                            border = BorderStroke(
                                1.dp,
                                if (active) AppColors.Ochre else AppColors.Border
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) AppColors.OchreInk else AppColors.TextMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            color = AppColors.LegalRedSurface,
            border = BorderStroke(1.dp, AppColors.LegalRedBorder),
            shape = RoundedCornerShape(18.dp),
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
                        containerColor = AppColors.LegalRedDeep.copy(alpha = 0.35f),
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
                        text = if (state.resetConfirmArmed) "Nochmal tippen zum Bestätigen" else "Alles auf Werkseinstellungen zurücksetzen",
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
        // Einschalt-Steuerung & Vorschau direkt oben griffbereit!
        Surface(
            color = AppColors.Surface,
            border = BorderStroke(1.dp, AppColors.Border),
            shape = RoundedCornerShape(20.dp),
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
                    color = AppColors.TextDim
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
                        containerColor = AppColors.Ochre,
                        contentColor = AppColors.OchreOnFill
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Start-Effekt jetzt am Ring testen", style = MaterialTheme.typography.titleSmall)
                }

                val bootPct = ((state.bootBrightness / 255f) * 100f).roundToInt()
                LabeledOchreSlider(
                    label = "Helligkeit beim Einschalten",
                    valueText = "$bootPct %",
                    value = state.bootBrightness.toFloat(),
                    range = 10f..255f,
                    onValueChange = { viewModel.setBootBrightness(it.roundToInt()) }
                )

                LabeledOchreSlider(
                    label = "Tempo beim Einschalten",
                    valueText = "${state.bootSpeed} %",
                    value = state.bootSpeed.toFloat(),
                    range = 1f..100f,
                    onValueChange = { viewModel.setBootSpeed(it.roundToInt()) }
                )

                Column {
                    Text(
                        text = "Danach wechseln zu:",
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
                                focusedBorderColor = AppColors.Ochre,
                                unfocusedBorderColor = AppColors.BorderStrong,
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

        // Liste aller 16 Start-Animationen
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LedCatalog.bootEffects.forEach { boot ->
                val selected = state.selectedBootEffect == boot.command
                val cardBg by animateColorAsState(
                    targetValue = if (selected) AppColors.Surface3 else AppColors.Surface,
                    animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                    label = "BootBg_${boot.command}"
                )
                val cardBorder by animateColorAsState(
                    targetValue = if (selected) AppColors.Ochre else AppColors.Border,
                    animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
                    label = "BootBorder_${boot.command}"
                )

                Surface(
                    color = cardBg,
                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, cardBorder),
                    shape = RoundedCornerShape(16.dp),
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
                                selectedColor = AppColors.Ochre,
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
                                    color = if (selected) AppColors.OchreInk else AppColors.TextDim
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
        Spacer(modifier = Modifier.height(6.dp))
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
        containerColor = AppColors.HeaderBg,
        shape = RoundedCornerShape(20.dp),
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
                                LogDirection.TX -> "TX " to AppColors.OchreInk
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
                Text("Schließen", style = MaterialTheme.typography.labelLarge, color = AppColors.Ochre)
            }
        }
    )
}

@Composable
private fun SegmentedToggleChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (active) AppColors.OchreSurface else AppColors.Surface2,
        animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
        label = "ToggleBg"
    )
    val borderCol by animateColorAsState(
        targetValue = if (active) AppColors.Ochre else AppColors.Border,
        animationSpec = tween(MotionTokens.ColorMs, easing = MotionTokens.EaseOutStrong),
        label = "ToggleBorder"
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
                    tint = if (active) AppColors.Ochre else AppColors.TextMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) AppColors.TextPrimary else AppColors.TextMuted,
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = AppColors.TextMuted)
            Text(text = valueText, style = MaterialTheme.typography.labelMedium, color = AppColors.OchreInk)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp),
            colors = SliderDefaults.colors(
                thumbColor = AppColors.Ochre,
                activeTrackColor = AppColors.Ochre,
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
            Text(text = valueText, style = MaterialTheme.typography.labelMedium, color = AppColors.OchreInk)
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
                thumbColor = AppColors.Ochre,
                activeTrackColor = AppColors.Ochre,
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
