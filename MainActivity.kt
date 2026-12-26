package com.smartcalc.pro

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val engine = Engine()
    private var expr = ""
    private var deg = true
    private var dark = true
    private var asFraction = false
    private var value: Double? = null
    private lateinit var input: TextView
    private lateinit var output: TextView
    private val prefs by lazy { getSharedPreferences("calc", MODE_PRIVATE) }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        dark = prefs.getBoolean("dark", true); deg = prefs.getBoolean("deg", true)
        expr = state?.getString("expr") ?: ""
        build()
    }
    override fun onSaveInstanceState(out: Bundle) { super.onSaveInstanceState(out); out.putString("expr", expr) }

    private fun build() {
        val bg = Color.parseColor(if (dark) "#121418" else "#F2F3F5")
        val fg = if (dark) Color.WHITE else Color.BLACK
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(bg); fitsSystemWindows = true
            layoutDirection = View.LAYOUT_DIRECTION_LTR; setPadding(8, 8, 8, 8)
        }
        fun label(size: Float) = TextView(this).apply {
            textSize = size; setTextColor(fg); gravity = Gravity.END; textDirection = View.TEXT_DIRECTION_LTR; setTextIsSelectable(true)
        }
        input = label(24f); output = label(20f)
        val screen = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(input); addView(output) }
        root.addView(ScrollView(this).apply { addView(screen) }, LinearLayout.LayoutParams(-1, 0, 3f))
        val keys = listOf(
            "sin cos tan √ ∛ ^", "asin acos atan log ln !", "sinh cosh tanh nPr nCr %",
            "asinh acosh atanh π e x", "( ) EE = F⇔D ${if (deg) "DEG" else "RAD"}",
            "7 8 9 DEL AC ☀☾", "4 5 6 × ÷ HIST", "1 2 3 + − x²", "0 . EXE")
        for (line in keys) {
            val row = LinearLayout(this)
            for (k in line.split(" ")) {
                val b = Button(this).apply {
                    text = k; isAllCaps = false; textSize = 14f; setPadding(0, 0, 0, 0); minWidth = 0; minHeight = 0
                    minimumWidth = 0; minimumHeight = 0
                    setTextColor(if (k == "AC" || k == "DEL") Color.parseColor("#FF6B57") else fg)
                    background.setTint(Color.parseColor(if (k == "EXE") "#1E88E5" else if (dark) "#2A2E35" else "#FFFFFF"))
                    setOnClickListener { press(k) }
                }
                row.addView(b, LinearLayout.LayoutParams(0, -1, if (k == "EXE") 4f else 1f))
            }
            root.addView(row, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        setContentView(root)
        input.text = expr
    }

    private fun press(k: String) {
        when (k) {
            "AC" -> { expr = ""; value = null; output.text = "" }
            "DEL" -> {
                val token = Regex("(asinh|acosh|atanh|sinh|cosh|tanh|asin|acos|atan|sin|cos|tan|log|ln|√|∛)\\($").find(expr)
                expr = expr.dropLast(token?.value?.length ?: 1)
            }
            "EXE" -> return calculate()
            "DEG", "RAD" -> { deg = !deg; prefs.edit().putBoolean("deg", deg).apply(); return build() }
            "☀☾" -> { dark = !dark; prefs.edit().putBoolean("dark", dark).apply(); return build() }
            "F⇔D" -> { value?.let { asFraction = !asFraction; output.text = if (asFraction) Engine.fraction(it) else Engine.format(it) }; return }
            "HIST" -> return history()
            "nPr" -> expr += "P"
            "nCr" -> expr += "C"
            "EE" -> expr += "E"
            "x²" -> expr += "^2"
            "sin", "cos", "tan", "asin", "acos", "atan", "sinh", "cosh", "tanh", "asinh", "acosh", "atanh", "log", "ln", "√", "∛" -> expr += "$k("
            else -> expr += k
        }
        input.text = expr
    }

    private fun calculate() {
        if (expr.isEmpty()) return
        value = null; asFraction = false
        try {
            val result = if ('=' in expr) {
                val roots = engine.solve(expr, deg)
                if (roots == null) getString(R.string.all) else if (roots.isEmpty()) getString(R.string.noroot)
                else getString(R.string.roots) + ":\n" + roots.joinToString("\n")
            } else {
                val v = engine.eval(expr, deg); value = v; Engine.format(v)
            }
            output.text = (engine.steps + result).joinToString("\n")
            val old = prefs.getString("history", "")!!.split("|").filter { it.isNotEmpty() }
            val entry = "$expr → ${result.replace('\n', ' ')}"
            prefs.edit().putString("history", (listOf(entry) + old).take(50).joinToString("|")).apply()
        } catch (e: ArithmeticException) { output.text = getString(R.string.error) }
    }

    private fun history() {
        val items = prefs.getString("history", "")!!.split("|").filter { it.isNotEmpty() }.toTypedArray()
        AlertDialog.Builder(this).setTitle(R.string.history)
            .setItems(items) { _, i -> expr = items[i].substringBefore(" → "); input.text = expr }
            .setNegativeButton(R.string.clear) { _, _ -> prefs.edit().remove("history").apply() }
            .show()
    }
}
