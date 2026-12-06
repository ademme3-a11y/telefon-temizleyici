package com.ademme.temizleyici

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.text.format.Formatter
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val scheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = scheme) {
                Surface(Modifier.fillMaxSize()) { App() }
            }
        }
    }
}

private fun fmtSize(context: Context, bytes: Long): String = Formatter.formatFileSize(context, bytes)

private val colorBad = Color(0xFFD32F2F)
private val colorWarn = Color(0xFFF57C00)
private val colorOk = Color(0xFF388E3C)

@Composable
fun App() {
    var tab by remember { mutableIntStateOf(0) }
    var resumeTick by remember { mutableIntStateOf(0) }

    // Ayarlardan dönünce izin durumlarını yeniden kontrol et
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val titles = listOf("Yavaşlık", "Temizlik", "Uygulamalar")
    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            titles.forEachIndexed { i, title ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(title) })
            }
        }
        when (tab) {
            0 -> DiagnosticsTab(resumeTick)
            1 -> CleanTab(resumeTick)
            else -> AppsTab(resumeTick)
        }
    }
}

// ───────────────────────── Yavaşlık sekmesi ─────────────────────────

@Composable
fun DiagnosticsTab(resumeTick: Int) {
    val context = LocalContext.current
    var findings by remember { mutableStateOf<List<Finding>>(emptyList()) }

    LaunchedEffect(resumeTick) {
        findings = withContext(Dispatchers.Default) {
            Diagnostics.run(context).sortedByDescending { it.level.ordinal }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { StorageCard(resumeTick) }
        val problems = findings.count { it.level != Level.OK }
        item {
            Text(
                if (problems == 0) "Belirgin bir yavaşlık nedeni bulunamadı."
                else "$problems olası yavaşlık nedeni bulundu:",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        items(findings) { FindingCard(it) }
    }
}

@Composable
fun StorageCard(refreshKey: Int) {
    val context = LocalContext.current
    val s = remember(refreshKey) { Diagnostics.storage() }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Depolama", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { 1f - s.freeFraction }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Text("${fmtSize(context,s.used)} dolu / ${fmtSize(context,s.total)} • ${fmtSize(context,s.free)} boş")
        }
    }
}

@Composable
fun FindingCard(f: Finding) {
    val color = when (f.level) {
        Level.BAD -> colorBad
        Level.WARN -> colorWarn
        Level.OK -> colorOk
    }
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .padding(top = 6.dp)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(f.title, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(f.detail, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

// ───────────────────────── Temizlik sekmesi ─────────────────────────

private const val MAX_ROWS_PER_SECTION = 300

@Composable
fun CleanTab(resumeTick: Int) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val hasAccess = remember(resumeTick) { Environment.isExternalStorageManager() }

    var scanning by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<ScanResult?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val selected = remember { mutableStateMapOf<String, Long>() } // yol -> boyut

    fun startScan() {
        scope.launch {
            scanning = true
            selected.clear()
            val r = Scanner.scan { text -> progress = text }
            // Otomatik seçim: güvenle silinebilecekler. Büyük dosyalar kullanıcıya bırakılır.
            r.junk.take(MAX_ROWS_PER_SECTION).forEach { selected[it.file.path] = it.size }
            r.apks.take(MAX_ROWS_PER_SECTION).forEach { selected[it.file.path] = it.size }
            r.emptyDirs.take(MAX_ROWS_PER_SECTION).forEach { selected[it.path] = 0L }
            r.duplicateGroups.take(MAX_ROWS_PER_SECTION).forEach { group ->
                group.drop(1).forEach { selected[it.file.path] = it.size }
            }
            result = r
            scanning = false
        }
    }

    if (!hasAccess) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Dosya erişimi gerekli", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "Gereksiz dosyaları bulabilmek için uygulamanın \"tüm dosyalara erişim\" iznine ihtiyacı var. " +
                    "Dosyalar yalnızca telefonda taranır, hiçbir yere gönderilmez.",
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = {
                val intent = Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:${context.packageName}"),
                )
                context.startActivity(intent)
            }) { Text("İzin ver") }
        }
        return
    }

    if (scanning) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator()
            Spacer(Modifier.height(16.dp))
            Text(progress)
        }
        return
    }

    val r = result
    if (r == null) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Gereksiz dosya taraması", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "Büyük dosyalar, kopyalar, eski APK'lar, geçici/log dosyaları ve boş klasörler aranır. " +
                    "Hiçbir şey sen onaylamadan silinmez.",
            )
            message?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, color = colorOk)
            }
            Spacer(Modifier.height(16.dp))
            Button(onClick = { startScan() }) { Text("Taramayı başlat") }
        }
        return
    }

    val totalSelected = selected.values.sum()

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            message?.let { msg ->
                item { Text(msg, color = colorOk, modifier = Modifier.padding(vertical = 8.dp)) }
            }
            if (r.isEmpty) {
                item { Text("Temizlenecek bir şey bulunamadı.", modifier = Modifier.padding(vertical = 16.dp)) }
            }

            fileSection(
                context, "Kopya dosyalar",
                r.duplicateGroups.take(MAX_ROWS_PER_SECTION).flatMap { it.mapIndexed { i, f -> f to (i == 0) } },
                selected, keepLabel = "korunacak",
            )
            fileSection(context, "Büyük dosyalar (100 MB+)", r.largeFiles.take(MAX_ROWS_PER_SECTION).map { it to false }, selected)
            fileSection(context, "Eski APK dosyaları", r.apks.take(MAX_ROWS_PER_SECTION).map { it to false }, selected)
            fileSection(context, "Geçici ve log dosyaları", r.junk.take(MAX_ROWS_PER_SECTION).map { it to false }, selected)
            fileSection(
                context, "Boş klasörler",
                r.emptyDirs.take(MAX_ROWS_PER_SECTION).map { FoundFile(it, 0L) to false },
                selected,
            )
        }

        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = { message = null; startScan() }) { Text("Yeniden tara") }
            Button(
                onClick = { confirmDelete = true },
                enabled = selected.isNotEmpty(),
                modifier = Modifier.weight(1f),
            ) { Text("Seçilenleri sil (${selected.size} • ${fmtSize(context,totalSelected)})") }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Silinsin mi?") },
            text = {
                Text("${selected.size} öğe kalıcı olarak silinecek (${fmtSize(context,totalSelected)}). Bu işlem geri alınamaz.")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    val files = selected.keys.map { File(it) }.sortedByDescending { it.path.length }
                    scope.launch {
                        val deleted = Scanner.delete(files)
                        message = "$deleted öğe silindi."
                        startScan()
                    }
                }) { Text("Sil") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Vazgeç") } },
        )
    }
}

