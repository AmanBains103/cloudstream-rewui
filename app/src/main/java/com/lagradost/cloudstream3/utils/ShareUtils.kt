package com.lagradost.cloudstream3.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast // Temporary for feedback, ideally use SnackbarHostState

object ShareUtils {

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        // In a real app, use SnackbarHostState.showSnackbar
        Toast.makeText(context, "'$label' copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    fun openInBrowser(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            // e.g., ActivityNotFoundException if no browser
            Toast.makeText(context, "Could not open link: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    fun openInExternalPlayer(context: Context, url: String, mimeType: String = "video/*") {
         try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(url), mimeType)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) // If URI is content URI
            }
            // Create a chooser to let user pick an app
            val chooser = Intent.createChooser(intent, "Open with")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(chooser)
            } else {
                Toast.makeText(context, "No app found to play this content", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Could not open in external player: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
