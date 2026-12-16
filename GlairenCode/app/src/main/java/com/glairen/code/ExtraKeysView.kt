package com.glairen.code

import android.content.Context
import android.util.AttributeSet
import android.view.KeyEvent
import android.widget.LinearLayout
import com.google.android.material.button.MaterialButton

class ExtraKeysView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    var onKey: ((String) -> Unit)? = null
    private var ctrlActive = false
    private var altActive = false
    private lateinit var ctrlBtn: MaterialButton
    private lateinit var altBtn: MaterialButton

    init {
        orientation = HORIZONTAL
        val keys = listOf("ESC", "CTRL", "ALT", "TAB", "←", "↓", "↑", "→", "-", "|", "/", "~", "HOME", "END")
        keys.forEach { k ->
            val btn = MaterialButton(context).apply {
                text = k
                textSize = 12f
                minWidth = 0
                minimumWidth = 0
                setPadding(16, 8, 16, 8)
                setOnClickListener { handleKey(k) }
            }
            if (k == "CTRL") ctrlBtn = btn
            if (k == "ALT") altBtn = btn
            addView(btn)
        }
    }

    private fun handleKey(key: String) {
        when (key) {
            "CTRL" -> {
                ctrlActive = !ctrlActive
                ctrlBtn.setBackgroundColor(if (ctrlActive) 0xFF22C55E.toInt() else 0x00000000)
            }
            "ALT" -> {
                altActive = !altActive
                altBtn.setBackgroundColor(if (altActive) 0xFF22C55E.toInt() else 0x00000000)
            }
            "ESC" -> { sendKey(KeyEvent.KEYCODE_ESCAPE); resetModifiers() }
            "TAB" -> { sendKey(KeyEvent.KEYCODE_TAB); resetModifiers() }
            "←" -> { sendKey(KeyEvent.KEYCODE_DPAD_LEFT); resetModifiers() }
            "→" -> { sendKey(KeyEvent.KEYCODE_DPAD_RIGHT); resetModifiers() }
            "↑" -> { sendKey(KeyEvent.KEYCODE_DPAD_UP); resetModifiers() }
            "↓" -> { sendKey(KeyEvent.KEYCODE_DPAD_DOWN); resetModifiers() }
            "HOME" -> { sendKey(KeyEvent.KEYCODE_MOVE_HOME); resetModifiers() }
            "END" -> { sendKey(KeyEvent.KEYCODE_MOVE_END); resetModifiers() }
            else -> {
                val ch = key.firstOrNull() ?: return
                val out = when {
                    ctrlActive -> {
                        val code = ch.uppercaseChar().code - 64
                        if (code in 1..31) code.toChar().toString() else ch.toString()
                    }
                    altActive -> "\u001b$ch"
                    else -> ch.toString()
                }
                onKey?.invoke(out)
                resetModifiers()
            }
        }
    }

    private fun sendKey(keyCode: Int) { onKey?.invoke("__KEY__$keyCode") }

    private fun resetModifiers() {
        ctrlActive = false
        altActive = false
        ctrlBtn.setBackgroundColor(0x00000000)
        altBtn.setBackgroundColor(0x00000000)
    }
}
