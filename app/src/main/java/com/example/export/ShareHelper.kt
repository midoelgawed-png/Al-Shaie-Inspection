package com.example.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class ShareTarget {
    WHATSAPP,
    EMAIL,
    BLUETOOTH,
    OTHER
}

object ShareHelper {
    const val MIME_PDF = "application/pdf"
    const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    const val MIME_JSON = "application/json"

    fun getShareUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    /**
     * Shares an exported file directly to the chosen target app via FileProvider.
     * Returns true if the specific target app was launched, false if fallback chooser was used.
     */
    fun shareFile(
        context: Context,
        file: File,
        mimeType: String,
        title: String,
        target: ShareTarget,
        chooserTitle: String
    ): Boolean {
        val uri = getShareUri(context, file)
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val pm = context.packageManager
        return when (target) {
            ShareTarget.WHATSAPP -> {
                val waIntent = Intent(baseIntent).setPackage("com.whatsapp")
                val waBizIntent = Intent(baseIntent).setPackage("com.whatsapp.w4b")
                when {
                    waIntent.resolveActivity(pm) != null -> {
                        context.startActivity(waIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        true
                    }
                    waBizIntent.resolveActivity(pm) != null -> {
                        context.startActivity(waBizIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        true
                    }
                    else -> {
                        context.startActivity(Intent.createChooser(baseIntent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        false
                    }
                }
            }
            ShareTarget.EMAIL -> {
                val emailIntent = Intent(baseIntent).apply {
                    type = "message/rfc822"
                }
                if (emailIntent.resolveActivity(pm) != null) {
                    context.startActivity(Intent.createChooser(emailIntent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    true
                } else {
                    context.startActivity(Intent.createChooser(baseIntent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    false
                }
            }
            ShareTarget.BLUETOOTH -> {
                val btPackages = listOf("com.android.bluetooth", "com.google.android.bluetooth")
                val resolvedPkg = btPackages.firstOrNull { pkg ->
                    Intent(baseIntent).setPackage(pkg).resolveActivity(pm) != null
                }
                if (resolvedPkg != null) {
                    context.startActivity(Intent(baseIntent).setPackage(resolvedPkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    true
                } else {
                    context.startActivity(Intent.createChooser(baseIntent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    false
                }
            }
            ShareTarget.OTHER -> {
                context.startActivity(Intent.createChooser(baseIntent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            }
        }
    }

    suspend fun copyFileToUri(context: Context, source: File, destination: Uri): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(destination)?.use { out ->
                    source.inputStream().use { input ->
                        input.copyTo(out)
                    }
                } ?: return@withContext false
                true
            }.getOrDefault(false)
        }
}
