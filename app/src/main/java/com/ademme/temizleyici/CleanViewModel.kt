package com.ademme.temizleyici

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import java.io.File

const val MAX_ROWS_PER_SECTION = 300

/** Tarama sonucu ve seçimler; sekme değişse veya ekran dönse de korunur. */
class CleanViewModel : ViewModel() {
    var scanning by mutableStateOf(false)
        private set
    var progress by mutableStateOf("")
        private set
    var result by mutableStateOf<ScanResult?>(null)
        private set
    var message by mutableStateOf<String?>(null)

    /** yol -> boyut */
    val selected = mutableStateMapOf<String, Long>()

    fun scan() {
        if (scanning) return
        viewModelScope.launch {
            scanning = true
            selected.clear()
            val r = Scanner.scan { text -> progress = text }

            // Otomatik seçim yalnızca güvenle silinebilecekler içindir.
            // Önemli dosyalar asla seçilmez; büyük dosyalar kullanıcıya bırakılır.
            r.junk.take(MAX_ROWS_PER_SECTION).filter { !it.important }
                .forEach { selected[it.file.path] = it.size }
            r.apks.take(MAX_ROWS_PER_SECTION).filter { !it.important }
                .forEach { selected[it.file.path] = it.size }
            r.emptyDirs.take(MAX_ROWS_PER_SECTION)
                .forEach { selected[it.path] = 0L }
            r.duplicateGroups.take(MAX_ROWS_PER_SECTION).forEach { group ->
                group.drop(1).filter { !it.important }.forEach { selected[it.file.path] = it.size }
            }

            result = r
            scanning = false
        }
    }

    fun toggle(file: FoundFile) {
        if (file.important) return
        val path = file.file.path
        if (path in selected) {
            selected.remove(path)
        } else {
            selected[path] = file.size
        }
    }

    fun toggleAll(files: List<FoundFile>) {
        val selectable = files.filter { !it.important }
        val allSelected = selectable.isNotEmpty() && selectable.all { it.file.path in selected }
        selectable.forEach { f ->
            if (allSelected) {
                selected.remove(f.file.path)
            } else {
                selected[f.file.path] = f.size
            }
        }
    }

    fun deleteSelected() {
        // Önce dosyalar, sonra klasörler (en derin yol önce)
        val files = selected.keys.map { File(it) }.sortedByDescending { it.path.length }
        viewModelScope.launch {
            val deleted = Scanner.delete(files)
            message = "$deleted öğe temizlendi."
            scan()
        }
    }
}