/** [rows]: (dosya, korunacak mı) çiftleri. Korunacak etiketli dosya listede gösterilir ama otomatik seçilmez. */
private fun LazyListScope.fileSection(
    context: Context,
    title: String,
    rows: List<Pair<FoundFile, Boolean>>,
    selected: SnapshotStateMap<String, Long>,
    keepLabel: String? = null,
) {
    if (rows.isEmpty()) return
    val root = Environment.getExternalStorageDirectory().path
    val total = rows.sumOf { it.first.size }

    item(key = "header:$title") {
        Row(
            Modifier.fillMaxWidth().padding(top = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text("${rows.size} öğe • ${fmtSize(context,total)}", style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = {
                val allSelected = rows.all { it.first.file.path in selected }
                rows.forEach { (f, _) ->
                    if (allSelected) {
                        selected.remove(f.file.path)
                    } else {
                        selected[f.file.path] = f.size
                    }
                }
            }) { Text("Tümü") }
        }
    }

    items(rows, key = { "$title:${it.first.file.path}" }) { (f, keep) ->
        val path = f.file.path
        val toggle: () -> Unit = {
            if (path in selected) {
                selected.remove(path)
            } else {
                selected[path] = f.size
            }
        }
        Row(
            Modifier.fillMaxWidth().clickable { toggle() },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = path in selected, onCheckedChange = { toggle() })
            Column(Modifier.weight(1f)) {
                Text(f.file.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val where = f.file.parent.orEmpty().removePrefix(root).ifEmpty { "/" }
                val tag = if (keep && keepLabel != null) " • $keepLabel" else ""
                Text(
                    where + tag,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (f.file.isFile) {
                Text(fmtSize(context,f.size), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.width(8.dp))
            }
        }
    }
}

// ───────────────────────── Uygulamalar sekmesi ─────────────────────────

@Composable
fun AppsTab(resumeTick: Int) {
    val context = LocalContext.current
    val hasUsage = remember(resumeTick) { Diagnostics.hasUsageAccess(context) }
    var apps by remember { mutableStateOf<List<UnusedApp>>(emptyList()) }

    LaunchedEffect(resumeTick, hasUsage) {
        apps = if (hasUsage) withContext(Dispatchers.Default) { Diagnostics.unusedApps(context) } else emptyList()
    }

    if (!hasUsage) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Kullanım erişimi gerekli", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                "Uzun süredir açılmayan uygulamaları bulmak için \"kullanım erişimi\" iznini ver. " +
                    "Listeden Telefon Temizleyici'yi seçip izni aç.",
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }) {
                Text("Ayarları aç")
            }
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            Text(
                if (apps.isEmpty()) "Son 30 gündür kullanılmayan uygulama yok."
                else "${apps.size} uygulama 30 günden uzun süredir açılmadı. Dokunarak kaldırabilirsin:",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        items(apps, key = { it.packageName }) { app ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable {
                        context.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}")))
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(app.packageName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    app.daysUnused?.let { "$it gün" } ?: "hiç açılmadı",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
