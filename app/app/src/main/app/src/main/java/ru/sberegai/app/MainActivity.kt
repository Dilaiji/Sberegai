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
    private lateinit var totalText: TextView
    private lateinit var historyText: TextView

    private val green = Color.rgb(22, 134, 83)
    private val dark = Color.rgb(35, 45, 40)
    private val gray = Color.rgb(120, 130, 125)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(20))
            setBackgroundColor(Color.rgb(247, 250, 248))
        }

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val title = TextView(this).apply {
            text = "Сберегай"
            textSize = 30f
            setTextColor(green)
            setTypeface(null, Typeface.BOLD)
        }

        content.addView(title)
        content.addView(space(28))

        content.addView(label("МОИ РАСХОДЫ ЗА МЕСЯЦ"))

        totalText = TextView(this).apply {
            text = "0 ₽"
            textSize = 34f
            setTextColor(dark)
            setTypeface(null, Typeface.BOLD)
        }

        content.addView(totalText)
        content.addView(space(22))

        val cards = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        cards.addView(makeCard("Расходы", "0 ₽"), weight())
        cards.addView(space(12))
        cards.addView(makeCard("Накопления", "0 ₽"), weight())

        content.addView(cards)
        content.addView(space(25))

        val addButton = Button(this).apply {
            text = "+  Добавить расход"
            textSize = 17f
            setTextColor(Color.WHITE)
            background = rounded(green, 16)
            isAllCaps = false
            setOnClickListener { showExpenseDialog() }
        }

        content.addView(addButton)
        content.addView(space(28))

        content.addView(label("ПОСЛЕДНИЕ ОПЕРАЦИИ"))

        historyText = TextView(this).apply {
            text = "Пока расходов нет"
            textSize = 16f
            setTextColor(gray)
            setPadding(0, dp(14), 0, dp(14))
        }

        content.addView(historyText)

        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
    }

    private fun showExpenseDialog() {
        val input = EditText(this).apply {
            hint = "Например, 500"
            inputType = 8194
        }

        AlertDialog.Builder(this)
            .setTitle("Новый расход")
            .setMessage("Введите сумму в рублях")
            .setView(input)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Добавить") { _, _ ->
                val amount = input.text.toString()
                    .replace(",", ".").toDoubleOrNull()

                if (amount != null && amount > 0) {
                    total += amount
                    totalText.text = String.format("%.2f ₽", total)
                    historyText.text = "Расходы добавлены"
                } else {
                    Toast.makeText(
                        this,
                        "Введите правильную сумму",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .show()
    }

    private fun makeCard(name: String, value: String): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(16), dp(14), dp(16))
            background = rounded(Color.WHITE, 16)
        }

        card.addView(label(name))

        val amount = TextView(this).apply {
            text = value
            textSize = 22f
            setTextColor(dark)
            setTypeface(null, Typeface.BOLD)
        }

        card.addView(space(8))
        card.addView(amount)
        return card
    }

    private fun label(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 12f
            setTextColor(gray)
        }
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun space(height: Int): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(height)
            )
        }
    }

    private fun weight(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f
        )
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
