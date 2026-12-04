package com.ninetyninevca.ezcat

import android.animation.ObjectAnimator
import android.os.Bundle
import android.view.View
import android.view.animation.AnticipateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.ninetyninevca.ezcat.state.AppViewModel
import com.ninetyninevca.ezcat.ui.EzcatRoot
import com.ninetyninevca.ezcat.ui.theme.EzcatTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        splash.setKeepOnScreenCondition { !vm.isHydrated }
        // Splash exit: the icon lifts and fades instead of a hard cut into the app.
        splash.setOnExitAnimationListener { provider ->
            val icon: View = provider.iconView
            val lift = ObjectAnimator.ofFloat(icon, View.TRANSLATION_Y, 0f, -icon.height * 0.25f)
            val fade = ObjectAnimator.ofFloat(provider.view, View.ALPHA, 1f, 0f)
            listOf(lift, fade).forEach { it.interpolator = AnticipateInterpolator(); it.duration = 380 }
            fade.doOnEnd { provider.remove() }
            lift.start(); fade.start()
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        setContent {
            EzcatTheme { EzcatRoot(vm) }
        }
    }
}
