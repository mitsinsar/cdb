package com.mitsinsar.cdb.agent.input

import com.mitsinsar.cdb.protocol.request.KeyModifier
import com.mitsinsar.cdb.protocol.request.KeyName
import com.mitsinsar.cdb.protocol.request.KeyPress
import java.awt.event.InputEvent
import java.awt.event.KeyEvent

private const val OS_NAME_PROPERTY = "os.name"
private const val MAC_OS_NAME_PREFIX = "Mac"

internal fun osName(): String = System.getProperty(OS_NAME_PROPERTY).orEmpty()

internal fun isMacOs(osName: String): Boolean = osName.startsWith(MAC_OS_NAME_PREFIX)

internal data class ModifierKey(
    val keyCode: Int,
    val downMask: Int,
)

internal fun selectAllChord(osName: String): KeyPress = KeyPress(KeyName.A, setOf(shortcutModifier(osName)))

internal fun pasteChord(osName: String): KeyPress = KeyPress(KeyName.V, setOf(shortcutModifier(osName)))

private fun shortcutModifier(osName: String): KeyModifier = if (isMacOs(osName)) KeyModifier.META else KeyModifier.CTRL

internal fun keyCodeOf(key: KeyName): Int = keyCodes.getValue(key)

internal fun modifierKeyOf(modifier: KeyModifier): ModifierKey = modifierKeys.getValue(modifier)

private val modifierKeys: Map<KeyModifier, ModifierKey> =
    mapOf(
        KeyModifier.SHIFT to ModifierKey(KeyEvent.VK_SHIFT, InputEvent.SHIFT_DOWN_MASK),
        KeyModifier.CTRL to ModifierKey(KeyEvent.VK_CONTROL, InputEvent.CTRL_DOWN_MASK),
        KeyModifier.ALT to ModifierKey(KeyEvent.VK_ALT, InputEvent.ALT_DOWN_MASK),
        KeyModifier.META to ModifierKey(KeyEvent.VK_META, InputEvent.META_DOWN_MASK),
    )

private val keyCodes: Map<KeyName, Int> =
    mapOf(
        KeyName.A to KeyEvent.VK_A,
        KeyName.B to KeyEvent.VK_B,
        KeyName.C to KeyEvent.VK_C,
        KeyName.D to KeyEvent.VK_D,
        KeyName.E to KeyEvent.VK_E,
        KeyName.F to KeyEvent.VK_F,
        KeyName.G to KeyEvent.VK_G,
        KeyName.H to KeyEvent.VK_H,
        KeyName.I to KeyEvent.VK_I,
        KeyName.J to KeyEvent.VK_J,
        KeyName.K to KeyEvent.VK_K,
        KeyName.L to KeyEvent.VK_L,
        KeyName.M to KeyEvent.VK_M,
        KeyName.N to KeyEvent.VK_N,
        KeyName.O to KeyEvent.VK_O,
        KeyName.P to KeyEvent.VK_P,
        KeyName.Q to KeyEvent.VK_Q,
        KeyName.R to KeyEvent.VK_R,
        KeyName.S to KeyEvent.VK_S,
        KeyName.T to KeyEvent.VK_T,
        KeyName.U to KeyEvent.VK_U,
        KeyName.V to KeyEvent.VK_V,
        KeyName.W to KeyEvent.VK_W,
        KeyName.X to KeyEvent.VK_X,
        KeyName.Y to KeyEvent.VK_Y,
        KeyName.Z to KeyEvent.VK_Z,
        KeyName.DIGIT_0 to KeyEvent.VK_0,
        KeyName.DIGIT_1 to KeyEvent.VK_1,
        KeyName.DIGIT_2 to KeyEvent.VK_2,
        KeyName.DIGIT_3 to KeyEvent.VK_3,
        KeyName.DIGIT_4 to KeyEvent.VK_4,
        KeyName.DIGIT_5 to KeyEvent.VK_5,
        KeyName.DIGIT_6 to KeyEvent.VK_6,
        KeyName.DIGIT_7 to KeyEvent.VK_7,
        KeyName.DIGIT_8 to KeyEvent.VK_8,
        KeyName.DIGIT_9 to KeyEvent.VK_9,
        KeyName.ENTER to KeyEvent.VK_ENTER,
        KeyName.TAB to KeyEvent.VK_TAB,
        KeyName.ESCAPE to KeyEvent.VK_ESCAPE,
        KeyName.BACKSPACE to KeyEvent.VK_BACK_SPACE,
        KeyName.DELETE to KeyEvent.VK_DELETE,
        KeyName.SPACE to KeyEvent.VK_SPACE,
        KeyName.UP to KeyEvent.VK_UP,
        KeyName.DOWN to KeyEvent.VK_DOWN,
        KeyName.LEFT to KeyEvent.VK_LEFT,
        KeyName.RIGHT to KeyEvent.VK_RIGHT,
        KeyName.HOME to KeyEvent.VK_HOME,
        KeyName.END to KeyEvent.VK_END,
        KeyName.PAGE_UP to KeyEvent.VK_PAGE_UP,
        KeyName.PAGE_DOWN to KeyEvent.VK_PAGE_DOWN,
        KeyName.F1 to KeyEvent.VK_F1,
        KeyName.F2 to KeyEvent.VK_F2,
        KeyName.F3 to KeyEvent.VK_F3,
        KeyName.F4 to KeyEvent.VK_F4,
        KeyName.F5 to KeyEvent.VK_F5,
        KeyName.F6 to KeyEvent.VK_F6,
        KeyName.F7 to KeyEvent.VK_F7,
        KeyName.F8 to KeyEvent.VK_F8,
        KeyName.F9 to KeyEvent.VK_F9,
        KeyName.F10 to KeyEvent.VK_F10,
        KeyName.F11 to KeyEvent.VK_F11,
        KeyName.F12 to KeyEvent.VK_F12,
    )
