package com.example.hridoys_toolbox.tools.gittomd

import android.widget.TextView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.hridoys_toolbox.core.AppColors
import com.example.hridoys_toolbox.core.GitHubTokenStore
import com.example.hridoys_toolbox.core.GlassCard
import com.example.hridoys_toolbox.core.Prefs
import com.example.hridoys_toolbox.core.SectionTitle
import io.noties.markwon.Markwon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Base64
import java.util.concurrent.TimeUnit

private val client = OkHttpClient.Builder()
    .connectTimeout(20, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .build()

private enum class Mode(val label: String) { README("README"), FULL("Full repo"), PICK("Pick files") }

private val textExts = setOf(
    "kt", "kts", "java", "dart", "py", "js", "ts", "tsx", "jsx", "json", "md", "txt",
    "yml", "yaml", "toml", "xml", "html", "css", "sh", "gradle", "properties", "c", "cpp",
    "h", "cs", "go", "rs", "rb", "php", "swift", "sql", "gitignore",
)

private fun parseRepo(input: String): Pair<String, String>? {
    var s = input.trim().removeSuffix(".git").trimEnd('/')
    s = s.removePrefix("https://github.com/").removePrefix("http://github.com/")
        .removePrefix("github.com/")
    val parts = s.split("/").filter { it.isNotBlank() }
    return if (parts.size >= 2) parts[0] to parts[1] else null
}

private fun getJson(url: String, token: String?): JSONObject {
    val builder = Request.Builder().url(url)
        .header("User-Agent", "Hridoys-ToolBox")
        .header("Accept", "application/vnd.github+json")
    if (!token.isNullOrBlank()) builder.header("Authorization", "Bearer $token")
    client.newCall(builder.build()).execute().use { res ->
        val body = res.body?.string() ?: ""
        if (!res.isSuccessful) {
            val msg = try { JSONObject(body).optString("message") } catch (_: Exception) { "" }
            throw Exception("GitHub HTTP ${res.code}${if (msg.isNotBlank()) " — $msg" else ""}")
        }
        return JSONObject(body)
    }
}

private fun getRaw(url: String, token: String?): String {
    val builder = Request.Builder().url(url).header("User-Agent", "Hridoys-ToolBox")
    if (!token.isNullOrBlank()) builder.header("Authorization", "Bearer $token")
    client.newCall(builder.build()).execute().use { res ->
        if (!res.isSuccessful) throw Exception("HTTP ${res.code} for $url")
        return res.body?.string() ?: ""
    }
}

private fun fetchReadme(owner: String, repo: String, token: String?): String {
    val json = getJson("https://api.github.com/repos/$owner/$repo/readme", token)
    val content = json.optString("content").replace("\n", "")
    return String(Base64.getDecoder().decode(content), Charsets.UTF_8)
}

private data class RepoFile(val path: String, val size: Int)

private fun fetchTree(owner: String, repo: String, token: String?): Pair<String, List<RepoFile>> {
    val repoJson = getJson("https://api.github.com/repos/$owner/$repo", token)
    val branch = repoJson.optString("default_branch", "main")
    val tree = getJson("https://api.github.com/repos/$owner/$repo/git/trees/$branch?recursive=1", token)
    val arr = tree.optJSONArray("tree")
    val files = mutableListOf<RepoFile>()
    if (arr != null) {
        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            if (item.optString("type") == "blob") {
                files.add(RepoFile(item.optString("path"), item.optInt("size")))
            }
        }
    }
    return branch to files
}

private fun isTextFile(path: String): Boolean {
    val name = path.substringAfterLast('/').lowercase()
    if (name in setOf("dockerfile", "makefile", "license", ".gitignore")) return true
    return name.substringAfterLast('.', "") in textExts
}

private fun langOf(path: String): String = when (path.substringAfterLast('.', "").lowercase()) {
    "kt", "kts" -> "kotlin"; "dart" -> "dart"; "py" -> "python"; "js", "jsx" -> "javascript"
    "ts", "tsx" -> "typescript"; "md" -> "markdown"; "yml", "yaml" -> "yaml"
    else -> path.substringAfterLast('.', "").lowercase()
}

private fun buildMarkdown(
    owner: String, repo: String, branch: String,
    files: List<RepoFile>, token: String?,
    onProgress: (Int, Int) -> Unit,
): String {
    val sb = StringBuilder()
    sb.append("# $owner/$repo\n\n")
    val chosen = files.filter { isTextFile(it.path) && it.size in 1..200_000 }
    chosen.forEachIndexed { idx, file ->
        onProgress(idx + 1, chosen.size)
        val raw = try {
            getRaw("https://raw.githubusercontent.com/$owner/$repo/$branch/${file.path}", token)
        } catch (e: Exception) {
            "// fetch failed: ${e.message}"
        }
        sb.append("## `${file.path}`\n\n")
        sb.append("```").append(langOf(file.path)).append("\n")
        sb.append(raw.trimEnd()).append("\n```\n\n")
    }
    return sb.toString()
}

