package com.ademme.temizleyici

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AppsScreen(resumeTick: Int) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val hasUsage = remember(resumeTick) { Diagnostics.hasUsageAccess(context) }
    var apps by remember { mutableStateOf<List<UnusedApp>?>(null) }

    LaunchedEffect(resumeTick, hasUsage) {
        apps = if (hasUsage) {
            withContext(Dispatchers.Default) { Diagnostics.unusedApps(context) }
        } else {
            null
        }
    }

    if (!hasUsage) {
        PermissionPrompt(
            title = "Kullanım erişimi gerekli",
            body = "Uzun süredir açılmayan uygulamaları ve kapladıkları yeri bulmak için \"kullanım erişimi\" iznini ver. " +
                "Listeden Telefon Temizleyici'yi seçip izni aç.",
            button = "Ayarları aç",
            onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
        )
        return
    }

    val list = apps
    if (list == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    val totalBytes = list.sumOf { it.sizeBytes }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            ScreenTitle(
                "Uygulamalar",
                if (list.isEmpty()) {
                    "Son 30 gündür kullanılmayan uygulama yok."
                } else {
                    "30+ gündür açılmayan ${list.size} uygulama • ${fmtSize(context, totalBytes)} (büyükten küçüğe)"
                },
            )
        }
        items(list, key = { it.packageName }) { app ->
            val icon = remember(app.packageName) {
                runCatching {
                    context.packageManager.getApplicationIcon(app.packageName)
                        .toBitmap(96, 96).asImageBitmap()
                }.getOrNull()
            }
            val shape = MaterialTheme.shapes.medium
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(scheme.surfaceVariant)
                    .border(1.dp, scheme.outlineVariant, shape)
                    .clickable {
                        context.startActivity(
                            Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}")),
                        )
                    }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = null,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                } else {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(scheme.primaryContainer),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        app.label,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        app.daysUnused?.let { "$it gündür açılmadı" } ?: "Hiç açılmadı",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                if (app.sizeBytes > 0) {
                    Text(
                        fmtSize(context, app.sizeBytes),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}
