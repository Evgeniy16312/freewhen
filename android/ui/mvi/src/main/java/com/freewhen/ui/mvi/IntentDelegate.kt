package com.freewhen.ui.mvi

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

abstract class IntentDelegate<A : MviAction, E : MviEffect> {

    private var scope: CoroutineScope? = null
    private val actionChannel = Channel<A>(Channel.BUFFERED)
    private val effectChannel = Channel<E>(Channel.BUFFERED)
    private val jobs = mutableMapOf<String, Job>()
    private val trackedJobs = mutableListOf<Job>()

    val actions: Flow<A> = actionChannel.receiveAsFlow()
    val effects: Flow<E> = effectChannel.receiveAsFlow()

    internal fun attach(scope: CoroutineScope) {
        this.scope = scope
    }

    internal fun detach() {
        jobs.values.forEach { it.cancel() }
        jobs.clear()
        trackedJobs.forEach { it.cancel() }
        trackedJobs.clear()
        scope = null
    }

    protected fun onAction(action: A) {
        actionChannel.trySend(action)
    }

    protected fun onEffect(effect: E) {
        effectChannel.trySend(effect)
    }

    protected fun launchRequest(
        key: String,
        strategy: RequestStrategy,
        block: suspend CoroutineScope.() -> Unit,
    ) {
        val currentScope = scope ?: return
        val existing = jobs[key]
        when (strategy) {
            RequestStrategy.CANCEL_PREVIOUS -> existing?.cancel()
            RequestStrategy.IGNORE_IF_RUNNING -> if (existing?.isActive == true) return
        }
        jobs[key] = currentScope.launch(block = block)
    }

    protected fun launchTracked(block: suspend CoroutineScope.() -> Unit) {
        val currentScope = scope ?: return
        trackedJobs += currentScope.launch(block = block)
    }
}
