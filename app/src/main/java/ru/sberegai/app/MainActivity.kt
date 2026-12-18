package ru.sberegai.app

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private var total = 0
    private lateinit var totalText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 40)
        }

        val title = TextView(this).apply {
            text = "Сберегай"
            textSize = 30f
        }

        totalText = TextView(this).apply {
            text = "Потрачено: 0 ₽"
            textSize = 22f
        }

        val button = Button(this).apply {
            text = "Добавить расход"
            setOnClickListener {
                total += 100
                totalText.text = "Потрачено: $total ₽"
                Toast.makeText(this@MainActivity, "Расход добавлен", Toast.LENGTH_SHORT).show()
            }
        }

        layout.addView(title)
        layout.addView(totalText)
        layout.addView(button)

        setContentView(layout)
    }
}
