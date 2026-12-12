package com.example.hridoys_toolbox.tools.gittomd

import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.hridoys_toolbox.core.AppColors
import com.example.hridoys_toolbox.core.AppTextField
import com.example.hridoys_toolbox.core.Chip
import com.example.hridoys_toolbox.core.GitHubTokenStore
import com.example.hridoys_toolbox.core.GlassCard
import com.example.hridoys_toolbox.core.GradientButton
import com.example.hridoys_toolbox.core.Prefs
import com.example.hridoys_toolbox.core.SectionTitle
import com.example.hridoys_toolbox.core.SegmentedControl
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

private fun formatSize(bytes: Int): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "${bytes / 1024} KB"
    else -> String.format("%.1f MB", bytes / 1024.0 / 1024.0)
}

// ---------- File tree ----------

private sealed class TreeNode {
    abstract val name: String
    abstract val path: String

    data class Folder(
        override val name: String,
        override val path: String,
        val children: List<TreeNode>,
    ) : TreeNode() {
        val files: List<RepoFile> by lazy {
            children.flatMap { node ->
                when (node) {
                    is Folder -> node.files
                    is File -> listOf(node.file)
                }
            }
        }
    }

    data class File(val file: RepoFile) : TreeNode() {
        override val name: String get() = file.path.substringAfterLast('/')
        override val path: String get() = file.path
    }
}

private fun buildTree(files: List<RepoFile>): List<TreeNode> {
    class Dir(val name: String, val path: String) {
        val dirs = linkedMapOf<String, Dir>()
        val files = mutableListOf<RepoFile>()
    }
    val root = Dir("", "")
    for (file in files.sortedBy { it.path.lowercase() }) {
        val parts = file.path.split("/")
        var dir = root
        for (i in 0 until parts.size - 1) {
            val childPath = if (dir.path.isEmpty()) parts[i] else "${dir.path}/${parts[i]}"
            dir = dir.dirs.getOrPut(parts[i]) { Dir(parts[i], childPath) }
        }
        dir.files.add(file)
    }
    fun convert(dir: Dir): List<TreeNode> {
        val folders = dir.dirs.values.sortedBy { it.name.lowercase() }
            .map { TreeNode.Folder(it.name, it.path, convert(it)) }
        val leafs = dir.files.sortedBy { it.path.lowercase() }.map { TreeNode.File(it) }
        return folders + leafs
    }
    return convert(root)
}

private fun filterTree(nodes: List<TreeNode>, query: String): List<TreeNode> {
    if (query.isBlank()) return nodes
    val q = query.lowercase()
    return nodes.mapNotNull { node ->
        when (node) {
            is TreeNode.File -> if (node.path.lowercase().contains(q)) node else null
            is TreeNode.Folder -> {
                val kids = filterTree(node.children, query)
                if (kids.isNotEmpty() || node.path.lowercase().contains(q)) {
                    TreeNode.Folder(node.name, node.path, if (kids.isEmpty()) node.children else kids)
                } else null
            }
        }
    }
}

private data class TreeRow(val node: TreeNode, val depth: Int)

private fun flattenTree(nodes: List<TreeNode>, expanded: Set<String>, forceExpand: Boolean, depth: Int = 0): List<TreeRow> {
    val rows = mutableListOf<TreeRow>()
    for (node in nodes) {
        rows.add(TreeRow(node, depth))
        if (node is TreeNode.Folder && (forceExpand || node.path in expanded)) {
            rows.addAll(flattenTree(node.children, expanded, forceExpand, depth + 1))
        }
    }
    return rows
}

