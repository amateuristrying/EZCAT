package com.ninetyninevca.ezcat.ui.nav

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import com.ninetyninevca.ezcat.ui.motion.Ease

enum class Route(val order: Int) { WELCOME(0), PROFILE(1), GOALS(2), COLLEGES(3), LEVEL(4), READY(5), HOME(6) }

class Navigator(start: Route) {
    var stack by mutableStateOf(listOf(start)); private set
    var forward by mutableStateOf(true); private set
    val current: Route get() = stack.last()

    fun push(r: Route) { forward = true; stack = stack + r }
    fun replaceAll(r: Route) { forward = r.order >= current.order; stack = listOf(r) }
    fun back(): Boolean {
        if (stack.size <= 1) return false
        forward = false; stack = stack.dropLast(1); return true
    }
}

val LocalNavigator = compositionLocalOf<Navigator> { error("No navigator") }

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalRouteScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Animated route host. Every page change is a choreographed transition rather than a cut:
 * onboarding pages slide on a shared horizontal axis with a cross-fade, the EZCAT logo
 * morphs between pages as a shared element, and entering the app zooms the shell in.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AnimatedRouteHost(nav: Navigator, content: @Composable (Route) -> Unit) {
    BackHandler(enabled = nav.stack.size > 1) { nav.back() }
    SharedTransitionLayout {
        CompositionLocalProvider(LocalNavigator provides nav, LocalSharedScope provides this) {
            AnimatedContent(
                targetState = nav.current,
                transitionSpec = {
                    val toHome = targetState == Route.HOME
                    val fromHome = initialState == Route.HOME
                    when {
                        toHome -> (fadeIn(tween(450, 120)) + scaleIn(tween(650, 120, Ease.ExpoOut), initialScale = 0.9f)) togetherWith
                            (fadeOut(tween(300)) + scaleOut(tween(400), targetScale = 1.06f))
                        fromHome -> (fadeIn(tween(450, 100)) + scaleIn(tween(500, 100), initialScale = 1.05f)) togetherWith
                            (fadeOut(tween(250)) + scaleOut(tween(400), targetScale = 0.92f))
                        nav.forward -> (slideInHorizontally(tween(560, easing = Ease.ExpoOut)) { it / 3 } + fadeIn(tween(380, 80))) togetherWith
                            (slideOutHorizontally(tween(560, easing = Ease.ExpoOut)) { -it / 4 } + fadeOut(tween(260)))
                        else -> (slideInHorizontally(tween(560, easing = Ease.ExpoOut)) { -it / 3 } + fadeIn(tween(380, 80))) togetherWith
                            (slideOutHorizontally(tween(560, easing = Ease.ExpoOut)) { it / 4 } + fadeOut(tween(260)))
                    }
                },
                label = "routes",
            ) { route ->
                CompositionLocalProvider(LocalRouteScope provides this) { content(route) }
            }
        }
    }
}

/** Marks an element as shared between routes (used for the EZCAT logo). */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.sharedBetweenRoutes(key: String): Modifier = composed {
    val shared = LocalSharedScope.current
    val route = LocalRouteScope.current
    if (shared == null || route == null) this
    else with(shared) {
        this@composed.sharedElement(
            rememberSharedContentState(key),
            animatedVisibilityScope = route,
            boundsTransform = { _, _ -> spring(dampingRatio = 0.8f, stiffness = 260f) },
        )
    }
}

@Composable
fun rememberNavigator(start: Route) = remember { Navigator(start) }
