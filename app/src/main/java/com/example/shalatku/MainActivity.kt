package com.example.shalatku

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.shalatku.navigation.Home
import com.example.shalatku.navigation.Log
import com.example.shalatku.navigation.PrayerDetail
import com.example.shalatku.navigation.Tasbih
import com.example.shalatku.navigation.Tracker
import com.example.shalatku.ui.theme.ShalatKuTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShalatKuTheme {
                ShalatkuApp()
            }
        }
    }
}

fun NavController.navigateToTopLevel(destination: Any) {
    navigate(destination) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun ShalatkuApp() {
    val context = LocalContext.current
    val db = DatabaseProvider.getDatabase(context)
    val viewModel: SalatKuViewModel = viewModel(
        factory = SalatKuViewModel.provideFactory(
            dao = db.prayerLogDao(),
            tasbihDao = db.tasbihHistoryDao(),
            settingsRepository = SalatKuSettingsRepository(context),
            locationProvider = LocationProvider(context)
        )
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val showBottomBar = destination?.hasRoute<PrayerDetail>() != true

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = destination?.hasRoute<Home>() == true,
                        onClick = { navController.navigateToTopLevel(Home) },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("Home") }
                    )
                    NavigationBarItem(
                        selected = destination?.hasRoute<Tracker>() == true,
                        onClick = { navController.navigateToTopLevel(Tracker) },
                        icon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                        label = { Text("Tracker") }
                    )
                    NavigationBarItem(
                        selected = destination?.hasRoute<Tasbih>() == true,
                        onClick = { navController.navigateToTopLevel(Tasbih) },
                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                        label = { Text("Tasbih") }
                    )
                    NavigationBarItem(
                        selected = destination?.hasRoute<Log>() == true,
                        onClick = { navController.navigateToTopLevel(Log) },
                        icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                        label = { Text("Log") }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Home,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable<Home> {
                HomeScreen(
                    prayers = uiState.prayers,
                    selectedDay = uiState.selectedDay,
                    onSelectDay = viewModel::selectDay,
                    isLoading = uiState.isLoading,
                    errorMessage = uiState.errorMessage,
                    reminder = uiState.reminder,
                    qiblaDirection = uiState.qiblaDirection,
                    onLoad = { viewModel.loadPrayers() },
                    onLoadWithError = { viewModel.loadPrayers(shouldFail = true) },
                    onCancel = viewModel::cancelLoading
                )
            }
            composable<Tracker> {
                TrackerScreen(
                    prayers = uiState.prayers,
                    donePrayers = uiState.donePrayers,
                    onToggle = viewModel::togglePrayer,
                    onClear = viewModel::clearPrayers,
                    onPrayerClick = { prayerName ->
                        navController.navigate(PrayerDetail(prayerName))
                    }
                )
            }
            composable<Tasbih> {
                TasbihScreen(
                    count = uiState.tasbihCount,
                    rounds = uiState.completedRounds,
                    target = uiState.roundSize,
                    onIncrement = viewModel::incrementTasbih,
                    onReset = viewModel::resetTasbih,
                    onSetTarget = viewModel::setRoundSize
                )
            }
            composable<Log> {
                LogScreen(
                    history = uiState.tasbihHistory
                )
            }
            composable<PrayerDetail> { backStackEntry ->
                val detail: PrayerDetail = backStackEntry.toRoute()
                val prayer = uiState.prayers.find { it.name == detail.name }
                PrayerDetailScreen(
                    prayer = prayer,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
