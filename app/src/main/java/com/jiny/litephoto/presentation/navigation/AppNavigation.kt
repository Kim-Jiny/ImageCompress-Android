package com.jiny.litephoto.presentation.navigation

import android.app.Activity
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jiny.litephoto.R
import com.jiny.litephoto.presentation.compress.CompressScreen
import com.jiny.litephoto.presentation.convert.FormatConvertScreen
import com.jiny.litephoto.presentation.settings.SettingsScreen

sealed class Screen(val route: String, val titleResId: Int, val icon: ImageVector) {
    data object Compress : Screen("compress", R.string.compress, Icons.Default.Compress)
    data object FormatConvert : Screen("format_convert", R.string.format_convert, Icons.Default.SwapHoriz)
    data object Settings : Screen("settings", R.string.setting, Icons.Default.Settings)
}

val bottomNavItems = listOf(Screen.Compress, Screen.FormatConvert, Screen.Settings)

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val context = LocalContext.current
    var lastBackPress by remember { mutableLongStateOf(0L) }
    val onCompressTab = currentDestination?.route == Screen.Compress.route

    // Back from another tab returns to Compress; on Compress it takes two presses to leave.
    BackHandler {
        if (!onCompressTab) {
            navController.navigate(Screen.Compress.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            val now = SystemClock.elapsedRealtime()
            if (now - lastBackPress < 2000L) {
                (context as? Activity)?.finish()
            } else {
                lastBackPress = now
                Toast.makeText(context, context.getString(R.string.press_back_again), Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                bottomNavItems.forEach { screen ->
                    val selected = currentDestination?.hierarchy?.any {
                        it.route == screen.route
                    } == true
                    NavigationBarItem(
                        icon = { Icon(screen.icon, contentDescription = null) },
                        label = { Text(stringResource(screen.titleResId)) },
                        selected = selected,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Compress.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Compress.route) { CompressScreen() }
            composable(Screen.FormatConvert.route) { FormatConvertScreen() }
            composable(Screen.Settings.route) { SettingsScreen() }
        }
    }
}
