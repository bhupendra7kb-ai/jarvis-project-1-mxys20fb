package app.jarvis.calculator

import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var display: TextView
    private lateinit var historyView: TextView
    private var currentInput = ""
    private var lastResult: String? = null
    private val history = mutableListOf<String>()
    private lateinit var vibrator: Vibrator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        display = findViewById(R.id.display)
        historyView = findViewById(R.id.historyView)
        vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator

        setButtonListeners()
        updateDisplay()
    }

    private fun setButtonListeners() {
        val buttons = mapOf(
            R.id.btn_0 to "0", R.id.btn_1 to "1", R.id.btn_2 to "2", R.id.btn_3 to "3",
            R.id.btn_4 to "4", R.id.btn_5 to "5", R.id.btn_6 to "6", R.id.btn_7 to "7",
            R.id.btn_8 to "8", R.id.btn_9 to "9", R.id.btn_dot to ".",
            R.id.btn_add to "+", R.id.btn_sub to "-", R.id.btn_mul to "×", R.id.btn_div to "÷",
            R.id.btn_mod to "%", R.id.btn_pow to "^", R.id.btn_lparen to "(", R.id.btn_rparen to ")"
        )

        buttons.forEach { (id, value) ->
            findViewById<Button>(id).setOnClickListener { onNumberClick(value) }
        }

        findViewById<Button>(R.id.btn_eq).setOnClickListener { onEqualsClick() }
        findViewById<Button>(R.id.btn_clear).setOnClickListener { onClearClick() }
        findViewById<Button>(R.id.btn_del).setOnClickListener { onDeleteClick() }
        findViewById<Button>(R.id.btn_history).setOnClickListener { toggleHistory() }
    }

    private fun onNumberClick(value: String) {
        vibrate()
        if (lastResult != null && "+-×÷%^".contains(lastResult!!.lastOrNull()?.toString() ?: "") == false && value != "(" && value != ")") {
            // If last result shown and user types number, start fresh
            currentInput = ""
            lastResult = null
        }
        currentInput += value
        updateDisplay()
    }

    private fun onEqualsClick() {
        vibrate()
        if (currentInput.isBlank()) return
        try {
            val result = evaluate(currentInput)
            val formatted = if (result == result.toLong()) result.toLong().toString() else result.toString()
            history.add("$currentInput = $formatted")
            if (history.size > 20) history.removeAt(0)
            lastResult = formatted
            currentInput = formatted
            updateDisplay()
            updateHistory()
        } catch (e: Exception) {
            currentInput = "Error"
            updateDisplay()
            lastResult = null
        }
    }

    private fun onClearClick() {
        vibrate()
        currentInput = ""
        lastResult = null
        updateDisplay()
    }

    private fun onDeleteClick() {
        vibrate()
        if (currentInput.isNotEmpty()) {
            currentInput = currentInput.dropLast(1)
            updateDisplay()
        }
    }

    private fun toggleHistory() {
        vibrate()
        historyView.visibility = if (historyView.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        updateHistory()
    }

    private fun updateDisplay() {
        display.text = if (currentInput.isEmpty()) "0" else currentInput
    }

    private fun updateHistory() {
        historyView.text = history.reversed().joinToString("\n")
    }

    private fun vibrate() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(10, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            vibrator.vibrate(10)
        }
    }

    // Shunting Yard Algorithm for expression evaluation
    private fun evaluate(expr: String): Double {
        val tokens = tokenize(expr.replace("×", "*").replace("÷", "/"))
        val output = ArrayDeque<String>()
        val ops = ArrayDeque<String>()

        fun precedence(op: String) = when (op) {
            "+", "-" -> 1
            "*", "/", "%" -> 2
            "^" -> 3
            else -> 0
        }

        fun isRightAssociative(op: String) = op == "^"

        for (token in tokens) {
            if (isNumber(token)) {
                output.add(token)
            } else if (token == "(") {
                ops.push(token)
            } else if (token == ")") {
                while (ops.isNotEmpty() && ops.peek() != "(") output.add(ops.pop())
                if (ops.isNotEmpty()) ops.pop() // pop '('
            } else { // operator
                while (ops.isNotEmpty() && ops.peek() != "(" &&
                    (precedence(ops.peek()) > precedence(token) ||
                        (precedence(ops.peek()) == precedence(token) && !isRightAssociative(token)))
                ) {
                    output.add(ops.pop())
                }
                ops.push(token)
            }
        }
        while (ops.isNotEmpty()) output.add(ops.pop())

        // Evaluate RPN
        val stack = ArrayDeque<Double>()
        for (token in output) {
            if (isNumber(token)) {
                stack.push(token.toDouble())
            } else {
                val b = stack.pop()
                val a = stack.pop()
                stack.push(when (token) {
                    "+" -> a + b
                    "-" -> a - b
                    "*" -> a * b
                    "/" -> a / b
                    "%" -> a % b
                    "^" -> Math.pow(a, b)
                    else -> throw IllegalArgumentException("Unknown op $token")
                })
            }
        }
        return stack.pop()
    }

    private fun tokenize(expr: String): List<String> {
        val tokens = mutableListOf<String>()
        val sb = StringBuilder()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            if (c.isDigit() || c == '.') {
                sb.append(c)
            } else {
                if (sb.isNotEmpty()) {
                    tokens.add(sb.toString())
                    sb.clear()
                }
                if (c in "+-*/%^()") {
                    // Handle unary minus
                    if (c == '-' && (tokens.isEmpty() || tokens.last() in "+-*/%^(")) {
                        sb.append(c)
                    } else {
                        tokens.add(c.toString())
                    }
                }
            }
            i++
        }
        if (sb.isNotEmpty()) tokens.add(sb.toString())
        return tokens
    }

    private fun isNumber(s: String): Boolean {
        return try { s.toDouble(); true } catch (_: Exception) { false }
    }
}