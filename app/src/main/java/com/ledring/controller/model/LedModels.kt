package com.ledring.controller.model

import androidx.compose.ui.graphics.Color

data class LedEffect(
    val command: String,
    val name: String
)

data class QuickColor(
    val name: String,
    val r: Int,
    val g: Int,
    val b: Int
) {
    val composeColor: Color get() = Color(r, g, b)
}

data class BootEffect(
    val command: String,
    val title: String,
    val description: String
)

enum class AfterBootTarget(val command: String, val baseLabel: String) {
    LEGAL("AFTER_LEGAL", "Legaler Modus (Dauer-Rot)"),
    AUTO("AFTER_AUTO", "Auto-Show"),
    LAST("AFTER_LAST", "Letzter Modus");

    companion object {
        fun fromCommand(cmd: String): AfterBootTarget =
            entries.firstOrNull { it.command == cmd } ?: LEGAL
    }
}

data class BluetoothDeviceUi(
    val name: String,
    val address: String
)

enum class LogDirection { TX, RX, SYS }

data class LogEntry(
    val timestamp: String,
    val direction: LogDirection,
    val message: String
)

sealed interface ConnectionState {
    data object Disconnected : ConnectionState
    data class Connecting(val deviceName: String) : ConnectionState
    data class Connected(val deviceName: String, val deviceAddress: String) : ConnectionState
    data class Error(val message: String) : ConnectionState
}

object LedCatalog {
    val showEffects: List<LedEffect> = listOf(
        LedEffect("M0", "Auto-Show (Alle Effekte)"),
        LedEffect("M1", "Weißer Umlauf-Spot"),
        LedEffect("M2", "Regenbogen-Welle"),
        LedEffect("M3", "Blaues Atem-Pulsieren"),
        LedEffect("M4", "Polizei-Blaulicht (Rot/Blau)"),
        LedEffect("M5", "Komet / Lichtschweif"),
        LedEffect("M6", "Feuer / Lagerfeuer-Flackern"),
        LedEffect("M7", "Knight Rider (Scanner)"),
        LedEffect("M8", "Sternenfunkeln (Sparkle)"),
        LedEffect("M9", "Theater-Lauflicht (Chase)"),
        LedEffect("M10", "Farb-Stroboskop"),
        LedEffect("M11", "Cyberpunk / Neon-Pulse"),
        LedEffect("M12", "Weiß-Glow + heller Spot"),
        LedEffect("M13", "Rot-Glow + heller Spot"),
        LedEffect("M14", "Lava / Sonnenuntergang"),
        LedEffect("M15", "Ozean / Eis-Welle")
    )

    val quickColors: List<QuickColor> = listOf(
        QuickColor("Grün", 0, 255, 0),
        QuickColor("Blau", 0, 0, 255),
        QuickColor("Warmweiß", 255, 180, 100),
        QuickColor("Kaltweiß", 255, 255, 255),
        QuickColor("Türkis", 0, 255, 220),
        QuickColor("Violett", 180, 0, 255)
    )

    val bootEffects: List<BootEffect> = listOf(
        BootEffect("BOOT0", "Kein Start-Effekt", "Direkt in den Legalen Modus Rot starten."),
        BootEffect("BOOT1", "Sanftes Rot-Aufglühen", "Weiches Fade-In aller 24 LEDs auf Dauer-Rot (~2,6 s)."),
        BootEffect("BOOT2", "Kreis-Füllung", "LEDs bauen sich rundherum im Uhrzeigersinn in Rot auf (~2,6 s)."),
        BootEffect("BOOT3", "Doppel-Welle", "Zwei rote Lichtwellen laufen gleichzeitig von beiden Seiten zusammen (~2,6 s)."),
        BootEffect("BOOT4", "Turbinen-Hochlauf", "Immer schneller werdender Licht-Spot bis zum Vollbild (~2,8 s)."),
        BootEffect("BOOT5", "Weißer Blitz + Farb-Welle", "Kurzer weißer Blitz gefolgt von einer dynamischen Farb-Welle (~2,8 s)."),
        BootEffect("BOOT6", "Regenbogen-Explosion", "Volle 360°-Regenbogen-Welle mit anschließendem Übergang (~3,0 s)."),
        BootEffect("BOOT7", "Hyperdrive-Sequenz (Multi-Effekt)", "4 Phasen (~5,5 s): Blaues Aufglühen → Doppel-Turbine → Weißer Energie-Blitz → Rote Ring-Füllung."),
        BootEffect("BOOT8", "Show- & Blaulicht-Intro (Multi-Effekt)", "4 Phasen (~6,0 s): Rot/Blau-Blitze → Schnelle Regenbogen-Rotation → Sternenfunkeln → Rot-Fade."),
        BootEffect("BOOT9", "Feuer-Zündung & Komet (Multi-Effekt)", "4 Phasen (~5,8 s): Glut-Aufbau → Beschleunigter Komet → Feuer-Impuls → Sanftes Rot."),
        BootEffect("BOOT10", "Grand Finale – Alles-in-Einem", "4 Phasen (~6,5 s): Cyan/Magenta Doppel-Welle → Cyberpunk-Pulse → Regenbogen-Explosion → Blitz + Rot-Glow.")
    )
}
