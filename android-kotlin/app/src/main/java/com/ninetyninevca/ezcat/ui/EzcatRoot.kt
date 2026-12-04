package com.ninetyninevca.ezcat.ui

import androidx.compose.runtime.Composable
import com.ninetyninevca.ezcat.state.AppViewModel
import com.ninetyninevca.ezcat.ui.app.AppShell
import com.ninetyninevca.ezcat.ui.nav.AnimatedRouteHost
import com.ninetyninevca.ezcat.ui.nav.Route
import com.ninetyninevca.ezcat.ui.nav.rememberNavigator
import com.ninetyninevca.ezcat.ui.onboarding.CollegesScreen
import com.ninetyninevca.ezcat.ui.onboarding.GoalsScreen
import com.ninetyninevca.ezcat.ui.onboarding.LevelScreen
import com.ninetyninevca.ezcat.ui.onboarding.ProfileScreen
import com.ninetyninevca.ezcat.ui.onboarding.ReadyScreen
import com.ninetyninevca.ezcat.ui.onboarding.WelcomeScreen

@Composable
fun EzcatRoot(vm: AppViewModel) {
    // Returning users skip onboarding and land in the app.
    val nav = rememberNavigator(if (vm.hasOnboarded) Route.HOME else Route.WELCOME)
    AnimatedRouteHost(nav) { route ->
        when (route) {
            Route.WELCOME -> WelcomeScreen { nav.push(Route.PROFILE) }
            Route.PROFILE -> ProfileScreen(vm, onBack = { nav.back() }) { nav.push(Route.GOALS) }
            Route.GOALS -> GoalsScreen(vm, onBack = { nav.back() }) { nav.push(Route.COLLEGES) }
            Route.COLLEGES -> CollegesScreen(vm, onBack = { nav.back() }) { nav.push(Route.LEVEL) }
            Route.LEVEL -> LevelScreen(vm, onBack = { nav.back() }) { nav.push(Route.READY) }
            Route.READY -> ReadyScreen(vm) { nav.replaceAll(Route.HOME) }
            Route.HOME -> AppShell(vm, onSignedOut = { nav.replaceAll(Route.WELCOME) })
        }
    }
}
