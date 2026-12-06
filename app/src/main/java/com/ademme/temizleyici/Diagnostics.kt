package com.ademme.temizleyici

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.Process
import android.os.StatFs
import android.os.storage.StorageManager
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class Level { OK, WARN, BAD }

data class Finding(val title: String, val detail: String, val level: Level)

data class UnusedApp(
    val label: String,
    val packageName: String,
    val daysUnused: Long?,
    val sizeBytes: Long,
)

data class StorageInfo(val total: Long, val free: Long) {
    val used: Long get() = total - free
    val freeFraction: Float get() = if (total == 0L) 0f else free.toFloat() / total
    val usedFraction: Float get() = 1f - freeFraction
}

data class MemoryStat(val total: Long, val available: Long) {
    val used: Long get() = total - available
    val usedFraction: Float get() = if (total == 0L) 0f else used.toFloat() / total
}

object Diagnostics {

    fun storage(): StorageInfo {
        val stat = StatFs(Environment.getDataDirectory().path)
        return StorageInfo(stat.totalBytes, stat.availableBytes)
    }

    fun memory(context: Context): MemoryStat {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        return MemoryStat(info.totalMem, info.availMem)
    }

    /** 0-100 arası genel sağlık puanı. */
    fun score(findings: List<Finding>): Int {
        var penalty = 0
        for (f in findings) {
            penalty += when (f.level) {
                Level.BAD -> 25
                Level.WARN -> 10
                Level.OK -> 0
            }
        }
        return (100 - penalty).coerceAtLeast(0)
    }

