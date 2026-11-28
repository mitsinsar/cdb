package dev.cdb.agent.input

import dev.cdb.protocol.tree.Point
import java.awt.Component
import java.awt.EventQueue
import java.awt.Window
import java.awt.event.InputEvent
import java.awt.event.MouseEvent
import javax.swing.SwingUtilities
import kotlin.math.roundToInt
import java.awt.Point as AwtPoint

private const val SINGLE_CLICK = 1
private const val NO_MODIFIERS = 0
private const val IS_POPUP_TRIGGER = false

internal sealed interface ClickResult {
    data object Clicked : ClickResult

    data object OutsideWindow : ClickResult
}

internal class ClickSender(
    private val eventQueue: () -> EventQueue,
) {
    fun click(
        window: Window,
        point: Point,
    ): ClickResult {
        val windowX = point.x.roundToInt()
        val windowY = point.y.roundToInt()
        val component =
            SwingUtilities.getDeepestComponentAt(window, windowX, windowY) ?: return ClickResult.OutsideWindow
        val target = ClickTarget(component, SwingUtilities.convertPoint(window, windowX, windowY, component))
        postClick(target)
        return ClickResult.Clicked
    }

    private fun postClick(target: ClickTarget) {
        val queue = eventQueue()
        try {
            queue.postEvent(mouseEventAt(target, MouseEvent.MOUSE_PRESSED, InputEvent.BUTTON1_DOWN_MASK))
        } finally {
            queue.postEvent(mouseEventAt(target, MouseEvent.MOUSE_RELEASED, NO_MODIFIERS))
        }
        queue.postEvent(mouseEventAt(target, MouseEvent.MOUSE_CLICKED, NO_MODIFIERS))
    }

    private fun mouseEventAt(
        target: ClickTarget,
        eventId: Int,
        modifiers: Int,
    ): MouseEvent =
        MouseEvent(
            target.component,
            eventId,
            System.currentTimeMillis(),
            modifiers,
            target.location.x,
            target.location.y,
            SINGLE_CLICK,
            IS_POPUP_TRIGGER,
            MouseEvent.BUTTON1,
        )

    private data class ClickTarget(
        val component: Component,
        val location: AwtPoint,
    )
}
