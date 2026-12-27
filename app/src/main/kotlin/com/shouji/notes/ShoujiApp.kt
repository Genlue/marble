package com.shouji.notes

import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.shouji.notes.ui.components.AmbientBackground
import com.shouji.notes.ui.components.ShoujiIcons
import com.shouji.notes.ui.components.GlassPillButton
import com.shouji.notes.ui.screens.ComposerScreen
import com.shouji.notes.ui.screens.DetailScreen
import com.shouji.notes.ui.screens.HomeScreen
import com.shouji.notes.ui.screens.SearchScreen
import com.shouji.notes.ui.screens.SettingsScreen
import com.shouji.notes.ui.theme.ShoujiTheme
import com.shouji.notes.ui.theme.ShoujiType
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

@Composable
fun ShoujiApp(viewModel: ShoujiViewModel) {
    val state by viewModel.uiState.collectAsState()
    ShoujiTheme(themeMode = state.themeMode) {
        val colors = ShoujiTheme.colors
        val view = LocalView.current
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !colors.isDark
                isAppearanceLightNavigationBars = !colors.isDark
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
        }
        BackHandler(enabled = state.ready && state.screen != ShoujiScreen.Home) {
            viewModel.handleBack()
        }
        if (!state.ready) {
            LaunchVeil()
        } else {
            AnimatedContent(
                targetState = state.screen,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                label = "shoujiScreen",
            ) { screen ->
                when (screen) {
                    ShoujiScreen.Home -> HomeScreen(state = state, viewModel = viewModel)
                    ShoujiScreen.Search -> SearchScreen(state = state, viewModel = viewModel)
                    ShoujiScreen.Settings -> SettingsScreen(state = state, viewModel = viewModel)
                    ShoujiScreen.Composer -> ComposerScreen(state = state, viewModel = viewModel)
                    is ShoujiScreen.Detail -> DetailScreen(screen = screen, state = state, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun LaunchVeil() {
    val colors = ShoujiTheme.colors
    Box(Modifier.fillMaxSize()) {
        AmbientBackground()
        Column(
            Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_app_mark),
                contentDescription = "Marble",
                modifier = Modifier.size(92.dp).clip(RoundedCornerShape(24.dp)),
            )
            Spacer(Modifier.height(18.dp))
            Text("Marble", style = ShoujiType.pageTitle.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold), color = colors.ink)
            Spacer(Modifier.height(5.dp))
            Text("随手记一下。", style = ShoujiType.italic.copy(fontSize = 14.sp), color = colors.inkSoft)
        }
    }
}
