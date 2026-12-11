package com.example.hridoys_toolbox.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.hridoys_toolbox.core.AllTools
import com.example.hridoys_toolbox.core.AppColors
import com.example.hridoys_toolbox.core.EmptyState
import com.example.hridoys_toolbox.core.GlassCard
import com.example.hridoys_toolbox.core.SectionTitle
import com.example.hridoys_toolbox.core.ToolDef
import com.example.hridoys_toolbox.core.UsageStore
import com.example.hridoys_toolbox.core.toolById

@Composable
fun ToolCard(tool: ToolDef, usage: UsageStore, onOpen: (ToolDef) -> Unit, modifier: Modifier = Modifier) {
    val favorites by usage.favorites.collectAsState()
    val isFav = favorites.contains(tool.id)
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(18.dp),
        onClick = if (tool.enabled) ({ onOpen(tool) }) else null,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(AppColors.Primary, AppColors.Secondary))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(tool.icon, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(tool.name, style = MaterialTheme.typography.titleMedium, color = AppColors.TextPrimary)
                Spacer(Modifier.height(2.dp))
                Text(tool.description, style = MaterialTheme.typography.bodyMedium, color = AppColors.TextSecondary)
            }
            if (tool.enabled) {
                IconButton(onClick = { usage.toggleFavorite(tool.id) }, modifier = Modifier.size(48.dp)) {
                    Icon(
                        if (isFav) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = if (isFav) "Remove from favorites" else "Add to favorites",
                        tint = if (isFav) AppColors.Star else AppColors.TextMuted,
                    )
                }
            }
        }
    }
}

private fun matches(tool: ToolDef, query: String): Boolean {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return true
    return tool.name.lowercase().contains(q) ||
        tool.description.lowercase().contains(q) ||
        tool.tags.any { it.contains(q) } ||
        tool.categories.any { it.lowercase().contains(q) }
}

@Composable
fun SearchField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder, color = AppColors.TextMuted) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = AppColors.TextMuted) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onChange("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = "Clear search", tint = AppColors.TextMuted)
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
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
fun HomeScreen(usage: UsageStore, onOpen: (ToolDef) -> Unit) {
    var query by remember { mutableStateOf("") }
    val recents by usage.recents.collectAsState()
    val recentTools = recents.mapNotNull { toolById(it) }.filter { it.enabled }
    val tools = AllTools.filter { matches(it, query) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Hridoy's ToolBox", style = MaterialTheme.typography.headlineMedium, color = AppColors.TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                "${AllTools.count { it.enabled }} tools · tap one to start",
                style = MaterialTheme.typography.bodyMedium,
                color = AppColors.TextMuted,
            )
            Spacer(Modifier.height(18.dp))
            SearchField(query, { query = it }, "Search tools, tags, categories…")
        }
        if (query.isBlank() && recentTools.isNotEmpty()) {
            item { SectionTitle("Recently used") }
            items(recentTools, key = { "recent-${it.id}" }) { ToolCard(it, usage, onOpen) }
            item { SectionTitle("All tools") }
        }
        if (tools.isEmpty()) {
            item { EmptyState(Icons.Filled.SearchOff, "No tools found", "Try a different search word") }
        } else {
            items(tools, key = { it.id }) { ToolCard(it, usage, onOpen) }
        }
    }
}

@Composable
fun LibraryScreen(usage: UsageStore, onOpen: (ToolDef) -> Unit) {
    val grouped = AllTools.groupBy { it.categories.firstOrNull() ?: "Uncategorized" }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Library", style = MaterialTheme.typography.headlineMedium, color = AppColors.TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text("All tools, grouped by category", style = MaterialTheme.typography.bodyMedium, color = AppColors.TextMuted)
        }
        grouped.forEach { (category, tools) ->
            item(key = "cat-$category") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle(category)
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier.clip(CircleShape).background(AppColors.SurfaceElevated).padding(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text("${tools.size}", color = AppColors.TextSecondary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            items(tools, key = { "lib-${it.id}" }) { ToolCard(it, usage, onOpen) }
        }
    }
}

@Composable
fun FavoritesScreen(usage: UsageStore, onOpen: (ToolDef) -> Unit) {
    val favorites by usage.favorites.collectAsState()
    val tools = favorites.mapNotNull { toolById(it) }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("Favorites", style = MaterialTheme.typography.headlineMedium, color = AppColors.TextPrimary)
        Spacer(Modifier.height(16.dp))
        if (tools.isEmpty()) {
            EmptyState(Icons.Filled.StarBorder, "No favorites yet", "Tap the star on any tool to pin it here")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                items(tools, key = { "fav-${it.id}" }) { ToolCard(it, usage, onOpen) }
            }
        }
    }
}

@Composable
fun RecentScreen(usage: UsageStore, onOpen: (ToolDef) -> Unit) {
    val recents by usage.recents.collectAsState()
    val tools = recents.mapNotNull { toolById(it) }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Recent", style = MaterialTheme.typography.headlineMedium, color = AppColors.TextPrimary, modifier = Modifier.weight(1f))
            if (tools.isNotEmpty()) {
                TextButton(onClick = { usage.clearRecents() }) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear", fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        if (tools.isEmpty()) {
            EmptyState(Icons.Filled.History, "No recent tools", "Open a tool and it will show up here")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                items(tools, key = { "rec-${it.id}" }) { ToolCard(it, usage, onOpen) }
            }
        }
    }
}
