package com.example.hridoys_toolbox.core

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.ui.graphics.vector.ImageVector

data class ToolDef(
    val id: String,
    val name: String,
    val description: String,
    val icon: ImageVector,
    val categories: List<String>,
    val tags: List<String>,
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
    ),
    ToolDef(
        id = "gittomd",
        name = "GitToMD",
        description = "Turn a GitHub repo into one Markdown file",
        icon = Icons.Filled.FolderZip,
        categories = listOf("Developer"),
        tags = listOf("github", "readme", "markdown", "repo", "private"),
    ),
    ToolDef(
        id = "coming_soon",
        name = "More tools",
        description = "Coming soon",
        icon = Icons.Filled.Extension,
        categories = listOf("Developer"),
        tags = emptyList(),
        enabled = false,
    ),
)

fun toolById(id: String): ToolDef? = AllTools.firstOrNull { it.id == id }
