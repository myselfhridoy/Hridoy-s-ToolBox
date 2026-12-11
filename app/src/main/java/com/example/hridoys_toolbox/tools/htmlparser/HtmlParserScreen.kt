package com.example.hridoys_toolbox.tools.htmlparser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hridoys_toolbox.core.AppColors
import com.example.hridoys_toolbox.core.GlassCard
import com.example.hridoys_toolbox.core.SectionTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.util.concurrent.TimeUnit

private val client = OkHttpClient.Builder()
    .connectTimeout(20, TimeUnit.SECONDS)
    .readTimeout(30, TimeUnit.SECONDS)
    .build()

private val dropTags = setOf("script", "style", "noscript", "svg", "link", "iframe", "canvas", "meta", "path", "template")
private val keepAttrs = setOf(
    "id", "class", "href", "src", "name", "type", "value", "placeholder",
    "alt", "title", "role", "action", "method", "for", "content", "itemprop", "rel", "target",
)

private fun cleanHtml(doc: Document): String {
    val clone = doc.clone()
    clone.select(dropTags.joinToString(",")).remove()
    clone.allElements.forEach { el ->
        el.attributes().asList().forEach { attr ->
            if (attr.key.lowercase() !in keepAttrs) el.removeAttr(attr.key)
        }
    }
    clone.outputSettings().prettyPrint(true).indentAmount(2)
    return clone.body()?.html() ?: clone.html()
}

@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    mono: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, color = AppColors.TextMuted) },
        singleLine = singleLine,
        textStyle = if (mono) MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        else MaterialTheme.typography.bodyLarge,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = AppColors.SurfaceElevated,
            unfocusedContainerColor = AppColors.SurfaceElevated,
            focusedBorderColor = AppColors.Primary,
            unfocusedBorderColor = AppColors.GlassBorder,
            focusedTextColor = AppColors.TextPrimary,
            unfocusedTextColor = AppColors.TextPrimary,
        ),
    )
}

