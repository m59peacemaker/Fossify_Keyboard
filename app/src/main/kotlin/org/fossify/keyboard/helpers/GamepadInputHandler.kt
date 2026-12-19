package org.fossify.keyboard.helpers

import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import kotlin.math.abs
import kotlin.math.max

/** The buttons that LeanbackIME, AOSP's keyboard for Android TV, handles do here what they do in LeanbackIME. */
class GamepadInputHandler(private val listener: Listener) {
    interface Listener {
        /** Exactly one of [dx] and [dy] is non-zero. */
        fun onMove(dx: Int, dy: Int)

        fun onSelectDown(repeatCount: Int)

        fun onSelectUp()

        fun onBack()

        fun onKey(code: Int, isRepeat: Boolean)

        fun onToggleCapsLock()

        fun onMoveCursor(right: Boolean)
    }

    private companion object {
        const val STICK_THRESHOLD = 0.5f
        const val TRIGGER_PRESS_THRESHOLD = 0.6f
        const val TRIGGER_RELEASE_THRESHOLD = 0.3f
        const val MOVE_REPEAT_DELAY = 400L
        const val MOVE_REPEAT_INTERVAL = 120L

        val MOVE_KEYS = mapOf(
            KeyEvent.KEYCODE_DPAD_UP to (0 to -1),
            KeyEvent.KEYCODE_DPAD_DOWN to (0 to 1),
            KeyEvent.KEYCODE_DPAD_LEFT to (-1 to 0),
            KeyEvent.KEYCODE_DPAD_RIGHT to (1 to 0),
        )

        val SHORTCUT_KEYS = mapOf(
            KeyEvent.KEYCODE_BUTTON_X to MyKeyboard.KEYCODE_DELETE,
            KeyEvent.KEYCODE_BUTTON_Y to MyKeyboard.KEYCODE_SPACE,
            KeyEvent.KEYCODE_BUTTON_THUMBL to MyKeyboard.KEYCODE_MODE_CHANGE,
            KeyEvent.KEYCODE_BUTTON_START to MyKeyboard.KEYCODE_ENTER,
        )

        val OTHER_KEYS = setOf(
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_BUTTON_L1,
            KeyEvent.KEYCODE_BUTTON_R1,
            KeyEvent.KEYCODE_BUTTON_L2,
            KeyEvent.KEYCODE_BUTTON_THUMBR,
        )
    }

    /** A controller reports a trigger as a button, as an axis or as both, so the two reports count as one press. */
    private class Trigger(private val onPress: () -> Unit) {
        private var buttonDown = false
        private var axisDown = false

        fun setButton(down: Boolean) = update { buttonDown = down }

        fun setAxis(value: Float) = update {
            axisDown = value > if (axisDown) TRIGGER_RELEASE_THRESHOLD else TRIGGER_PRESS_THRESHOLD
        }

        fun reset() {
            buttonDown = false
            axisDown = false
        }

