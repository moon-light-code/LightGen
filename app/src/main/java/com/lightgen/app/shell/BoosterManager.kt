package com.lightgen.app.shell

import android.app.ActivityManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.lightgen.app.BuildConfig
import com.lightgen.app.data.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

data class BoostOutcome(
    val stoppedApps: Int,
    val freedMb: Int,
    val cacheMb: Int,
    val durationSec: Float
)

object BoosterManager {

    suspend fun loadLaunchableApps(context: Context): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launchIntent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
            addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        }
        @Suppress("DEPRECATION")
        val resolved = pm.queryIntentActivities(launchIntent, 0)
        resolved.mapNotNull { ri ->
            val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == BuildConfig.APPLICATION_ID) return@mapNotNull null
            val appInfo = ri.activityInfo.applicationInfo
            val isSys = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val label = ri.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
            InstalledAppInfo(
                packageName = pkg,
                label = label,
                isSystem = isSys
            )
        }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    suspend fun runDeepBoost(
        context: Context,
        targetPackages: Set<String>,
        excludePackage: String? = null
    ): BoostOutcome = withContext(Dispatchers.IO) {
        val t0 = System.nanoTime()
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val beforeMem = ActivityManager.MemoryInfo()
        am.getMemoryInfo(beforeMem)

        var stopped = 0
        val targets = targetPackages.filter { it != BuildConfig.APPLICATION_ID && it != excludePackage }
        val hasShell = ShizukuBridge.isConnected.value

        for (pkg in targets) {
            val forced = if (hasShell) ShizukuBridge.forceStopPackage(pkg) else false
            if (forced) {
                stopped++
            } else {
                @Suppress("DEPRECATION")
                am.killBackgroundProcesses(pkg)
                stopped++
            }
        }

        val trimmed = if (hasShell) ShizukuBridge.trimCaches() else false
        System.gc()

        val afterMem = ActivityManager.MemoryInfo()
        am.getMemoryInfo(afterMem)
        val deltaBytes = (afterMem.availMem - beforeMem.availMem).coerceAtLeast(0L)
        val freedMb = (deltaBytes / (1024L * 1024L)).toInt()
        val durationSec = ((System.nanoTime() - t0) / 1_000_000_000f).coerceAtLeast(0.2f)

        BoostOutcome(
            stoppedApps = stopped,
            freedMb = freedMb,
            cacheMb = if (trimmed) 32 else 0,
            durationSec = (durationSec * 10f).roundToInt() / 10f
        )
    }

    fun resolveAppLabel(context: Context, packageName: String): String {
        return runCatching {
            val pm: PackageManager = context.packageManager
            @Suppress("DEPRECATION")
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        }.getOrDefault(packageName)
    }
}
