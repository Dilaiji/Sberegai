
package ru.sberegai.app

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {

    private var total = 0.0
    private var savings = 0.0
    private var goal = 0.0

    private val prefs by lazy {
        getSharedPreferences("sberegai_data", MODE_PRIVATE)
    }

    private lateinit var totalText: TextView
    private lateinit var historyText: TextView

    private val green = Color.rgb(32, 160, 105)
    private val dark = Color.rgb(35, 45, 40)
    private val gray = Color.rgb(125, 135, 130)
    private val bgColor = Color.rgb(246, 249, 247)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        total = prefs.getFloat("total", 0f).toDouble()
        savings = prefs.getFloat("savings", 0f).toDouble()
        goal = prefs.getFloat("goal", 0f).toDouble()

        window.statusBarColor = bgColor
        window.navigationBarColor = bgColor
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(16))
            setBackgroundColor(bgColor)
        }

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val header = TextView(this).apply {
            text = "Сберегай"
            textSize = 28f
            setTextColor(dark)
            typeface = Typeface.DEFAULT_BOLD
        }
        content.addView(header)

        val subtitle = label("ТВОИ ДЕНЬГИ ПОД КОНТРОЛЕМ", 12f, gray)
        subtitle.setPadding(0, dp(5), 0, dp(22))
        content.addView(subtitle)

        val mainCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            setBackgroundDrawable(rounded(green, 22))
        }

        mainCard.addView(
            label("МОИ РАСХОДЫ ЗА МЕСЯЦ", 12f, Color.WHITE)
        )

        totalText = TextView(this).apply {
            text = String.format("%.2f ₽", total)
            textSize = 36f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(12), 0, dp(8))
        }
        mainCard.addView(totalText)

        mainCard.addView(
            label("Начни следить за своими расходами", 13f, Color.WHITE)
        )

        content.addView(mainCard)
        content.addView(space(18))

        val cards = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        cards.addView(
            makeCard("Расходы", "Записывай покупки") {
                showHistory()
            },
            LinearLayout.LayoutParams(0, dp(110), 1f).apply {
                marginEnd = dp(7)
            }
        )

        cards.addView(
            makeCard("Накопления", "Копи на мечту") {
                showSavingsDialog()
            },
            LinearLayout.LayoutParams(0, dp(110), 1f).apply {
                marginStart = dp(7)
            }
        )

        content.addView(cards)
        content.addView(space(20))

        val addButton = TextView(this).apply {
            text = "+  Добавить расход"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setBackgroundDrawable(rounded(green, 16))
            setPadding(dp(15), dp(17), dp(15), dp(17))
            setOnClickListener {
                showExpenseDialog()
            }
        }

        content.addView(addButton)
        content.addView(space(25))

        content.addView(
            label("ПОСЛЕДНИЕ ОПЕРАЦИИ", 13f, gray)
        )

        historyText = TextView(this).apply {
            text = prefs.getString("history", "Пока операций нет")
                ?: "Пока операций нет"
            textSize = 15f
            setTextColor(gray)
            setPadding(0, dp(18), 0, dp(10))
            maxLines = 100
        }

        content.addView(historyText)

        scroll.addView(content)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
    }

    private fun showExpenseDialog() {
        val input = EditText(this).apply {
            hint = "Например, 200"
            inputType = 8194
        }

        AlertDialog.Builder(this)
            .setTitle("Новый расход")
            .setMessage("Сколько потратил?")
            .setView(input)
            .setPositiveButton("Добавить") { _, _ ->
                val amount = input.text.toString()
                    .replace(",", ".")
                    .toDoubleOrNull()

                if (amount != null && amount > 0) {
                    total += amount

                    prefs.edit()
                        .putFloat("total", total.toFloat())
                        .apply()

                    totalText.text = String.format("%.2f ₽", total)

                    addHistory("− ${String.format("%.2f", amount)} ₽")
                } else {
                    Toast.makeText(
                        this,
                        "Введи корректную сумму",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showHistory() {
        val history = prefs.getString("history", "")
            ?: ""

        AlertDialog.Builder(this)
            .setTitle("Все операции")
            .setMessage(
                if (history.isBlank()) {
                    "Пока операций нет"
                } else {
                    history
                }
            )
            .setPositiveButton("Закрыть", null)
            .show()
    }

    private fun showSavingsDialog() {
        val message = """
            Накоплено: ${String.format("%.2f", savings)} ₽

            Цель: ${
                if (goal > 0) String.format("%.2f ₽", goal)
                else "ещё не задана"
            }
        """.trimIndent()

        AlertDialog.Builder(this)
            .setTitle("Мои накопления")
            .setMessage(message)
            .setPositiveButton("Добавить деньги") { _, _ ->
                showSavingsAmountDialog()
            }
            .setNeutralButton("Изменить цель") { _, _ ->
                showGoalDialog()
            }
            .setNegativeButton("Закрыть", null)
            .show()
    }

    private fun showSavingsAmountDialog() {
        val input = EditText(this).apply {
            hint = "Например, 1000"
            inputType = 8194
        }

        AlertDialog.Builder(this)
            .setTitle("Новое накопление")
            .setMessage("Сколько добавить?")
            .setView(input)
            .setPositiveButton("Сохранить") { _, _ ->
                val amount = input.text.toString()
                    .replace(",", ".")
                    .toDoubleOrNull()

                if (amount != null && amount > 0) {
                    savings += amount

                    prefs.edit()
                        .putFloat("savings", savings.toFloat())
                        .apply()

                    addHistory("+ ${String.format("%.2f", amount)} ₽ (накопления)")

                    Toast.makeText(
                        this,
                        "Накопление сохранено!",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        this,
                        "Введи корректную сумму",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showGoalDialog() {
        val input = EditText(this).apply {
            hint = "Например, 50000"
            inputType = 8194
            if (goal > 0) {
                setText(goal.toString())
            }
        }

        AlertDialog.Builder(this)
            .setTitle("Цель накопления")
            .setMessage("Сколько хочешь накопить?")
            .setView(input)
            .setPositiveButton("Сохранить") { _, _ ->
                val amount = input.text.toString()
                    .replace(",", ".")
                    .toDoubleOrNull()

                if (amount != null && amount > 0) {
                    goal = amount

                    prefs.edit()
                        .putFloat("goal", goal.toFloat())
                        .apply()

                    Toast.makeText(
                        this,
                        "Цель сохранена!",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        this,
                        "Введи корректную сумму",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun addHistory(operation: String) {
        val oldHistory = prefs.getString("history", "") ?: ""

        historyText.text = if (oldHistory.isBlank()) {
            operation
        } else {
            "$operation\n$oldHistory"
        }

        prefs.edit()
            .putString("history", historyText.text.toString())
            .apply()
    }

    private fun makeCard(
        title: String,
        description: String,
        action: () -> Unit
    ): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundDrawable(rounded(Color.WHITE, 18))
            isClickable = true
            isFocusable = true

            setOnClickListener {
                action()
            }

            addView(
                label(title, 17f, dark).apply {
                    typeface = Typeface.DEFAULT_BOLD
                }
            )

            addView(space(7))
            addView(label(description, 12f, gray))
        }
    }

    private fun label(
        value: String,
        size: Float,
        color: Int
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
        }
    }

    private fun rounded(
        color: Int,
        radius: Int
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun space(height: Int): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                1,
                dp(height)
            )
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
