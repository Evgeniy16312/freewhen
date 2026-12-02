package com.freewhen.feature.auth.presentation.mvi.effect

import androidx.compose.runtime.Stable
import com.freewhen.ui.mvi.MviEffect

@Stable
internal sealed interface AuthEffect : MviEffect {
    data object LaunchGoogleSignIn : AuthEffect
    data object NavigateHome : AuthEffect
}
