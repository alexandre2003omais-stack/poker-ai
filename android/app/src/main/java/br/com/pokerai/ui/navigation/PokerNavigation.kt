package br.com.pokerai.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import br.com.pokerai.R
import br.com.pokerai.capture.PokerCaptureReadout
import br.com.pokerai.domain.model.AnalysisRecord
import br.com.pokerai.ui.screens.ConnectionState
import br.com.pokerai.ui.screens.DashboardScreen
import br.com.pokerai.ui.screens.HistoryScreen
import br.com.pokerai.ui.screens.PokerAnalysisScreen
import br.com.pokerai.ui.screens.PokerSimulatorScreen
import br.com.pokerai.ui.screens.SettingsScreen
import br.com.pokerai.ui.screens.TrainingScreen

private data class NavigationItem(
    val route: String,
    val labelRes: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)

private val navigationItems = listOf(
    NavigationItem("painel", R.string.nav_dashboard, Icons.Default.Home),
    NavigationItem("treino", R.string.nav_training, Icons.Default.School),
    NavigationItem("analise", R.string.nav_analysis, Icons.Default.Calculate),
    NavigationItem("historico", R.string.nav_history, Icons.Default.History),
    NavigationItem("ajustes", R.string.nav_settings, Icons.Default.Settings),
)

@Composable
fun PokerNavigation(
    records: List<AnalysisRecord>,
    captureActive: Boolean = false,
    onStartCapture: () -> Unit = {},
    onStopCapture: () -> Unit = {},
    liveReadout: PokerCaptureReadout = PokerCaptureReadout(),
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                navigationItems.forEach { item ->
                    NavigationBarItem(
                        selected = currentRoute == item.route,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = stringResource(item.labelRes)) },
                        label = { Text(stringResource(item.labelRes)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "painel",
            modifier = Modifier.padding(innerPadding),
        ) {
            composable("painel") {
                DashboardScreen(
                    connectionState = ConnectionState.NOT_CONFIGURED,
                    captureActive = captureActive,
                    onStartCapture = onStartCapture,
                    onStopCapture = onStopCapture,
                    liveReadout = liveReadout,
                    onOpenAnalysis = { navController.navigate("analise") },
                )
            }
            composable("historico") { HistoryScreen(records = records) }
            composable("analise") { PokerAnalysisScreen(captureReadout = liveReadout) }
            composable("simulador") { PokerSimulatorScreen() }
            composable("treino") { TrainingScreen() }
            composable("ajustes") { SettingsScreen() }
        }
    }
}
