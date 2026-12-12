package com.example.hridoys_toolbox.core

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class ToolDef(
    val id: String,
    val name: String,
    val description: String,
    val icon: ImageVector,
    val categories: List<String>,
    val tags: List<String>,
    val gradient: Brush,
    val glow: Color,
    val enabled: Boolean = true,
)

val AllTools: List<ToolDef> = listOf(
    ToolDef(
        id = "html_parser",
        name = "HTML Parser",
        description = "Parse HTML, query selectors, extract links & clean markup",
        icon = Icons.Filled.Code,
        categories = listOf("Developer"),
        tags = listOf("html", "parser", "css", "scrape", "ai", "selector", "script"),
        gradient = Brush.linearGradient(listOf(Color(0xFF22D3EE), Color(0xFF5B7CFF))),
        glow = Color(0xFF22D3EE),
    ),
    ToolDef(
        id = "gittomd",
        name = "GitToMD",
        description = "Turn a GitHub repo into one Markdown file",
        icon = Icons.Filled.FolderZip,
        categories = listOf("Developer"),
        tags = listOf("github", "readme", "markdown", "repo", "private"),
        gradient = Brush.linearGradient(listOf(Color(0xFF9D6BFF), Color(0xFFFF7AC6))),
        glow = Color(0xFF9D6BFF),
    ),
    ToolDef(
        id = "coming_soon",
        name = "More tools",
        description = "New tools are on the way",
        icon = Icons.Filled.Extension,
        categories = listOf("Developer"),
        tags = emptyList(),
        gradient = Brush.linearGradient(listOf(Color(0xFF3A4358), Color(0xFF232B3D))),
        glow = Color(0xFF3A4358),
        enabled = false,
    ),
)

fun toolById(id: String): ToolDef? = AllTools.firstOrNull { it.id == id }
