package com.se2521.widget

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.*
import java.time.DayOfWeek

class MainActivity : Activity() {

    private var selectedDay = DayOfWeek.MONDAY
    private lateinit var scheduleMap: MutableMap<DayOfWeek, MutableList<Lesson>>
    private lateinit var listContainer: LinearLayout
    private lateinit var etJson: EditText

    private lateinit var etBg: EditText
    private lateinit var etAccent: EditText
    private lateinit var etOnline: EditText
    private lateinit var etText: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "SE-2521 · Редактор виджета"

        scheduleMap = ScheduleData.loadSchedule(this)
            .mapValues { it.value.toMutableList() }
            .toMutableMap()

        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 36, 36, 64)
        }
        scroll.addView(root)
        setContentView(scroll)

        // --- 1. ЦВЕТА ВИДЖЕТА ---
        root.addView(sectionTitle("🎨 Цвета виджета"))
        val colors = WidgetPrefs.getColors(this)
        etBg = labeledInput(root, "Фон виджета (HEX)", colors.bgHex)
        etAccent = labeledInput(root, "Акцент / аудитория (HEX)", colors.accentHex)
        etOnline = labeledInput(root, "Бейдж Онлайн (HEX)", colors.onlineHex)
        etText = labeledInput(root, "Основной текст (HEX)", colors.textHex)

        val presetRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        presetRow.addView(smallBtn("Pixel") { applyPreset("#1F2737", "#A8C7FA", "#34D399", "#F8FAFC") })
        presetRow.addView(smallBtn("Purple") { applyPreset("#1E1B2E", "#C4B5FD", "#34D399", "#F5F3FF") })
        presetRow.addView(smallBtn("AMOLED") { applyPreset("#0B0B0D", "#60A5FA", "#10B981", "#FFFFFF") })
        presetRow.addView(smallBtn("Emerald") { applyPreset("#102420", "#6EE7B7", "#34D399", "#ECFDF5") })
        root.addView(presetRow)

        root.addView(Button(this).apply {
            text = "Применить цвета к виджету"
            setOnClickListener {
                WidgetPrefs.saveColors(
                    this@MainActivity,
                    WidgetColors(
                        bgHex = etBg.text.toString().trim(),
                        accentHex = etAccent.text.toString().trim(),
                        onlineHex = etOnline.text.toString().trim(),
                        textHex = etText.text.toString().trim()
                    )
                )
                ScheduleWidgetProvider.refreshAll(this@MainActivity)
                toast("Цвета обновлены!")
            }
        })

        // --- 2. РЕДАКТОР РАСПИСАНИЯ ---
        root.addView(sectionTitle("📅 Редактор расписания"))
        val dayRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(
            DayOfWeek.MONDAY to "Пн",
            DayOfWeek.TUESDAY to "Вт",
            DayOfWeek.WEDNESDAY to "Ср",
            DayOfWeek.THURSDAY to "Чт",
            DayOfWeek.FRIDAY to "Пт",
            DayOfWeek.SATURDAY to "Сб"
        ).forEach { (day, label) ->
            dayRow.addView(smallBtn(label) {
                selectedDay = day
                renderLessons()
            })
        }
        root.addView(dayRow)

        listContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(listContainer)
        renderLessons()

        // Add lesson form
        val etStart = labeledInput(root, "Начало (ЧЧ:ММ)", "14:00")
        val etEnd = labeledInput(root, "Конец (ЧЧ:ММ)", "14:50")
        val etTitle = labeledInput(root, "Предмет", "")
        val etRoom = labeledInput(root, "Аудитория", "C1.2.252K")
        val cbOnline = CheckBox(this).apply { text = "Онлайн пара" }
        root.addView(cbOnline)

        root.addView(Button(this).apply {
            text = "+ Добавить пару в выбранный день"
            setOnClickListener {
                try {
                    val (sh, sm) = etStart.text.toString().trim().split(":").map { it.toInt() }
                    val (eh, em) = etEnd.text.toString().trim().split(":").map { it.toInt() }
                    val title = etTitle.text.toString().trim()
                    val room = if (cbOnline.isChecked) "Онлайн" else etRoom.text.toString().trim()
                    if (title.isEmpty()) {
                        toast("Введите название предмета")
                        return@setOnClickListener
                    }
                    val list = scheduleMap.getOrPut(selectedDay) { mutableListOf() }
                    list.add(Lesson(sh, sm, eh, em, title, room, cbOnline.isChecked))
                    saveScheduleAndRefresh()
                    renderLessons()
                    etTitle.setText("")
                    toast("Пара добавлена!")
                } catch (_: Exception) {
                    toast("Проверьте формат времени ЧЧ:ММ")
                }
            }
        })

        // --- 3. ИМПОРТ / ЭКСПОРТ JSON ---
        root.addView(sectionTitle("📦 Импорт / Экспорт JSON"))
        etJson = EditText(this).apply {
            hint = "Вставьте JSON расписания..."
            minLines = 5
            maxLines = 10
            textSize = 12f
        }
        root.addView(etJson)

        val jsonBtns = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        jsonBtns.addView(smallBtn("Текущее в поле") {
            etJson.setText(ScheduleData.toJson(scheduleMap))
        })
        jsonBtns.addView(smallBtn("Импорт JSON") {
            try {
                val parsed = ScheduleData.parseJson(etJson.text.toString())
                scheduleMap = parsed.mapValues { it.value.toMutableList() }.toMutableMap()
                saveScheduleAndRefresh()
                renderLessons()
                toast("Расписание импортировано!")
            } catch (e: Exception) {
                toast("Ошибка JSON: ${e.message}")
            }
        })
        jsonBtns.addView(smallBtn("Копировать шаблон") {
            val tmpl = ScheduleData.toJson(ScheduleData.defaultSchedule)
            val cb = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cb.setPrimaryClip(ClipData.newPlainText("schedule_template", tmpl))
            toast("Шаблон скопирован в буфер!")
        })
        root.addView(jsonBtns)
    }

    private fun applyPreset(bg: String, accent: String, online: String, text: String) {
        etBg.setText(bg)
        etAccent.setText(accent)
        etOnline.setText(online)
        etText.setText(text)
    }

    private fun renderLessons() {
        listContainer.removeAllViews()
        val header = TextView(this).apply {
            text = "Пары на ${ScheduleData.shortDayName(selectedDay)}:"
            textSize = 15f
            setPadding(0, 12, 0, 8)
        }
        listContainer.addView(header)

        val list = scheduleMap[selectedDay].orEmpty().sortedBy { it.startTime }
        if (list.isEmpty()) {
            listContainer.addView(TextView(this).apply { text = "Нет пар" })
            return
        }
        for (lesson in list) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 6, 0, 6)
            }
            val tv = TextView(this).apply {
                text = "${lesson.startShort}–${lesson.endShort} · ${lesson.title} (${lesson.room})"
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val del = Button(this).apply {
                text = "✕"
                setOnClickListener {
                    scheduleMap[selectedDay]?.remove(lesson)
                    saveScheduleAndRefresh()
                    renderLessons()
                }
            }
            row.addView(tv)
            row.addView(del)
            listContainer.addView(row)
        }
    }

    private fun saveScheduleAndRefresh() {
        WidgetPrefs.saveScheduleJson(this, ScheduleData.toJson(scheduleMap))
        ScheduleWidgetProvider.refreshAll(this)
    }

    private fun sectionTitle(text: String) = TextView(this).apply {
        this.text = text
        textSize = 18f
        setPadding(0, 28, 0, 12)
    }

    private fun labeledInput(parent: LinearLayout, label: String, initial: String): EditText {
        parent.addView(TextView(this).apply {
            text = label
            textSize = 12f
        })
        return EditText(this).apply {
            setText(initial)
            parent.addView(this)
        }
    }

    private fun smallBtn(text: String, onClick: () -> Unit) = Button(this).apply {
        this.text = text
        textSize = 11f
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        setOnClickListener { onClick() }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