@Composable
fun GittomdScreen() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val prefs = remember { Prefs.get(context) }
    val tokenStore = remember { GitHubTokenStore(context) }
    val token by tokenStore.token.collectAsState()

    var url by remember { mutableStateOf(prefs.getString("gittomd_last_url", "") ?: "") }
    var mode by remember {
        mutableStateOf(
            when (prefs.getString("gittomd_last_mode", "readme")) {
                "fullRepo" -> Mode.FULL; "pick" -> Mode.PICK; else -> Mode.README
            }
        )
    }
    var loading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var markdown by remember { mutableStateOf("") }
    var resolvedRepo by remember { mutableStateOf("") }
    var showRaw by remember { mutableStateOf(false) }
    var showTokenDialog by remember { mutableStateOf(false) }

    var pickFiles by remember { mutableStateOf<List<RepoFile>>(emptyList()) }
    var pickBranch by remember { mutableStateOf("main") }
    var pickOwnerRepo by remember { mutableStateOf<Pair<String, String>?>(null) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var filter by remember { mutableStateOf("") }

    fun saveState() {
        prefs.edit()
            .putString("gittomd_last_url", url.trim())
            .putString("gittomd_last_mode", when (mode) { Mode.README -> "readme"; Mode.FULL -> "fullRepo"; Mode.PICK -> "pick" })
            .apply()
    }

    fun generate() {
        val parsed = parseRepo(url)
        if (parsed == null) {
            error = "Use https://github.com/owner/repo or owner/repo"
            return
        }
        val (owner, repo) = parsed
        saveState()
        loading = true; error = null; notice = null; progress = ""
        scope.launch {
            try {
                when (mode) {
                    Mode.README -> {
                        val md = withContext(Dispatchers.IO) { fetchReadme(owner, repo, token) }
                        markdown = md; resolvedRepo = "$owner/$repo"
                    }
                    Mode.FULL -> {
                        val md = withContext(Dispatchers.IO) {
                            val (branch, files) = fetchTree(owner, repo, token)
                            buildMarkdown(owner, repo, branch, files, token) { done, total ->
                                progress = "Fetching files… $done/$total"
                            }
                        }
                        markdown = md; resolvedRepo = "$owner/$repo"
                    }
                    Mode.PICK -> {
                        val (branch, files) = withContext(Dispatchers.IO) { fetchTree(owner, repo, token) }
                        pickBranch = branch
                        pickFiles = files.filter { isTextFile(it.path) }
                        pickOwnerRepo = owner to repo
                        selected = pickFiles.map { it.path }.toSet()
                        resolvedRepo = "$owner/$repo"
                        markdown = ""
                    }
                }
            } catch (e: Exception) {
                error = e.message ?: "Failed"
            } finally {
                loading = false; progress = ""
            }
        }
    }

    fun generatePicked() {
        val (owner, repo) = pickOwnerRepo ?: return
        val chosen = pickFiles.filter { it.path in selected }
        if (chosen.isEmpty()) {
            error = "কোনো ফাইল select করা হয়নি"
            return
        }
        loading = true; error = null
        scope.launch {
            try {
                markdown = withContext(Dispatchers.IO) {
                    buildMarkdown(owner, repo, pickBranch, chosen, token) { done, total ->
                        progress = "Fetching files… $done/$total"
                    }
                }
            } catch (e: Exception) {
                error = e.message ?: "Failed"
            } finally {
                loading = false; progress = ""
            }
        }
    }

    if (showTokenDialog) {
        TokenDialog(
            current = token ?: "",
            onDismiss = { showTokenDialog = false },
            onSave = { tokenStore.save(it); showTokenDialog = false; notice = "Token সেট হয়েছে" },
            onClear = { tokenStore.clear(); showTokenDialog = false; notice = "Token মুছে ফেলা হয়েছে" },
        )
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            "Repo URL দিয়ে পুরো রিপো Markdown-এ প্যাক করুন — AI-কে দেওয়ার জন্য এক ফাইলে সব কোড।",
            style = MaterialTheme.typography.bodyMedium,
            color = AppColors.TextSecondary,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("https://github.com/owner/repo", color = AppColors.TextMuted) },
                singleLine = true,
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
            IconButton(onClick = { showTokenDialog = true }, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Filled.VpnKey,
                    contentDescription = if (token.isNullOrBlank()) "Token সেট করুন" else "Token সেট আছে",
                    tint = if (token.isNullOrBlank()) AppColors.TextMuted else AppColors.Success,
                )
            }
        }
        if (!token.isNullOrBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = AppColors.Success, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Token সেট আছে — private repo-ও চলবে", color = AppColors.TextMuted, style = MaterialTheme.typography.bodyMedium)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Mode.entries.forEach { m ->
                FilterChip(
                    selected = mode == m,
                    onClick = { mode = m },
                    label = { Text(m.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AppColors.Primary,
                        selectedLabelColor = Color.White,
                        containerColor = AppColors.SurfaceElevated,
                        labelColor = AppColors.TextSecondary,
                    ),
                )
            }
        }

        Button(
            onClick = { generate() },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
        ) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(progress.ifBlank { "Working…" })
            } else {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    when (mode) {
                        Mode.README -> "Fetch README"
                        Mode.FULL -> "Generate Markdown"
                        Mode.PICK -> "Load file list"
                    },
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        error?.let { Text(it, color = AppColors.Error, style = MaterialTheme.typography.bodyMedium) }
        notice?.let { Text(it, color = AppColors.Success, style = MaterialTheme.typography.bodyMedium) }

        if (mode == Mode.PICK && pickFiles.isNotEmpty() && markdown.isEmpty()) {
            SectionTitle("Files (${selected.size}/${pickFiles.size} selected)")
            OutlinedTextField(
                value = filter,
                onValueChange = { filter = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Filter files…", color = AppColors.TextMuted) },
                singleLine = true,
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
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { selected = pickFiles.map { it.path }.toSet() }) { Text("Select all") }
                OutlinedButton(onClick = { selected = emptySet() }) { Text("Clear") }
            }
            pickFiles.filter { filter.isBlank() || it.path.lowercase().contains(filter.lowercase()) }
                .take(300)
                .forEach { file ->
                    GlassCard(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = file.path in selected,
                                onCheckedChange = { checked ->
                                    selected = if (checked) selected + file.path else selected - file.path
                                },
                            )
                            Column(Modifier.weight(1f)) {
                                Text(file.path, style = MaterialTheme.typography.bodyMedium, color = AppColors.TextPrimary)
                                Text("${file.size} bytes", style = MaterialTheme.typography.bodyMedium, color = AppColors.TextMuted)
                            }
                        }
                    }
                }
            Button(
                onClick = { generatePicked() },
                enabled = !loading && selected.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Secondary),
            ) { Text("Generate Markdown (${selected.size})", style = MaterialTheme.typography.labelLarge) }
        }

        if (markdown.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SectionTitle(resolvedRepo)
                    Text("${markdown.length} chars", color = AppColors.TextMuted, style = MaterialTheme.typography.bodyMedium)
                }
                TextButton(onClick = { showRaw = !showRaw }) { Text(if (showRaw) "Preview" else "Raw") }
                OutlinedButton(onClick = {
                    clipboard.setText(AnnotatedString(markdown))
                    notice = "Markdown clipboard-এ কপি হয়েছে"
                }) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp)); Text("Copy")
                }
            }
            GlassCard(Modifier.fillMaxWidth()) {
                if (showRaw) {
                    Text(
                        markdown.take(30000),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                        color = AppColors.TextSecondary,
                    )
                } else {
                    MarkdownView(markdown.take(60000))
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun MarkdownView(markdown: String) {
    val context = LocalContext.current
    val markwon = remember { Markwon.create(context) }
    AndroidView(
        factory = { ctx ->
            TextView(ctx).apply {
                setTextColor(android.graphics.Color.parseColor("#F4F6FB"))
                textSize = 14f
                setLineSpacing(0f, 1.25f)
            }
        },
        update = { tv -> markwon.setMarkdown(tv, markdown) },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun TokenDialog(current: String, onDismiss: () -> Unit, onSave: (String) -> Unit, onClear: () -> Unit) {
    var value by remember { mutableStateOf(current) }
    var visible by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AppColors.SurfaceElevated,
        title = { Text("GitHub Token", color = AppColors.TextPrimary) },
        text = {
            Column {
                Text(
                    "Private repo আর বেশি rate limit-এর জন্য Personal Access Token দিন। Token ফোনেই encrypted থাকে।",
                    color = AppColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    placeholder = { Text("ghp_…", color = AppColors.TextMuted) },
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (visible) "Hide token" else "Show token",
                                tint = AppColors.TextMuted,
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.Primary,
                        unfocusedBorderColor = AppColors.GlassBorder,
                        focusedTextColor = AppColors.TextPrimary,
                        unfocusedTextColor = AppColors.TextPrimary,
                    ),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(value) }, colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)) {
                Text("Save")
            }
        },
        dismissButton = {
            Row {
                if (current.isNotBlank()) {
                    TextButton(onClick = onClear) { Text("Clear", color = AppColors.Error) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}
