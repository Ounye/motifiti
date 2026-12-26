package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.webkit.URLUtil
import androidx.core.net.toUri

object LinkActions {

    fun openExternalUrl(context: Context, url: String): Boolean {
        val uri = runCatching { url.toUri() }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        val intent = when (scheme) {
            "tel" -> Intent(Intent.ACTION_DIAL, uri)
            "mailto" -> Intent(Intent.ACTION_SENDTO, uri)
            "sms" -> Intent(Intent.ACTION_SENDTO, uri)
            "http", "https", "whatsapp", "tg", "geo" -> Intent(Intent.ACTION_VIEW, uri)
            else -> return false
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun shareLink(context: Context, title: String, url: String) {
        val safeUrl = url.takeIf { URLUtil.isNetworkUrl(it) } ?: return
        val shareText = if (title.isNotBlank() && !title.equals("Motifiti", ignoreCase = true)) {
            "$title\n$safeUrl"
        } else {
            safeUrl
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "Motifiti" })
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(intent, "Share link").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        manager.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun isExternalMessagingOrAppLink(url: String): Boolean {
        val uri = runCatching { url.toUri() }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme in setOf("tel", "mailto", "sms", "whatsapp", "tg", "geo", "market")) return true
        val host = uri.host?.lowercase() ?: return false
        return host in setOf(
            "wa.me",
            "api.whatsapp.com",
            "t.me",
            "telegram.me",
            "maps.google.com",
            "goo.gl",
        )
    }

    fun formatDomainAndPath(url: String): String {
        val uri = runCatching { url.toUri() }.getOrNull() ?: return url
        val host = uri.host?.removePrefix("www.") ?: return url
        val path = uri.path?.takeIf { it != "/" && it.isNotBlank() } ?: ""
        return host + path
    }
}
