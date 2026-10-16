package com.orthodox.charity.ui

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.orthodox.charity.BuildConfig

private val LocalPosLayout = compositionLocalOf { PosLayout(392f, 798f) }

@Composable
internal fun AppEnvironment(content: @Composable () -> Unit) {
    val config = LocalConfiguration.current
    val layout = remember(config.screenWidthDp, config.screenHeightDp) {
        PosLayout(config.screenWidthDp.toFloat(), config.screenHeightDp.toFloat())
    }
    val textStyle = LocalTextStyle.current
    val useMontserrat = BuildConfig.RED_CROSS_DESIGN &&
        config.locales.getFirstMatch(arrayOf("ru", "hy"))?.language != "hy"
    CompositionLocalProvider(
        LocalPosLayout provides layout,
        LocalTextStyle provides if (useMontserrat) textStyle.copy(fontFamily = MontserratFontFamily) else textStyle,
        content = content
    )
}

@Composable
internal fun currentPosLayout(): PosLayout = LocalPosLayout.current

@Composable
internal fun isScreenResumed(): Boolean {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val resumed = remember(lifecycle) {
        mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            resumed.value = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    return resumed.value
}
