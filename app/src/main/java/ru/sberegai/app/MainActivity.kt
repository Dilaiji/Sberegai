package ru.sberegai.app

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.Window
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {

    private var total = 0.0
    private var savings = 0.0
    private var goal = 0.0

    private val prefs by lazy {
        getSharedPreferences("sberegai_data", MODE_PRIVATE)
    }

    private lateinit var monthText: TextView
    private lateinit var weekText: TextView
    private lateinit var savingsCardText: TextView
    private lateinit var historyContainer: LinearLayout

    private val green = Color.rgb(32, 160, 105)
    private val dark = Color.rgb(35, 45, 40)
    private val gray = Color.rgb(125, 135, 130)
    private val red = Color.rgb(210, 65, 65)
    private val bgColor = Color.rgb(246, 249, 247)

    private data class Operation(
        val amount: Double,
        val type: String,
        val date: Long
    )

    private val operations = mutableListOf<Operation>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
    requestPermissions(
        arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
        1002
    )
}

ReminderScheduler.schedule(this)
        total = prefs.getFloat("total", 0f).toDouble()
        savings = prefs.getFloat("savings", 0f).toDouble()
        goal = prefs.getFloat("goal", 0f).toDouble()

        loadOperations()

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

        val subtitle = label(
            "ТВОИ ДЕНЬГИ ПОД КОНТРОЛЕМ",
            12f,
            gray
        )

        subtitle.setPadding(0, dp(5), 0, dp(22))
        content.addView(subtitle)

        // Карточка расходов: месяц и неделя

        val mainCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            setBackgroundDrawable(rounded(green, 22))
        }

        mainCard.addView(
            label("МОИ РАСХОДЫ", 12f, Color.WHITE)
        )

        mainCard.addView(space(15))

        val statistics = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val monthColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        monthColumn.addView(
            label("ЗА МЕСЯЦ", 12f, Color.WHITE)
        )

        monthText = TextView(this).apply {
            textSize = 29f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(7), 0, 0)
        }

        monthColumn.addView(monthText)

        val divider = View(this).apply {
            setBackgroundColor(Color.argb(120, 255, 255, 255))
        }

        val weekColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }

        weekColumn.addView(
            label("ЗА НЕДЕЛЮ", 11f, Color.WHITE)
        )

        weekText = TextView(this).apply {
            textSize = 19f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(7), 0, 0)
        }

        weekColumn.addView(weekText)

        statistics.addView(
            monthColumn,
            LinearLayout.LayoutParams(0, -2, 2f)
        )

        statistics.addView(
            divider,
            LinearLayout.LayoutParams(dp(1), dp(55))
        )

        statistics.addView(
            weekColumn,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        mainCard.addView(statistics)

        content.addView(mainCard)
        content.addView(space(18))

        // Карточки

        val cards = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        cards.addView(
            makeCard("Расходы", "Записывай покупки") {
                showHistory()
            },
            LinearLayout.LayoutParams(0, dp(125), 1f).apply {
                marginEnd = dp(7)
            }
        )

        val savingsCard = makeCard(
            "Накопления",
            ""
        ) {
            showSavingsDialog()
        }

        savingsCardText = label("", 12f, gray)

        savingsCard.addView(space(7))
        savingsCard.addView(savingsCardText)

        cards.addView(
            savingsCard,
            LinearLayout.LayoutParams(0, dp(125), 1f).apply {
                marginStart = dp(7)
            }
        )

        content.addView(cards)
        content.addView(space(20))

        // Кнопка добавления расхода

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

        historyContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(12), 0, dp(10))
        }

        content.addView(historyContainer)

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

        updateScreen()
    }

    // Загрузка новых операций

    private fun loadOperations() {
        operations.clear()

        val saved = prefs.getString("operations", "[]") ?: "[]"

        try {
            val array = JSONArray(saved)

            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)

                operations.add(
                    Operation(
                        item.getDouble("amount"),
                        item.getString("type"),
                        item.getLong("date")
                    )
                )
            }
        } catch (_: Exception) {
            operations.clear()
        }
    }

    // Сохранение операций

    private fun saveOperations() {
        val array = JSONArray()

        for (operation in operations) {
            val item = JSONObject()

            item.put("amount", operation.amount)
            item.put("type", operation.type)
            item.put("date", operation.date)

            array.put(item)
        }

        prefs.edit()
            .putString("operations", array.toString())
            .apply()
    }

    private fun addOperation(amount: Double, type: String) {
        operations.add(
            0,
            Operation(
                amount,
                type,
                System.currentTimeMillis()
            )
        )

        saveOperations()
    }

    // Подсчёт расходов

    private fun getMonthExpenses(): Double {
        val calendar = Calendar.getInstance()

        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val start = calendar.timeInMillis

        return operations
            .filter {
                it.type == "expense" && it.date >= start
            }
            .sumOf { it.amount }
    }

    private fun getWeekExpenses(): Double {
        val calendar = Calendar.getInstance()

        calendar.firstDayOfWeek = Calendar.MONDAY
        calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val start = calendar.timeInMillis

        return operations
            .filter {
                it.type == "expense" && it.date >= start
            }
            .sumOf { it.amount }
    }

    // Обновление главного экрана

    private fun updateScreen() {
        monthText.text = money(getMonthExpenses())
        weekText.text = money(getWeekExpenses())

        savingsCardText.text =
            "Накоплено: ${money(savings)}\nЦель: ${
                if (goal > 0) money(goal) else "не задана"
            }"

        updateHistory()
    }

    // История операций

    private fun updateHistory() {
        historyContainer.removeAllViews()

        val oldHistory = prefs.getString("history", "") ?: ""

        val oldLines = oldHistory
            .lines()
            .filter { it.isNotBlank() }

        if (operations.isEmpty() && oldLines.isEmpty()) {
            historyContainer.addView(
                label("Пока операций нет", 14f, gray)
            )
            return
        }

        for (operation in operations) {
    val color = when (operation.type) {
        "expense" -> red
        "saving" -> Color.rgb(45, 115, 210)
        else -> green
    }

    val sign = if (operation.type == "expense") "−" else "+"

    addHistoryRow(
        "$sign ${money(operation.amount)}",
        color,
        formatDate(operation.date)
    )
}

        // Старые операции без дат сохраняются в истории

        for (line in oldLines) {
            val color = when {
                line.trim().startsWith("−") -> red
                line.trim().startsWith("-") -> red
                line.trim().startsWith("+") -> green
                else -> gray
            }

            addHistoryRow(line, color, "Старая операция")
        }
    }

    private fun addHistoryRow(
    text: String,
    color: Int,
    date: String
) {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(13), dp(14), dp(13))
        setBackgroundDrawable(rounded(Color.WHITE, 18))
    }

    val icon = TextView(this).apply {
        this.text = when {
            color == red -> "−"
            color == green -> "+"
            else -> "•"
        }
        textSize = 23f
        gravity = Gravity.CENTER
        setTextColor(color)
        typeface = Typeface.DEFAULT_BOLD
        setBackgroundDrawable(rounded(
            Color.argb(28,
                Color.red(color),
                Color.green(color),
                Color.blue(color)
            ), 14
        ))
    }

    row.addView(
        icon,
        LinearLayout.LayoutParams(dp(42), dp(42))
    )

    val details = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(12), 0, 0, 0)
    }

    details.addView(
        label(
            when {
                color == red -> "Расход"
                color == green -> "Пополнение"
                else -> "Операция"
            },
            14f,
            dark
        ).apply {
            typeface = Typeface.DEFAULT_BOLD
        }
    )

    details.addView(label(date, 11f, gray))

    row.addView(
        details,
        LinearLayout.LayoutParams(0, -2, 1f)
    )

    row.addView(
        label(text, 15f, color).apply {
            typeface = Typeface.DEFAULT_BOLD
        }
    )

    historyContainer.addView(
        row,
        LinearLayout.LayoutParams(
            -1,
            -2
        ).apply {
            bottomMargin = dp(9)
        }
    )
}

    private fun showHistory() {
        val dialog = createDialog()

        val content = dialogContent()

        content.addView(
            label("Все операции", 22f, dark).apply {
                typeface = Typeface.DEFAULT_BOLD
            }
        )

        content.addView(space(15))

        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        if (operations.isEmpty() &&
            (prefs.getString("history", "") ?: "").isBlank()
        ) {
            list.addView(
                label("Пока операций нет", 14f, gray)
            )
        } else {
            for (operation in operations) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(0, dp(8), 0, dp(8))
                }

                val sign = if (operation.type == "expense") "−" else "+"

                val color = if (operation.type == "expense") red else green

                row.addView(
                    label(
                        "$sign ${money(operation.amount)}",
                        17f,
                        color
                    ).apply {
                        typeface = Typeface.DEFAULT_BOLD
                    }
                )

                row.addView(
                    label(formatDate(operation.date), 11f, gray)
                )

                list.addView(row)
            }

            val oldHistory = prefs.getString("history", "") ?: ""

            oldHistory.lines()
                .filter { it.isNotBlank() }
                .forEach { line ->
                    val color = when {
                        line.trim().startsWith("−") -> red
                        line.trim().startsWith("-") -> red
                        line.trim().startsWith("+") -> green
                        else -> gray
                    }

                    list.addView(
                        label(line, 14f, color).apply {
                            setPadding(0, dp(7), 0, dp(7))
                        }
                    )
                }
        }

        val scroll = ScrollView(this)
        scroll.addView(list)

        content.addView(
            scroll,
            LinearLayout.LayoutParams(
                -1,
                dp(300)
            )
        )

        content.addView(space(15))

        content.addView(
            dialogButton("Закрыть") {
                dialog.dismiss()
            }
        )

        dialog.setContentView(content)
        showDialogWindow(dialog)
    }

    
    // Добавление обычного дохода

    private fun showIncomeDialog() {
        showAmountDialog(
            "Новый доход",
            "Сколько получил?",
            "Например, 15000",
            "Сохранить"
        ) { amount ->
            addOperation(amount, "income")
            updateScreen()

            Toast.makeText(
                this,
                "Доход сохранён!",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Добавление расхода


    
    private fun showExpenseDialog() {
        showAmountDialog(
            "Новый расход",
            "Сколько потратил?",
            "Например, 200",
            "Добавить"
        ) { amount ->

            total += amount

            prefs.edit()
                .putFloat("total", total.toFloat())
                .apply()

            addOperation(amount, "expense")

            updateScreen()

            Toast.makeText(
                this,
                "Расход сохранён",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Окно накоплений

    private fun showSavingsDialog() {
        val dialog = createDialog()
        val content = dialogContent()

        content.addView(
            label("Мои накопления", 22f, dark).apply {
                typeface = Typeface.DEFAULT_BOLD
            }
        )

        content.addView(space(15))

        content.addView(
            label("Накоплено", 13f, gray)
        )

        content.addView(
            label(money(savings), 27f, green).apply {
                typeface = Typeface.DEFAULT_BOLD
            }
        )

        content.addView(space(12))

        content.addView(
            label(
                "Цель: ${
                    if (goal > 0) money(goal) else "ещё не задана"
                }",
                16f,
                dark
            )
        )

        if (goal > 0) {
            content.addView(space(10))

            val progress = (savings / goal * 100)
                .toInt()
                .coerceIn(0, 100)

            content.addView(
                label("Выполнено: $progress%", 13f, gray)
            )

            val progressBar = ProgressBar(
                this,
                null,
                android.R.attr.progressBarStyleHorizontal
            ).apply {
                max = 100
                this.progress = progress
                progressTintList =
                    android.content.res.ColorStateList.valueOf(green)
            }

            content.addView(
                progressBar,
                LinearLayout.LayoutParams(-1, dp(9))
            )
        }

        content.addView(space(20))

        content.addView(
            dialogButton("Добавить деньги") {
                dialog.dismiss()
                showSavingsAmountDialog()
            }
        )

        content.addView(space(8))

        content.addView(
            dialogButton("Изменить цель", Color.rgb(235, 242, 237)) {
                dialog.dismiss()
                showGoalDialog()
            }.apply {
                setTextColor(dark)
            }
        )

        content.addView(space(8))

        content.addView(
            dialogButton("Закрыть", Color.rgb(235, 242, 237)) {
                dialog.dismiss()
            }.apply {
                setTextColor(dark)
            }
        )

        dialog.setContentView(content)
        showDialogWindow(dialog)
    }

    // Пополнение накоплений

    private fun showSavingsAmountDialog() {
        showAmountDialog(
            "Новое накопление",
            "Сколько добавить?",
            "Например, 1000",
            "Сохранить"
        ) { amount ->

            savings += amount

            prefs.edit()
                .putFloat("savings", savings.toFloat())
                .apply()

            addOperation(amount, "saving")

            updateScreen()

            Toast.makeText(
                this,
                "Накопление сохранено!",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Изменение цели

    private fun showGoalDialog() {
        showAmountDialog(
            "Цель накопления",
            "Сколько хочешь накопить?",
            "Например, 50000",
            "Сохранить",
            if (goal > 0) goal.toString() else ""
        ) { amount ->

            goal = amount

            prefs.edit()
                .putFloat("goal", goal.toFloat())
                .apply()

            updateScreen()

            Toast.makeText(
                this,
                "Цель сохранена!",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Универсальное красивое окно ввода суммы

    private fun showAmountDialog(
        title: String,
        message: String,
        hint: String,
        buttonText: String,
        initialValue: String = "",
        onSave: (Double) -> Unit
    ) {
        val dialog = createDialog()
        val content = dialogContent()

        content.addView(
            label(title, 22f, dark).apply {
                typeface = Typeface.DEFAULT_BOLD
            }
        )

        content.addView(space(8))

        content.addView(
            label(message, 14f, gray)
        )

        content.addView(space(15))

        val input = EditText(this).apply {
            this.hint = hint
            inputType = 8194
            textSize = 17f
            setSingleLine(true)
            setTextColor(dark)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(Color.rgb(240, 245, 241), 12)

            if (initialValue.isNotBlank()) {
                setText(initialValue)
            }
        }

        content.addView(
            input,
            LinearLayout.LayoutParams(-1, dp(52))
        )

        content.addView(space(18))

        content.addView(
            dialogButton(buttonText) {
                val amount = input.text.toString()
                    .replace(",", ".")
                    .toDoubleOrNull()

                if (amount != null && amount > 0) {
                    dialog.dismiss()
                    onSave(amount)
                } else {
                    Toast.makeText(
                        this,
                        "Введи корректную сумму",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )

        content.addView(space(8))

        content.addView(
            dialogButton("Отмена", Color.rgb(235, 242, 237)) {
                dialog.dismiss()
            }.apply {
                setTextColor(dark)
            }
        )

        dialog.setContentView(content)
        showDialogWindow(dialog)
    }

    // Создание диалога

    private fun createDialog(): Dialog {
        return Dialog(this).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            window?.setBackgroundDrawable(
                ColorDrawable(Color.TRANSPARENT)
            )
        }
    }

    private fun dialogContent(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(22), dp(22), dp(22))
            setBackgroundDrawable(
                rounded(Color.WHITE, 22)
            )
        }
    }

    private fun showDialogWindow(dialog: Dialog) {
        dialog.show()

        dialog.window?.apply {
            setBackgroundDrawable(
                ColorDrawable(Color.TRANSPARENT)
            )

            setLayout(
                resources.displayMetrics.widthPixels - dp(40),
                -2
            )
        }
    }

    // Кнопка диалога

    private fun dialogButton(
        text: String,
        color: Int = green,
        action: () -> Unit
    ): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(12), dp(14), dp(12), dp(14))
            setBackgroundDrawable(rounded(color, 13))
            isClickable = true
            isFocusable = true

            setOnClickListener {
                action()
            }
        }
    }

    // Карточки главного экрана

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

            if (description.isNotBlank()) {
                addView(space(7))
                addView(label(description, 12f, gray))
            }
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

    private fun money(value: Double): String {
        return String.format(
            Locale.getDefault(),
            "%.2f ₽",
            value
        )
    }

    private fun formatDate(time: Long): String {
        return SimpleDateFormat(
            "dd.MM.yyyy, HH:mm",
            Locale.getDefault()
        ).format(Date(time))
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
