package com.mcandea.nfctoggler

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat

class BluetoothMonitorService : Service() {

    private lateinit var settings: Settings
    private var bluetoothAdapter: BluetoothAdapter? = null
    private var targetConnected = false

    private val btReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (!settings.enabled) return

            val device: BluetoothDevice = intent.getParcelableExtra(
                BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java
            ) ?: return

            val targetAddress = settings.targetDeviceAddress ?: return
            if (device.address != targetAddress) return

            when (intent.action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> onTargetConnected()
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> onTargetDisconnected()
            }
        }
    }

    private fun onTargetConnected(preserveNfcState: Boolean = true) {
        if (targetConnected) return
        targetConnected = true
        Log.i(TAG, "Target device connected — disabling NFC")

        if (preserveNfcState) {
            settings.nfcWasOnBeforeDisable = NfcController.isNfcEnabled(this)
        }
        NfcController.setNfcEnabled(this, false)
        updateNotification("NFC OFF — connected to ${settings.targetDeviceName}")
    }

    private fun onTargetDisconnected() {
        if (!targetConnected) return
        targetConnected = false
        Log.i(TAG, "Target device disconnected — restoring NFC")

        if (settings.nfcWasOnBeforeDisable) {
            NfcController.setNfcEnabled(this, true)
            updateNotification("NFC ON — disconnected")
        } else {
            updateNotification("NFC remains OFF — was off before connection")
        }
    }

    override fun onCreate() {
        super.onCreate()
        settings = Settings(this)
        bluetoothAdapter = getSystemService(BluetoothManager::class.java)?.adapter

        createNotificationChannel()
        startForeground(
            NOTIFICATION_ID,
            buildNotification("Monitoring..."),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        )

        registerBluetoothReceiver()
        checkAlreadyConnectedDevices()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(btReceiver)
        } catch (_: Exception) {
        }
    }

    private fun registerBluetoothReceiver() {
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        registerReceiver(btReceiver, filter, RECEIVER_EXPORTED)
    }

    private fun checkAlreadyConnectedDevices() {
        val adapter = bluetoothAdapter ?: return
        val targetAddress = settings.targetDeviceAddress ?: return
        if (!settings.enabled) return

        val profiles = listOf(BluetoothProfile.A2DP, BluetoothProfile.HEADSET)

        for (profile in profiles) {
            adapter.getProfileProxy(this, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profileType: Int, proxy: BluetoothProfile) {
                    try {
                        val connected = proxy.connectedDevices.any { it.address == targetAddress }
                        if (connected) {
                            onTargetConnected(preserveNfcState = false)
                        }
                    } catch (e: SecurityException) {
                        Log.w(TAG, "Missing BLUETOOTH_CONNECT permission", e)
                    } finally {
                        adapter.closeProfileProxy(profileType, proxy)
                    }
                }

                override fun onServiceDisconnected(profileType: Int) {}
            }, profile)
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "NFC Toggler Status",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows current NFC toggle status"
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(text: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("NFC Toggler")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun updateNotification(text: String) {
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, buildNotification(text))
    }

    companion object {
        private const val TAG = "BluetoothMonitorService"
        private const val CHANNEL_ID = "nfc_toggler_status"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            context.startForegroundService(
                Intent(context, BluetoothMonitorService::class.java)
            )
        }

        fun stop(context: Context) {
            context.stopService(
                Intent(context, BluetoothMonitorService::class.java)
            )
        }
    }
}
