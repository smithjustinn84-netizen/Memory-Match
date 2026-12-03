package io.github.smithjustinn.utils

import com.arkivanov.essenty.lifecycle.Lifecycle
import com.arkivanov.essenty.lifecycle.doOnDestroy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlin.coroutines.CoroutineContext

/**
 * Creates a [CoroutineScope] that is automatically cancelled when the [Lifecycle] is destroyed.
 */
fun Lifecycle.componentScope(context: CoroutineContext): CoroutineScope {
    val scope = CoroutineScope(context + SupervisorJob())
    doOnDestroy(scope::cancel)
    return scope
}