private fun fileIconColor(path: String): Color = when (path.substringAfterLast('.', "").lowercase()) {
    "kt", "kts" -> Color(0xFFB388FF)
    "dart" -> Color(0xFF38E1FF)
    "md" -> Color(0xFF4ADE80)
    "json", "yml", "yaml", "toml", "xml" -> Color(0xFFFFD166)
    "html", "css" -> Color(0xFFFF7AC6)
    "py" -> Color(0xFF7C8CFF)
    else -> Color(0xFF8B93A9)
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
    var expanded by remember { mutableStateOf<Set<String>>(emptySet()) }

    val tree = remember(pickFiles) { buildTree(pickFiles) }
    val visibleTree = remember(tree, filter) { filterTree(tree, filter) }
    val rows = remember(visibleTree, expanded, filter) {
        flattenTree(visibleTree, expanded, forceExpand = filter.isNotBlank())
    }
    val picking = mode == Mode.PICK && pickFiles.isNotEmpty() && markdown.isEmpty()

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
                        expanded = buildTree(pickFiles)
                            .filterIsInstance<TreeNode.Folder>()
                            .map { it.path }
                            .toSet()
                        filter = ""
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
        Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!picking) {
            Text(
                "Repo URL দিয়ে পুরো রিপো Markdown-এ প্যাক করুন — AI-কে দেওয়ার জন্য এক ফাইলে সব কোড।",
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.TextSecondary,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            AppTextField(
                value = url,
                onChange = { url = it },
                placeholder = "https://github.com/owner/repo",
                modifier = Modifier.weight(1f),
                singleLine = true,
            )
            Box(
                Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, AppColors.GlassBorder, RoundedCornerShape(14.dp))
                    .clickable { showTokenDialog = true },
                contentAlignment = Alignment.Center,
            ) {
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

        SegmentedControl(
            options = Mode.entries.map { it.label },
            selectedIndex = mode.ordinal,
            onSelect = { mode = Mode.entries[it] },
        )

        GradientButton(
            text = when {
                loading -> progress.ifBlank { "Working…" }
                mode == Mode.README -> "Fetch README"
                mode == Mode.FULL -> "Generate Markdown"
                else -> "Load file tree"
            },
            onClick = { generate() },
            enabled = !loading,
            loading = loading,
            icon = Icons.Filled.Download,
        )

        error?.let { Text(it, color = AppColors.Error, style = MaterialTheme.typography.bodyMedium) }
        notice?.let { Text(it, color = AppColors.Success, style = MaterialTheme.typography.bodyMedium) }

        if (picking) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Files", Modifier.weight(1f))
                Chip("${selected.size}/${pickFiles.size} selected")
            }
            AppTextField(
                value = filter,
                onChange = { filter = it },
                placeholder = "Search files…",
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = AppColors.TextMuted) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { selected = pickFiles.map { it.path }.toSet() }) { Text("Select all") }
                OutlinedButton(onClick = { selected = emptySet() }) { Text("Clear") }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = {
                    expanded = if (expanded.isEmpty()) {
                        // Expand every folder in the tree
                        fun allFolders(nodes: List<TreeNode>): List<String> = nodes.flatMap { n ->
                            if (n is TreeNode.Folder) listOf(n.path) + allFolders(n.children) else emptyList()
                        }
                        allFolders(tree).toSet()
                    } else emptySet()
                }) { Text(if (expanded.isEmpty()) "Expand all" else "Collapse all") }
            }

            GlassCard(
                Modifier.fillMaxWidth().weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp, horizontal = 4.dp),
            ) {
                if (rows.isEmpty()) {
                    Text(
                        "কোনো ফাইল মিললো না",
                        color = AppColors.TextMuted,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(16.dp),
                    )
                } else {
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(rows, key = { it.node.path }) { row ->
                            TreeRowItem(
                                row = row,
                                selected = selected,
                                isExpanded = filter.isNotBlank() || row.node.path in expanded,
                                onToggleExpand = { path ->
                                    expanded = if (path in expanded) expanded - path else expanded + path
                                },
                                onToggleFile = { path, checked ->
                                    selected = if (checked) selected + path else selected - path
                                },
                                onToggleFolder = { folder, checked ->
                                    val paths = folder.files.map { it.path }.toSet()
                                    selected = if (checked) selected + paths else selected - paths
                                },
                            )
                        }
                    }
                }
            }

            GradientButton(
                text = if (loading) progress.ifBlank { "Working…" } else "Generate Markdown (${selected.size} files)",
                onClick = { generatePicked() },
                enabled = !loading && selected.isNotEmpty(),
                loading = loading,
                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color(0xFF9D6BFF), Color(0xFFFF7AC6))
                ),
            )
        }

        if (markdown.isNotEmpty()) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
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
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun TreeRowItem(
    row: TreeRow,
    selected: Set<String>,
    isExpanded: Boolean,
    onToggleExpand: (String) -> Unit,
    onToggleFile: (String, Boolean) -> Unit,
    onToggleFolder: (TreeNode.Folder, Boolean) -> Unit,
) {
    val indent = (row.depth * 20).dp
    when (val node = row.node) {
        is TreeNode.Folder -> {
            val folderPaths = remember(node) { node.files.map { it.path } }
            val selectedCount = folderPaths.count { it in selected }
            val state = when {
                selectedCount == 0 -> ToggleableState.Off
                selectedCount == folderPaths.size -> ToggleableState.On
                else -> ToggleableState.Indeterminate
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onToggleExpand(node.path) }
                    .padding(start = indent, end = 8.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (isExpanded) Icons.Filled.ExpandMore else Icons.Filled.ChevronRight,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = AppColors.TextMuted,
                    modifier = Modifier.size(22.dp),
                )
                Icon(
                    if (isExpanded) Icons.Filled.FolderOpen else Icons.Filled.Folder,
                    contentDescription = null,
                    tint = Color(0xFFFFC46B),
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        node.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.TextPrimary,
                        maxLines = 1,
                    )
                    Text(
                        "${folderPaths.size} files",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.TextMuted,
                    )
                }
                TriStateCheckbox(
                    state = state,
                    onClick = { onToggleFolder(node, state != ToggleableState.On) },
                    colors = CheckboxDefaults.colors(
                        checkedColor = AppColors.Primary,
                        uncheckedColor = AppColors.TextMuted,
                        checkmarkColor = Color.White,
                    ),
                )
            }
        }
        is TreeNode.File -> {
            val checked = node.path in selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (checked) Color.White.copy(alpha = 0.04f) else Color.Transparent)
                    .clickable { onToggleFile(node.path, !checked) }
                    .padding(start = indent + 22.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.InsertDriveFile,
                    contentDescription = null,
                    tint = fileIconColor(node.path),
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    node.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (checked) AppColors.TextPrimary else AppColors.TextSecondary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                )
                Text(
                    formatSize(node.file.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.TextMuted,
                )
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onToggleFile(node.path, it) },
                    colors = CheckboxDefaults.colors(
                        checkedColor = AppColors.Primary,
                        uncheckedColor = AppColors.TextMuted,
                        checkmarkColor = Color.White,
                    ),
                )
            }
        }
    }
}

@Composable
private fun MarkdownView(markdown: String) {
    val context = LocalContext.current
    val markwon = remember { Markwon.create(context) }
    AndroidView(
        factory = { ctx ->
            TextView(ctx).apply {
                setTextColor(android.graphics.Color.parseColor("#F7F8FF"))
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
        containerColor = Color(0xFF12182B),
        title = { Text("GitHub Token", color = AppColors.TextPrimary) },
        text = {
            Column {
                Text(
                    "Private repo আর বেশি rate limit-এর জন্য Personal Access Token দিন। Token ফোনেই encrypted থাকে।",
                    color = AppColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(14.dp))
                AppTextField(
                    value = value,
                    onChange = { value = it },
                    placeholder = "ghp_…",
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