    fun run(context: Context): List<Finding> {
        val findings = ArrayList<Finding>()
        val fmt = { bytes: Long -> android.text.format.Formatter.formatFileSize(context, bytes) }

        // Depolama
        val s = storage()
        val pct = (s.freeFraction * 100).toInt()
        findings += when {
            s.freeFraction < 0.10f -> Finding(
                "Depolama neredeyse dolu",
                "Boş alan: ${fmt(s.free)} (%$pct). %10'un altı telefonu belirgin yavaşlatır; dosya yazma ve uygulama güncelleme sorunları çıkar.",
                Level.BAD,
            )
            s.freeFraction < 0.20f -> Finding(
                "Depolama azalıyor",
                "Boş alan: ${fmt(s.free)} (%$pct). %20'nin altına düşmesi performansı etkileyebilir.",
                Level.WARN,
            )
            else -> Finding("Depolama yeterli", "Boş alan: ${fmt(s.free)} (%$pct).", Level.OK)
        }

        // RAM
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
        val availPct = (mem.availMem.toFloat() / mem.totalMem * 100).toInt()
        findings += when {
            mem.lowMemory || availPct < 10 -> Finding(
                "RAM çok düşük",
                "Boş RAM: ${fmt(mem.availMem)} / ${fmt(mem.totalMem)} (%$availPct). Arka planda çok uygulama çalışıyor olabilir; telefonu yeniden başlatmak yardımcı olur.",
                Level.BAD,
            )
            availPct < 20 -> Finding(
                "RAM kısıtlı",
                "Boş RAM: ${fmt(mem.availMem)} / ${fmt(mem.totalMem)} (%$availPct).",
                Level.WARN,
            )
            else -> Finding("RAM durumu iyi", "Boş RAM: ${fmt(mem.availMem)} / ${fmt(mem.totalMem)} (%$availPct).", Level.OK)
        }

        // Pil sıcaklığı ve sağlığı
        val battery: Intent? = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (battery != null) {
            val temp = battery.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f
            val health = battery.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            findings += when {
                temp >= 42f -> Finding(
                    "Telefon çok ısınmış",
                    "Pil sıcaklığı %.1f°C. Aşırı ısınan telefon işlemci hızını düşürür (thermal throttling).".format(temp),
                    Level.BAD,
                )
                temp >= 38f -> Finding("Telefon ılık", "Pil sıcaklığı %.1f°C.".format(temp), Level.WARN)
                else -> Finding("Sıcaklık normal", "Pil sıcaklığı %.1f°C.".format(temp), Level.OK)
            }
            if (health != BatteryManager.BATTERY_HEALTH_GOOD && health != BatteryManager.BATTERY_HEALTH_UNKNOWN) {
                findings += Finding(
                    "Pil sağlığı sorunlu",
                    "Sistem pil durumunu \"iyi\" olarak raporlamıyor. Eski pil, ani yavaşlamalara ve kapanmalara yol açabilir.",
                    Level.BAD,
                )
            }
        }

        // Pil tasarruf modu
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        if (pm.isPowerSaveMode) {
            findings += Finding(
                "Pil tasarruf modu açık",
                "Bu mod işlemci hızını ve arka plan işlerini kısıtlar; telefon yavaş hissettirebilir.",
                Level.WARN,
            )
        }

        // Güvenlik yaması / Android sürümü
        val patch = Build.VERSION.SECURITY_PATCH
        val patchDate = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(patch) }.getOrNull()
        if (patchDate != null) {
            val ageDays = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - patchDate.time)
            findings += if (ageDays > 365) {
                Finding("Sistem güncellemesi çok eski", "Güvenlik yaması: $patch (yaklaşık ${ageDays / 30} ay önce). Ayarlar'dan sistem güncellemesini kontrol et.", Level.WARN)
            } else {
                Finding("Sistem güncel sayılır", "Güvenlik yaması: $patch.", Level.OK)
            }
        }

        // Yüklü uygulama sayısı
        val userApps = installedUserApps(context)
        findings += if (userApps.size > 120) {
            Finding("Çok fazla uygulama yüklü", "${userApps.size} uygulama var. Arka planda çalışan uygulamalar RAM ve pil tüketir.", Level.WARN)
        } else {
            Finding("Uygulama sayısı makul", "${userApps.size} kullanıcı uygulaması yüklü.", Level.OK)
        }

        return findings
    }

    fun installedUserApps(context: Context): List<ApplicationInfo> =
        context.packageManager.getInstalledApplications(0).filter {
            (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 && it.packageName != context.packageName
        }

    fun hasUsageAccess(context: Context): Boolean {
        val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = ops.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun appSize(context: Context, packageName: String): Long = try {
        val ssm = context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
        val st = ssm.queryStatsForPackage(StorageManager.UUID_DEFAULT, packageName, Process.myUserHandle())
        st.appBytes + st.dataBytes + st.cacheBytes
    } catch (e: Exception) {
        0L
    }

    /** Son [days] günde hiç açılmayan kullanıcı uygulamaları; en çok yer kaplayan başta. */
    fun unusedApps(context: Context, days: Int = 30): List<UnusedApp> {
        if (!hasUsageAccess(context)) return emptyList()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val since = now - TimeUnit.DAYS.toMillis(365)
        val lastUsed = HashMap<String, Long>()
        usm.queryUsageStats(UsageStatsManager.INTERVAL_BEST, since, now).forEach {
            val prev = lastUsed[it.packageName] ?: 0L
            if (it.lastTimeUsed > prev) lastUsed[it.packageName] = it.lastTimeUsed
        }
        val limit = now - TimeUnit.DAYS.toMillis(days.toLong())
        val pmgr = context.packageManager
        return installedUserApps(context)
            .mapNotNull { app ->
                val last = lastUsed[app.packageName] ?: 0L
                if (last >= limit) return@mapNotNull null
                UnusedApp(
                    label = app.loadLabel(pmgr).toString(),
                    packageName = app.packageName,
                    daysUnused = if (last == 0L) null else TimeUnit.MILLISECONDS.toDays(now - last),
                    sizeBytes = appSize(context, app.packageName),
                )
            }
            .sortedByDescending { it.sizeBytes }
    }
}
