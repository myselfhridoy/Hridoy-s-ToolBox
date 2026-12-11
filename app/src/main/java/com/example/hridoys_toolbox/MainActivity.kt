package com.example.hridoys_toolbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.hridoys_toolbox.core.AppColors
import com.example.hridoys_toolbox.core.ToolboxTheme
import com.example.hridoys_toolbox.core.UsageStore
import com.example.hridoys_toolbox.core.toolById
import com.example.hridoys_toolbox.screens.FavoritesScreen
import com.example.hridoys_toolbox.screens.HomeScreen
import com.example.hridoys_toolbox.screens.LibraryScreen
import com.example.hridoys_toolbox.screens.RecentScreen
import com.example.hridoys_toolbox.tools.gittomd.GittomdScreen
import com.example.hridoys_toolbox.tools.htmlparser.HtmlParserScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ToolboxTheme {
                ToolboxApp()
            }
        }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val Tabs = listOf(
    Tab("home", "Home", Icons.Filled.Home),
    Tab("library", "Library", Icons.Filled.Apps),
    Tab("favorites", "Favorites", Icons.Filled.Star),
    Tab("recent", "Recent", Icons.Filled.History),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolboxApp() {
    val context = LocalContext.current
    val usage = remember { UsageStore(context) }
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: "home"
    val isTool = route.startsWith("tool/")
    val tool = if (isTool) toolById(route.removePrefix("tool/")) else null

    Scaffold(
        containerColor = AppColors.Bg,
        topBar = {
            if (isTool && tool != null) {
                TopAppBar(
                    title = { Text(tool.name, color = AppColors.TextPrimary) },
                    navigationIcon = {
                        IconButton(onClick = { nav.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AppColors.TextPrimary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Bg),
                )
            }
        },
        bottomBar = {
            if (!isTool) {
                NavigationBar(containerColor = AppColors.NavBg) {
                    Tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = AppColors.Primary,
                                selectedTextColor = AppColors.Primary,
                                unselectedIconColor = AppColors.TextMuted,
                                unselectedTextColor = AppColors.TextMuted,
                                indicatorColor = AppColors.SurfaceElevated,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.padding(padding).background(AppColors.Bg),
        ) {
            val openTool: (com.example.hridoys_toolbox.core.ToolDef) -> Unit = { t ->
                usage.recordUsage(t.id)
                nav.navigate("tool/${t.id}")
            }
            composable("home") { HomeScreen(usage, openTool) }
            composable("library") { LibraryScreen(usage, openTool) }
            composable("favorites") { FavoritesScreen(usage, openTool) }
            composable("recent") { RecentScreen(usage, openTool) }
            composable("tool/html_parser") { HtmlParserScreen() }
            composable("tool/gittomd") { GittomdScreen() }
        }
    }
}
