package com.ademme.temizleyici

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(resumeTick: Int, onOpenClean: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var refresh by remember { mutableIntStateOf(0) }
    var findings by remember { mutableStateOf<List<Finding>>(emptyList()) }
    var cleaning by remember { mutableStateOf(false) }
    var ramMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(resumeTick, refresh) {
        findings = withContext(Dispatchers.Default) {
            Diagnostics.run(context).sortedByDescending { it.level.ordinal }
        }
    }
    // Temizleme sonucu birkaç saniye görünür, sonra kaybolur
    LaunchedEffect(ramMessage) {
        if (ramMessage != null) {
            delay(6000)
            ramMessage = null
        }
    }

    val storage = remember(resumeTick, refresh) { Diagnostics.storage() }
    val memory = remember(resumeTick, refresh) { Diagnostics.memory(context) }
    val score = Diagnostics.score(findings)
    val problems = findings.count { it.level != Level.OK }
    val primary = MaterialTheme.colorScheme.primary

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { ScreenTitle("Telefon Temizleyici", "Cihazının sağlığına göz at") }

        item { HeroCard(score = score, problems = problems, ready = findings.isNotEmpty()) }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    title = "Depolama",
                    pillText = "Ayrıntı",
                    busy = false,
                    fraction = storage.usedFraction,
                    big = "%${(storage.usedFraction * 100).toInt()}",
                    caption = "${fmtSize(context, storage.free)} boş",
                    barColor = loadColor(storage.usedFraction, primary),
                    highlight = false,
                    onClick = onOpenClean,
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    title = "RAM",
                    pillText = "Temizle",
                    busy = cleaning,
                    fraction = memory.usedFraction,
                    big = "%${(memory.usedFraction * 100).toInt()}",
                    caption = when {
                        cleaning -> "Temizleniyor…"
                        ramMessage != null -> ramMessage!!
                        else -> "${fmtSize(context, memory.available)} boş • dokun ve temizle"
                    },
                    barColor = loadColor(memory.usedFraction, primary),
                    highlight = true,
                    onClick = {
                        if (!cleaning) {
                            scope.launch {
                                cleaning = true
                                val r = RamCleaner.clean(context)
                                ramMessage = if (r.freed >= 1024L * 1024) {
                                    "${fmtSize(context, r.freed)} boşaltıldı"
                                } else {
                                    "RAM zaten verimli kullanılıyor"
                                }
                                cleaning = false
                                refresh++
                            }
                        }
                    },
                )
            }
        }

        item {
            Text(
                "Tespit edilenler",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        items(findings) { FindingRow(it) }
    }
}

private fun loadColor(fraction: Float, normal: Color): Color = when {
    fraction >= 0.90f -> Palette.bad
    fraction >= 0.80f -> Palette.warn
    else -> normal
}

@Composable
private fun HeroCard(score: Int, problems: Int, ready: Boolean) {
    val scheme = MaterialTheme.colorScheme
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = Color.Transparent,
        borderColor = scheme.primary.copy(alpha = 0.25f),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(scheme.primaryContainer, scheme.surfaceVariant))),
        ) {
            Row(
                Modifier.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScoreRing(score = if (ready) score else 0)
                Spacer(Modifier.width(20.dp))
                Column {
                    Text(
                        if (ready) scoreLabel(score) else "Kontrol ediliyor",
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (ready) scoreColor(score) else scheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        when {
                            !ready -> "Birkaç saniye sürer…"
                            problems == 0 -> "Her şey yolunda görünüyor."
                            else -> "$problems olası yavaşlık nedeni bulundu."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    modifier: Modifier,
    title: String,
    pillText: String,
    busy: Boolean,
    fraction: Float,
    big: String,
    caption: String,
    barColor: Color,
    highlight: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    AppCard(
        modifier = modifier,
        onClick = onClick,
        containerColor = if (highlight) scheme.primaryContainer.copy(alpha = 0.55f) else scheme.surfaceVariant,
        borderColor = if (highlight) scheme.primary.copy(alpha = 0.45f) else scheme.outlineVariant,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (busy) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Pill(pillText, scheme.primary)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(big, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            BarMeter(fraction = fraction, color = barColor)
            Spacer(Modifier.height(8.dp))
            Text(
                caption,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                minLines = 2,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun FindingRow(f: Finding) {
    val color = when (f.level) {
        Level.BAD -> Palette.bad
        Level.WARN -> Palette.warn
        Level.OK -> Palette.good
    }
    val label = when (f.level) {
        Level.BAD -> "Kritik"
        Level.WARN -> "Dikkat"
        Level.OK -> "İyi"
    }
    AppCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(color),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        f.title,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Pill(label, color)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    f.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
