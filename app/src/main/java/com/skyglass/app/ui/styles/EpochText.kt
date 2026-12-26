package com.skyglass.app.ui.styles

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The daily date/sunrise/sunset fields hold epoch seconds as text. */
fun epochText(value: String, pattern: String): String =
    value.toLongOrNull()?.let { SimpleDateFormat(pattern, Locale.getDefault()).format(Date(it * 1000L)) } ?: "--"
