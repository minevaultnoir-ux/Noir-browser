package com.example.browser

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Environment
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File
import java.io.FileOutputStream

data class ReaderArticle(
    val title: String,
    val bodyText: String
)

/**
 * Self-contained native page tools injected/executed on WebView instances:
 * - Reader Mode article extraction
 * - Text extraction for Android TextToSpeech ("Listen to page")
 * - Distraction Hider (tap element -> CSS selector saved per site)
 * - Password capture & standard HTML form autofill hooks
 * - Visible & capped full-page PNG screenshots
 * - PDF export via Android PrintManager
 */
object PageTools {
    private const val MAX_FULL_SCREENSHOT_PX = 8_000

    fun extractReaderArticle(webView: WebView, onResult: (ReaderArticle?) -> Unit) {
        val js = """
            (function() {
              try {
                var root = document.querySelector('article') || document.querySelector('main') || document.body;
                var h = document.querySelector('h1');
                var title = (h && h.innerText ? h.innerText.trim() : '') || document.title || '';
                var parts = [];
                var nodes = root.querySelectorAll('h1,h2,h3,p,li,blockquote');
                for (var i = 0; i < nodes.length && parts.length < 180; i++) {
                  var el = nodes[i];
                  if (el.closest('nav,footer,header,aside,script,style,.ad,.ads')) continue;
                  var t = (el.innerText || '').trim();
                  if (t.length >= 25 || (el.tagName === 'H2' && t.length >= 4)) {
                    parts.push(t);
                  }
                }
                if (parts.length === 0 && root.innerText) {
                  parts.push(root.innerText.trim().slice(0, 12000));
                }
                return JSON.stringify({ title: title, text: parts.join('\n\n') });
              } catch (e) {
                return '';
              }
            })();
        """.trimIndent()
        runCatching {
            webView.evaluateJavascript(js) { raw ->
                val decoded = decodeJsString(raw)
                if (decoded.isBlank()) {
                    onResult(null)
                    return@evaluateJavascript
                }
                val obj = runCatching { JSONObject(decoded) }.getOrNull()
                val title = obj?.optString("title").orEmpty().trim()
                val text = obj?.optString("text").orEmpty().trim()
                if (text.isBlank()) onResult(null) else onResult(ReaderArticle(title, text))
            }
        }.onFailure { onResult(null) }
    }

    fun extractSpeechText(webView: WebView, onResult: (String) -> Unit) {
        extractReaderArticle(webView) { article ->
            onResult(article?.let { "${it.title}. ${it.bodyText}" }?.take(12_000).orEmpty())
        }
    }

    fun injectHiddenSelectors(webView: WebView, selectorsCsv: String) {
        val selectors = selectorsCsv.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        if (selectors.isEmpty()) return
        val rule = selectors.joinToString(",") + " { display: none !important; }"
        val quoted = JSONObject.quote(rule)
        val js = """
            (function() {
              try {
                var s = document.getElementById('__noir_hidden_css');
                if (!s) {
                  s = document.createElement('style');
                  s.id = '__noir_hidden_css';
                  (document.head || document.documentElement).appendChild(s);
                }
                s.textContent = $quoted;
              } catch(e) {}
            })();
        """.trimIndent()
        runCatching { webView.evaluateJavascript(js, null) }
    }

    fun clearHiddenSelectors(webView: WebView) {
        val js = """
            (function() {
              try {
                var s = document.getElementById('__noir_hidden_css');
                if (s && s.parentNode) s.parentNode.removeChild(s);
              } catch(e) {}
            })();
        """.trimIndent()
        runCatching { webView.evaluateJavascript(js, null) }
    }

    fun setDistractionHiderMode(webView: WebView, enabled: Boolean) {
        val js = if (enabled) {
            """
            (function() {
              if (window.__noirHideMode) return;
              window.__noirHideMode = true;
              function cssPath(el) {
                if (el.id && /^[a-zA-Z][\w-]*$/.test(el.id)) return '#' + el.id;
                var parts = [];
                var cur = el;
                var depth = 0;
                while (cur && cur.nodeType === 1 && cur.tagName !== 'BODY' && cur.tagName !== 'HTML' && depth < 4) {
                  var tag = cur.tagName.toLowerCase();
                  var cls = '';
                  if (typeof cur.className === 'string' && cur.className.trim()) {
                    var first = cur.className.trim().split(/\s+/).find(function(c){ return /^[a-zA-Z][\w-]*$/.test(c); });
                    if (first) cls = '.' + first;
                  }
                  if (cur.parentElement) {
                    var idx = Array.prototype.indexOf.call(cur.parentElement.children, cur) + 1;
                    parts.unshift(tag + cls + ':nth-child(' + idx + ')');
                  } else {
                    parts.unshift(tag + cls);
                  }
                  cur = cur.parentElement;
                  depth++;
                }
                return parts.join(' > ');
              }
              window.__noirHideClick = function(e) {
                if (!window.__noirHideMode) return;
                e.preventDefault();
                e.stopPropagation();
                var el = e.target;
                if (!el || el.tagName === 'BODY' || el.tagName === 'HTML') return;
                var sel = cssPath(el);
                if (sel) {
                  el.style.setProperty('display', 'none', 'important');
                  if (window.NoirVaultBridge) {
                    window.NoirVaultBridge.onElementHidden(sel);
                  }
                }
              };
              document.addEventListener('click', window.__noirHideClick, true);
            })();
            """.trimIndent()
        } else {
            """
            (function() {
              window.__noirHideMode = false;
              if (window.__noirHideClick) {
                document.removeEventListener('click', window.__noirHideClick, true);
              }
            })();
            """.trimIndent()
        }
        runCatching { webView.evaluateJavascript(js, null) }
    }