@Composable
fun HtmlParserScreen() {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var url by remember { mutableStateOf("") }
    var html by remember { mutableStateOf("") }
    var selector by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }

    var title by remember { mutableStateOf("") }
    var stats by remember { mutableStateOf("") }
    var links by remember { mutableStateOf<List<String>>(emptyList()) }
    var clean by remember { mutableStateOf("") }
    var matches by remember { mutableStateOf<List<String>>(emptyList()) }
    var parsed by remember { mutableStateOf(false) }

    fun parse(source: String, baseUrl: String) {
        try {
            val doc = Jsoup.parse(source, baseUrl)
            title = doc.title()
            val elements = doc.allElements.size
            val text = doc.body()?.text()?.length ?: 0
            links = doc.select("a[href]").map { it.absUrl("href").ifBlank { it.attr("href") } }
                .filter { it.isNotBlank() }.distinct()
            val images = doc.select("img[src]").size
            stats = "$elements elements · ${links.size} links · $images images · $text chars of text"
            clean = cleanHtml(doc)
            matches = emptyList()
            parsed = true
            error = null
        } catch (e: Exception) {
            error = "Parse failed: ${e.message}"
        }
    }

    fun fetch() {
        var u = url.trim()
        if (u.isEmpty()) {
            error = "আগে একটা URL দিন"
            return
        }
        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "https://$u"
        loading = true
        error = null
        scope.launch {
            try {
                val body = withContext(Dispatchers.IO) {
                    val req = Request.Builder().url(u)
                        .header("User-Agent", "Mozilla/5.0 (Android) HridoysToolBox")
                        .build()
                    client.newCall(req).execute().use { res ->
                        if (!res.isSuccessful) throw Exception("HTTP ${res.code}")
                        res.body?.string() ?: ""
                    }
                }
                html = body
                parse(body, u)
            } catch (e: Exception) {
                error = "Fetch failed: ${e.message}"
            } finally {
                loading = false
            }
        }
    }

    fun runSelector() {
        val sel = selector.trim()
        if (sel.isEmpty() || html.isBlank()) return
        try {
            val doc = Jsoup.parse(html, url.trim())
            matches = doc.select(sel).map { el ->
                val t = el.text().trim()
                val href = el.absUrl("href")
                buildString {
                    append("<${el.tagName()}>")
                    if (t.isNotEmpty()) append(" ").append(t.take(200))
                    if (href.isNotBlank()) append("\n").append(href)
                }
            }
            error = null
        } catch (e: Exception) {
            error = "Selector error: ${e.message}"
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            "URL থেকে HTML আনুন, অথবা নিজে paste করুন — তারপর selector দিয়ে খুঁজুন, link বের করুন, clean HTML কপি করুন।",
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.TextSecondary,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(url, { url = it }, "https://example.com/page", Modifier.weight(1f), singleLine = true)
            Button(
                onClick = { fetch() },
                enabled = !loading,
                modifier = Modifier.height(56.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
            ) {
                if (loading) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = androidx.compose.ui.graphics.Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Fetch")
                }
            }
        }

        Field(html, { html = it }, "…অথবা এখানে HTML paste করুন", Modifier.heightIn(min = 140.dp, max = 260.dp), mono = true)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = {
                clipboard.getText()?.text?.let { html = it; notice = "Pasted from clipboard" }
            }, modifier = Modifier.height(48.dp)) {
                Icon(Icons.Filled.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp)); Text("Paste")
            }
            OutlinedButton(onClick = {
                html = SAMPLE; url = ""; notice = null
            }, modifier = Modifier.height(48.dp)) { Text("Sample") }
            OutlinedButton(onClick = {
                html = ""; parsed = false; links = emptyList(); clean = ""; matches = emptyList(); error = null; notice = null
            }, modifier = Modifier.height(48.dp)) {
                Icon(Icons.Filled.Clear, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp)); Text("Clear")
            }
        }

        Button(
            onClick = { if (html.isBlank()) error = "HTML খালি — Fetch করুন বা paste করুন" else parse(html, url.trim()) },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
        ) { Text("Parse HTML", style = MaterialTheme.typography.labelLarge) }

        error?.let { Text(it, color = AppColors.Error, style = MaterialTheme.typography.bodyMedium) }
        notice?.let { Text(it, color = AppColors.Success, style = MaterialTheme.typography.bodyMedium) }

        if (parsed) {
            GlassCard(Modifier.fillMaxWidth()) {
                if (title.isNotBlank()) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = AppColors.TextPrimary)
                    Spacer(Modifier.height(4.dp))
                }
                Text(stats, style = MaterialTheme.typography.bodyMedium, color = AppColors.TextSecondary)
            }

            SectionTitle("CSS selector")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Field(selector, { selector = it }, "e.g. a.link, div > p, #main", Modifier.weight(1f), singleLine = true, mono = true)
                Button(
                    onClick = { runSelector() },
                    modifier = Modifier.height(56.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.Secondary),
                ) { Text("Query") }
            }
            if (matches.isNotEmpty()) {
                Text("${matches.size} match(es)", color = AppColors.TextMuted, style = MaterialTheme.typography.bodyMedium)
                matches.take(100).forEach { m ->
                    GlassCard(Modifier.fillMaxWidth()) {
                        Text(m, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp), color = AppColors.TextPrimary)
                    }
                }
            }

            if (links.isNotEmpty()) {
                Row(Modifier.fillMaxWidth()) {
                    SectionTitle("Links (${links.size})", Modifier.weight(1f))
                    OutlinedButton(onClick = {
                        clipboard.setText(AnnotatedString(links.joinToString("\n")))
                        notice = "সব link কপি হয়েছে"
                    }) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp)); Text("Copy all")
                    }
                }
                links.take(100).forEach { link ->
                    GlassCard(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                        Row {
                            Icon(Icons.Filled.Link, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(link, style = MaterialTheme.typography.bodyMedium, color = AppColors.TextSecondary)
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth()) {
                SectionTitle("Clean HTML", Modifier.weight(1f))
                OutlinedButton(onClick = {
                    clipboard.setText(AnnotatedString(clean))
                    notice = "Clean HTML কপি হয়েছে"
                }) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp)); Text("Copy")
                }
            }
            GlassCard(Modifier.fillMaxWidth()) {
                Text(
                    clean.take(20000),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                    color = AppColors.TextSecondary,
                )
                if (clean.length > 20000) {
                    Spacer(Modifier.height(8.dp))
                    Text("…আরও ${clean.length - 20000} chars (Copy করলে পুরোটা পাবেন)", color = AppColors.TextMuted)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

private const val SAMPLE = """<html><head><title>Sample Page</title></head><body>
<h1>Hello</h1>
<ul>
  <li class="item"><a href="https://flutter.dev">Flutter</a></li>
  <li class="item"><a href="https://dart.dev">Dart</a></li>
  <li class="item"><a href="https://pub.dev">Pub</a></li>
</ul>
</body></html>"""
