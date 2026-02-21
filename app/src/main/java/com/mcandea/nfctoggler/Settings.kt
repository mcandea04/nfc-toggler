package com.mcandea.nfctoggler

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

class Settings(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("nfc_toggler_prefs", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) = prefs.edit { putBoolean(KEY_ENABLED, value) }

    var targetDeviceAddress: String?
        get() = prefs.getString(KEY_TARGET_ADDRESS, null)
        set(value) = prefs.edit { putString(KEY_TARGET_ADDRESS, value) }

    var targetDeviceName: String?
        get() = prefs.getString(KEY_TARGET_NAME, null)
        set(value) = prefs.edit { putString(KEY_TARGET_NAME, value) }

    var nfcWasOnBeforeDisable: Boolean
        get() = prefs.getBoolean(KEY_NFC_WAS_ON, true)
        set(value) = prefs.edit { putBoolean(KEY_NFC_WAS_ON, value) }

    companion object {
        private const val KEY_ENABLED = "enabled"
        private const val KEY_TARGET_ADDRESS = "target_device_address"
        private const val KEY_TARGET_NAME = "target_device_name"
        private const val KEY_NFC_WAS_ON = "nfc_was_on_before_disable"
    }
}
