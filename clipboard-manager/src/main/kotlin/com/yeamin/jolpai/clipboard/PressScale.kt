package com.yeamin.jolpai.clipboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import kotlinx.coroutines.launch

/**
 * Press feedback that shrinks the pressed item a little and springs back, for long scrolling
 * grids (emoji, clips). It is one shared indication drawn in the draw phase: nothing is composed
 * or remembered per item, and an item that is never pressed costs nothing, so scrolling stays
 * smooth. The usual per-item `animateFloatAsState` + `collectIsPressedAsState` made every cell
 * that scrolled into view set up its own animation state.
 */
class PressScale(private val pressed: Float) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = Node(interactionSource, pressed)

    override fun equals(other: Any?): Boolean = other is PressScale && other.pressed == pressed
    override fun hashCode(): Int = pressed.hashCode()

    private class Node(private val source: InteractionSource, private val pressed: Float) : Modifier.Node(), DrawModifierNode {
        private var scale: Animatable<Float, *>? = null

        override fun onAttach() {
            coroutineScope.launch {
                source.interactions.collect { i ->
                    val target = when (i) {
                        is PressInteraction.Press -> pressed
                        is PressInteraction.Release, is PressInteraction.Cancel -> 1f
                        else -> return@collect
                    }
                    val a = scale ?: Animatable(1f).also { scale = it }
                    launch { a.animateTo(target, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)) }
                    invalidateDraw()
                }
            }
        }

        override fun ContentDrawScope.draw() {
            val s = scale?.value ?: 1f
            if (s == 1f) drawContent() else scale(s) { this@draw.drawContent() }
        }
    }
}
