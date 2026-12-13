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

data class BootPhaseSegment(
    val weight: Float,
    val color: Color
)

data class BootEffect(
    val command: String,
    val title: String,
    val description: String,
    val durationLabel: String,
    val phases: List<BootPhaseSegment> = emptyList()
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
        BootEffect("BOOT0", "Kein Start-Effekt", "Direkt in den Legalen Modus Rot starten.", "0 s"),
        BootEffect("BOOT1", "Sanftes Rot-Aufglühen", "Weiches Fade-In aller 24 LEDs auf Dauer-Rot.", "2,6 s"),
        BootEffect("BOOT2", "Kreis-Füllung", "LEDs bauen sich rundherum im Uhrzeigersinn in Rot auf.", "2,6 s"),
        BootEffect("BOOT3", "Doppel-Welle", "Zwei rote Lichtwellen laufen gleichzeitig von beiden Seiten zusammen.", "2,6 s"),
        BootEffect("BOOT4", "Turbinen-Hochlauf", "Immer schneller werdender Licht-Spot bis zum Vollbild.", "2,8 s"),
        BootEffect("BOOT5", "Weißer Blitz + Farb-Welle", "Kurzer weißer Blitz gefolgt von einer dynamischen Farb-Welle.", "2,8 s"),
        BootEffect("BOOT6", "Regenbogen-Explosion", "Volle 360°-Regenbogen-Welle mit anschließendem Übergang.", "3,0 s"),
        BootEffect(
            command = "BOOT7",
            title = "Hyperdrive-Sequenz (Multi-Effekt)",
            description = "Blaues Aufglühen → Doppel-Turbine → Weißer Energie-Blitz → Rote Ring-Füllung.",
            durationLabel = "5,5 s",
            phases = listOf(
                BootPhaseSegment(0.25f, Color(0xFF2B6CB0)),
                BootPhaseSegment(0.37f, Color(0xFF4FD1C5)),
                BootPhaseSegment(0.10f, Color(0xFFF0E2D0)),
                BootPhaseSegment(0.28f, Color(0xFFD92B2B))
            )
        ),
        BootEffect(
            command = "BOOT8",
            title = "Show- & Blaulicht-Intro (Multi-Effekt)",
            description = "Rot/Blau-Blitze → Schnelle Regenbogen-Rotation → Sternenfunkeln → Rot-Fade.",
            durationLabel = "6,0 s",
            phases = listOf(
                BootPhaseSegment(0.28f, Color(0xFF3B82F6)),
                BootPhaseSegment(0.34f, Color(0xFFD89C4E)),
                BootPhaseSegment(0.20f, Color(0xFFF0E2D0)),
                BootPhaseSegment(0.18f, Color(0xFFD92B2B))
            )
        ),
        BootEffect(
            command = "BOOT9",
            title = "Feuer-Zündung & Komet (Multi-Effekt)",
            description = "Glut-Aufbau → Beschleunigter Komet → Feuer-Impuls → Sanftes Rot.",
            durationLabel = "5,8 s",
            phases = listOf(
                BootPhaseSegment(0.30f, Color(0xFFC05621)),
                BootPhaseSegment(0.38f, Color(0xFFECC94B)),
                BootPhaseSegment(0.16f, Color(0xFFDD6B20)),
                BootPhaseSegment(0.16f, Color(0xFFD92B2B))
            )
        ),
        BootEffect(
            command = "BOOT10",
            title = "Grand Finale – Alles-in-Einem",
            description = "Cyan/Magenta Doppel-Welle → Cyberpunk-Pulse → Regenbogen-Explosion → Blitz + Rot-Glow.",
            durationLabel = "6,5 s",
            phases = listOf(
                BootPhaseSegment(0.24f, Color(0xFF38B2AC)),
                BootPhaseSegment(0.30f, Color(0xFFB83280)),
                BootPhaseSegment(0.26f, Color(0xFFD89C4E)),
                BootPhaseSegment(0.20f, Color(0xFFD92B2B))
            )
        )
    )
}
