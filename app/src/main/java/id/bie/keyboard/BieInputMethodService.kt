package id.bie.keyboard

import android.inputmethodservice.InputMethodService
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.InputConnection
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class BieInputMethodService : InputMethodService() {
    private val bg = Color.rgb(16, 24, 39)
    private val key = Color.rgb(53, 70, 93)
    private val accent = Color.rgb(36, 91, 131)
    private var shiftOn = false
    private var altOn = false
    private var ctrlOn = false
    private var fnOn = false
    private var codingMode = true
    private var shiftButton: Button? = null
    private var altButton: Button? = null
    private var ctrlButton: Button? = null
    private var fnButton: Button? = null
    private var modeButton: Button? = null

    override fun onCreateInputView(): View = buildKeyboard()

    private fun buildKeyboard(): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(5), dp(4), dp(7))
            setBackgroundColor(bg)
        }

        val header = row()
        val brand = TextView(this).apply {
            text = "BIE"
            setTextColor(Color.rgb(139, 213, 255))
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        header.addView(brand, LinearLayout.LayoutParams(0, dp(34), 1f))

        modeButton = makeButton(if (codingMode) "CODING" else "NORMAL", accent, 10f) {
            codingMode = !codingMode
            modeButton?.text = if (codingMode) "CODING" else "NORMAL"
            Toast.makeText(this, if (codingMode) "Mode Coding" else "Mode Normal", Toast.LENGTH_SHORT).show()
        }
        header.addView(modeButton, LinearLayout.LayoutParams(dp(88), dp(34)))
        container.addView(header)

        val modifiers = row()
        shiftButton = addModifier(modifiers, "SHIFT") {
            shiftOn = !shiftOn
            refreshModifiers()
        }
        altButton = addModifier(modifiers, "ALT") {
            altOn = !altOn
            refreshModifiers()
        }
        ctrlButton = addModifier(modifiers, "CTRL") {
            ctrlOn = !ctrlOn
            refreshModifiers()
        }
        addModifier(modifiers, "TAB") { sendSpecial(KeyEvent.KEYCODE_TAB) }
        addModifier(modifiers, "ESC") { sendSpecial(KeyEvent.KEYCODE_ESCAPE) }
        fnButton = addModifier(modifiers, "FN") {
            fnOn = !fnOn
            refreshModifiers()
        }
        container.addView(modifiers)

        addLetterRow(container, listOf("Q","W","E","R","T","Y","U","I","O","P"))
        addLetterRow(container, listOf("A","S","D","F","G","H","J","K","L"), delete = true)
        addLetterRow(container, listOf("Z","X","C","V","B","N","M","."), bottom = true)

        val bottom = row()
        addKey(bottom, "?123", 0.9f, accent, 12f) {
            fnOn = !fnOn
            refreshModifiers()
        }
        addKey(bottom, ",", 0.65f) { commit(",") }
        addKey(bottom, "🌐", 0.7f, key, 13f) {
            Toast.makeText(this, "Pengaturan bahasa Android", Toast.LENGTH_SHORT).show()
        }
        addKey(bottom, "SPACE", 4.4f, accent, 13f) { commit(" ") }
        addKey(bottom, ".", 0.65f) { commit(".") }
        addKey(bottom, "↵", 0.85f, accent, 16f) {
            sendSpecial(KeyEvent.KEYCODE_ENTER)
        }
        container.addView(bottom)

        return container
    }

    private fun addModifier(parent: LinearLayout, label: String, action: () -> Unit): Button {
        val b = makeButton(label, accent, 9f, action)
        parent.addView(b, LinearLayout.LayoutParams(0, dp(38), 1f).apply {
            setMargins(dp(1), dp(2), dp(1), dp(3))
        })
        return b
    }

    private fun addLetterRow(
        parent: LinearLayout,
        letters: List<String>,
        delete: Boolean = false,
        bottom: Boolean = false
    ) {
        val r = row()

        if (bottom) {
            addKey(r, "⇧", 0.85f, accent, 16f) {
                shiftOn = !shiftOn
                refreshModifiers()
            }
        }

        letters.forEach { letter ->
            addKey(r, letter, 1f) {
                if (letter == ".") commit(".") else typeCharacter(letter)
            }
        }

        if (delete) {
            addKey(r, "⌫", 1f, Color.rgb(139, 64, 80), 17f) {
                currentInputConnection?.deleteSurroundingText(1, 0)
            }
        }

        parent.addView(r)
    }

    private fun row() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
    }

    private fun addKey(
        parent: LinearLayout,
        label: String,
        weight: Float,
        color: Int = key,
        size: Float = 15f,
        action: () -> Unit
    ) {
        val b = makeButton(label, color, size, action)
        parent.addView(b, LinearLayout.LayoutParams(0, dp(43), weight).apply {
            setMargins(dp(1), dp(2), dp(1), dp(2))
        })
    }

    private fun makeButton(
        label: String,
        color: Int,
        size: Float,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = label
            textSize = size
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            minWidth = 0
            minimumWidth = 0
            minHeight = 0
            minimumHeight = 0
            setPadding(dp(1), 0, dp(1), 0)
            background = GradientDrawable().apply {
                setColor(color)
                cornerRadius = dp(6).toFloat()
            }
            setOnClickListener { action() }
        }
    }

    
private fun typeCharacter(original: String) {
    val ic = currentInputConnection ?: return
    val output = if (shiftOn) original.uppercase() else original.lowercase()

    if (ctrlOn || altOn) {
        val code = output.firstOrNull()?.code ?: return

        var meta = 0
        if (shiftOn) meta = meta or KeyEvent.META_SHIFT_ON
        if (ctrlOn) meta = meta or KeyEvent.META_CTRL_ON
        if (altOn) meta = meta or KeyEvent.META_ALT_ON

        val eventTime = android.os.SystemClock.uptimeMillis()

        ic.sendKeyEvent(
            KeyEvent(
                eventTime,
                eventTime,
                KeyEvent.ACTION_DOWN,
                code,
                0,
                meta
            )
        )

        ic.sendKeyEvent(
            KeyEvent(
                eventTime,
                eventTime,
                KeyEvent.ACTION_UP,
                code,
                0,
                meta
            )
        )
    } else if (fnOn) {
        val symbol = when (original) {
            "Q" -> "1"; "W" -> "2"; "E" -> "3"
            "R" -> "4"; "T" -> "5"; "Y" -> "6"
            "U" -> "7"; "I" -> "8"; "O" -> "9"
            "P" -> "0"; "A" -> "!"; "S" -> "@"
            "D" -> "#"; "F" -> "$"; "G" -> "%"
            "H" -> "&"; "J" -> "*"; "K" -> "("
            "L" -> ")"
            else -> original
        }
        ic.commitText(symbol, 1)
    } else {
        ic.commitText(output, 1)
    }

    if (shiftOn) shiftOn = false
    if (altOn) altOn = false
    if (ctrlOn) ctrlOn = false

    refreshModifiers()
}


    private fun commit(value: String) {
        currentInputConnection?.commitText(value, 1)
    }

    private fun sendSpecial(code: Int) {
        val ic: InputConnection = currentInputConnection ?: return
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    private fun refreshModifiers() {
        shiftButton?.alpha = if (shiftOn) 1f else 0.72f
        altButton?.alpha = if (altOn) 1f else 0.72f
        ctrlButton?.alpha = if (ctrlOn) 1f else 0.72f
        fnButton?.alpha = if (fnOn) 1f else 0.72f
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
