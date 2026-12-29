package com.lightgen.app.shell

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.lightgen.app.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

object ShizukuBridge {

    private const val SHIZUKU_REQUEST_CODE = 4091

    private var shellService: ILightGenShellService? = null
    private var bound = false

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _isGranted = MutableStateFlow(false)
    val isGranted: StateFlow<Boolean> = _isGranted.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _rootGranted = MutableStateFlow(false)
    val rootGranted: StateFlow<Boolean> = _rootGranted.asStateFlow()

    private val userServiceArgs: Shizuku.UserServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(BuildConfig.APPLICATION_ID, LightGenShellService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("lightgen_shell")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            shellService = ILightGenShellService.Stub.asInterface(service)
            bound = shellService != null
            _isConnected.value = bound
            if (bound) {
                runCatching { shellService?.applyOverlayTouchBypass() }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shellService = null
            bound = false
            _isConnected.value = false
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
        if (_isGranted.value && !bound) {
            bindService()
        }
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        _isRunning.value = false
        _isConnected.value = false
        shellService = null
        bound = false
    }

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == SHIZUKU_REQUEST_CODE) {
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            _isGranted.value = granted
            if (granted) bindService()
        }
    }

    fun init() {
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionListener)
        }
        refreshStatus()
    }

    fun refreshStatus() {
        val alive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        _isRunning.value = alive
        if (!alive) {
            _isGranted.value = false
            _isConnected.value = false
            return
        }
        val granted = runCatching {
            if (Shizuku.isPreV11()) false
            else Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        _isGranted.value = granted
        if (granted && !bound) {
            bindService()
        }
    }

    fun tryDirectRoot(): Boolean {
        val ok = runCatching {
            val proc = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
            val out = BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
            proc.waitFor() == 0 && out.contains("uid=0")
        }.getOrDefault(false)
        _rootGranted.value = ok
        if (ok) {
            runCatching {
                ProcessBuilder("su", "-c", "settings put global maximum_obscuring_opacity_for_touch 1.0").start()
            }
        }
        return ok
    }

    fun requestPermissionOrOpenManager(context: Context): Boolean {
        refreshStatus()
        if (!_isRunning.value) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
            if (launchIntent != null) {
                context.startActivity(launchIntent)
                return true
            }
            return false
        }
        if (!_isGranted.value) {
            runCatching { Shizuku.requestPermission(SHIZUKU_REQUEST_CODE) }
            return true
        }
        bindService()
        return true
    }

    fun bindService() {
        if (bound) return
        runCatching {
            if (Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                Shizuku.bindUserService(userServiceArgs, connection)
            }
        }
    }

    fun forceStopPackage(packageName: String): Boolean {
        val svc = shellService
        if (svc != null) {
            return runCatching { svc.forceStopPackage(packageName) == 0 }.getOrDefault(false)
        }
        if (_rootGranted.value && SAFE_PKG.matches(packageName)) {
            return runCatching { ProcessBuilder("su", "-c", "am force-stop $packageName").start().waitFor() == 0 }.getOrDefault(false)
        }
        return false
    }

    fun trimCaches(): Boolean {
        val svc = shellService ?: return false
        return runCatching {
            svc.exec("pm trim-caches 512M")
            true
        }.getOrDefault(false)
    }

    fun setRefreshRateLock(hz: Int): Boolean {
        val svc = shellService
        if (svc != null) {
            return runCatching { svc.setRefreshRateLock(hz) == 0 }.getOrDefault(false)
        }
        if (_rootGranted.value) {
            val cmd = if (hz <= 0) {
                "settings delete system min_refresh_rate; settings delete system peak_refresh_rate; settings delete system user_refresh_rate"
            } else {
                "settings put system min_refresh_rate $hz; settings put system peak_refresh_rate $hz; settings put system user_refresh_rate $hz"
            }
            return runCatching { ProcessBuilder("su", "-c", cmd).start().waitFor() == 0 }.getOrDefault(false)
        }
        return false
    }

    fun setAppHiddenInVault(packageName: String, hidden: Boolean): Boolean {
        val svc = shellService ?: return false
        return runCatching { svc.setApplicationHidden(packageName, hidden) == 0 }.getOrDefault(false)
    }

    fun readTelemetrySnapshot(): String {
        val svc = shellService ?: return ""
        return runCatching { svc.readTelemetrySnapshot() ?: "" }.getOrDefault("")
    }

    fun grantRestrictedOverlayIfPossible(packageName: String): Boolean {
        val svc = shellService ?: return false
        return runCatching {
            svc.exec("appops set $packageName SYSTEM_ALERT_WINDOW allow")
            true
        }.getOrDefault(false)
    }

    private val SAFE_PKG = Regex("^[a-zA-Z0-9_.]+$")
}