        private inline fun update(change: () -> Unit) {
            val wasDown = buttonDown || axisDown
            change()
            if (!wasDown && (buttonDown || axisDown)) {
                onPress()
            }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private val heldKeyCodes = HashSet<Int>()
    private val leftTrigger = Trigger { listener.onKey(MyKeyboard.KEYCODE_SHIFT, false) }
    private var stickX = 0
    private var stickY = 0

    // a controller can report one press of its D-pad as both a key and a hat direction; the one that is pressed
    // first moves the focus and the other is ignored until the first is released
    private var dpadKeysDown = 0
    private var hatPressed = false

    private val repeatMove = object : Runnable {
        override fun run() {
            listener.onMove(stickX, stickY)
            handler.postDelayed(this, MOVE_REPEAT_INTERVAL)
        }
    }

    fun onKeyDown(event: KeyEvent, isKeyboardShown: Boolean): Boolean {
        if (!isFromGamepad(event)) {
            return false
        }

        val keyCode = event.keyCode
        if (keyCode !in heldKeyCodes) {
            // a button that was pressed before the keyboard opened stays with the app until the button is released
            if (!isKeyboardShown || event.repeatCount != 0 || !isGamepadKey(event)) {
                return false
            }
            heldKeyCodes.add(keyCode)
        }

        if (isKeyboardShown) {
            handleKeyDown(keyCode, event.repeatCount)
        }
        return true
    }

    fun onKeyUp(event: KeyEvent): Boolean {
        // the release of a consumed press is consumed even if the keyboard has closed, so the app gets no lone release
        if (!isFromGamepad(event) || !heldKeyCodes.remove(event.keyCode)) {
            return false
        }

        when (event.keyCode) {
            in MOVE_KEYS -> dpadKeysDown = max(0, dpadKeysDown - 1)
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_BUTTON_A -> listener.onSelectUp()
            KeyEvent.KEYCODE_BUTTON_L2 -> leftTrigger.setButton(false)
        }
        return true
    }

    fun onGenericMotionEvent(event: MotionEvent, isKeyboardShown: Boolean): Boolean {
        val isStickOrTrigger = event.isFromSource(InputDevice.SOURCE_JOYSTICK) &&
            event.actionMasked == MotionEvent.ACTION_MOVE
        if (!isKeyboardShown || !isStickOrTrigger) {
            return false
        }

        updateStick(event)
        leftTrigger.setAxis(
            max(event.getAxisValue(MotionEvent.AXIS_LTRIGGER), event.getAxisValue(MotionEvent.AXIS_BRAKE))
        )
        return true
    }

    fun reset() {
        handler.removeCallbacks(repeatMove)
        stickX = 0
        stickY = 0
        dpadKeysDown = 0
        hatPressed = false
        leftTrigger.reset()
    }

    private fun isGamepadKey(event: KeyEvent): Boolean {
        // the system sends a fallback key for a button that nothing handled, which must not act for that button
        if (event.flags and KeyEvent.FLAG_FALLBACK != 0) {
            return false
        }

        val keyCode = event.keyCode
        return keyCode in MOVE_KEYS || keyCode in SHORTCUT_KEYS || keyCode in OTHER_KEYS
    }

    private fun isFromGamepad(event: KeyEvent): Boolean {
        return event.isFromSource(InputDevice.SOURCE_GAMEPAD) || event.isFromSource(InputDevice.SOURCE_JOYSTICK)
    }

    private fun handleKeyDown(keyCode: Int, repeatCount: Int) {
        val isRepeat = repeatCount > 0
        val move = MOVE_KEYS[keyCode]
        val shortcut = SHORTCUT_KEYS[keyCode]
        when {
            move != null -> moveByDpadKey(move.first, move.second, isRepeat)
            shortcut != null -> if (!isRepeat || shortcut == MyKeyboard.KEYCODE_DELETE) {
                listener.onKey(shortcut, isRepeat)
            }

            keyCode == KeyEvent.KEYCODE_BUTTON_L1 -> listener.onMoveCursor(false)
            keyCode == KeyEvent.KEYCODE_BUTTON_R1 -> listener.onMoveCursor(true)
            keyCode == KeyEvent.KEYCODE_BUTTON_L2 -> leftTrigger.setButton(true)
            keyCode == KeyEvent.KEYCODE_BUTTON_B -> if (!isRepeat) {
                listener.onBack()
            }

            keyCode == KeyEvent.KEYCODE_BUTTON_THUMBR -> if (!isRepeat) {
                listener.onToggleCapsLock()
            }

            else -> listener.onSelectDown(repeatCount)
        }
    }

    private fun moveByDpadKey(dx: Int, dy: Int, isRepeat: Boolean) {
        if (!isRepeat) {
            dpadKeysDown++
        }
        if (!hatPressed) {
            listener.onMove(dx, dy)
        }
    }

    private fun updateStick(event: MotionEvent) {
        var x = 0f
        var y = 0f
        if (hatPressed || dpadKeysDown == 0) {
            x = event.getAxisValue(MotionEvent.AXIS_HAT_X)
            y = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
        }
        hatPressed = max(abs(x), abs(y)) > STICK_THRESHOLD
        if (!hatPressed) {
            x = event.getAxisValue(MotionEvent.AXIS_X)
            y = event.getAxisValue(MotionEvent.AXIS_Y)
        }

        // only the stronger axis moves the focus, so a diagonal push doesn't move the focus along both axes
        val newX = if (abs(x) >= abs(y)) stickDirection(x) else 0
        val newY = if (abs(y) > abs(x)) stickDirection(y) else 0
        if (newX == stickX && newY == stickY) {
            return
        }

        stickX = newX
        stickY = newY
        handler.removeCallbacks(repeatMove)
        if (newX != 0 || newY != 0) {
            listener.onMove(newX, newY)
            handler.postDelayed(repeatMove, MOVE_REPEAT_DELAY)
        }
    }

    private fun stickDirection(value: Float): Int {
        return when {
            value > STICK_THRESHOLD -> 1
            value < -STICK_THRESHOLD -> -1
            else -> 0
        }
    }
}
