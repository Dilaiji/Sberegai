package ru.sberegai.app

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.*
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import android.graphics.Bitmap
import android.view.MotionEvent
import java.util.UUID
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
    private lateinit var selectedMonthText: TextView
    private lateinit var savingsAmountText: TextView
    private lateinit var savingsGoalText: TextView
    private lateinit var savingsPercentText: TextView
    private lateinit var savingsProgress: ProgressBar
    private lateinit var savingsProgressRow: LinearLayout
    private lateinit var historyContainer: LinearLayout
    private lateinit var overviewContainer: LinearLayout
    private lateinit var todayExpensesText: TextView
    private lateinit var categoryBreakdownContainer: LinearLayout
    private lateinit var limitCard: LinearLayout
    private lateinit var limitText: TextView
    private lateinit var comparisonCard: LinearLayout
    private lateinit var comparisonText: TextView
    private lateinit var bottomNavigation: LinearLayout
    private lateinit var screenContainer: FrameLayout
    private lateinit var homeScreen: LinearLayout
    private lateinit var homeScroll: ScrollView
    private var selectedTab = 0
    private val selectedMonth = Calendar.getInstance()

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
        var name: String,
        var category: String = "Прочее",
        var receiptQr: String? = null
    )

    private val operations = mutableListOf<Operation>()

    private data class LoyaltyCard(
        val id: String,
        var storeName: String,
        var cardNumber: String,
        var barcodeFormat: Int
    )

    private val loyaltyCards = mutableListOf<LoyaltyCard>()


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
        loadLoyaltyCards()

        window.statusBarColor = bgColor
        window.navigationBarColor = bgColor
        window.decorView.systemUiVisibility =
            if (isDarkTheme) 0 else
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR


        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(20), dp(10), dp(16))
            setBackgroundColor(if (isDarkTheme) Color.rgb(8, 23, 13) else Color.rgb(239, 248, 241))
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

        val bellButton = TextView(this).apply {
            text = "🔔"
            textSize = 21f
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(6), dp(8), dp(6))
            setOnClickListener {
                Toast.makeText(this@MainActivity, "Напоминания настраиваются в разделе «Настройки»", Toast.LENGTH_SHORT).show()
            }
        }
        headerRow.addView(bellButton)

        val menuButton = TextView(this).apply {
            text = "☰"
            textSize = 27f
            setTextColor(dark)
            gravity = Gravity.CENTER
            setPadding(dp(10), dp(4), dp(4), dp(4))
            setOnClickListener {
                Toast.makeText(this@MainActivity, "Дополнительные функции появятся здесь", Toast.LENGTH_SHORT).show()
            }
        }
        headerRow.addView(menuButton)
        content.addView(headerRow)
        content.addView(space(12))

        // Выбор месяца
        val monthSelector = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(2), dp(8), dp(2))
            setBackgroundDrawable(rounded(
                if (isDarkTheme) Color.rgb(19, 48, 30) else Color.rgb(218, 239, 222),
                14
            ))
        }

        val previousMonth = TextView(this).apply {
            text = "‹"
            textSize = 30f
            setTextColor(if (isDarkTheme) Color.rgb(235, 248, 238) else Color.rgb(28, 65, 39))
            gravity = Gravity.CENTER
            setOnClickListener { changeSelectedMonth(-1) }
        }
        monthSelector.addView(previousMonth, LinearLayout.LayoutParams(dp(48), dp(42)))

        selectedMonthText = TextView(this).apply {
            textSize = 16f
            setTextColor(if (isDarkTheme) Color.rgb(235, 248, 238) else Color.rgb(28, 65, 39))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        monthSelector.addView(selectedMonthText, LinearLayout.LayoutParams(0, dp(42), 1f))

        val nextMonth = TextView(this).apply {
            text = "›"
            textSize = 30f
            setTextColor(if (isDarkTheme) Color.rgb(235, 248, 238) else Color.rgb(28, 65, 39))
            gravity = Gravity.CENTER
            setOnClickListener { changeSelectedMonth(1) }
        }
        monthSelector.addView(nextMonth, LinearLayout.LayoutParams(dp(48), dp(42)))
        content.addView(monthSelector)
        content.addView(space(12))

        // Доходы и расходы
        val cards = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        fun makeSummaryCard(
            title: String,
            backgroundColor: Int,
            amountColor: Int,
            icon: String,
            onClick: () -> Unit
        ): LinearLayout {
            val isIncome = title == "Доходы"
    val cardBackground = if (isIncome) {
        if (isDarkTheme) Color.rgb(13, 57, 25) else Color.rgb(220, 243, 224)
    } else {
        if (isDarkTheme) Color.rgb(68, 29, 27) else Color.rgb(250, 226, 224)
    }
    val mainAmountColor = if (isIncome) {
        if (isDarkTheme) Color.rgb(105, 255, 125) else Color.rgb(24, 135, 62)
    } else {
        if (isDarkTheme) Color.rgb(255, 125, 120) else Color.rgb(195, 65, 60)
    }
    val mainTextColor = if (isDarkTheme) Color.WHITE else Color.rgb(35, 55, 42)

    val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(12), dp(10), dp(12))
                setBackgroundDrawable(rounded(cardBackground, 18))
                isClickable = true
                isFocusable = true
                setOnClickListener { onClick() }
            }

            val top = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val iconView = TextView(this).apply {
                text = icon
                textSize = 20f
                gravity = Gravity.CENTER
                setTextColor(
                    mainAmountColor
                )
                setBackgroundDrawable(rounded(
                    if (isIncome) {
                        if (isDarkTheme) Color.rgb(15, 125, 42) else Color.rgb(175, 225, 185)
                    } else {
                        if (isDarkTheme) Color.rgb(155, 55, 55) else Color.rgb(245, 190, 185)
                    },
                    30
                ))
            }
            top.addView(iconView, LinearLayout.LayoutParams(dp(38), dp(38)))

            val titleView = label(title, 16f, mainTextColor).apply {
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(8), 0, 0, 0)
            }
            top.addView(titleView)
            card.addView(top)
            card.addView(space(9))

            val amount = label("", 17f, mainAmountColor).apply {
                typeface = Typeface.DEFAULT_BOLD
            }
            if (title == "Доходы") incomeCardText = amount else expenseCardText = amount
            card.addView(amount)
            card.addView(space(4))
            card.addView(label("За месяц", 11f, if (isDarkTheme) Color.LTGRAY else Color.rgb(105, 125, 110)))
            return card
        }

        val incomeCard = makeSummaryCard(
            "Доходы",
            Color.rgb(13, 57, 25),
            Color.rgb(105, 255, 125),
            "↑"
        ) { showHistory("income") }

        val expenseCard = makeSummaryCard(
            "Расходы",
            Color.rgb(68, 29, 27),
            Color.rgb(255, 125, 120),
            "↓"
        ) { showHistory("expense") }

        cards.addView(incomeCard, LinearLayout.LayoutParams(0, dp(132), 1f).apply {
            marginEnd = dp(6)
        })
        cards.addView(expenseCard, LinearLayout.LayoutParams(0, dp(132), 1f).apply {
            marginStart = dp(6)
        })
        content.addView(cards)
        content.addView(space(10))

        // Накопления
        val savingsCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(15), dp(14), dp(12), dp(14))
            setBackgroundDrawable(rounded(
                if (isDarkTheme) Color.rgb(14, 42, 25) else Color.rgb(218, 241, 222),
                20
            ))
            isClickable = true
            isFocusable = true
            setOnClickListener { showSavingsDialog() }
        }

        val savingsInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        savingsInfo.addView(label("Накопления", 17f, if (isDarkTheme) Color.WHITE else Color.rgb(28, 65, 39)).apply {
            typeface = Typeface.DEFAULT_BOLD
        })
        savingsInfo.addView(space(5))

        savingsAmountText = label("", 23f, if (isDarkTheme) Color.rgb(75, 175, 255) else Color.rgb(30, 115, 190)).apply {
            typeface = Typeface.DEFAULT_BOLD
        }
        savingsCardText = savingsAmountText
        savingsInfo.addView(savingsAmountText)
        savingsInfo.addView(label("Накоплено из цели", 11f, if (isDarkTheme) Color.rgb(205, 225, 215) else Color.rgb(85, 115, 92)))
        savingsInfo.addView(space(8))

        savingsGoalText = label("", 13f, if (isDarkTheme) Color.rgb(145, 205, 255) else Color.rgb(45, 115, 175))
        savingsInfo.addView(savingsGoalText)
        savingsInfo.addView(space(7))

        savingsProgressRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        savingsProgress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            progressTintList = android.content.res.ColorStateList.valueOf(Color.rgb(75, 165, 245))
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(if (isDarkTheme) Color.rgb(75, 115, 105) else Color.rgb(170, 205, 178))
        }
        savingsProgressRow.addView(savingsProgress, LinearLayout.LayoutParams(0, dp(7), 1f))

        savingsPercentText = label("0%", 12f, if (isDarkTheme) Color.rgb(160, 210, 255) else Color.rgb(45, 115, 175)).apply {
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(8), 0, 0, 0)
        }
        savingsProgressRow.addView(savingsPercentText)
        savingsInfo.addView(savingsProgressRow)

        val piggy = android.widget.ImageView(this).apply {
            setImageResource(R.drawable.piggy_bank)
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            contentDescription = "Копилка"
        }
        savingsCard.addView(piggy, LinearLayout.LayoutParams(dp(88), dp(88)))

        savingsCard.addView(
            savingsInfo,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        val savingsArrow = label("›", 30f, Color.WHITE).apply {
            gravity = Gravity.CENTER
        }
        savingsCard.addView(savingsArrow, LinearLayout.LayoutParams(dp(22), -1))

        content.addView(savingsCard)
        content.addView(space(10))

        // Остаток за месяц
        val balanceCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(15), dp(12), dp(15), dp(12))
            setBackgroundDrawable(rounded(
                if (isDarkTheme) Color.rgb(11, 49, 24) else Color.rgb(218, 241, 222),
                18
            ))
        }

        val balanceInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        balanceCardText = label("", 21f, if (isDarkTheme) Color.rgb(75, 215, 145) else Color.rgb(25, 135, 65)).apply {
            typeface = Typeface.DEFAULT_BOLD
        }
        balanceInfo.addView(balanceCardText)
        balanceInfo.addView(space(3))
        balanceInfo.addView(label("Остаток за месяц", 12f, if (isDarkTheme) Color.rgb(205, 225, 210) else Color.rgb(85, 115, 92)))
        balanceCard.addView(balanceInfo, LinearLayout.LayoutParams(0, -2, 1f))

        val wallet = android.widget.ImageView(this).apply {
            setImageResource(R.drawable.wallet)
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            contentDescription = "Кошелёк"
        }
        balanceCard.addView(wallet, LinearLayout.LayoutParams(dp(100), dp(86)))
        content.addView(balanceCard)
        content.addView(space(12))

        // Кнопки добавления
        val addButtons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val addIncomeButton = TextView(this).apply {
            text = SpannableString("⊕  Добавить доход").apply {
                setSpan(RelativeSizeSpan(1.8f), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setBackgroundDrawable(rounded(green, 16))
            setPadding(dp(5), 0, dp(5), 0)
            minHeight = dp(48)
            setOnClickListener { showIncomeDialog() }
        }
        val addExpenseButton = TextView(this).apply {
            text = SpannableString("⊖  Добавить расход").apply {
                setSpan(RelativeSizeSpan(1.8f), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setBackgroundDrawable(rounded(red, 16))
            setPadding(dp(5), 0, dp(5), 0)
            minHeight = dp(48)
            setOnClickListener { showExpenseDialog() }
        }

        addButtons.addView(addIncomeButton, LinearLayout.LayoutParams(0, -2, 1f).apply {
            marginEnd = dp(5)
        })
        addButtons.addView(addExpenseButton, LinearLayout.LayoutParams(0, -2, 1f).apply {
            marginStart = dp(5)
        })
        content.addView(addButtons)
        content.addView(space(12))

        overviewContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(6), 0, dp(10))
        }

        overviewContainer.addView(
            label("Обзор финансов", 19f, dark).apply {
                typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(2), dp(6), 0, dp(10))
            }
        )

        val todayCard = makeCard("Расходы сегодня", "", {})
        todayExpensesText = label("0,00 ₽", 21f, dark).apply {
            typeface = Typeface.DEFAULT_BOLD
        }
        todayCard.addView(space(6))
        todayCard.addView(todayExpensesText)
        overviewContainer.addView(todayCard)
        overviewContainer.addView(space(10))

        val categoryCard = makeCard("Структура расходов", "", {})
        categoryBreakdownContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        categoryCard.addView(space(6))
        categoryCard.addView(categoryBreakdownContainer)
        overviewContainer.addView(categoryCard)
        overviewContainer.addView(space(10))

        limitCard = makeCard("Лимит расходов", "", {
            showMonthlyLimitDialog()
        })
        limitText = label("", 14f, gray)
        limitCard.addView(space(6))
        limitCard.addView(limitText)
        overviewContainer.addView(limitCard)
        overviewContainer.addView(space(10))

        comparisonCard = makeCard("Сравнение с прошлым месяцем", "", {})
        comparisonText = label("", 14f, gray)
        comparisonCard.addView(space(6))
        comparisonCard.addView(comparisonText)
        comparisonCard.visibility = View.GONE
        overviewContainer.addView(comparisonCard)

        content.addView(overviewContainer)

        historyContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(12), 0, dp(10))
        }

        homeScreen = content

        homeScroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }
        homeScroll.addView(
            homeScreen,
            ViewGroup.LayoutParams(-1, -2)
        )

        screenContainer = FrameLayout(this)
        screenContainer.addView(
            homeScroll,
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

    // Загрузка бонусных карт
    private fun loadLoyaltyCards() {
        loyaltyCards.clear()
        val saved = prefs.getString("loyalty_cards", "[]") ?: "[]"

        try {
            val array = JSONArray(saved)
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                loyaltyCards.add(
                    LoyaltyCard(
                        item.getString("id"),
                        item.getString("storeName"),
                        item.getString("cardNumber"),
                        item.optInt("barcodeFormat", Barcode.FORMAT_CODE_128)
                    )
                )
            }
        } catch (_: Exception) {
            loyaltyCards.clear()
        }
    }

    // Сохранение бонусных карт
    private fun saveLoyaltyCards() {
        val array = JSONArray()

        for (card in loyaltyCards) {
            val item = JSONObject()
            item.put("id", card.id)
            item.put("storeName", card.storeName)
            item.put("cardNumber", card.cardNumber)
            item.put("barcodeFormat", card.barcodeFormat)
            array.put(item)
        }

        prefs.edit()
            .putString("loyalty_cards", array.toString())
            .apply()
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
                        }),
                        item.optString("category", "Прочее"),
                        item.optString("receiptQr").takeIf { it.isNotBlank() }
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

            item.put("category", operation.category)
            operation.receiptQr?.let { item.put("receiptQr", it) }
            array.put(item)
        }

        prefs.edit()
            .putString("operations", array.toString())
            .apply()
    }

