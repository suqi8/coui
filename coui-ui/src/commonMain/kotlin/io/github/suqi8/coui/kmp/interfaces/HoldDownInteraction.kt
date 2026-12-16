// Copyright 2025, compose-coui-ui contributors
// SPDX-License-Identifier: Apache-2.0
package io.github.suqi8.coui.kmp.interfaces

import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.RememberObserver
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import io.github.suqi8.coui.kmp.interfaces.HoldDownInteraction.HoldDown
import io.github.suqi8.coui.kmp.interfaces.HoldDownInteraction.Release

/**
 * An interaction related to hold down events.
 *
 * @see HoldDown
 * @see Release
 */
interface HoldDownInteraction : Interaction {
    /**
     * An interaction representing a hold down event on a component.
     *
     * @see Release
     */
    class HoldDown : HoldDownInteraction

    /**
     * An interaction representing a [HoldDown] event being released on a component.
     *
     * @property holdDown the source [HoldDown] interaction that is being released
     *
     * @see HoldDown
     */
    class Release(
        val holdDown: HoldDown,
    ) : HoldDownInteraction
}

/**
 * Subscribes to this [InteractionSource] and returns a [State] representing whether this component
 * is held down: whether a [HoldDown] has been emitted that no [Release] has ended yet. Several
 * hold-downs stack.
 *
 * @return [State] representing whether this component is held down or not
 */
@Composable
fun InteractionSource.collectIsHeldDownAsState(): State<Boolean> {
    val isHeldDown = remember { mutableStateOf(false) }
    LaunchedEffect(this) {
        val holdInteraction = mutableListOf<HoldDown>()
        interactions.collect { interaction ->
            when (interaction) {
                is HoldDown -> holdInteraction.add(interaction)
                is Release -> holdInteraction.remove(interaction.holdDown)
            }
            isHeldDown.value = holdInteraction.isNotEmpty()
        }
    }
    return isHeldDown
}

/**
 * Mirrors [holdDownState] into [interactionSource], releasing any in-flight [HoldDown] on dispose.
 */
@Composable
internal fun HoldDownObserver(
    holdDownState: Boolean,
    interactionSource: MutableInteractionSource,
) {
    val latch = remember(interactionSource) {
        InteractionLatch(interactionSource, start = { HoldDown() }, stop = { Release(it) })
    }
    // A component that is never held down (most list rows) registers nothing.
    if (holdDownState || latch.isOn) SideEffect { latch.set(holdDownState) }
}

/**
 * Keeps an interaction going in [interactionSource] while a flag is on: [set] emits [start] when
 * the flag turns on and [stop] when it turns off, and leaving the composition ends a pending one.
 *
 * [MutableInteractionSource.tryEmit] never suspends (the source buffers its interactions), so this
 * needs no coroutine: a component whose flag stays off costs one remembered object.
 */
internal class InteractionLatch<S : Interaction>(
    private val interactionSource: MutableInteractionSource,
    private val start: () -> S,
    private val stop: (S) -> Interaction,
) : RememberObserver {
    private var current: S? = null

    /** Whether the [start] interaction has been emitted and not yet ended. */
    val isOn: Boolean get() = current != null

    fun set(on: Boolean) {
        val active = current
        if (on && active == null) {
            val interaction = start()
            current = interaction
            interactionSource.tryEmit(interaction)
        } else if (!on && active != null) {
            current = null
            interactionSource.tryEmit(stop(active))
        }
    }

    override fun onRemembered() = Unit

    override fun onForgotten() = set(false)

    override fun onAbandoned() = Unit
}
