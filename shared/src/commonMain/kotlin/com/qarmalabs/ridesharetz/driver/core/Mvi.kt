package com.qarmalabs.ridesaretz.driver.core

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Marker interfaces for MVI contracts.
 *
 * Every screen with asynchronous / concurrent / event-driven state uses:
 *   XContract.kt  (State + Intent + Effect)
 *   XViewModel.kt (state ownership, reducer, async work, effects)
 *   XScreen.kt    (UI only: collect state, dispatch intents, handle effects)
 */
interface MviState
interface MviIntent
interface MviEffect

/**
 * Base class for MVI view models.
 *
 * - State is exposed as an immutable [StateFlow].
 * - One-time side effects are delivered through a buffered channel-based [Flow]
 *   so they are never re-delivered on recomposition or re-subscription.
 * - Intents are processed sequentially inside [viewModelScope]; handlers must
 *   guard against invalid transitions themselves (e.g. double accept).
 */
abstract class MviViewModel<S : MviState, I : MviIntent, E : MviEffect>(
    initialState: S,
) : ViewModel() {

    private val _state = MutableStateFlow(initialState)
    val state: StateFlow<S> = _state.asStateFlow()

    private val _effects = Channel<E>(capacity = Channel.BUFFERED)
    val effects: Flow<E> = _effects.receiveAsFlow()

    protected val currentState: S get() = _state.value

    /** Single entry point from the UI layer. Never call from business code. */
    fun dispatch(intent: I) {
        viewModelScope.launch {
            handleIntent(intent)
        }
    }

    protected abstract suspend fun handleIntent(intent: I)

    protected fun setState(transform: S.() -> S) {
        _state.update(transform)
    }

    protected suspend fun emitEffect(effect: E) {
        _effects.send(effect)
    }
}
