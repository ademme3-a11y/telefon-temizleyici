package com.ademme.temizleyici

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

// ───────────────────────── Ortak bileşenler ─────────────────────────

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(54.dp),
        shape = RoundedCornerShape(18.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun PermissionPrompt(title: String, body: String, button: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_lock),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        PrimaryButton(button, Modifier.fillMaxWidth(), onClick = onClick)
    }
}

// ───────────────────────── Temizlik ekranı ─────────────────────────

@Composable
fun CleanScreen(vm: CleanViewModel, resumeTick: Int) {
    val context = LocalContext.current
    val hasAccess = remember(resumeTick) { Environment.isExternalStorageManager() }
    var confirmDelete by remember { mutableStateOf(false) }
    val result = vm.result

    when {
        !hasAccess -> PermissionPrompt(
            title = "Dosya erişimi gerekli",
            body = "Gereksiz dosyaları bulabilmek için \"tüm dosyalara erişim\" izni gerekir. " +
                "Dosyalar yalnızca telefonda taranır, hiçbir yere gönderilmez.",
            button = "İzin ver",
            onClick = {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:${context.packageName}"),
                    ),
                )
            },
        )
        vm.scanning -> ScanningView(vm.progress)
        result == null -> IntroView(message = vm.message, onStart = { vm.message = null; vm.scan() })
        else -> ResultView(vm, result, onClean = { confirmDelete = true })
    }

    if (confirmDelete) {
        val total = vm.selected.values.sum()
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            shape = MaterialTheme.shapes.large,
            title = { Text("Temizlensin mi?") },
            text = {
                Text(
                    "${vm.selected.size} öğe kalıcı olarak silinecek (${fmtSize(context, total)}). " +
                        "Önemli dosyalar bu işlemin dışında tutulur. Bu işlem geri alınamaz.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.deleteSelected()
                }) { Text("Temizle") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Vazgeç") } },
        )
    }
}

@Composable
private fun ScanningView(progress: String) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(Modifier.size(56.dp), strokeWidth = 5.dp)
        Spacer(Modifier.height(24.dp))
        Text("Taranıyor", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            progress,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun IntroView(message: String?, onStart: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(0xFF7C5CFF), Color(0xFF18C8D8)))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_nav_clean),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(64.dp),
            )
        }
        Spacer(Modifier.height(28.dp))
        Text("Telefonunu temizle", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            "Büyük dosyalar, kopyalar, eski APK'lar, geçici dosyalar ve boş klasörler büyükten küçüğe sıralanır. " +
                "Hiçbir şey sen onaylamadan silinmez.",
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        ProtectionBanner(importantCount = null)
        if (message != null) {
            Spacer(Modifier.height(12.dp))
            Text(message, color = Palette.good, style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(28.dp))
        PrimaryButton("Taramayı başlat", Modifier.fillMaxWidth(), onClick = onStart)
    }
}

