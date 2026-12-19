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
    private lateinit var incomeCardText: TextView
    private lateinit var expenseCardText: TextView
    private lateinit var balanceCardText: TextView
    private lateinit var historyContainer: LinearLayout
    private lateinit var bottomNavigation: LinearLayout
    private lateinit var screenContainer: FrameLayout
    private lateinit var homeScreen: LinearLayout
    private var selectedTab = 0

    private var isDarkTheme = false

    private val green = Color.rgb(32, 160, 105)
    private val darkGreen = Color.rgb(35, 45, 40)
    private val red = Color.rgb(210, 65, 65)

    private var dark = Color.rgb(35, 45, 40)
    private var gray = Color.rgb(125, 135, 130)
    private var bgColor = Color.rgb(246, 249, 247)
    private var cardColor = Color.WHITE

    private fun applyThemeColors() {
        isDarkTheme = prefs.getBoolean("dark_theme", false)
        if (isDarkTheme) {
            bgColor = Color.rgb(18, 38, 31)
            cardColor = Color.rgb(35, 57, 47)
            dark = Color.rgb(245, 248, 246)
            gray = Color.rgb(175, 193, 182)
        } else {
            bgColor = Color.rgb(246, 249, 247)
            cardColor = Color.WHITE
            dark = darkGreen
            gray = Color.rgb(125, 135, 130)
        }
    }

    private data class Operation(
        var amount: Double,
        var type: String,
        val date: Long,
        var name: String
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
        applyThemeColors()
        total = prefs.getFloat("total", 0f).toDouble()
        savings = prefs.getFloat("savings", 0f).toDouble()
        goal = prefs.getFloat("goal", 0f).toDouble()

        loadOperations()

        window.statusBarColor = bgColor
        window.navigationBarColor = bgColor
        window.decorView.systemUiVisibility =
            if (isDarkTheme) 0 else
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val compactHome = resources.configuration.screenHeightDp < 900

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(if (compactHome) 12 else 20), dp(10), dp(if (compactHome) 10 else 16))
            setBackgroundColor(bgColor)
        }


        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val header = TextView(this).apply {
            text = "Сберегай"
            textSize = 28f
            setTextColor(dark)
            typeface = Typeface.DEFAULT_BOLD
        }

        headerRow.addView(header, LinearLayout.LayoutParams(0, -2, 1f))

        val menuButton = TextView(this).apply {
            text = "☰"
            textSize = 28f
            setTextColor(dark)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(4), dp(4), dp(4))
            setOnClickListener {
                Toast.makeText(this@MainActivity, "Дополнительные функции появятся здесь", Toast.LENGTH_SHORT).show()
            }
        }

        headerRow.addView(menuButton)
        content.addView(headerRow)

        val subtitle = label(
            "ТВОИ ДЕНЬГИ ПОД КОНТРОЛЕМ",
            12f,
            gray
        )

        subtitle.setPadding(0, dp(3), 0, dp(if (compactHome) 12 else 22))
        content.addView(subtitle)

        // Карточка расходов: месяц и неделя

        val mainCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(if (compactHome) 12 else 18), dp(if (compactHome) 12 else 18), dp(if (compactHome) 12 else 18), dp(if (compactHome) 12 else 18))
            setBackgroundDrawable(rounded(green, 22))
        }

        mainCard.addView(
            label("МОИ РАСХОДЫ", 12f, Color.WHITE)
        )

        mainCard.addView(space(if (compactHome) 8 else 15))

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
            textSize = if (compactHome) 25f else 29f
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
            setPadding(dp(if (compactHome) 8 else 12), 0, 0, 0)
        }

        weekColumn.addView(
            label("ЗА НЕДЕЛЮ", 11f, Color.WHITE)
        )

        weekText = TextView(this).apply {
            textSize = if (compactHome) 16f else 19f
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
            LinearLayout.LayoutParams(dp(1), dp(if (compactHome) 42 else 55))
        )

        statistics.addView(
            weekColumn,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        mainCard.addView(statistics)

        content.addView(mainCard)
        content.addView(space(if (compactHome) 10 else 18))

        // Карточки доходов и расходов

        val cards = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val incomeCard = makeCard("Доходы", "Записывай поступления") {
            showHistory("income")
        }
        incomeCardText = label("", 12f, green)
        incomeCard.addView(space(7))
        incomeCard.addView(incomeCardText)

        cards.addView(
            incomeCard,
            LinearLayout.LayoutParams(0, dp(if (compactHome) 105 else 125), 1f).apply {
                marginEnd = dp(7)
            }
        )

        val expenseCard = makeCard("Расходы", "Записывай покупки") {
            showHistory("expense")
        }
        expenseCardText = label("", 12f, red)
        expenseCard.addView(space(7))
        expenseCard.addView(expenseCardText)

        cards.addView(
            expenseCard,
            LinearLayout.LayoutParams(0, dp(if (compactHome) 105 else 125), 1f).apply {
                marginStart = dp(7)
            }
        )

        content.addView(cards)
        content.addView(space(if (compactHome) 8 else 12))

        val savingsCard = makeCard("Накопления", "") {
            showSavingsDialog()
        }
        savingsCardText = label("", 12f, gray)
        savingsCard.addView(space(7))
        savingsCard.addView(savingsCardText)
        content.addView(savingsCard)
        content.addView(space(if (compactHome) 8 else 12))

        val balanceCard = makeCard("Остаток за месяц", "Доходы минус расходы") { }
        balanceCardText = label("", if (compactHome) 19f else 22f, green)
        balanceCardText.typeface = Typeface.DEFAULT_BOLD
        balanceCard.addView(space(7))
        balanceCard.addView(balanceCardText)
        content.addView(balanceCard)
        content.addView(space(if (compactHome) 12 else 20))

        // Кнопки добавления дохода и расхода

        val addIncomeButton = TextView(this).apply {
            text = "+  Добавить доход"
            textSize = if (compactHome) 15f else 17f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setBackgroundDrawable(rounded(green, 16))
            setPadding(dp(11), dp(if (compactHome) 10 else 15), dp(11), dp(if (compactHome) 10 else 15))
            setOnClickListener { showIncomeDialog() }
        }
        content.addView(addIncomeButton)
        content.addView(space(if (compactHome) 6 else 8))

        val addButton = TextView(this).apply {
            text = "+  Добавить расход"
            textSize = if (compactHome) 15f else 17f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setBackgroundDrawable(rounded(green, 16))
            setPadding(dp(11), dp(if (compactHome) 10 else 17), dp(11), dp(if (compactHome) 10 else 17))

            setOnClickListener {
                showExpenseDialog()
            }
        }

        content.addView(addButton)
        content.addView(space(if (compactHome) 12 else 25))

        historyContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(12), 0, dp(10))
        }

        homeScreen = content

        screenContainer = FrameLayout(this)
        screenContainer.addView(
            homeScreen,
            FrameLayout.LayoutParams(-1, -1)
        )

        root.addView(
            screenContainer,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        bottomNavigation = createBottomNavigation()
        root.addView(
            bottomNavigation,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(64)
            )
        )

        setContentView(root)

        updateScreen()

        if (prefs.getBoolean("restore_settings_after_recreate", false)) {
            prefs.edit().remove("restore_settings_after_recreate").apply()
            showSettingsScreen()
        }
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
                        item.getLong("date"),
                        item.optString("name", when (item.optString("type")) {
                            "expense" -> "Расход"
                            "income" -> "Доход"
                            "saving" -> "Пополнение накоплений"
                            else -> "Операция"
                        })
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
            item.put("name", operation.name)

            array.put(item)
        }

        prefs.edit()
            .putString("operations", array.toString())
            .apply()
    }

    private fun addOperation(amount: Double, type: String, name: String) {
        operations.add(
            0,
            Operation(amount, type, System.currentTimeMillis(), name)
        )
        saveOperations()
    }

    private fun getMonthIncome(): Double {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val start = calendar.timeInMillis
        return operations.filter { it.type == "income" && it.date >= start }.sumOf { it.amount }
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

        incomeCardText.text = "За месяц: ${money(getMonthIncome())}"
        expenseCardText.text = "За месяц: ${money(getMonthExpenses())}"

        savingsCardText.text =
            "Накоплено: ${money(savings)}\nЦель: ${
                if (goal > 0) money(goal) else "не задана"
            }"

        val balance = getMonthIncome() - getMonthExpenses()
        balanceCardText.text = money(balance)
        balanceCardText.setTextColor(if (balance < 0) red else green)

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
        operation.name,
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

            addHistoryRow("Старая операция", line, color, "Старая операция")
        }
    }

    private fun addHistoryRow(
    name: String,
    text: String,
    color: Int,
    date: String
) {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(13), dp(14), dp(13))
        setBackgroundDrawable(rounded(cardColor, 18))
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
        label(name, 14f, dark).apply {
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

    private fun showHistory(typeFilter: String? = null) {
        selectNavigationTab(3)
        screenContainer.removeAllViews()

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(24), 0, dp(20))
            setBackgroundColor(bgColor)
        }

        val titleText = when (typeFilter) {
            "income" -> "Доходы"
            "expense" -> "Расходы"
            "saving" -> "Накопления"
            else -> "История"
        }

        val header = FrameLayout(this)

        val back = label("←", 28f, dark).apply {
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            setOnClickListener { showHomeScreen() }
        }

        header.addView(
            back,
            FrameLayout.LayoutParams(dp(44), dp(44), Gravity.START or Gravity.CENTER_VERTICAL)
        )

        val centeredTitle = label(titleText, 25f, dark).apply {
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        header.addView(
            centeredTitle,
            FrameLayout.LayoutParams(-2, -2, Gravity.CENTER)
        )

        page.addView(header, LinearLayout.LayoutParams(-1, dp(44)))
        page.addView(space(12))

        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val filtered = operations.withIndex()
            .filter { typeFilter == null || it.value.type == typeFilter }

        if (filtered.isEmpty()) {
            list.addView(label("Пока операций нет", 14f, gray))
        } else {
            filtered.forEach { indexed ->
                val index = indexed.index
                val operation = indexed.value

                val color = when (operation.type) {
                    "expense" -> red
                    "saving" -> Color.rgb(45, 115, 210)
                    else -> green
                }

                val sign = if (operation.type == "expense") "−" else "+"

                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(10), dp(8), dp(8), dp(8))
                    background = rounded(cardColor, 16)
                }

                val info = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_VERTICAL
                }

                info.addView(label(operation.name, 14f, dark).apply {
                    typeface = Typeface.DEFAULT_BOLD
                    maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                })

                info.addView(label(formatDate(operation.date), 10f, gray))

                row.addView(info, LinearLayout.LayoutParams(0, -2, 1f))

                val rightSide = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }

                rightSide.addView(
                    label("$sign ${money(operation.amount)}", 14f, color).apply {
                        typeface = Typeface.DEFAULT_BOLD
                        maxLines = 1
                    }
                )

                val actions = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }

                actions.addView(
                    label("✏", 19f, dark).apply {
                        gravity = Gravity.CENTER
                        isClickable = true
                        isFocusable = true
                        contentDescription = "Изменить операцию"
                        setOnClickListener { showOperationEditor(index) }
                    },
                    LinearLayout.LayoutParams(dp(34), dp(38))
                )

                actions.addView(
                    label("🗑", 18f, red).apply {
                        gravity = Gravity.CENTER
                        isClickable = true
                        isFocusable = true
                        contentDescription = "Удалить операцию"
                        setOnClickListener {
                            deleteOperation(index)
                            showHistory(typeFilter)
                        }
                    },
                    LinearLayout.LayoutParams(dp(34), dp(38))
                )

                rightSide.addView(
                    actions,
                    LinearLayout.LayoutParams(-2, -2).apply {
                        marginStart = dp(6)
                    }
                )

                row.addView(rightSide, LinearLayout.LayoutParams(-2, -2))

                list.addView(
                    row,
                    LinearLayout.LayoutParams(-1, -2).apply {
                        bottomMargin = dp(8)
                    }
                )
            }
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(list)
        }

        page.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        screenContainer.addView(
            page,
            FrameLayout.LayoutParams(-1, -1)
        )
    }

    private fun showHomeScreen() {
        selectNavigationTab(0)
        screenContainer.removeAllViews()
        screenContainer.addView(
            homeScreen,
            FrameLayout.LayoutParams(-1, -1)
        )
    }

    private fun showSettingsScreen() {
        selectNavigationTab(4)
        screenContainer.removeAllViews()

        val settings = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(24), 0, dp(20))
            setBackgroundColor(bgColor)
        }

        val title = TextView(this).apply {
            text = "Настройки"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(dark)
        }
        settings.addView(title)

        settings.addView(space(24))

        val themeTitle = label("Оформление приложения", 16f, dark)
        settings.addView(themeTitle)
        settings.addView(space(10))

        settings.addView(createSettingsSelector(
            listOf("☀ Светлая", "☾ Тёмная"),
            if (isDarkTheme) 1 else 0
        ) { selected ->
            prefs.edit()
                .putBoolean("dark_theme", selected == 1)
                .putBoolean("restore_settings_after_recreate", true)
                .apply()
            recreate()
        })

        settings.addView(space(28))

        val reminderTitle = label("Уведомления", 16f, dark)
        settings.addView(reminderTitle)
        settings.addView(space(10))

        val reminderEnabled = prefs.getBoolean("reminder_enabled", false)

        settings.addView(createSettingsSelector(
            listOf("Включены", "Выключены"),
            if (reminderEnabled) 0 else 1
        ) { selected ->
            val enabled = selected == 0
            prefs.edit().putBoolean("reminder_enabled", enabled).apply()

            if (enabled) {
                ReminderScheduler.schedule(this)
            } else {
                ReminderScheduler.cancel(this)
            }

            showSettingsScreen()
        })

        screenContainer.addView(
            settings,
            FrameLayout.LayoutParams(-1, -1)
        )
    }

    private fun createSettingsSelector(
        options: List<String>,
        selectedIndex: Int,
        onSelect: (Int) -> Unit
    ): LinearLayout {
        val selector = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(4), dp(4), dp(4))
            background = rounded(cardColor, 30)
        }

        options.forEachIndexed { index, option ->
            val item = TextView(this).apply {
                text = option
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(13), dp(8), dp(13))
                setTextColor(if (index == selectedIndex) Color.WHITE else dark)
                background = if (index == selectedIndex) {
                    rounded(green, 30)
                } else {
                    rounded(cardColor, 30)
                }
                setOnClickListener {
                    if (index != selectedIndex) onSelect(index)
                }
            }

            selector.addView(
                item,
                LinearLayout.LayoutParams(0, -2, 1f)
            )
        }

        return selector
    }

    private fun selectNavigationTab(index: Int) {
        selectedTab = index
        if (::bottomNavigation.isInitialized) {
            for (i in 0 until bottomNavigation.childCount) {
                val item = bottomNavigation.getChildAt(i) as? TextView
                item?.setTextColor(if (i == selectedTab) green else gray)
            }
        }
    }

    private fun createBottomNavigation(): LinearLayout {
        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(cardColor)
        }

        val items = listOf(
            "⌂\nГлавная",
            "▦\nQR-код",
            "▣\nБонус карты",
            "☷\nИстория",
            "⚙\nНастройки"
        )

        items.forEachIndexed { index, title ->
            val item = TextView(this).apply {
                text = title
                textSize = 11f
                gravity = Gravity.CENTER
                setTextColor(if (index == selectedTab) green else gray)
                setPadding(dp(2), dp(6), dp(2), dp(6))
                setOnClickListener {
                    when (index) {
                        0 -> showHomeScreen()
                        1 -> {
                            selectNavigationTab(1)
                            Toast.makeText(this@MainActivity, "QR-код появится позже", Toast.LENGTH_SHORT).show()
                        }
                        2 -> {
                            selectNavigationTab(2)
                            Toast.makeText(this@MainActivity, "Раздел «Бонус карты» появится позже", Toast.LENGTH_SHORT).show()
                        }
                        3 -> showHistory()
                        4 -> showSettingsScreen()
                    }
                }
            }
            navigation.addView(
                item,
                LinearLayout.LayoutParams(0, -1, 1f)
            )
        }

        return navigation
    }

    private fun showOperationEditor(index: Int) {
        if (index !in operations.indices) return
        val operation = operations[index]
        val dialog = createDialog()
        val content = dialogContent()
        content.addView(label("Редактировать операцию", 21f, dark).apply {
            typeface = Typeface.DEFAULT_BOLD
        })
        content.addView(space(12))
        content.addView(label("Название", 13f, gray))
        val nameInput = EditText(this).apply {
            setSingleLine(true)
            setText(operation.name)
            setTextColor(dark)
            background = rounded(if (isDarkTheme) Color.rgb(25, 46, 37) else Color.rgb(240, 245, 241), 12)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        content.addView(nameInput, LinearLayout.LayoutParams(-1, dp(50)))
        content.addView(space(10))
        content.addView(label("Сумма", 13f, gray))
        val amountInput = EditText(this).apply {
            inputType = 8194
            setSingleLine(true)
            setText(operation.amount.toString())
            setTextColor(dark)
            background = rounded(if (isDarkTheme) Color.rgb(25, 46, 37) else Color.rgb(240, 245, 241), 12)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        content.addView(amountInput, LinearLayout.LayoutParams(-1, dp(50)))
        content.addView(space(15))
        content.addView(dialogButton("Сохранить") {
            val name = nameInput.text.toString().trim()
            val amount = amountInput.text.toString().replace(",", ".").toDoubleOrNull()
            if (name.isBlank() || amount == null || amount <= 0) {
                Toast.makeText(this, "Проверь название и сумму", Toast.LENGTH_SHORT).show()
            } else {
                operation.name = name
                operation.amount = amount
                // Дата намеренно не меняется при редактировании.
                saveOperations()
                recalculateSavings()
                updateScreen()
                dialog.dismiss()
                Toast.makeText(this, "Операция изменена", Toast.LENGTH_SHORT).show()
            }
        })
        content.addView(space(8))
        content.addView(dialogButton("Отмена", if (isDarkTheme) Color.rgb(54, 78, 66) else Color.rgb(235, 242, 237)) {
            dialog.dismiss()
        }.apply { setTextColor(dark) })
        dialog.setContentView(content)
        showDialogWindow(dialog)
    }

    private fun deleteOperation(index: Int) {
        if (index !in operations.indices) return
        operations.removeAt(index)
        saveOperations()
        recalculateSavings()
        updateScreen()
        Toast.makeText(this, "Операция удалена", Toast.LENGTH_SHORT).show()
    }

    private fun recalculateSavings() {
        savings = operations.filter { it.type == "saving" }.sumOf { it.amount }
        prefs.edit().putFloat("savings", savings.toFloat()).apply()
    }

    // Добавление обычного дохода

    private fun showIncomeDialog() {
        showNamedAmountDialog("Новый доход", "Сколько получил?", "Например, 15000", "Доход") { name, amount ->
            addOperation(amount, "income", name)
            updateScreen()
            Toast.makeText(this, "Доход сохранён!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showExpenseDialog() {
        showNamedAmountDialog("Новый расход", "Сколько потратил?", "Например, 200", "Расход") { name, amount ->
            total += amount
            prefs.edit().putFloat("total", total.toFloat()).apply()
            addOperation(amount, "expense", name)
            updateScreen()
            Toast.makeText(this, "Расход сохранён", Toast.LENGTH_SHORT).show()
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
            dialogButton("История пополнений") {
                dialog.dismiss()
                showHistory("saving")
            }
        )

        content.addView(space(8))

        content.addView(
            dialogButton("Изменить цель", if (isDarkTheme) Color.rgb(54, 78, 66) else Color.rgb(235, 242, 237)) {
                dialog.dismiss()
                showGoalDialog()
            }.apply {
                setTextColor(dark)
            }
        )

        content.addView(space(8))

        content.addView(
            dialogButton("Закрыть", if (isDarkTheme) Color.rgb(54, 78, 66) else Color.rgb(235, 242, 237)) {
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
        showNamedAmountDialog("Новое накопление", "Сколько добавить?", "Например, 1000", "Пополнение накоплений") { name, amount ->
            savings += amount
            prefs.edit().putFloat("savings", savings.toFloat()).apply()
            addOperation(amount, "saving", name)
            updateScreen()
            Toast.makeText(this, "Накопление сохранено!", Toast.LENGTH_SHORT).show()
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

    private fun showNamedAmountDialog(
        title: String,
        message: String,
        hint: String,
        defaultName: String,
        onSave: (String, Double) -> Unit
    ) {
        val dialog = createDialog()
        val content = dialogContent()
        content.addView(label(title, 22f, dark).apply { typeface = Typeface.DEFAULT_BOLD })
        content.addView(space(8))
        content.addView(label(message, 14f, gray))
        content.addView(space(12))
        val nameInput = EditText(this).apply {
            this.hint = "Название операции"
            setText(defaultName)
            setSingleLine(true)
            setTextColor(dark)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(if (isDarkTheme) Color.rgb(25, 46, 37) else Color.rgb(240, 245, 241), 12)
        }
        content.addView(nameInput, LinearLayout.LayoutParams(-1, dp(50)))
        content.addView(space(8))
        val amountInput = EditText(this).apply {
            this.hint = hint
            inputType = 8194
            setSingleLine(true)
            setTextColor(dark)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(if (isDarkTheme) Color.rgb(25, 46, 37) else Color.rgb(240, 245, 241), 12)
        }
        content.addView(amountInput, LinearLayout.LayoutParams(-1, dp(50)))
        content.addView(space(15))
        content.addView(dialogButton("Сохранить") {
            val name = nameInput.text.toString().trim()
            val amount = amountInput.text.toString().replace(",", ".").toDoubleOrNull()
            if (name.isBlank() || amount == null || amount <= 0) {
                Toast.makeText(this, "Введи название и корректную сумму", Toast.LENGTH_SHORT).show()
            } else {
                dialog.dismiss()
                onSave(name, amount)
            }
        })
        content.addView(space(8))
        content.addView(dialogButton("Отмена", if (isDarkTheme) Color.rgb(54, 78, 66) else Color.rgb(235, 242, 237)) { dialog.dismiss() }.apply { setTextColor(dark) })
        dialog.setContentView(content)
        showDialogWindow(dialog)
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
            background = rounded(if (isDarkTheme) Color.rgb(25, 46, 37) else Color.rgb(240, 245, 241), 12)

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
            dialogButton("Отмена", if (isDarkTheme) Color.rgb(54, 78, 66) else Color.rgb(235, 242, 237)) {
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
                rounded(cardColor, 22)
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
                resources.displayMetrics.widthPixels - dp(8),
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
            setBackgroundDrawable(rounded(cardColor, 18))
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
