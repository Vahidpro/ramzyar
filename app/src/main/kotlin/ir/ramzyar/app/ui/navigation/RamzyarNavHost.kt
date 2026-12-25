package ir.ramzyar.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import ir.ramzyar.app.ui.home.HomeScreen
import ir.ramzyar.app.ui.rules.RulesScreen
import ir.ramzyar.app.ui.settings.SettingsScreen

object RamzyarRoutes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val RULES = "rules"
}

@Composable
fun RamzyarNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val directionSign = if (isRtl) -1 else 1
    val transitionDuration = 260

    NavHost(
        navController = navController,
        startDestination = RamzyarRoutes.HOME,
        modifier = modifier,
        enterTransition = {
            slideInHorizontally(
                initialOffsetX = { fullWidth -> directionSign * (fullWidth / 6) },
                animationSpec = tween(transitionDuration)
            ) + fadeIn(animationSpec = tween(transitionDuration))
        },
        exitTransition = {
            slideOutHorizontally(
                targetOffsetX = { fullWidth -> -directionSign * (fullWidth / 10) },
                animationSpec = tween(transitionDuration)
            ) + fadeOut(animationSpec = tween(transitionDuration))
        },
        popEnterTransition = {
            slideInHorizontally(
                initialOffsetX = { fullWidth -> -directionSign * (fullWidth / 10) },
                animationSpec = tween(transitionDuration)
            ) + fadeIn(animationSpec = tween(transitionDuration))
        },
        popExitTransition = {
            slideOutHorizontally(
                targetOffsetX = { fullWidth -> directionSign * (fullWidth / 6) },
                animationSpec = tween(transitionDuration)
            ) + fadeOut(animationSpec = tween(transitionDuration))
        }
    ) {
        composable(route = RamzyarRoutes.HOME) {
            HomeScreen(
                onOpenSettings = {
                    navController.navigate(RamzyarRoutes.SETTINGS) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(route = RamzyarRoutes.SETTINGS) {
            SettingsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onOpenRules = {
                    navController.navigate(RamzyarRoutes.RULES) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(route = RamzyarRoutes.RULES) {
            RulesScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