@Composable
private fun ProtectionBanner(importantCount: Int?) {
    val red = Palette.important
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = red.copy(alpha = 0.10f),
        borderColor = red.copy(alpha = 0.40f),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(R.drawable.ic_lock),
                contentDescription = null,
                tint = red,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                if (importantCount == null) {
                    "Önemli dosyalar (belgeler, fotoğraflar, yedekler…) kırmızı gösterilir ve asla silinmez."
                } else {
                    "$importantCount önemli dosya kırmızı gösteriliyor ve korunuyor; silinemez."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

private class RowItem(val file: FoundFile, val keep: Boolean)

private class Section(val title: String, val rows: List<RowItem>, val keepLabel: String? = null) {
    /** Silinebilecek (korunacak kopya hariç) toplam boyut; bölümler buna göre büyükten küçüğe sıralanır. */
    val total: Long = rows.filter { !it.keep }.sumOf { it.file.size }
}

private fun buildSections(r: ScanResult): List<Section> {
    fun plain(title: String, list: List<FoundFile>) =
        Section(title, list.take(MAX_ROWS_PER_SECTION).map { RowItem(it, false) })

    val duplicates = Section(
        "Kopya dosyalar",
        r.duplicateGroups.take(MAX_ROWS_PER_SECTION).flatMap { group ->
            group.mapIndexed { i, f -> RowItem(f, keep = i == 0) }
        },
        keepLabel = "korunacak kopya",
    )

    return listOf(
        duplicates,
        plain("Büyük dosyalar (100 MB+)", r.largeFiles),
        plain("Eski APK dosyaları", r.apks),
        plain("Geçici ve log dosyaları", r.junk),
        plain("Boş klasörler", r.emptyDirs.map { FoundFile(it, 0L) }),
    ).filter { it.rows.isNotEmpty() }
        .sortedByDescending { it.total }
}

@Composable
private fun ResultView(vm: CleanViewModel, r: ScanResult, onClean: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val sections = remember(r) { buildSections(r) }
    val totalSelected = vm.selected.values.sum()

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        ScreenTitle(
                            "Temizlik",
                            "${r.fileCount} dosya • ${fmtSize(context, r.totalBytes)} tarandı",
                        )
                    }
                    TextButton(onClick = { vm.message = null; vm.scan() }) { Text("Yeniden tara") }
                }
            }

            vm.message?.let { msg ->
                item {
                    Text(msg, color = Palette.good, style = MaterialTheme.typography.labelLarge)
                }
            }

            item { ProtectionBanner(importantCount = r.importantCount) }
            item { BreakdownCard("Türe göre depolama", r.byType) }
            item { BreakdownCard("Klasöre göre depolama", r.byFolder.take(8)) }

            if (r.isEmpty) {
                item {
                    Text(
                        "Temizlenecek bir şey bulunamadı.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                }
            }

            sections.forEach { fileSection(context, it, vm) }
        }

        HorizontalDivider(color = scheme.outlineVariant)
        Row(
            Modifier
                .fillMaxWidth()
                .background(scheme.surfaceVariant)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text("${vm.selected.size} öğe seçili", style = MaterialTheme.typography.titleSmall)
                Text(
                    fmtSize(context, totalSelected),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            PrimaryButton("Temizle", enabled = vm.selected.isNotEmpty(), onClick = onClean)
        }
    }
}

/** Büyükten küçüğe sıralı depolama dökümü. [entries] zaten boyuta göre azalan sıradadır. */
@Composable
private fun BreakdownCard(title: String, entries: List<UsageEntry>) {
    if (entries.isEmpty()) return
    val context = LocalContext.current
    val max = entries.first().size.coerceAtLeast(1L)
    AppCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            entries.forEach { e ->
                Column {
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            e.label,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            fmtSize(context, e.size),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    BarMeter(
                        fraction = e.size.toFloat() / max,
                        color = MaterialTheme.colorScheme.primary,
                        height = 6.dp,
                    )
                }
            }
        }
    }
}

private fun LazyListScope.fileSection(context: Context, s: Section, vm: CleanViewModel) {
    val root = Environment.getExternalStorageDirectory().path

    item(key = "header:${s.title}") {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(s.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${s.rows.size} öğe • ${fmtSize(context, s.total)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = { vm.toggleAll(s.rows.map { it.file }) }) { Text("Tümünü seç") }
        }
    }

    items(s.rows, key = { "${s.title}:${it.file.file.path}" }) { row ->
        FileRow(context, root, row, s.keepLabel, vm)
    }
}

@Composable
private fun FileRow(context: Context, root: String, row: RowItem, keepLabel: String?, vm: CleanViewModel) {
    val f = row.file
    val locked = f.important
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val bg = if (locked) Palette.important.copy(alpha = 0.10f) else scheme.surfaceVariant
    val border = if (locked) Palette.important.copy(alpha = 0.45f) else scheme.outlineVariant
    val mainColor = if (locked) Palette.important else scheme.onSurface
    val subColor = if (locked) Palette.important.copy(alpha = 0.85f) else scheme.onSurfaceVariant

    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .then(if (locked) Modifier else Modifier.clickable { vm.toggle(f) })
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (locked) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Icon(
                    painterResource(R.drawable.ic_lock),
                    contentDescription = "Korunuyor",
                    tint = Palette.important,
                    modifier = Modifier.size(22.dp),
                )
            }
        } else {
            Checkbox(checked = f.file.path in vm.selected, onCheckedChange = { vm.toggle(f) })
        }

        Column(Modifier.weight(1f)) {
            Text(
                f.file.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = mainColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val where = f.file.parent.orEmpty().removePrefix(root).ifEmpty { "/" }
            val tag = when {
                locked -> " • önemli, korunuyor"
                row.keep && keepLabel != null -> " • $keepLabel"
                else -> ""
            }
            Text(
                where + tag,
                style = MaterialTheme.typography.bodySmall,
                color = subColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (f.file.isFile) {
            Text(
                fmtSize(context, f.size),
                style = MaterialTheme.typography.labelLarge,
                color = mainColor,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp),
            )
        }
    }
}
