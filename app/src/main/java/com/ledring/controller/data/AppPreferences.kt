package com.ledring.controller.data

import android.content.Context
import com.ledring.controller.model.AfterBootTarget

class AppPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("led_ring_controller_prefs", Context.MODE_PRIVATE)

    var bootEffectCommand: String
        get() = prefs.getString(KEY_BOOT_EFFECT, "BOOT1") ?: "BOOT1"
        set(value) = prefs.edit().putString(KEY_BOOT_EFFECT, value).apply()

    var bootBrightness: Int
        get() = prefs.getInt(KEY_BOOT_BRIGHTNESS, 255).coerceIn(10, 255)
        set(value) = prefs.edit().putInt(KEY_BOOT_BRIGHTNESS, value.coerceIn(10, 255)).apply()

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

    var lastDeviceAddress: String?
        get() = prefs.getString(KEY_LAST_DEVICE_ADDR, null)
        set(value) = prefs.edit().putString(KEY_LAST_DEVICE_ADDR, value).apply()

    companion object {
        private const val KEY_BOOT_EFFECT = "boot_effect"
        private const val KEY_BOOT_BRIGHTNESS = "boot_brightness"
        private const val KEY_AFTER_BOOT = "after_boot"
        private const val KEY_RED_BRIGHTNESS = "red_brightness"
        private const val KEY_GENERAL_BRIGHTNESS = "general_brightness"
        private const val KEY_EFFECT_SPEED = "effect_speed"
        private const val KEY_LAST_DEVICE_ADDR = "last_device_address"
    }
}
