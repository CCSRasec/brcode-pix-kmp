package dev.ccsrasec.brcode.android.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

internal fun Context.copyToClipboard(text: String) {
    val clipboard = getSystemService(ClipboardManager::class.java)
    clipboard.setPrimaryClip(ClipData.newPlainText("Pix copia e cola", text))
}
