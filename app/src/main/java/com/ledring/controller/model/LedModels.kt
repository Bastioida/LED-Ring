package com.ledring.controller.model

import androidx.compose.ui.graphics.Color

enum class EffectCategory(val label: String) {
    ALL("Alle (32)"),
    ORBIT("Umlauf"),
    GLOW("Glow"),
    COLOR("Farbe"),
    SIGNAL("Signal"),
    SHOW("Show")
}

data class LedEffect(
    val command: String,
    val name: String,
    val category: EffectCategory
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

data class RgbColor(
    val r: Int,
    val g: Int,
    val b: Int
) {
    val composeColor: Color get() = Color(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
}

data class FavoritePreset(
    val mode: String,
    val redBrightness: Int,
    val generalBrightness: Int,
    val speed: Int,
    val primaryColor: RgbColor,
    val secondaryColor: RgbColor,
    val direction: Int,
    val mirror: Int,
    val spotWidth: Int,
    val trail: Int,
    val bgGlow: Int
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
    val address: String,
    val isPaired: Boolean = true,
    val isBle: Boolean = false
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
        LedEffect("M0", "Auto-Show (Alle Effekte)", EffectCategory.SHOW),
        LedEffect("M1", "Weißer Umlauf-Spot", EffectCategory.ORBIT),
        LedEffect("M2", "Regenbogen-Welle", EffectCategory.COLOR),
        LedEffect("M3", "Blaues Atem-Pulsieren", EffectCategory.GLOW),
        LedEffect("M4", "Polizei-Blaulicht (Rot/Blau)", EffectCategory.SIGNAL),
        LedEffect("M5", "Komet / Lichtschweif", EffectCategory.ORBIT),
        LedEffect("M6", "Feuer / Lagerfeuer-Flackern", EffectCategory.SHOW),
        LedEffect("M7", "Knight Rider (Scanner)", EffectCategory.ORBIT),
        LedEffect("M8", "Sternenfunkeln (Sparkle)", EffectCategory.SHOW),
        LedEffect("M9", "Theater-Lauflicht (Chase)", EffectCategory.SHOW),
        LedEffect("M10", "Farb-Stroboskop", EffectCategory.SHOW),
        LedEffect("M11", "Cyberpunk / Neon-Pulse", EffectCategory.COLOR),
        LedEffect("M12", "Weiß-Glow + heller Spot", EffectCategory.GLOW),
        LedEffect("M13", "Rot-Glow + heller Spot", EffectCategory.GLOW),
        LedEffect("M14", "Lava / Sonnenuntergang", EffectCategory.COLOR),
        LedEffect("M15", "Ozean / Eis-Welle", EffectCategory.COLOR),
        LedEffect("M16", "Dual-Umlauf-Spot (2×)", EffectCategory.ORBIT),
        LedEffect("M17", "Triple-Turbine (3× Rotor)", EffectCategory.ORBIT),
        LedEffect("M18", "Quad-Radar (4× Kreuz)", EffectCategory.ORBIT),
        LedEffect("M19", "Farb-Glow + heller Spot", EffectCategory.GLOW),
        LedEffect("M20", "Gegenlauf-Kollision", EffectCategory.ORBIT),
        LedEffect("M21", "Herzschlag (Doppel-Puls)", EffectCategory.GLOW),
        LedEffect("M22", "Matrix-Regen (Tropfen)", EffectCategory.SHOW),
        LedEffect("M23", "Plasma-Aurora (Nordlicht)", EffectCategory.COLOR),
        LedEffect("M24", "Warnblinker / Baustelle", EffectCategory.SIGNAL),
        LedEffect("M25", "Blinker Links (Lauflicht)", EffectCategory.SIGNAL),
        LedEffect("M26", "Blinker Rechts (Lauflicht)", EffectCategory.SIGNAL),
        LedEffect("M27", "F1-Bremslicht (3× + Rot)", EffectCategory.SIGNAL),
        LedEffect("M28", "Yin-Yang (2-Farben-Drehung)", EffectCategory.COLOR),
        LedEffect("M29", "Pendel / Metronom", EffectCategory.ORBIT),
        LedEffect("M30", "Konfetti / Party-Blitze", EffectCategory.SHOW),
        LedEffect("M31", "Radar-Sweep (Sonar)", EffectCategory.ORBIT)
    )

    val quickColors: List<QuickColor> = listOf(
        QuickColor("Blau", 0, 0, 255),
        QuickColor("Türkis", 0, 255, 220),
        QuickColor("Grün", 0, 255, 0),
        QuickColor("Violett", 180, 0, 255),
        QuickColor("Pink", 255, 0, 140),
        QuickColor("Orange", 255, 90, 0),
        QuickColor("Gelb", 255, 210, 0),
        QuickColor("Warmweiß", 255, 180, 100),
        QuickColor("Kaltweiß", 255, 255, 255)
    )

    fun colorDisplayName(color: RgbColor): String {
        return quickColors.firstOrNull { it.r == color.r && it.g == color.g && it.b == color.b }?.name
            ?: "RGB(${color.r}, ${color.g}, ${color.b})"
    }

    fun modeDisplayName(mode: String, color: RgbColor? = null): String {
        return when (mode) {
            "LEGAL" -> "Legaler Modus (Dauer-Rot)"
            "OFF" -> "Alles Aus"
            "CUSTOM_PIX" -> "Einzel-LED-Maler"
            "COLOR" -> if (color != null) "Dauerfarbe · ${colorDisplayName(color)}" else "Eigene Dauerfarbe"
            else -> showEffects.firstOrNull { it.command == mode }?.name ?: mode
        }
    }

    val bootEffects: List<BootEffect> = listOf(
        BootEffect("BOOT0", "Kein Start-Effekt", "Direkt in den Zielmodus wechseln.", "0 s"),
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
        ),
        BootEffect(
            command = "BOOT11",
            title = "Herzschlag-Erwachen",
            description = "3 stärker werdende Herzschläge → weißer Energie-Impuls → ruhiges Aufglühen.",
            durationLabel = "4,5 s",
            phases = listOf(
                BootPhaseSegment(0.62f, Color(0xFFA41A1A)),
                BootPhaseSegment(0.12f, Color(0xFFF0E2D0)),
                BootPhaseSegment(0.26f, Color(0xFFD92B2B))
            )
        ),
        BootEffect(
            command = "BOOT12",
            title = "Yin-Yang-Kollision (2 Farben)",
            description = "Haupt- & Zweitfarbe rasen aufeinander zu → Kollisions-Blitz → Vollring.",
            durationLabel = "5,2 s",
            phases = listOf(
                BootPhaseSegment(0.42f, Color(0xFF38B2AC)),
                BootPhaseSegment(0.18f, Color(0xFFF0E2D0)),
                BootPhaseSegment(0.24f, Color(0xFFD89C4E)),
                BootPhaseSegment(0.16f, Color(0xFFD92B2B))
            )
        ),
        BootEffect(
            command = "BOOT13",
            title = "Radar-Lock & Scan",
            description = "2× Sonar-Scan → Beschleunigung auf Ziel-Lock → grüne Bestätigung → Rot.",
            durationLabel = "5,6 s",
            phases = listOf(
                BootPhaseSegment(0.45f, Color(0xFF2F855A)),
                BootPhaseSegment(0.29f, Color(0xFF63B365)),
                BootPhaseSegment(0.12f, Color(0xFFF0E2D0)),
                BootPhaseSegment(0.14f, Color(0xFFD92B2B))
            )
        ),
        BootEffect(
            command = "BOOT14",
            title = "Aurora-Sonnenaufgang",
            description = "Tiefes Nacht-Indigo → Nordlicht-Smaragd → warmes Gold-Morgenrot → Zielmodus.",
            durationLabel = "6,2 s",
            phases = listOf(
                BootPhaseSegment(0.28f, Color(0xFF4C51BF)),
                BootPhaseSegment(0.28f, Color(0xFF38A169)),
                BootPhaseSegment(0.26f, Color(0xFFD89C4E)),
                BootPhaseSegment(0.18f, Color(0xFFD92B2B))
            )
        ),
        BootEffect(
            command = "BOOT15",
            title = "F1-Startampel & Launch",
            description = "5 rote Start-Sektoren nacheinander → Ampel aus → Vollgas-Turbinen-Launch.",
            durationLabel = "7,0 s",
            phases = listOf(
                BootPhaseSegment(0.52f, Color(0xFFD92B2B)),
                BootPhaseSegment(0.10f, Color(0xFF2A201F)),
                BootPhaseSegment(0.26f, Color(0xFFD89C4E)),
                BootPhaseSegment(0.12f, Color(0xFFF0E2D0))
            )
        )
    )
}