    fun injectPasswordCaptureHook(webView: WebView) {
        val js = """
            (function() {
              if (window.__noirPwdHooked) return;
              window.__noirPwdHooked = true;
              function captureFrom(form) {
                try {
                  var pw = form ? form.querySelector('input[type="password"]') : document.querySelector('input[type="password"]');
                  if (!pw || !pw.value) return;
                  var user = form ? form.querySelector('input[type="email"], input[type="text"], input[name*="user" i], input[name*="mail" i]') : null;
                  if (!user) user = document.querySelector('input[type="email"], input[name*="user" i], input[name*="mail" i]');
                  var uVal = user && user.value ? user.value.trim() : '';
                  if (window.NoirVaultBridge) {
                    window.NoirVaultBridge.onPasswordSubmit(location.hostname || '', uVal, pw.value);
                  }
                } catch(e) {}
              }
              document.addEventListener('submit', function(e) {
                if (e.target) captureFrom(e.target);
              }, true);
            })();
        """.trimIndent()
        runCatching { webView.evaluateJavascript(js, null) }
    }

    fun autofillCredentials(webView: WebView, username: String, password: String) {
        val uJson = JSONObject.quote(username)
        val pJson = JSONObject.quote(password)
        val js = """
            (function() {
              try {
                function setVal(el, val) {
                  if (!el) return;
                  var setter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value');
                  if (setter && setter.set) setter.set.call(el, val);
                  else el.value = val;
                  el.dispatchEvent(new Event('input', { bubbles: true }));
                  el.dispatchEvent(new Event('change', { bubbles: true }));
                }
                var pw = document.querySelector('input[type="password"]');
                var user = document.querySelector('input[type="email"], input[name*="user" i], input[name*="mail" i], input[type="text"]');
                if (user && $uJson) setVal(user, $uJson);
                if (pw) setVal(pw, $pJson);
              } catch(e) {}
            })();
        """.trimIndent()
        runCatching { webView.evaluateJavascript(js, null) }
    }

    fun captureThumbnail(webView: WebView, maxWidthPx: Int = 360): Bitmap? {
        val w = webView.width
        val h = webView.height
        if (w <= 0 || h <= 0) return null
        return runCatching {
            val scale = (maxWidthPx.toFloat() / w.toFloat()).coerceIn(0.1f, 1f)
            val tw = (w * scale).toInt().coerceAtLeast(1)
            val th = (h * scale).toInt().coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(tw, th, Bitmap.Config.RGB_565)
            val canvas = Canvas(bmp)
            canvas.scale(scale, scale)
            canvas.translate(-webView.scrollX.toFloat(), -webView.scrollY.toFloat())
            webView.draw(canvas)
            bmp
        }.getOrNull()
    }

    fun saveScreenshot(
        context: Context,
        webView: WebView,
        fullPage: Boolean
    ): File? {
        val width = webView.width
        val viewHeight = webView.height
        if (width <= 0 || viewHeight <= 0) return null
        return runCatching {
            val rawFullHeight = if (fullPage) {
                (webView.contentHeight * webView.scale).toInt().coerceAtLeast(viewHeight)
            } else viewHeight
            val targetHeight = rawFullHeight.coerceAtMost(MAX_FULL_SCREENSHOT_PX)
            val bmp = Bitmap.createBitmap(width, targetHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            if (fullPage) {
                webView.draw(canvas)
            } else {
                canvas.translate(-webView.scrollX.toFloat(), -webView.scrollY.toFloat())
                webView.draw(canvas)
            }
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "Noir_${if (fullPage) "Full" else "Page"}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
            }
            bmp.recycle()
            file
        }.getOrNull()
    }

    fun saveAsPdf(context: Context, webView: WebView, title: String): Boolean {
        return runCatching {
            val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
            val jobName = "Noir_${title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "Page" }}"
            val adapter = webView.createPrintDocumentAdapter(jobName)
            pm.print(jobName, adapter, PrintAttributes.Builder().build())
            true
        }.getOrDefault(false)
    }

    private fun decodeJsString(raw: String?): String {
        if (raw.isNullOrBlank() || raw == "null") return ""
        return runCatching {
            val value = JSONTokener(raw).nextValue()
            when (value) {
                is String -> value
                is JSONArray -> value.toString()
                is JSONObject -> value.toString()
                else -> raw.trim('"')
            }
        }.getOrDefault(raw.trim('"'))
    }
}
