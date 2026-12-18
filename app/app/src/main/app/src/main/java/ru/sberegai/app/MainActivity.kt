package ru.sberegai.app

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {

    private var totalSpent = 0.0
    private lateinit var spentText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 35, 24, 24)
            setBackgroundColor(Color.rgb(245, 249, 245))
        }

        val title = TextView(this).apply {
            text = "Сберегай 💚"
            textSize = 30f
            setTextColor(Color.rgb(30, 120, 65))
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "Твои деньги под контролем"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.DKGRAY)
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(20, 25, 20, 25)
            setBackgroundColor(Color.WHITE)
        }

        val label = TextView(this).apply {
            text = "Всего потрачено"
            textSize = 18f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
        }

        spentText = TextView(this).apply {
            text = "0 ₽"
            textSize = 34f
            setTextColor(Color.rgb(30, 120, 65))
            gravity = Gravity.CENTER
        }

        val addButton = Button(this).apply {
            text = "+ Добавить расход"
            textSize = 17f
            setOnClickListener { showExpenseDialog() }
        }

        val info = TextView(this).apply {
            text = "Каждый рубль под контролем!\n\nСкоро здесь появятся статистика,\nцели накопления и сравнение цен."
            textSize = 16f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
            setPadding(10, 35, 10, 10)
        }

        card.addView(label)
        card.addView(spentText)

        root.addView(title)
        root.addView(subtitle)
        root.addView(card, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 180
        ).apply { topMargin = 30 })

        root.addView(addButton, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 25 })

        root.addView(info)

        setContentView(root)
    }

    private fun showExpenseDialog() {
        val input = EditText(this).apply {
            hint = "Например, 500"
            inputType = 8194
        }

        AlertDialog.Builder(this)
            .setTitle("Добавить расход")
            .setView(input)
            .setPositiveButton("Сохранить") { _, _ ->
                val amount = input.text.toString()
                    .replace(",", ".").toDoubleOrNull()

                if (amount != null && amount > 0) {
                    totalSpent += amount
                    spentText.text = String.format("%.2f ₽", totalSpent)
                } else {
                    Toast.makeText(
                        this, "Введи корректную сумму",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}