private data class FiscalReceiptQr(
    val raw: String,
    val dateMillis: Long,
    val amount: Double,
    val fiscalDrive: String,
    val fiscalDocument: String,
    val fiscalSign: String
)

private fun parseFiscalReceiptQr(raw: String): FiscalReceiptQr? {
    return try {
        val uri = if (raw.startsWith("http://") || raw.startsWith("https://")) {
            android.net.Uri.parse(raw)
        } else {
            android.net.Uri.parse("https://receipt.local/?$raw")
        }

        val dateText = uri.getQueryParameter("t") ?: return null
        val sumText = uri.getQueryParameter("s") ?: return null
        val fiscalDrive = uri.getQueryParameter("fn") ?: return null
        val fiscalDocument = uri.getQueryParameter("i") ?: return null
        val fiscalSign = uri.getQueryParameter("fp") ?: return null
        val operationType = uri.getQueryParameter("n") ?: return null

        if (operationType != "1") return null
        if (!fiscalDrive.all { it.isDigit() }) return null
        if (!fiscalDocument.all { it.isDigit() }) return null
        if (!fiscalSign.all { it.isDigit() }) return null

        val amount = sumText.replace(',', '.').toDoubleOrNull() ?: return null
        if (amount <= 0) return null

        val formatter = java.text.SimpleDateFormat(
            "yyyyMMdd'T'HHmm",
            java.util.Locale.US
        ).apply {
            isLenient = false
        }

        val date = formatter.parse(dateText) ?: return null

        FiscalReceiptQr(
            raw = raw,
            dateMillis = date.time,
            amount = amount,
            fiscalDrive = fiscalDrive,
            fiscalDocument = fiscalDocument,
            fiscalSign = fiscalSign
        )
    } catch (e: Exception) {
        null
    }
}

