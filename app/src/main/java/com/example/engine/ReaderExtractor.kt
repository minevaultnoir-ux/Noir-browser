package com.example.engine

import android.webkit.WebView
import com.example.core.ReaderArticle
import org.json.JSONObject

object ReaderExtractor {

    fun extract(webView: WebView, sourceUrl: String, onResult: (ReaderArticle?) -> Unit) {
        val js = """
            (function() {
              try {
                var title = (document.querySelector('h1') && document.querySelector('h1').innerText) || document.title || '';
                var authorEl = document.querySelector('[rel="author"], .author, .byline, meta[name="author"]');
                var byline = authorEl ? (authorEl.getAttribute && authorEl.getAttribute('content') || authorEl.innerText || '') : '';
                var root = document.querySelector('article, main, [role="main"]') || document.body;
                var nodes = root ? root.querySelectorAll('p, h2, h3, blockquote') : [];
                var paras = [];
                for (var i = 0; i < nodes.length && paras.length < 80; i++) {
                  var txt = (nodes[i].innerText || '').trim().replace(/\s+/g, ' ');
                  if (txt.length >= 35) paras.push(txt);
                }
                if (paras.length === 0) return '';
                return JSON.stringify({ title: title.trim(), byline: byline.trim(), paragraphs: paras });
              } catch (e) {
                return '';
              }
            })();
        """.trimIndent()

        runCatching {
            webView.evaluateJavascript(js) { raw ->
                val article = parseResult(raw, sourceUrl)
                onResult(article)
            }
        }.onFailure { onResult(null) }
    }

    private fun parseResult(raw: String?, sourceUrl: String): ReaderArticle? {
        if (raw.isNullOrBlank() || raw == "null" || raw == "\"\"") return null
        return runCatching {
            val unquoted = JSONObject("{\"v\":$raw}").getString("v")
            if (unquoted.isBlank()) return null
            val obj = JSONObject(unquoted)
            val arr = obj.optJSONArray("paragraphs") ?: return null
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val line = arr.optString(i).trim()
                    if (line.isNotEmpty()) add(line)
                }
            }
            if (list.isEmpty()) null else ReaderArticle(
                title = obj.optString("title").ifBlank { sourceUrl },
                byline = obj.optString("byline"),
                paragraphs = list,
                sourceUrl = sourceUrl
            )
        }.getOrNull()
    }

    fun extractPlainTextForSpeech(webView: WebView, onResult: (String) -> Unit) {
        val js = """
            (function() {
              try {
                var root = document.querySelector('article, main, [role="main"]') || document.body;
                var txt = (root ? root.innerText : '').replace(/\s+/g, ' ').trim();
                return txt.slice(0, 3800);
              } catch (e) { return ''; }
            })();
        """.trimIndent()
        runCatching {
            webView.evaluateJavascript(js) { raw ->
                val clean = runCatching {
                    if (raw.isNullOrBlank() || raw == "null") ""
                    else JSONObject("{\"v\":$raw}").getString("v")
                }.getOrDefault("")
                onResult(clean)
            }
        }.onFailure { onResult("") }
    }
}
