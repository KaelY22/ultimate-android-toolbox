package com.kaely22.toolbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kaely22.toolbox.core.ShizukuState
import com.kaely22.toolbox.core.ToolboxTheme
import com.kaely22.toolbox.ui.AppDetailScreen
import com.kaely22.toolbox.ui.AppPermissionsScreen
import com.kaely22.toolbox.ui.AppsScreen
import com.kaely22.toolbox.ui.HomeScreen
import com.kaely22.toolbox.ui.PermissionsScreen
import com.kaely22.toolbox.ui.SettingsScreen
import com.kaely22.toolbox.ui.SystemActionsScreen
import com.kaely22.toolbox.ui.TerminalScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ShizukuState.init()
        setContent {
            ToolboxTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "home") {
        composable("home") {
            HomeScreen(
                onOpenModule = { route -> nav.navigate(route) },
                onOpenSettings = { nav.navigate("settings") }
            )
        }
        composable("settings") {
            SettingsScreen(
                onBack = { nav.popBackStack() },
                onOpenPermissions = { nav.navigate("permissions") }
            )
        }
        composable("permissions") {
            PermissionsScreen(
                onBack = { nav.popBackStack() },
                onOpenApp = { pkg -> nav.navigate("perm/$pkg") }
            )
        }
        composable(
            "perm/{pkg}",
            arguments = listOf(navArgument("pkg") { type = NavType.StringType })
        ) { backStack ->
            val pkg = backStack.arguments?.getString("pkg") ?: ""
            AppPermissionsScreen(packageName = pkg, onBack = { nav.popBackStack() })
        }
        composable("apps") {
            AppsScreen(
                onBack = { nav.popBackStack() },
                onOpenDetail = { pkg -> nav.navigate("app/$pkg") }
            )
        }
        composable(
            "app/{pkg}",
            arguments = listOf(navArgument("pkg") { type = NavType.StringType })
        ) { backStack ->
            val pkg = backStack.arguments?.getString("pkg") ?: ""
            AppDetailScreen(
                packageName = pkg,
                onBack = { nav.popBackStack() },
                onOpenPermissions = { nav.navigate("perm/$pkg") }
            )
        }
        composable("sys_actions") {
            SystemActionsScreen(onBack = { nav.popBackStack() })
        }
        composable("terminal") {
            TerminalScreen(onBack = { nav.popBackStack() })
        }
    }
}