private fun addReceiptOperation(receipt: FiscalReceiptQr) {
    if (operations.any { it.receiptQr == receipt.raw }) {
        Toast.makeText(this, "Этот чек уже добавлен", Toast.LENGTH_LONG).show()
        return
    }

    operations.add(
        0,
        Operation(
            receipt.amount,
            "expense",
            receipt.dateMillis,
            "Покупка по чеку",
            "Прочее",
            receipt.raw
        )
    )

    saveOperations()
    updateScreen()

    Toast.makeText(
        this,
        "Чек добавлен: ${"%.2f".format(receipt.amount)} ₽",
        Toast.LENGTH_LONG
    ).show()
}
private fun startReceiptScanner() {
    val options = GmsBarcodeScannerOptions.Builder()
        .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
        .build()

    val scanner = GmsBarcodeScanning.getClient(this, options)

    scanner.startScan()
        .addOnSuccessListener { barcode ->
            val raw = barcode.rawValue

            if (raw.isNullOrBlank()) {
                Toast.makeText(this, "Не удалось прочитать QR-код", Toast.LENGTH_LONG).show()
            } else {
                val receipt = parseFiscalReceiptQr(raw)

                if (receipt == null) {
                    Toast.makeText(
                        this,
                        "Это не распознанный QR-код кассового чека",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    addReceiptOperation(receipt)
                }
            }
        }
        .addOnCanceledListener {
            Toast.makeText(this, "Сканирование отменено", Toast.LENGTH_SHORT).show()
        }
        .addOnFailureListener {
            Toast.makeText(
                this,
                "Не удалось запустить сканер. Проверь Google Play",
                Toast.LENGTH_LONG
            ).show()
        }
}

    // Отдельный сканер бонусных карт
    private fun startLoyaltyCardScanner(cardToEdit: LoyaltyCard? = null) {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E
            )
            .build()

        GmsBarcodeScanning.getClient(this, options)
            .startScan()
            .addOnSuccessListener { barcode ->
                val raw = barcode.rawValue
                if (raw.isNullOrBlank()) {
                    Toast.makeText(this, "Не удалось прочитать карту", Toast.LENGTH_LONG).show()
                } else {
                    showLoyaltyCardEditor(
                        card = cardToEdit,
                        prefillNumber = raw,
                        prefillFormat = barcode.format
                    )
                }
            }
            .addOnCanceledListener {
                Toast.makeText(this, "Сканирование отменено", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Не удалось запустить сканер. Проверь Google Play", Toast.LENGTH_LONG).show()
            }
    }

    private fun loyaltyBarcodeFormat(format: Int): BarcodeFormat {
        return when (format) {
            Barcode.FORMAT_CODE_128 -> BarcodeFormat.CODE_128
            Barcode.FORMAT_QR_CODE -> BarcodeFormat.QR_CODE
            Barcode.FORMAT_EAN_13 -> BarcodeFormat.EAN_13
            Barcode.FORMAT_EAN_8 -> BarcodeFormat.EAN_8
            Barcode.FORMAT_UPC_A -> BarcodeFormat.UPC_A
            Barcode.FORMAT_UPC_E -> BarcodeFormat.UPC_E
            else -> BarcodeFormat.CODE_128
        }
    }

    // Генерация штрихкода на телефоне, без интернета
    private fun generateLoyaltyBarcode(card: LoyaltyCard): Bitmap? {
        return try {
            val format = loyaltyBarcodeFormat(card.barcodeFormat)
            val isQr = format == BarcodeFormat.QR_CODE
            val width = if (isQr) 720 else 1100
            val height = if (isQr) 720 else 340
            val matrix = MultiFormatWriter().encode(
                card.cardNumber, format, width, height
            )
            val pixels = IntArray(width * height)
            for (y in 0 until height) {
                for (x in 0 until width) {
                    pixels[y * width + x] =
                        if (matrix[x, y]) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
        } catch (_: Exception) {
            null
        }
    }

private fun addOperation(
        amount: Double,
        type: String,
        name: String,
        category: String = "Прочее"
    ) {
        operations.add(
            0,
            Operation(amount, type, System.currentTimeMillis(), name, category)
        )
        saveOperations()
    }

    private fun getSelectedMonthRange(): Pair<Long, Long> {
        val startCalendar = (selectedMonth.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCalendar = (startCalendar.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
        }
        return Pair(startCalendar.timeInMillis, endCalendar.timeInMillis)
    }

    private fun getMonthIncome(): Double {
        val (start, end) = getSelectedMonthRange()
        return operations
            .filter { it.type == "income" && it.date >= start && it.date < end }
            .sumOf { it.amount }
    }

    private fun getMonthExpenses(): Double {
        val (start, end) = getSelectedMonthRange()
        return operations
            .filter { it.type == "expense" && it.date >= start && it.date < end }
            .sumOf { it.amount }
    }

    private fun updateCategoryBreakdown() {
        categoryBreakdownContainer.removeAllViews()

        val (start, end) = getSelectedMonthRange()

        val categories = operations
            .filter {
                it.type == "expense" &&
                it.date >= start &&
                it.date < end
            }
           .groupBy { it.category.ifBlank { "Прочее" } }
            .mapValues { (_, items) -> items.sumOf { it.amount } }
            .toList()
            .sortedByDescending { it.second }

        val total = categories.sumOf { it.second }

        if (categories.isEmpty() || total <= 0) {
            categoryBreakdownContainer.addView(
                label("Пока нет расходов", 14f, gray)
            )
            return
        }

        categories.forEach { (category, amount) ->
            val percent = (amount / total * 100).toInt()

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(7), 0, dp(7))
            }

            row.addView(
                label(category, 14f, dark),
                LinearLayout.LayoutParams(0, -2, 1f)
            )

            row.addView(
                label("${money(amount)}  ($percent%)", 13f, gray)
            )

            categoryBreakdownContainer.addView(row)
        }
    }

    private fun getTodayExpenses(): Double {
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val start = today.timeInMillis
        today.add(Calendar.DAY_OF_MONTH, 1)
        val end = today.timeInMillis

        return operations
            .filter {
                it.type == "expense" &&
                it.date >= start &&
                it.date < end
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
        val income = getMonthIncome()
        val expenses = getMonthExpenses()
        val balance = income - expenses

        selectedMonthText.text = SimpleDateFormat(
            "LLLL yyyy",
            Locale("ru")
        ).format(selectedMonth.time).replaceFirstChar { it.uppercase() }

        incomeCardText.text = money(income)
        expenseCardText.text = money(expenses)
        todayExpensesText.text = money(getTodayExpenses())
        updateCategoryBreakdown()
        updateMonthlyLimit()
        updateMonthlyComparison()

        savingsAmountText.text = money(savings)
        savingsGoalText.text = if (goal > 0) {
            "Цель: ${money(goal)}"
        } else {
            "Цель пока не задана"
        }

        val percent = if (goal > 0) {
            ((savings / goal) * 100).toInt().coerceIn(0, 100)
        } else {
            0
        }
        savingsProgress.progress = percent
        savingsPercentText.text = "$percent%"
        savingsProgressRow.visibility = if (goal > 0) View.VISIBLE else View.GONE

        balanceCardText.text = if (balance >= 0) {
            "+${money(balance)}"
        } else {
            "-${money(kotlin.math.abs(balance))}"
        }
        balanceCardText.setTextColor(if (balance < 0) red else if (isDarkTheme) Color.rgb(75, 215, 145) else Color.rgb(25, 135, 65))

        updateHistory()
    }

    private fun changeSelectedMonth(amount: Int) {
        selectedMonth.add(Calendar.MONTH, amount)
        updateScreen()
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
                        setOnClickListener { showOperationEditor(index, typeFilter) }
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
            homeScroll,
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
                text = SpannableString(title).apply {
                    val iconEnd = title.indexOf(10.toChar()).let { if (it >= 0) it else title.length }
                    setSpan(RelativeSizeSpan(2.4f), 0, iconEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    setSpan(StyleSpan(Typeface.BOLD), 0, iconEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                textSize = 11f
                gravity = Gravity.CENTER
                setTextColor(if (index == selectedTab) green else gray)
                setPadding(dp(2), dp(6), dp(2), dp(6))
                setOnClickListener {
                    when (index) {
                        0 -> showHomeScreen()
                        1 -> {
                            selectNavigationTab(1)
                            startReceiptScanner()
                        }
                        2 -> showLoyaltyCardsScreen()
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


    // Офлайн-оформление бонусных карт
    private fun createLoyaltyCardBackground(
        storeName: String,
        cardIndex: Int
    ): android.graphics.drawable.Drawable {
        val name = storeName.lowercase()

        return object : android.graphics.drawable.Drawable() {
            override fun draw(canvas: android.graphics.Canvas) {
                val b = bounds
                val w = b.width().toFloat()
                val h = b.height().toFloat()

                val paint = android.graphics.Paint(
                    android.graphics.Paint.ANTI_ALIAS_FLAG
                )

                val p5 = name.contains("пят")
                val magnet = name.contains("магнит")
                val lenta = name.contains("лент")
                val perek = name.contains("перекрест") ||
                            name.contains("перекрёст")

                val palette = listOf(
                    Color.rgb(32, 130, 91),
                    Color.rgb(45, 105, 155),
                    Color.rgb(145, 95, 155),
                    Color.rgb(190, 125, 45)
                )

                val base = when {
                    p5 -> Color.WHITE
                    magnet -> Color.rgb(217, 35, 50)
                    lenta -> Color.rgb(23, 77, 155)
                    perek -> Color.rgb(35, 150, 90)
                    else -> palette[cardIndex % palette.size]
                }

                paint.color = base
                val rounded = android.graphics.Path().apply {
                    addRoundRect(
                        android.graphics.RectF(0f, 0f, w, h),
                        22f * resources.displayMetrics.density,
                        22f * resources.displayMetrics.density,
                        android.graphics.Path.Direction.CW
                    )
                }

                canvas.save()
                canvas.clipPath(rounded)
                canvas.drawRect(0f, 0f, w, h, paint)

                if (p5) {
                    val colors = listOf(
                        Color.rgb(229, 57, 53),
                        Color.rgb(54, 168, 82)
                    )
                    for (row in 0..3) {
                        for (col in 0..4) {
                            paint.color = colors[(row + col) % 2]
                            canvas.drawCircle(
                                w * 0.62f + col * w * 0.075f,
                                h * 0.22f + row * h * 0.17f,
                                h * 0.045f,
                                paint
                            )
                        }
                    }
                }

                if (lenta) {
                    paint.color = Color.rgb(246, 211, 41)
                    canvas.drawCircle(
                        w * 1.03f,
                        h * 0.5f,
                        h * 0.43f,
                        paint
                    )
                }

                if (perek) {
                    val cx = w * 0.76f
                    val cy = h * 0.48f
                    val petalColors = listOf(
                        Color.rgb(245, 231, 123),
                        Color.rgb(21, 91, 50),
                        Color.WHITE,
                        Color.rgb(199, 217, 74)
                    )

                    for (i in 0..3) {
                        canvas.save()
                        canvas.rotate(i * 90f, cx, cy)
                        paint.color = petalColors[i]

                        val petalWidth = h * 0.14f
                        val petalNear = h * 0.03f
                        val petalFar = h * 0.22f

                        val petal = android.graphics.Path().apply {
                            moveTo(cx, cy)
                            cubicTo(
                                cx - petalWidth, cy - petalNear,
                                cx - petalWidth, cy - petalFar * 0.82f,
                                cx, cy - petalFar
                            )
                            cubicTo(
                                cx + petalWidth, cy - petalFar * 0.82f,
                                cx + petalWidth, cy - petalNear,
                                cx, cy
                            )
                            close()
                        }
                        canvas.drawPath(petal, paint)
                        canvas.restore()
                    }
                }

                canvas.restore()
            }

            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(
                colorFilter: android.graphics.ColorFilter?
            ) {}
            override fun getOpacity(): Int =
                android.graphics.PixelFormat.TRANSLUCENT
        }
    }

    private fun showLoyaltyCardsScreen() {
        selectNavigationTab(2)
        screenContainer.removeAllViews()

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(18), dp(16))
            setBackgroundColor(bgColor)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val addButton = TextView(this).apply {
            text = "+"
            textSize = 42f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(green)
            gravity = Gravity.CENTER
            setPadding(dp(4), 0, dp(18), 0)
            setOnClickListener { showLoyaltyCardEditor() }
        }

        val title = TextView(this).apply {
            text = "Бонус карты"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(dark)
        }

        header.addView(addButton)
        header.addView(title)
        page.addView(header)
        page.addView(space(12))

        if (loyaltyCards.isEmpty()) {
            val empty = label(
                "Здесь будут храниться твои бонусные карты.\n\nНажми +, чтобы добавить первую карту.",
                16f,
                gray
            )
            empty.gravity = Gravity.CENTER
            page.addView(empty, LinearLayout.LayoutParams(-1, 0, 1f))
        } else {
            page.addView(
                label("Прокручивай стопку вверх и вниз. Нажми на карту, чтобы открыть код.", 13f, gray)
            )
            page.addView(space(12))

            val cardHeight = dp(190)
            val overlapStep = dp(78)

            val stack = FrameLayout(this)
            val stackHeight = cardHeight + (loyaltyCards.size - 1) * overlapStep

            val stackCards = mutableListOf<Pair<Int, View>>()

            // Добавляем снизу вверх, чтобы новая карта оставалась на переднем плане.
            for (index in loyaltyCards.indices.reversed()) {
                val card = loyaltyCards[index]
                val isWhiteCard = card.storeName.lowercase().contains("пят")

                val cardView = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.TOP
                    setPadding(dp(20), dp(16), dp(20), dp(10))
                    background = createLoyaltyCardBackground(card.storeName, index)
                    elevation = dp((loyaltyCards.size - index) * 2).toFloat()
                    outlineProvider = object : android.view.ViewOutlineProvider() {
                        override fun getOutline(
                            view: View,
                            outline: android.graphics.Outline
                        ) {
                            outline.setRoundRect(
                                0, 0, view.width, view.height,
                                dp(22).toFloat()
                            )
                        }
                    }
                    clipToOutline = true
                    setOnClickListener {
                        animate()
                            .scaleX(1.04f)
                            .scaleY(1.04f)
                            .translationZ(dp(12).toFloat())
                            .setDuration(180)
                            .withEndAction {
                                showLoyaltyCardDetails(card)
                            }
                            .start()
                    }

                    setOnLongClickListener { view ->
                        val clip = android.content.ClipData.newPlainText("loyalty_card", card.id)
                        view.startDragAndDrop(
                            clip,
                            View.DragShadowBuilder(view),
                            null,
                            0
                        )
                    }
                }

                val name = TextView(this).apply {
                    text = card.storeName
                    textSize = 19f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(if (isWhiteCard) Color.rgb(45, 45, 45) else Color.WHITE)
                }

                val number = TextView(this).apply {
                    text = "•••• ${card.cardNumber.takeLast(4)}"
                    textSize = 14f
                    setTextColor(if (isWhiteCard) Color.DKGRAY else Color.WHITE)
                }

                cardView.addView(name)
                cardView.addView(number)

                cardView.setOnDragListener { target, event ->
                    when (event.action) {
                        android.view.DragEvent.ACTION_DRAG_STARTED -> true
                        android.view.DragEvent.ACTION_DRAG_ENTERED -> {
                            target.alpha = 0.75f
                            true
                        }
                        android.view.DragEvent.ACTION_DRAG_EXITED -> {
                            target.alpha = 1f
                            true
                        }
                        android.view.DragEvent.ACTION_DROP -> {
                            target.alpha = 1f
                            val draggedId = event.clipData.getItemAt(0).text.toString()
                            val oldIndex = loyaltyCards.indexOfFirst { it.id == draggedId }
                            val newIndex = loyaltyCards.indexOfFirst { it.id == card.id }

                            if (oldIndex >= 0 && newIndex >= 0 && oldIndex != newIndex) {
                                val movedCard = loyaltyCards.removeAt(oldIndex)
                                loyaltyCards.add(newIndex, movedCard)
                                saveLoyaltyCards()
                                showLoyaltyCardsScreen()
                            }
                            true
                        }
                        android.view.DragEvent.ACTION_DRAG_ENDED -> {
                            target.alpha = 1f
                            true
                        }
                        else -> true
                    }
                }

                val params = FrameLayout.LayoutParams(-1, cardHeight).apply {
                    topMargin = index * overlapStep
                }
                stack.addView(cardView, params)
                stackCards.add(index to cardView)
            }

            val scroll = ScrollView(this).apply {
                isFillViewport = false
                clipToPadding = false
                addView(
                    stack,
                    FrameLayout.LayoutParams(-1, stackHeight)
                )
            }

            fun updateStackMotion(scrollY: Int) {
                val viewportHeight = scroll.height

                stackCards.forEach { (cardIndex, view) ->
                    val cardTop = cardIndex * overlapStep - scrollY

                    if (cardTop < -cardHeight || cardTop > viewportHeight) {
                        return@forEach
                    }

                    val distance = (cardTop.toFloat() / dp(500))
                        .coerceIn(-1f, 1f)
                    val proximity = 1f - kotlin.math.abs(distance)
                    val scale = 0.99f + proximity * 0.01f

                    view.cameraDistance = dp(1000).toFloat()
                    view.scaleX = scale
                    view.scaleY = scale
                    view.rotationX = -distance * 1.2f
                    view.translationZ =
                        dp(3).toFloat() + proximity * dp(4).toFloat()
                }
            }

            scroll.setOnScrollChangeListener { _, _, scrollY, _, _ ->
                updateStackMotion(scrollY)
            }

            scroll.post {
                updateStackMotion(scroll.scrollY)
            }

            page.addView(
                scroll,
                LinearLayout.LayoutParams(-1, 0, 1f)
            )

            page.addView(space(8))
            page.addView(
                label("Всего карт: ${loyaltyCards.size}", 14f, gray)
            )
        }

        screenContainer.addView(page, FrameLayout.LayoutParams(-1, -1))
    }

    private fun showLoyaltyCardDetails(card: LoyaltyCard) {
        screenContainer.removeAllViews()

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(20))
            setBackgroundColor(bgColor)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val back = TextView(this).apply {
            text = "‹"
            textSize = 38f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(dark)
            gravity = Gravity.CENTER
            setPadding(dp(8), 0, dp(18), 0)
            setOnClickListener { showLoyaltyCardsScreen() }
        }

        val title = TextView(this).apply {
            text = card.storeName
            textSize = 23f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(dark)
        }

        header.addView(back)
        header.addView(title)
        page.addView(header)
        page.addView(space(24))

        val cardPreview = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18), dp(24), dp(18), dp(24))
            background = createLoyaltyCardBackground(card.storeName, 0)
            clipToOutline = true
            elevation = dp(5).toFloat()
        }

        val cardName = TextView(this).apply {
            text = card.storeName
            textSize = 23f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(
                if (card.storeName.lowercase().contains("пят"))
                    Color.rgb(45, 45, 45) else Color.WHITE
            )
        }

        cardPreview.addView(cardName)
        page.addView(cardPreview, LinearLayout.LayoutParams(-1, dp(150)))

        page.addView(space(24))

        val bitmap = generateLoyaltyBarcode(card)

        if (bitmap == null) {
            page.addView(
                label("Не удалось создать код для этой карты", 15f, red)
            )
        } else {
            val image = ImageView(this).apply {
                setImageBitmap(bitmap)
                setBackgroundColor(Color.WHITE)
                setPadding(dp(12), dp(12), dp(12), dp(12))
                adjustViewBounds = true
                scaleType = ImageView.ScaleType.FIT_CENTER
            }

            page.addView(
                image,
                LinearLayout.LayoutParams(-1, dp(250))
            )
        }

        page.addView(space(16))

        val number = label(card.cardNumber, 18f, dark).apply {
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }

        page.addView(number)
        page.addView(space(24))

        val editButton = dialogButton("Изменить") {
            showLoyaltyCardEditor(card)
        }

        page.addView(editButton)
        page.addView(space(10))

        val deleteButton = dialogButton("Удалить", red) {
            val confirm = createDialog()
            val confirmContent = dialogContent()

            confirmContent.addView(
                label("Удалить карту?", 21f, dark).apply {
                    typeface = Typeface.DEFAULT_BOLD
                }
            )

            confirmContent.addView(space(10))
            confirmContent.addView(
                label(
                    "Карта «${card.storeName}» будет удалена с телефона.",
                    15f,
                    gray
                )
            )

            confirmContent.addView(space(18))

            confirmContent.addView(
                dialogButton("Да, удалить", red) {
                    loyaltyCards.removeAll { it.id == card.id }
                    saveLoyaltyCards()
                    confirm.dismiss()
                    showLoyaltyCardsScreen()
                }
            )

            confirmContent.addView(space(8))

            confirmContent.addView(
                dialogButton("Отмена", gray) {
                    confirm.dismiss()
                }
            )

            confirm.setContentView(confirmContent)
            showDialogWindow(confirm)
        }

        page.addView(deleteButton)
        page.addView(space(10))

        page.addView(
            dialogButton("Назад", gray) {
                showLoyaltyCardsScreen()
            }
        )

        screenContainer.addView(
            page,
            FrameLayout.LayoutParams(-1, -1)
        )
    }

    private fun showLoyaltyCardEditor(
        card: LoyaltyCard? = null,
        prefillNumber: String = "",
        prefillFormat: Int = Barcode.FORMAT_CODE_128
    ) {
        val dialog = createDialog()
        val content = dialogContent()

        content.addView(label(
            if (card == null) "Добавить бонусную карту" else "Изменить карту",
            21f,
            dark
        ).apply {
            typeface = Typeface.DEFAULT_BOLD
        })
        content.addView(space(16))

        content.addView(label("Название магазина", 14f, gray))
        val nameInput = EditText(this).apply {
            setSingleLine(true)
            hint = "Например, Пятёрочка"
            setText(card?.storeName ?: "")
            textSize = 16f
            setTextColor(dark)
        }
        content.addView(nameInput)

        content.addView(space(12))
        content.addView(label("Номер карты или код", 14f, gray))
        val numberInput = EditText(this).apply {
            setSingleLine(true)
            hint = "Введите номер карты"
            setText(prefillNumber.ifBlank { card?.cardNumber ?: "" })
            textSize = 16f
            setTextColor(dark)
        }
        content.addView(numberInput)

        val formats = listOf(
            "Штрихкод Code 128" to Barcode.FORMAT_CODE_128,
            "QR-код" to Barcode.FORMAT_QR_CODE,
            "EAN-13" to Barcode.FORMAT_EAN_13,
            "EAN-8" to Barcode.FORMAT_EAN_8,
            "UPC-A" to Barcode.FORMAT_UPC_A,
            "UPC-E" to Barcode.FORMAT_UPC_E
        )

        content.addView(space(12))
        content.addView(label("Формат кода", 14f, gray))
        val formatSpinner = Spinner(this)
        formatSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            formats.map { it.first }
        )
        val selectedFormat = if (prefillNumber.isNotBlank()) {
            prefillFormat
        } else {
            card?.barcodeFormat ?: prefillFormat
        }
        val selectedIndex = formats.indexOfFirst { it.second == selectedFormat }
            .let { if (it < 0) 0 else it }
        formatSpinner.setSelection(selectedIndex)
        content.addView(formatSpinner)

        content.addView(space(14))
        content.addView(dialogButton("Сканировать карту") {
            dialog.dismiss()
            startLoyaltyCardScanner(card)
        })
        content.addView(space(8))
        content.addView(dialogButton("Сохранить") {
            val storeName = nameInput.text.toString().trim()
            val cardNumber = numberInput.text.toString().trim()

            if (storeName.isBlank()) {
                nameInput.error = "Введи название магазина"
                return@dialogButton
            }
            if (cardNumber.isBlank()) {
                numberInput.error = "Введи номер карты"
                return@dialogButton
            }

            val format = formats[formatSpinner.selectedItemPosition].second

            if (card == null) {
                loyaltyCards.add(
                    0,
                    LoyaltyCard(
                        UUID.randomUUID().toString(),
                        storeName,
                        cardNumber,
                        format
                    )
                )
            } else {
                card.storeName = storeName
                card.cardNumber = cardNumber
                card.barcodeFormat = format
            }

            saveLoyaltyCards()
            dialog.dismiss()
            showLoyaltyCardsScreen()
        })
        content.addView(space(8))
        content.addView(dialogButton("Отмена", gray) {
            dialog.dismiss()
        })

        dialog.setContentView(content)
        showDialogWindow(dialog)
    }

    private fun showOperationEditor(index: Int, typeFilter: String? = null) {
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
        var categorySpinner: Spinner? = null

        if (operation.type == "expense") {
            val categories = listOf(
               "Продукты",
                "Транспорт",
                "Дом и коммунальные услуги",
                "Дети",
                "Здоровье",
                "Одежда",
                "Развлечения",
                "Прочее"
            )

            content.addView(space(10))
            content.addView(label("Категория расхода", 13f, gray))
            content.addView(space(6))

            val adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_item,
                categories
            ).apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }

            val spinner = Spinner(this).apply {
                this.adapter = adapter
                val currentCategory = categories.indexOf(operation.category)
                setSelection(if (currentCategory >= 0) currentCategory else categories.lastIndex)
            }
            categorySpinner = spinner

            content.addView(
                spinner,
                LinearLayout.LayoutParams(-1, dp(50))
            )
        }

        content.addView(space(15))
        content.addView(dialogButton("Сохранить") {
            val name = nameInput.text.toString().trim()
            val amount = amountInput.text.toString().replace(",", ".").toDoubleOrNull()
            if (name.isBlank() || amount == null || amount <= 0) {
                Toast.makeText(this, "Проверь название и сумму", Toast.LENGTH_SHORT).show()
            } else {
                operation.name = name
                operation.amount = amount
                categorySpinner?.selectedItem?.toString()?.let {
                    operation.category = it
                }
                // Дата намеренно не меняется при редактировании.
                saveOperations()
                recalculateSavings()
                updateScreen()
                dialog.dismiss()
                showHistory(typeFilter)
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
        val categories = listOf(
            "Продукты",
            "Транспорт",
            "Дом и коммунальные услуги",
            "Дети",
            "Здоровье",
            "Одежда",
            "Развлечения",
            "Прочее"
        )

        val dialog = createDialog()
        val content = dialogContent()

        content.addView(label("Новый расход", 22f, dark).apply {
            typeface = Typeface.DEFAULT_BOLD
        })
        content.addView(space(8))
        content.addView(label("Сколько потратил?", 14f, gray))
        content.addView(space(12))

        val nameInput = EditText(this).apply {
            hint = "Название операции"
            setText("Расход")
            setSingleLine(true)
            setTextColor(dark)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(
                if (isDarkTheme) Color.rgb(25, 46, 37)
                else Color.rgb(240, 245, 241), 12
            )
        }
        content.addView(nameInput, LinearLayout.LayoutParams(-1, dp(50)))
        content.addView(space(8))

        val amountInput = EditText(this).apply {
            hint = "Например, 200"
            inputType = 8194
            setSingleLine(true)
            setTextColor(dark)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(
                if (isDarkTheme) Color.rgb(25, 46, 37)
                else Color.rgb(240, 245, 241), 12
            )
        }
        content.addView(amountInput, LinearLayout.LayoutParams(-1, dp(50)))
        content.addView(space(10))
        content.addView(label("Категория расхода", 13f, gray))
        content.addView(space(6))

        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            categories
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        val categorySpinner = Spinner(this).apply {
            this.adapter = adapter
            setSelection(categories.indexOf("Прочее"))
        }
        content.addView(categorySpinner, LinearLayout.LayoutParams(-1, dp(50)))
        content.addView(space(15))

        content.addView(dialogButton("Сохранить") {
            val name = nameInput.text.toString().trim()
            val amount = amountInput.text.toString()
                .replace(",", ".").toDoubleOrNull()

            if (name.isBlank() || amount == null || amount <= 0) {
                Toast.makeText(
                    this, "Введи название и корректную сумму",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                val category = categorySpinner.selectedItem.toString()
                total += amount
                prefs.edit().putFloat("total", total.toFloat()).apply()
                addOperation(amount, "expense", name, category)
                updateScreen()
                dialog.dismiss()
                Toast.makeText(
                    this, "Расход сохранён",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })
        content.addView(space(8))
        content.addView(
            dialogButton(
                "Отмена",
                if (isDarkTheme) Color.rgb(54, 78, 66)
                else Color.rgb(235, 242, 237)
            ) {
                dialog.dismiss()
            }.apply { setTextColor(dark) }
        )

        dialog.setContentView(content)
        showDialogWindow(dialog)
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
            dialogButton("Управление накоплениями") {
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
            if (goal > 0) goal.toString() else "",
            allowZero = true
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

    private fun getPreviousMonthExpenses(): Double {
        val previousMonth = selectedMonth.clone() as Calendar
        previousMonth.add(Calendar.MONTH, -1)
        previousMonth.set(Calendar.DAY_OF_MONTH, 1)
        previousMonth.set(Calendar.HOUR_OF_DAY, 0)
        previousMonth.set(Calendar.MINUTE, 0)
        previousMonth.set(Calendar.SECOND, 0)
        previousMonth.set(Calendar.MILLISECOND, 0)

        val start = previousMonth.timeInMillis
        previousMonth.add(Calendar.MONTH, 1)
        val end = previousMonth.timeInMillis

        return operations
            .filter {
                it.type == "expense" &&
                it.date >= start &&
                it.date < end
            }
            .sumOf { it.amount }
    }

    private fun updateMonthlyComparison() {
        val previous = getPreviousMonthExpenses()
        if (previous <= 0) {
            comparisonCard.visibility = View.GONE
            return
        }

        comparisonCard.visibility = View.VISIBLE
        val current = getMonthExpenses()
        val difference = current - previous
        val percent = (kotlin.math.abs(difference) / previous * 100).toInt()

        val changeText = when {
            difference > 0 -> "На ${money(difference)} больше (+$percent%)"
            difference < 0 -> "На ${money(kotlin.math.abs(difference))} меньше (-$percent%)"
            else -> "Расходы не изменились (0%)"
        }

        comparisonText.text =
            "За выбранный месяц: ${money(current)}\nЗа прошлый месяц: ${money(previous)}\n$changeText"
        comparisonText.setTextColor(
            when {
                difference > 0 -> red
                difference < 0 -> green
                else -> gray
            }
        )
    }

    private fun updateMonthlyLimit() {
        val limit = prefs.getFloat(getMonthlyLimitKey(), 0f).toDouble()

        limitCard.visibility = View.VISIBLE

        if (limit <= 0) {
            limitText.text = "Лимит не установлен\nНажми, чтобы задать"
            limitText.setTextColor(gray)
            return
        }

        val spent = getMonthExpenses()
        val remaining = limit - spent

        limitText.text = if (remaining >= 0) {
            "Потрачено: ${money(spent)}\nОсталось: ${money(remaining)}"
        } else {
            "Потрачено: ${money(spent)}\nПревышение: ${money(kotlin.math.abs(remaining))}"
        }
        limitText.setTextColor(if (remaining < 0) red else gray)
    }

    private fun getMonthlyLimitKey(): String {
        return "expense_limit_${selectedMonth.get(Calendar.YEAR)}_${selectedMonth.get(Calendar.MONTH) + 1}"
    }

    private fun showMonthlyLimitDialog() {
        val currentLimit = prefs.getFloat(getMonthlyLimitKey(), 0f).toDouble()

        showAmountDialog(
            "Лимит расходов",
            "Укажи максимальную сумму расходов за месяц. Ноль отключает лимит.",
            "Например, 30000",
            "Сохранить",
            if (currentLimit > 0) currentLimit.toString() else "",
            allowZero = true
        ) { amount ->
            prefs.edit()
                .putFloat(getMonthlyLimitKey(), amount.toFloat())
                .apply()

            updateScreen()

            Toast.makeText(
                this,
                if (amount > 0) "Месячный лимит сохранён" else "Лимит отключён",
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
        allowZero: Boolean = false,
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

                if (amount != null && (amount > 0 || (allowZero && amount == 0.0))) {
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
