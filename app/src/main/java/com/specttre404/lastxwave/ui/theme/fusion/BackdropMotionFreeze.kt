package com.specttre404.lastxwave.ui.theme.fusion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class BackdropFreezeState {
    var isFrozen by mutableStateOf(false)
}

val LocalBackdropFreezeState = staticCompositionLocalOf<BackdropFreezeState?> { null }
val LocalBackdropFrozen = staticCompositionLocalOf<Boolean> { false }

@Composable
fun rememberBackdropScrollFreezeConnection(
    freezeState: BackdropFreezeState = remember { BackdropFreezeState() },
): NestedScrollConnection {
    val scope = rememberCoroutineScope()
    var releaseJob by remember { mutableStateOf<Job?>(null) }

    // Safety watchdog: guarantees live Haze refraction can NEVER remain stuck frozen
    // even if a scroll coroutine is cancelled mid-gesture.
    LaunchedEffect(freezeState.isFrozen) {
        if (freezeState.isFrozen) {
            delay(450L)
            freezeState.isFrozen = false
        }
    }

    return remember(freezeState, scope) {
        object : NestedScrollConnection {
            private fun triggerFreeze() {
                freezeState.isFrozen = true
                releaseJob?.cancel()
                releaseJob = scope.launch {
                    delay(140L)
                    freezeState.isFrozen = false
                }
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    triggerFreeze()
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                triggerFreeze()
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                releaseJob?.cancel()
                releaseJob = scope.launch {
                    delay(80L)
                    freezeState.isFrozen = false
                }
                return Velocity.Zero
            }
        }
    }
}
