package com.lightgen.app.shell

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.lightgen.app.BuildConfig
import com.lightgen.app.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object WirelessAdbPairingHelper {

    const val ACTION_PAIR_CODE = "com.lightgen.app.ACTION_SUBMIT_PAIR_CODE"
    const val KEY_PAIR_CODE = "pair_code"
    private const val CHANNEL_ID = "lightgen_pairing"
    private const val NOTIFICATION_ID = 7021

    private val _discoveredPairingPort = MutableStateFlow<Int?>(null)
    val discoveredPairingPort: StateFlow<Int?> = _discoveredPairingPort.asStateFlow()

    private val _pairingStatusMessage = MutableStateFlow("")
    val pairingStatusMessage: StateFlow<String> = _pairingStatusMessage.asStateFlow()

    private var discoveryActive = false
    private var nsdManager: NsdManager? = null

    private val discoveryListener = object : NsdManager.DiscoveryListener {
        override fun onDiscoveryStarted(regType: String) {
            _pairingStatusMessage.value = "Listening for Android Wireless Debugging pairing service..."
        }

        override fun onServiceFound(service: NsdServiceInfo) {
            if (service.serviceType.contains("_adb-tls-pairing")) {
                @Suppress("DEPRECATION")
                nsdManager?.resolveService(service, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                    override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                        _discoveredPairingPort.value = serviceInfo.port
                        _pairingStatusMessage.value =
                            "Pairing port detected: ${serviceInfo.port}. Enter the 6-digit code in the notification."
                    }
                })
            }
        }

        override fun onServiceLost(service: NsdServiceInfo) {
            _discoveredPairingPort.value = null
        }

        override fun onDiscoveryStopped(serviceType: String) {
            discoveryActive = false
        }

        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
            discoveryActive = false
        }

        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
            discoveryActive = false
        }
    }

    fun startPairingFlow(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val mgr = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
            nsdManager = mgr
            if (!discoveryActive && mgr != null) {
                runCatching {
                    mgr.discoverServices("_adb-tls-pairing._tcp", NsdManager.PROTOCOL_DNS_SD, discoveryListener)
                    discoveryActive = true
                }
            }
        }
        showPairingNotification(context)
        openDeveloperOptions(context)
    }

    fun stopDiscovery() {
        if (discoveryActive) {
            runCatching { nsdManager?.stopServiceDiscovery(discoveryListener) }
            discoveryActive = false
        }
    }

    fun openDeveloperOptions(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }.onFailure {
            context.startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun showPairingNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.pairing_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        )
        nm.createNotificationChannel(channel)

        val remoteInput = RemoteInput.Builder(KEY_PAIR_CODE)
            .setLabel("Enter 6-digit Wireless Debugging code")
            .build()

        val replyIntent = Intent(context, PairingNotificationReceiver::class.java).apply {
            action = ACTION_PAIR_CODE
        }
        val replyPending = PendingIntent.getBroadcast(
            context,
            101,
            replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        val action = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_send,
            "Submit Code",
            replyPending
        ).addRemoteInput(remoteInput).build()

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle("LightGen Wireless Pairing")
            .setContentText("Tap Wireless debugging -> Pair device with pairing code, then enter the 6-digit code here.")
            .addAction(action)
            .setAutoCancel(true)
            .build()

        nm.notify(NOTIFICATION_ID, notification)
    }

    fun onPairingCodeSubmitted(context: Context, code: String) {
        val cleaned = code.filter { it.isDigit() }
        val port = _discoveredPairingPort.value
        _pairingStatusMessage.value = if (cleaned.length == 6 && port != null) {
            "Captured pairing code for port $port. Start Shizuku Wireless Debugging or run ADB command to finish binding."
        } else if (cleaned.length == 6) {
            "Captured 6-digit code ($cleaned). Enable Shizuku via Wireless Debugging to activate privileged shell."
        } else {
            "Please enter a valid 6-digit Wireless Debugging code."
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(NOTIFICATION_ID)
    }

    fun android10AdbCommand(): String =
        "adb shell appops set ${BuildConfig.APPLICATION_ID} SYSTEM_ALERT_WINDOW allow && adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh"
}

class PairingNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == WirelessAdbPairingHelper.ACTION_PAIR_CODE) {
            val results = RemoteInput.getResultsFromIntent(intent)
            val code = results?.getCharSequence(WirelessAdbPairingHelper.KEY_PAIR_CODE)?.toString().orEmpty()
            WirelessAdbPairingHelper.onPairingCodeSubmitted(context, code)
        }
    }
}
