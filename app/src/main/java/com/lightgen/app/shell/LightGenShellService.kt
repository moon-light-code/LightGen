package com.lightgen.app.shell

import android.content.Context
import android.os.Build
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import kotlin.system.exitProcess

class LightGenShellService() : ILightGenShellService.Stub() {

    @Suppress("unused")
    constructor(context: Context) : this()

    override fun exec(command: String?): String {
        if (command.isNullOrBlank()) return ""
        return runCatching {
            val process = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }
            process.waitFor()
            output.trim()
        }.getOrElse { it.localizedMessage ?: "error" }
    }

    override fun forceStopPackage(packageName: String?): Int {
        if (packageName.isNullOrBlank() || !SAFE_PKG_REGEX.matches(packageName)) return -1
        return runCatching {
            val p = ProcessBuilder("am", "force-stop", packageName).start()
            p.waitFor()
        }.getOrDefault(-1)
    }

    override fun readTelemetrySnapshot(): String {
        val cpu = readFirstLine("/proc/loadavg")?.substringBefore(" ") ?: ""
        val gpuCandidates = listOf(
            "/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage",
            "/sys/class/misc/mali0/device/utilization",
            "/sys/kernel/gpu/gpu_busy"
        )
        var gpu = ""
        for (path in gpuCandidates) {
            val raw = readFirstLine(path)?.replace("%", "")?.trim()
            if (!raw.isNullOrEmpty()) {
                gpu = raw
                break
            }
        }
        return "load=$cpu;gpu=$gpu;"
    }

    override fun setRefreshRateLock(hz: Int): Int {
        return runCatching {
            val cmd = if (hz <= 0) {
                "settings delete system min_refresh_rate; settings delete system peak_refresh_rate; settings delete system user_refresh_rate"
            } else {
                "settings put system min_refresh_rate $hz; settings put system peak_refresh_rate $hz; settings put system user_refresh_rate $hz"
            }
            val p = ProcessBuilder("sh", "-c", cmd).start()
            p.waitFor()
        }.getOrDefault(-1)
    }

    override fun setApplicationHidden(packageName: String?, hidden: Boolean): Int {
        if (packageName.isNullOrBlank() || !SAFE_PKG_REGEX.matches(packageName)) return -1
        return runCatching {
            val subCmd = if (hidden) "hide" else "unhide"
            val p = ProcessBuilder("pm", subCmd, packageName).start()
            p.waitFor()
        }.getOrDefault(-1)
    }

    override fun applyOverlayTouchBypass(): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return 0
        return runCatching {
            val p = ProcessBuilder(
                "settings",
                "put",
                "global",
                "maximum_obscuring_opacity_for_touch",
                "1.0"
            ).start()
            p.waitFor()
        }.getOrDefault(-1)
    }

    override fun destroy() {
        exitProcess(0)
    }

    private fun readFirstLine(path: String): String? {
        return runCatching {
            val f = File(path)
            if (f.exists() && f.canRead()) f.bufferedReader().use { it.readLine() } else null
        }.getOrNull()
    }

    companion object {
        private val SAFE_PKG_REGEX = Regex("^[a-zA-Z0-9_.]+$")
    }
}
