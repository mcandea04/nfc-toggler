package com.mcandea.nfctoggler

import android.app.ForegroundServiceStartNotAllowedException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val settings = Settings(context)
        if (!settings.enabled || settings.targetDeviceAddress == null) return

        try {
            BluetoothMonitorService.start(context)
            Log.i(TAG, "Service started after boot")
        } catch (e: ForegroundServiceStartNotAllowedException) {
            Log.e(TAG, "Cannot start foreground service after boot", e)
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error starting service after boot", e)
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
    }
}
