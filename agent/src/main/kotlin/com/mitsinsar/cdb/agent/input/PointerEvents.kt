package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.tree.Point
import java.awt.Component
import java.awt.EventQueue
import java.awt.Window
import java.awt.event.MouseEvent
import java.awt.event.MouseWheelEvent
import javax.swing.SwingUtilities
import kotlin.math.roundToInt
import java.awt.Point as AwtPoint

internal const val NO_CLICKS = 0
internal const val SINGLE_CLICK = 1
private const val IS_POPUP_TRIGGER = false
private const val WHEEL_SCROLL_AMOUNT = 1
private const val UNKNOWN_SCREEN_COORDINATE = 0

internal data class PointerTarget(
    val component: Component,
    val location: AwtPoint,
)

internal data class MouseEventSpec(
    val id: Int,
    val button: Int,
    val modifiers: Int,
    val clickCount: Int,
    val isPopupTrigger: Boolean,
    val location: AwtPoint,
    val whenMillis: Long,
)

internal data class WheelEventSpec(
    val rotation: Double,
    val modifiers: Int,
    val location: AwtPoint,
    val whenMillis: Long,
)

internal class PointerEvents(
    private val eventQueue: () -> EventQueue,
    val nowMillis: () -> Long,
) {
    fun resolve(
        window: Window,
        point: Point,
    ): PointerTarget? {
        val windowX = point.x.roundToInt()
        val windowY = point.y.roundToInt()
        val component = SwingUtilities.getDeepestComponentAt(window, windowX, windowY) ?: return null
        return PointerTarget(component, SwingUtilities.convertPoint(window, windowX, windowY, component))
    }

    fun locateFor(
        pressed: PointerTarget,
        window: Window,
        point: Point,
    ): AwtPoint? {
        val target = resolve(window, point) ?: return null
        return SwingUtilities.convertPoint(target.component, target.location, pressed.component)
    }

    fun post(
        target: PointerTarget,
        event: MouseEventSpec,
    ) {
        eventQueue().postEvent(mouseEventOf(target, event))
    }

    fun postWheel(
        target: PointerTarget,
        wheel: WheelEventSpec,
    ) {
        eventQueue().postEvent(wheelEventOf(target, wheel))
    }

    private fun mouseEventOf(
        target: PointerTarget,
        event: MouseEventSpec,
    ): MouseEvent =
        MouseEvent(
            target.component,
            event.id,
            event.whenMillis,
            event.modifiers,
            event.location.x,
            event.location.y,
            event.clickCount,
            event.isPopupTrigger,
            event.button,
        )

    private fun wheelEventOf(
        target: PointerTarget,
        wheel: WheelEventSpec,
    ): MouseWheelEvent =
        MouseWheelEvent(
            target.component,
            MouseEvent.MOUSE_WHEEL,
            wheel.whenMillis,
            wheel.modifiers,
            wheel.location.x,
            wheel.location.y,
            UNKNOWN_SCREEN_COORDINATE,
            UNKNOWN_SCREEN_COORDINATE,
            NO_CLICKS,
            IS_POPUP_TRIGGER,
            MouseWheelEvent.WHEEL_UNIT_SCROLL,
            WHEEL_SCROLL_AMOUNT,
            wheel.rotation.toInt(),
            wheel.rotation,
        )
}
