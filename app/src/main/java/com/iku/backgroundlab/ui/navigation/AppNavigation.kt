package com.iku.backgroundlab.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.iku.backgroundlab.ui.screens.BatteryScreen
import com.iku.backgroundlab.ui.screens.DozeScreen
import com.iku.backgroundlab.ui.screens.HeavyScreen
import com.iku.backgroundlab.ui.screens.HomeScreen
import com.iku.backgroundlab.ui.screens.LogsScreen
import com.iku.backgroundlab.ui.screens.PlayerScreen
import com.iku.backgroundlab.ui.screens.SchedulerScreen

// Her ekranın adresi (route). Yeni ekran eklersek buraya bir satır ekliyoruz.
object Routes {
    const val HOME = "home"
    const val SCHEDULER = "scheduler"
    const val PLAYER = "player"
    const val BATTERY = "battery"
    const val DOZE = "doze"
    const val LOGS = "logs"
    const val HEAVY = "heavy"
}

// Geçiş animasyonunun süresi (milisaniye)
private const val ANIM_MS = 300

@Composable
fun AppNavigation(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    // Alt ekranlardaki "Geri" butonu bir önceki ekrana döner
    val goBack: () -> Unit = { navController.navigateUp() }

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        modifier = modifier,
        // Ekran geçiş animasyonu: yeni ekran sağdan gelir, geri basınca sağa kayıp gider
        enterTransition = { slideIntoContainer(SlideDirection.Left, tween(ANIM_MS)) },
        exitTransition = { slideOutOfContainer(SlideDirection.Left, tween(ANIM_MS)) },
        popEnterTransition = { slideIntoContainer(SlideDirection.Right, tween(ANIM_MS)) },
        popExitTransition = { slideOutOfContainer(SlideDirection.Right, tween(ANIM_MS)) }
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onNavigate = { route ->
                    // launchSingleTop: butona iki kez basınca aynı ekran iki kez açılmasın
                    navController.navigate(route) { launchSingleTop = true }
                }
            )
        }

        // Alt ekranlar
        composable(Routes.SCHEDULER) { SchedulerScreen(onBack = goBack) }
        composable(Routes.PLAYER) { PlayerScreen(onBack = goBack) }
        composable(Routes.LOGS) { LogsScreen(onBack = goBack) }
        composable(Routes.HEAVY) { HeavyScreen(onBack = goBack) }
        composable(Routes.BATTERY) { BatteryScreen(onBack = goBack) }
        composable(Routes.DOZE) { DozeScreen(onBack = goBack) }
    }
}
