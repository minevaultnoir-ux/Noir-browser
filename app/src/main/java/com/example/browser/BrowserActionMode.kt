package com.example.browser

import android.view.ActionMode
import android.view.Menu
import android.webkit.WebView
import com.example.data.UrlUtils
import org.json.JSONArray

/**
 * Adds a "Save as Note" option to the native text-selection ActionMode menu.
 * Reads selected text using evaluateJavascript() only — zero addJavascriptInterface().
 */
object BrowserActionMode {
    const val MENU_ID_SAVE_NOTE = 90042

    fun attachSaveAsNoteAction(
        mode: ActionMode,
        getActiveWebView: () -> WebView?,
        onTextCaptured: (selectedText: String) -> Unit
    ) {
        val menu = mode.menu ?: return
        if (menu.findItem(MENU_ID_SAVE_NOTE) != null) return

        val item = menu.add(
            Menu.NONE,
            MENU_ID_SAVE_NOTE,
            0,
            "Save as Note"
        )
        item.setOnMenuItemClickListener {
            val wv = getActiveWebView()
            if (wv != null && UrlUtils.isSafeHttpUrl(wv.url)) {
                runCatching {
                    wv.evaluateJavascript("(function(){var s=window.getSelection();return s?s.toString():'';})()") { raw ->
                        val decoded = UrlUtils.stripControlChars(decodeJsString(raw)).trim().take(1200)
                        if (decoded.isNotEmpty()) {
                            onTextCaptured(decoded)
                        }
                    }
                }
            }
            mode.finish()
            true
        }
    }

    private fun decodeJsString(raw: String?): String {
        if (raw.isNullOrBlank() || raw == "null") return ""
        return runCatching {
            JSONArray("[$raw]").getString(0)
        }.getOrDefault(raw.trim('"'))
    }
}
