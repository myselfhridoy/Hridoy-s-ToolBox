package com.example.hridoys_toolbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.hridoys_toolbox.core.AppBackground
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

@Composable
fun ToolboxApp() {
    val context = LocalContext.current
    val usage = remember { UsageStore(context) }
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: "home"
    val isTool = route.startsWith("tool/")
    val tool = if (isTool) toolById(route.removePrefix("tool/")) else null

    AppBackground {
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                if (isTool && tool != null) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(1.dp, AppColors.GlassBorder, RoundedCornerShape(14.dp))
                                .clickable { nav.popBackStack() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AppColors.TextPrimary)
                        }
                        Spacer(Modifier.size(14.dp))
                        Box(
                            Modifier
                                .size(44.dp)
                                .shadow(14.dp, RoundedCornerShape(14.dp), ambientColor = tool.glow, spotColor = tool.glow)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tool.gradient),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(tool.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.size(14.dp))
                        Column {
                            Text(tool.name, style = MaterialTheme.typography.titleLarge, color = AppColors.TextPrimary)
                            Text(tool.description, style = MaterialTheme.typography.bodyMedium, color = AppColors.TextMuted, maxLines = 1)
                        }
                    }
                }
                NavHost(
                    navController = nav,
                    startDestination = "home",
                    modifier = Modifier.fillMaxSize(),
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

            if (!isTool) {
                FloatingNavBar(
                    route = route,
                    onSelect = { tab ->
                        nav.navigate(tab.route) {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}

@Composable
private fun FloatingNavBar(route: String, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .fillMaxWidth()
            .shadow(24.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .background(Color(0xFF0D1220).copy(alpha = 0.92f))
            .border(1.dp, AppColors.GlassBorder, shape)
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tabs.forEach { tab ->
            val selected = route == tab.route
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (selected) AppColors.BrandGradient else androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
                    .clickable { onSelect(tab) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    tab.icon,
                    contentDescription = tab.label,
                    tint = if (selected) Color.White else AppColors.TextMuted,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    tab.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) Color.White else AppColors.TextMuted,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                )
            }
        }
    }
}
