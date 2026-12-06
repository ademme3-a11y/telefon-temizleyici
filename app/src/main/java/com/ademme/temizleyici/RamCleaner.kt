package com.ademme.temizleyici

import android.app.ActivityManager
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class RamCleanResult(val before: Long, val after: Long) {
    /** Ölçülen gerçek kazanç; sistem uygulamaları yeniden başlatırsa 0 olabilir. */
    val freed: Long get() = (after - before).coerceAtLeast(0L)
}

object RamCleaner {
    /**
     * Arka plandaki kullanıcı uygulamalarının işlemlerini sonlandırır (ön plandakilere dokunmaz),
     * sonra boş RAM'i yeniden ölçerek gerçek kazancı döndürür.
     */
    suspend fun clean(context: Context): RamCleanResult = withContext(Dispatchers.Default) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val before = Diagnostics.memory(context).available

        Diagnostics.installedUserApps(context).forEach { app ->
            runCatching { am.killBackgroundProcesses(app.packageName) }
        }

        delay(1500) // sistemin belleği geri almasını bekle
        RamCleanResult(before, Diagnostics.memory(context).available)
    }
}
