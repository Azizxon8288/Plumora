package uz.tayanch.candy.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import uz.tayanch.candy.ui.game.GameRoute
import uz.tayanch.candy.ui.map.MapRoute
import uz.tayanch.candy.ui.settings.SettingsRoute
import uz.tayanch.candy.ui.splash.SplashScreen

/** Type-safe destinations; kotlinx.serialization generates their route keys. */
sealed interface Destination {
    @Serializable
    data object Splash : Destination

    /** [openLevel]: a level whose start dialog opens on arrival ("next level" after a win). */
    @Serializable
    data class Map(val openLevel: Int? = null) : Destination

    @Serializable
    data class Game(val levelNumber: Int) : Destination

    @Serializable
    data object Settings : Destination
}

/**
 * Splash → Map; Map → Game or Settings; back returns to Map. "Next level" replaces the game
 * and the map below it with a map that opens the next level. The splash removes itself
 * from the back stack, so back on the map leaves the app instead of showing it again.
 */
@Composable
fun PlumoraNavHost() {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = Destination.Splash,
    ) {
        composable<Destination.Splash> {
            SplashScreen(
                onFinished = {
                    navController.navigate(Destination.Map()) {
                        popUpTo<Destination.Splash> { inclusive = true }
                    }
                },
            )
        }
        composable<Destination.Map> { entry ->
            MapRoute(
                openLevel = entry.toRoute<Destination.Map>().openLevel,
                onPlay = { levelNumber ->
                    // Ignores repeated taps while a transition is running.
                    if (entry.lifecycle.currentState == Lifecycle.State.RESUMED) {
                        navController.navigate(Destination.Game(levelNumber))
                    }
                },
                onOpenSettings = dropUnlessResumed { navController.navigate(Destination.Settings) },
            )
        }
        composable<Destination.Game> { entry ->
            val game = entry.toRoute<Destination.Game>()
            GameRoute(
                levelNumber = game.levelNumber,
                onExit = dropUnlessResumed { navController.navigateUp() },
                onNextLevel = { next ->
                    if (entry.lifecycle.currentState == Lifecycle.State.RESUMED) {
                        // A fresh map that scrolls to the next level and opens its start dialog.
                        navController.navigate(Destination.Map(openLevel = next)) {
                            popUpTo<Destination.Map> { inclusive = true }
                        }
                    }
                },
            )
        }
        composable<Destination.Settings> {
            SettingsRoute(
                onBack = dropUnlessResumed { navController.navigateUp() },
            )
        }
    }
}
