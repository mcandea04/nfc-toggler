package com.mcandea.nfctoggler

import android.content.Context
import android.content.Intent
import android.nfc.NfcAdapter
import android.provider.Settings as AndroidSettings
import android.util.Log
import java.lang.reflect.Method

object NfcController {

    private const val TAG = "NfcController"

    private var enableMethod: Method? = null
    private var disableMethod: Method? = null
    private var probed = false
    private var supported = false

    private fun probe() {
        if (probed) return
        probed = true
        try {
            enableMethod = NfcAdapter::class.java.getMethod("enable")
            disableMethod = NfcAdapter::class.java.getMethod("disable")
            supported = true
            Log.i(TAG, "NFC toggle methods found via reflection")
        } catch (e: NoSuchMethodException) {
            Log.e(TAG, "NFC toggle methods not available", e)
            supported = false
        }
    }

    fun isSupported(context: Context): Boolean {
        if (NfcAdapter.getDefaultAdapter(context) == null) return false
        probe()
        return supported
    }

    fun isNfcEnabled(context: Context): Boolean {
        return NfcAdapter.getDefaultAdapter(context)?.isEnabled == true
    }

    fun setNfcEnabled(context: Context, enabled: Boolean): Boolean {
        probe()
        val adapter = NfcAdapter.getDefaultAdapter(context)
        if (adapter == null) {
            Log.w(TAG, "NFC adapter not available on this device")
            return false
        }
        if (!supported) {
            Log.w(TAG, "NFC toggle not supported — WRITE_SECURE_SETTINGS may not be granted")
            return false
        }

        return try {
            val method = if (enabled) enableMethod!! else disableMethod!!
            val result = method.invoke(adapter) as Boolean
            Log.i(TAG, "NFC ${if (enabled) "enabled" else "disabled"}: $result")
            result
        } catch (e: Exception) {
            Log.e(TAG, "Failed to ${if (enabled) "enable" else "disable"} NFC", e)
            false
        }
    }

    fun openNfcSettings(context: Context) {
        val intent = Intent(AndroidSettings.ACTION_NFC_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
