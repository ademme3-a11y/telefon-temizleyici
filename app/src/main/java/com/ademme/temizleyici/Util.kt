package com.ademme.temizleyici

import android.content.Context
import android.text.format.Formatter

fun fmtSize(context: Context, bytes: Long): String = Formatter.formatFileSize(context, bytes)
