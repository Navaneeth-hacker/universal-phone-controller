package dev.touchport

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View

/**
 * Full on-screen QWERTY keyboard rendered inside the TouchPort HUD so users can type
 * recipe searches, commands, and shortcuts directly without leaving the controller.
 */
class KeyboardOverlay(
    private val host: View,
    private val link: Link,
    private val settings: Settings,
) {
    var visible = false
        private set

    private enum class Action { CHAR, SHIFT, CTRL, ALT, HIDE }

    private class KeySpec(
        val label: String,
        val shiftLabel: String = label,
        val code: Int = 0,
        val fixedMods: Int = 0,
        val weight: Float = 1f,
        val action: Action = Action.CHAR,
        val rect: RectF = RectF(),
    )

    private val rows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("1", "!", 2), KeySpec("2", "@", 3), KeySpec("3", "#", 4), KeySpec("4", "$", 5),
            KeySpec("5", "%", 6), KeySpec("6", "^", 7), KeySpec("7", "&", 8), KeySpec("8", "*", 9),
            KeySpec("9", "(", 10), KeySpec("0", ")", 11),
            KeySpec("-", "_", 12), KeySpec("_", "_", 12, fixedMods = MOD_SHIFT),
            KeySpec("=", "+", 13), KeySpec(":", ":", 39, fixedMods = MOD_SHIFT),
            KeySpec("/", "?", 53), KeySpec("⌫", "⌫", 14, weight = 1.5f),
        ),
        listOf(
            KeySpec("q", "Q", 16), KeySpec("w", "W", 17), KeySpec("e", "E", 18), KeySpec("r", "R", 19),
            KeySpec("t", "T", 20), KeySpec("y", "Y", 21), KeySpec("u", "U", 22), KeySpec("i", "I", 23),
            KeySpec("o", "O", 24), KeySpec("p", "P", 25), KeySpec("[", "{", 26), KeySpec("]", "}", 27),
        ),
        listOf(
            KeySpec("a", "A", 30), KeySpec("s", "S", 31), KeySpec("d", "D", 32), KeySpec("f", "F", 33),
            KeySpec("g", "G", 34), KeySpec("h", "H", 35), KeySpec("j", "J", 36), KeySpec("k", "K", 37),
            KeySpec("l", "L", 38), KeySpec(";", ":", 39), KeySpec("'", "\"", 40),
            KeySpec("ENTER", "ENTER", 28, weight = 1.7f),
        ),
        listOf(
            KeySpec("SHIFT", "SHIFT", weight = 1.5f, action = Action.SHIFT),
            KeySpec("z", "Z", 44), KeySpec("x", "X", 45), KeySpec("c", "C", 46), KeySpec("v", "V", 47),
            KeySpec("b", "B", 48), KeySpec("n", "N", 49), KeySpec("m", "M", 50),
            KeySpec(",", "<", 51), KeySpec(".", ">", 52), KeySpec("\\", "|", 43),
            KeySpec("↑", "↑", 103),
        ),
        listOf(
            KeySpec("ESC", "ESC", 1, weight = 1.1f),
            KeySpec("TAB", "TAB", 15, weight = 1.1f),
            KeySpec("CTRL", "CTRL", weight = 1.2f, action = Action.CTRL),
            KeySpec("ALT", "ALT", weight = 1.1f, action = Action.ALT),
            KeySpec("SPACE", "SPACE", 57, weight = 4.2f),
            KeySpec("←", "←", 105),
            KeySpec("↓", "↓", 108),
            KeySpec("→", "→", 106),
            KeySpec("DEL", "DEL", 111, weight = 1.1f),
            KeySpec("HIDE", "HIDE", weight = 1.3f, action = Action.HIDE),
        ),
    )

    private var shiftArmed = false
    private var ctrlArmed = false
    private var altArmed = false
    private var shiftHeldPtr = -1
    private var ctrlHeldPtr = -1
    private var altHeldPtr = -1
    private var shiftUsedWhileHeld = false
    private var ctrlUsedWhileHeld = false
    private var altUsedWhileHeld = false

    private val active = HashMap<Int, KeySpec>()
    private var layoutW = 0
    private var layoutH = 0
    private var panelTop = 0f

    private var repeatCode = 0
    private val repeatRunnable = object : Runnable {
        override fun run() {
            if (!visible || repeatCode == 0) return
            link.tapKey(repeatCode, currentMods())
            host.postDelayed(this, REPEAT_MS)
        }
    }

    private val dp = host.resources.displayMetrics.density
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xE614181F.toInt() }
    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * dp
        color = 0x45FFFFFF
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        color = Color.WHITE
    }

    fun open() {
        if (visible) return
        visible = true
        host.invalidate()
    }

    fun close() {
        if (!visible) return
        visible = false
        clearState()
        host.invalidate()
    }

    fun toggle() {
        if (visible) close() else open()
    }

    fun clearState() {
        stopRepeat()
        active.clear()
        shiftArmed = false
        ctrlArmed = false
        altArmed = false
        shiftHeldPtr = -1
        ctrlHeldPtr = -1
        altHeldPtr = -1
    }

    private fun stopRepeat() {
        repeatCode = 0
        host.removeCallbacks(repeatRunnable)
    }

    private fun currentMods(): Int {
        var m = 0
        if (shiftArmed || shiftHeldPtr >= 0) m = m or MOD_SHIFT
        if (ctrlArmed || ctrlHeldPtr >= 0) m = m or MOD_CTRL
        if (altArmed || altHeldPtr >= 0) m = m or MOD_ALT
        return m
    }

    private fun ensureLayout(w: Int, h: Int) {
        if (w == layoutW && h == layoutH) return
        layoutW = w
        layoutH = h
        panelTop = h * 0.44f
        val padX = 8f * dp
        val padY = 6f * dp
        val gapX = 4f * dp
        val gapY = 5f * dp
        val availH = h - panelTop - padY * 2
        val rowH = (availH - gapY * (rows.size - 1)) / rows.size

        for (r in rows.indices) {
            val row = rows[r]
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat()
            val availW = w - padX * 2 - gapX * (row.size - 1)
            val y = panelTop + padY + r * (rowH + gapY)
            var x = padX
            for (k in row) {
                val kw = availW * (k.weight / totalWeight)
                k.rect.set(x, y, x + kw, y + rowH)
                x += kw + gapX
            }
        }
    }

    private fun hit(x: Float, y: Float): KeySpec? {
        for (row in rows) for (k in row) if (k.rect.contains(x, y)) return k
        return null
    }

    fun onTouch(e: MotionEvent): Boolean {
        ensureLayout(host.width, host.height)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val i = e.actionIndex
                val id = e.getPointerId(i)
                val x = e.getX(i)
                val y = e.getY(i)
                if (y < panelTop && active.isEmpty()) {
                    close()
                    return true
                }
                val k = hit(x, y) ?: return true
                active[id] = k
                if (settings.haptics) host.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                when (k.action) {
                    Action.SHIFT -> {
                        shiftHeldPtr = id
                        shiftUsedWhileHeld = false
                    }
                    Action.CTRL -> {
                        ctrlHeldPtr = id
                        ctrlUsedWhileHeld = false
                    }
                    Action.ALT -> {
                        altHeldPtr = id
                        altUsedWhileHeld = false
                    }
                    Action.HIDE -> Unit
                    Action.CHAR -> {
                        if (shiftHeldPtr >= 0) shiftUsedWhileHeld = true
                        if (ctrlHeldPtr >= 0) ctrlUsedWhileHeld = true
                        if (altHeldPtr >= 0) altUsedWhileHeld = true
                        val mods = currentMods() or k.fixedMods
                        link.tapKey(k.code, mods)
                        if (k.code == 14) { // Backspace repeat
                            stopRepeat()
                            repeatCode = 14
                            host.postDelayed(repeatRunnable, REPEAT_DELAY_MS)
                        }
                        if (shiftHeldPtr < 0) shiftArmed = false
                        if (ctrlHeldPtr < 0) ctrlArmed = false
                        if (altHeldPtr < 0) altArmed = false
                    }
                }
                host.invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val id = e.getPointerId(e.actionIndex)
                val k = active.remove(id)
                if (k != null) {
                    when (k.action) {
                        Action.SHIFT -> {
                            if (shiftHeldPtr == id) shiftHeldPtr = -1
                            if (!shiftUsedWhileHeld) shiftArmed = !shiftArmed
                        }
                        Action.CTRL -> {
                            if (ctrlHeldPtr == id) ctrlHeldPtr = -1
                            if (!ctrlUsedWhileHeld) ctrlArmed = !ctrlArmed
                        }
                        Action.ALT -> {
                            if (altHeldPtr == id) altHeldPtr = -1
                            if (!altUsedWhileHeld) altArmed = !altArmed
                        }
                        Action.HIDE -> close()
                        Action.CHAR -> if (k.code == repeatCode) stopRepeat()
                    }
                    host.invalidate()
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                clearState()
                host.invalidate()
            }
        }
        return true
    }

    fun draw(canvas: Canvas) {
        if (!visible) return
        ensureLayout(host.width, host.height)
        canvas.drawRect(0f, panelTop, host.width.toFloat(), host.height.toFloat(), bgPaint)
        val radius = 6f * dp
        val shifted = shiftArmed || shiftHeldPtr >= 0

        for (row in rows) {
            for (k in row) {
                val isModOn = when (k.action) {
                    Action.SHIFT -> shifted
                    Action.CTRL -> ctrlArmed || ctrlHeldPtr >= 0
                    Action.ALT -> altArmed || altHeldPtr >= 0
                    else -> false
                }
                val isPressed = active.containsValue(k)
                keyPaint.color = when {
                    isPressed -> 0xFF42A5F5.toInt()
                    isModOn -> 0xFF1E88E5.toInt()
                    k.action == Action.HIDE -> 0xFF8E24AA.toInt()
                    k.code == 28 -> 0xFF43A047.toInt()
                    k.code == 14 || k.code == 1 -> 0xFF546E7A.toInt()
                    k.action != Action.CHAR -> 0xFF37474F.toInt()
                    else -> 0xFF263238.toInt()
                }
                canvas.drawRoundRect(k.rect, radius, radius, keyPaint)
                canvas.drawRoundRect(k.rect, radius, radius, borderPaint)

                val text = if (shifted) k.shiftLabel else k.label
                textPaint.textSize = if (text.length > 2) 11.5f * dp else 14.5f * dp
                canvas.drawText(
                    text,
                    k.rect.centerX(),
                    k.rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f,
                    textPaint,
                )
            }
        }
    }

    private companion object {
        const val MOD_SHIFT = 1
        const val MOD_CTRL = 2
        const val MOD_ALT = 4
        const val REPEAT_DELAY_MS = 350L
        const val REPEAT_MS = 65L
    }
}
