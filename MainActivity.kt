package com.saldoku.app

import android.app.DatePickerDialog
import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.ComponentActivity
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class Entry(val id: Long, val title: String, val amount: Long, val income: Boolean, val date: String)

class MainActivity : ComponentActivity() {
    private val bg = Color.rgb(9, 11, 15)
    private val panel = Color.rgb(24, 27, 33)
    private val gold = Color.rgb(220, 184, 112)
    private val white = Color.rgb(244, 245, 247)
    private val muted = Color.rgb(155, 162, 174)
    private val green = Color.rgb(112, 220, 170)
    private val red = Color.rgb(255, 128, 130)
    private val entries = mutableListOf<Entry>()
    private lateinit var root: LinearLayout
    private lateinit var balanceText: TextView
    private lateinit var incomeText: TextView
    private lateinit var expenseText: TextView
    private lateinit var list: LinearLayout
    private var selectedDate = dateNow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        load()
        buildScreen()
        render()
    }

    private fun buildScreen() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(18), dp(16), dp(18), dp(20))
        }
        val scroll = ScrollView(this).apply { clipToPadding = false }
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(18))
        }
        val logo = TextView(this).apply {
            text = "S"
            textSize = 22f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(bg)
            gravity = Gravity.CENTER
            background = rounded(gold, 16)
        }
        header.addView(logo, LinearLayout.LayoutParams(dp(46), dp(46)))
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        brand.addView(text("SaldoKu", 21f, white, true))
        brand.addView(text("CATATAN KEUANGAN PRIBADI", 10f, muted, true))
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(text("OFFLINE", 10f, gold, true))
        content.addView(header)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedGradient()
            setPadding(dp(22), dp(22), dp(22), dp(22))
        }
        hero.addView(text("TOTAL SALDO", 12f, muted, true))
        balanceText = text("Rp0", 32f, white, true).apply { setPadding(0, dp(8), 0, dp(16)) }
        hero.addView(balanceText)
        val split = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val incCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        incCol.addView(text("↗ PEMASUKAN", 11f, green, true))
        incomeText = text("Rp0", 16f, white, true).apply { setPadding(0, dp(5), 0, 0) }
        incCol.addView(incomeText)
        val expCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        expCol.addView(text("↘ PENGELUARAN", 11f, red, true))
        expenseText = text("Rp0", 16f, white, true).apply { setPadding(0, dp(5), 0, 0) }
        expCol.addView(expenseText)
        split.addView(incCol, LinearLayout.LayoutParams(0, -2, 1f))
        split.addView(expCol, LinearLayout.LayoutParams(0, -2, 1f))
        hero.addView(split)
        content.addView(hero, margin(bottom = 18))

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val addIncome = actionButton("+  Pemasukan", green) { showEntryDialog(true) }
        val addExpense = actionButton("−  Pengeluaran", red) { showEntryDialog(false) }
        actions.addView(addIncome, LinearLayout.LayoutParams(0, dp(54), 1f).apply { rightMargin = dp(6) })
        actions.addView(addExpense, LinearLayout.LayoutParams(0, dp(54), 1f).apply { leftMargin = dp(6) })
        content.addView(actions, margin(bottom = 24))

        val section = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        section.addView(text("Riwayat transaksi", 18f, white, true), LinearLayout.LayoutParams(0, -2, 1f))
        section.addView(text("TERBARU", 10f, gold, true))
        content.addView(section, margin(bottom = 10))
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(list)
        val footer = text("SaldoKu • Data tersimpan di perangkat", 11f, muted, false).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(22), 0, dp(10))
        }
        content.addView(footer)
        scroll.addView(content)
        root.addView(scroll)
        setContentView(root)
    }

    private fun render() {
        val totalIn = entries.filter { it.income }.sumOf { it.amount }
        val totalOut = entries.filter { !it.income }.sumOf { it.amount }
        balanceText.text = rupiah(totalIn - totalOut)
        incomeText.text = rupiah(totalIn)
        expenseText.text = rupiah(totalOut)
        list.removeAllViews()
        if (entries.isEmpty()) {
            val empty = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = rounded(panel, 20)
                setPadding(dp(20), dp(28), dp(20), dp(28))
            }
            empty.addView(text("Belum ada transaksi", 16f, white, true))
            empty.addView(text("Tambahkan pemasukan atau pengeluaran pertama kamu.", 12f, muted, false).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(7), 0, 0)
            })
            list.addView(empty)
            return
        }
        entries.sortedByDescending { it.id }.forEach { entry ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = rounded(panel, 18)
                setPadding(dp(14), dp(14), dp(12), dp(14))
            }
            val marker = TextView(this).apply {
                text = if (entry.income) "↗" else "↘"
                textSize = 20f
                gravity = Gravity.CENTER
                setTextColor(if (entry.income) green else red)
                background = rounded(Color.argb(32, if (entry.income) 112 else 255, if (entry.income) 220 else 128, if (entry.income) 170 else 130), 13)
            }
            row.addView(marker, LinearLayout.LayoutParams(dp(42), dp(42)))
            val details = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), 0, dp(6), 0)
            }
            details.addView(text(entry.title, 14f, white, true))
            details.addView(text(prettyDate(entry.date), 11f, muted, false).apply { setPadding(0, dp(4), 0, 0) })
            row.addView(details, LinearLayout.LayoutParams(0, -2, 1f))
            val amount = text((if (entry.income) "+" else "−") + rupiah(entry.amount), 13f, if (entry.income) green else red, true)
            row.addView(amount)
            row.setOnLongClickListener {
                AlertDialog.Builder(this)
                    .setTitle("Hapus transaksi?")
                    .setMessage("${entry.title} • ${rupiah(entry.amount)}")
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Hapus") { _, _ -> entries.removeAll { it.id == entry.id }; save(); render() }
                    .show()
                true
            }
            list.addView(row, margin(bottom = 8))
        }
    }

    private fun showEntryDialog(isIncome: Boolean) {
        selectedDate = dateNow()
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(8), dp(22), 0)
        }
        val titleInput = EditText(this).apply {
            hint = if (isIncome) "Contoh: Uang saku" else "Contoh: Jajan"
            setSingleLine(true)
        }
        val amountInput = EditText(this).apply {
            hint = "Nominal (Rp)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setSingleLine(true)
        }
        val dateButton = Button(this).apply {
            text = "Tanggal: ${prettyDate(selectedDate)}"
            setOnClickListener {
                val c = Calendar.getInstance()
                DatePickerDialog(this@MainActivity, { _, y, m, d ->
                    selectedDate = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
                    text = "Tanggal: ${prettyDate(selectedDate)}"
                }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
            }
        }
        box.addView(titleInput)
        box.addView(amountInput)
        box.addView(dateButton)
        AlertDialog.Builder(this)
            .setTitle(if (isIncome) "Tambah pemasukan" else "Tambah pengeluaran")
            .setView(box)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan", null)
            .create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val title = titleInput.text.toString().trim().ifBlank { if (isIncome) "Pemasukan" else "Pengeluaran" }
                        val amount = amountInput.text.toString().toLongOrNull()
                        if (amount == null || amount <= 0) {
                            amountInput.error = "Masukkan nominal yang valid"
                            return@setOnClickListener
                        }
                        entries.add(Entry(System.currentTimeMillis(), title, amount, isIncome, selectedDate))
                        save()
                        render()
                        dialog.dismiss()
                    }
                }
                dialog.show()
            }
    }

    private fun save() {
        val array = JSONArray()
        entries.forEach { e ->
            array.put(JSONObject().apply {
                put("id", e.id); put("title", e.title); put("amount", e.amount)
                put("income", e.income); put("date", e.date)
            })
        }
        getSharedPreferences("saldoku_data", Context.MODE_PRIVATE).edit().putString("entries", array.toString()).apply()
    }

    private fun load() {
        val raw = getSharedPreferences("saldoku_data", Context.MODE_PRIVATE).getString("entries", "[]") ?: "[]"
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                entries.add(Entry(o.getLong("id"), o.getString("title"), o.getLong("amount"), o.getBoolean("income"), o.getString("date")))
            }
        } catch (_: Exception) { entries.clear() }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean): TextView =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            typeface = Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
        }

    private fun actionButton(label: String, color: Int, action: () -> Unit) = TextView(this).apply {
        text = label; textSize = 14f; gravity = Gravity.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setTextColor(color); background = rounded(Color.argb(30, Color.red(color), Color.green(color), Color.blue(color)), 18)
        setOnClickListener { action() }
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), Color.argb(35, 255, 255, 255))
    }

    private fun roundedGradient() = GradientDrawable(
        GradientDrawable.Orientation.TL_BR,
        intArrayOf(Color.rgb(39, 40, 44), Color.rgb(18, 21, 27))
    ).apply {
        cornerRadius = dp(26).toFloat()
        setStroke(dp(1), Color.argb(80, 220, 184, 112))
    }

    private fun margin(bottom: Int) = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(bottom) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun rupiah(value: Long) = NumberFormat.getCurrencyInstance(Locale("in", "ID")).apply { maximumFractionDigits = 0 }.format(value)
    private fun dateNow() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    private fun prettyDate(value: String): String = try {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(value)!!
        SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(date)
    } catch (_: Exception) { value }
}
