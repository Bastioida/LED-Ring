package com.ledring.controller.data

import android.content.Context
import com.ledring.controller.model.AfterBootTarget
import com.ledring.controller.model.FavoritePreset
import com.ledring.controller.model.RgbColor

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("led_ring_controller_prefs", Context.MODE_PRIVATE)

    var bootEffectCommand: String
        get() = prefs.getString(KEY_BOOT_EFFECT, "BOOT1") ?: "BOOT1"
        set(value) = prefs.edit().putString(KEY_BOOT_EFFECT, value).apply()

    var bootBrightness: Int
        get() = prefs.getInt(KEY_BOOT_BRIGHTNESS, 255).coerceIn(10, 255)
        set(value) = prefs.edit().putInt(KEY_BOOT_BRIGHTNESS, value.coerceIn(10, 255)).apply()

    var bootSpeed: Int
        get() = prefs.getInt(KEY_BOOT_SPEED, 50).coerceIn(1, 100)
        set(value) = prefs.edit().putInt(KEY_BOOT_SPEED, value.coerceIn(1, 100)).apply()

    var afterBootTarget: AfterBootTarget
        get() = AfterBootTarget.fromCommand(prefs.getString(KEY_AFTER_BOOT, AfterBootTarget.LEGAL.command) ?: AfterBootTarget.LEGAL.command)
        set(value) = prefs.edit().putString(KEY_AFTER_BOOT, value.command).apply()

    var redBrightness: Int
        get() = prefs.getInt(KEY_RED_BRIGHTNESS, 255).coerceIn(10, 255)
        set(value) = prefs.edit().putInt(KEY_RED_BRIGHTNESS, value.coerceIn(10, 255)).apply()

    var generalBrightness: Int
        get() = prefs.getInt(KEY_GENERAL_BRIGHTNESS, 180).coerceIn(0, 255)
        set(value) = prefs.edit().putInt(KEY_GENERAL_BRIGHTNESS, value.coerceIn(0, 255)).apply()

    var effectSpeed: Int
        get() = prefs.getInt(KEY_EFFECT_SPEED, 50).coerceIn(1, 100)
        set(value) = prefs.edit().putInt(KEY_EFFECT_SPEED, value.coerceIn(1, 100)).apply()

    var direction: Int
        get() = prefs.getInt(KEY_DIRECTION, 0).coerceIn(0, 1)
        set(value) = prefs.edit().putInt(KEY_DIRECTION, value.coerceIn(0, 1)).apply()

    var mirror: Int
        get() = prefs.getInt(KEY_MIRROR, 0).coerceIn(0, 1)
        set(value) = prefs.edit().putInt(KEY_MIRROR, value.coerceIn(0, 1)).apply()

    var spotWidth: Int
        get() = prefs.getInt(KEY_SPOT_WIDTH, 1).coerceIn(1, 6)
        set(value) = prefs.edit().putInt(KEY_SPOT_WIDTH, value.coerceIn(1, 6)).apply()

    var trail: Int
        get() = prefs.getInt(KEY_TRAIL, 45).coerceIn(0, 100)
        set(value) = prefs.edit().putInt(KEY_TRAIL, value.coerceIn(0, 100)).apply()

    var bgGlow: Int
        get() = prefs.getInt(KEY_BG_GLOW, 30).coerceIn(0, 80)
        set(value) = prefs.edit().putInt(KEY_BG_GLOW, value.coerceIn(0, 80)).apply()

    var autoTime: Int
        get() = prefs.getInt(KEY_AUTO_TIME, 4).coerceIn(2, 30)
        set(value) = prefs.edit().putInt(KEY_AUTO_TIME, value.coerceIn(2, 30)).apply()

    var rotOffset: Int
        get() = prefs.getInt(KEY_ROT_OFFSET, 0).coerceIn(0, 23)
        set(value) = prefs.edit().putInt(KEY_ROT_OFFSET, value.coerceIn(0, 23)).apply()

    var lastDeviceAddress: String?
        get() = prefs.getString(KEY_LAST_DEVICE_ADDR, null)
        set(value) = prefs.edit().putString(KEY_LAST_DEVICE_ADDR, value).apply()

    fun loadPresets(): List<FavoritePreset?> {
        return List(6) { idx ->
            val raw = prefs.getString("preset_slot_$idx", null) ?: return@List null
            val parts = raw.split("|")
            if (parts.size < 15) return@List null
            try {
                FavoritePreset(
                    mode = parts[0],
                    redBrightness = parts[1].toInt().coerceIn(10, 255),
                    generalBrightness = parts[2].toInt().coerceIn(0, 255),
                    speed = parts[3].toInt().coerceIn(1, 100),
                    primaryColor = RgbColor(parts[4].toInt(), parts[5].toInt(), parts[6].toInt()),
                    secondaryColor = RgbColor(parts[7].toInt(), parts[8].toInt(), parts[9].toInt()),
                    direction = parts[10].toInt().coerceIn(0, 1),
                    mirror = parts[11].toInt().coerceIn(0, 1),
                    spotWidth = parts[12].toInt().coerceIn(1, 6),
                    trail = parts[13].toInt().coerceIn(0, 100),
                    bgGlow = parts[14].toInt().coerceIn(0, 80)
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    fun savePreset(index: Int, preset: FavoritePreset) {
        val serialized = listOf(
            preset.mode,
            preset.redBrightness,
            preset.generalBrightness,
            preset.speed,
            preset.primaryColor.r,
            preset.primaryColor.g,
            preset.primaryColor.b,
            preset.secondaryColor.r,
            preset.secondaryColor.g,
            preset.secondaryColor.b,
            preset.direction,
            preset.mirror,
            preset.spotWidth,
            preset.trail,
            preset.bgGlow
        ).joinToString("|")
        prefs.edit().putString("preset_slot_$index", serialized).apply()
    }

    companion object {
        private const val KEY_BOOT_EFFECT = "boot_effect"
        private const val KEY_BOOT_BRIGHTNESS = "boot_brightness"
        private const val KEY_BOOT_SPEED = "boot_speed"
        private const val KEY_AFTER_BOOT = "after_boot"
        private const val KEY_RED_BRIGHTNESS = "red_brightness"
        private const val KEY_GENERAL_BRIGHTNESS = "general_brightness"
        private const val KEY_EFFECT_SPEED = "effect_speed"
        private const val KEY_DIRECTION = "direction"
        private const val KEY_MIRROR = "mirror"
        private const val KEY_SPOT_WIDTH = "spot_width"
        private const val KEY_TRAIL = "trail"
        private const val KEY_BG_GLOW = "bg_glow"
        private const val KEY_AUTO_TIME = "auto_time"
        private const val KEY_ROT_OFFSET = "rot_offset"
        private const val KEY_LAST_DEVICE_ADDR = "last_device_address"
    }
}
