package com.samanbrar.sklabruns2.ui.start

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.samanbrar.sklabruns2.R
import com.samanbrar.sklabruns2.database.Exercise
import com.samanbrar.sklabruns2.database.ExerciseDatabase
import com.samanbrar.sklabruns2.database.ExerciseRepository
import com.samanbrar.sklabruns2.database.ExerciseViewModel
import com.samanbrar.sklabruns2.database.ExerciseViewModelFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ManualEntryActivity : AppCompatActivity() {

    data class Field(var title: String, var value: String = "")
    private val fields = arrayListOf(
        Field("Date"),
        Field("Time"),
        Field("Duration"),
        Field("Distance"),
        Field("Calories"),
        Field("Heart Rate"),
        Field("Comment")
    )

    private lateinit var list: ListView
    private lateinit var adapter: BaseAdapter
    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Manual Entry"
        setContentView(R.layout.activity_manual_entry)

        list = findViewById(R.id.listFields)
        adapter = object : BaseAdapter() {
            override fun getCount() = fields.size
            override fun getItem(i: Int) = fields[i]
            override fun getItemId(i: Int) = i.toLong()
            override fun getView(i: Int, convert: View?, parent: ViewGroup): View {
                val v = convert ?: LayoutInflater.from(parent.context)
                    .inflate(R.layout.manual_entry_items, parent, false)
                val title = v.findViewById<TextView>(R.id.tvTitle)
                val value = v.findViewById<TextView>(R.id.tvValue)
                val f = fields[i]
                title.text = f.title
                value.text = f.value
                return v
            }
        }
        list.adapter = adapter

        list.setOnItemClickListener { _, _, position, _ ->
            when (fields[position].title) {
                "Date"      -> pickDate(position)
                "Time"      -> pickTime(position)
                "Comment"   -> inputText(position, multiline = true)
                "Duration"  -> inputNumber(position, hint = "mins")
                "Distance"  -> inputNumber(position, hint = "km")
                "Calories"  -> inputNumber(position, hint = "kcal")
                "Heart Rate"-> inputNumber(position, hint = "bpm")
            }
        }

        findViewById<View>(R.id.btnSave).setOnClickListener {
            // From StartFragment
            val inputType    = intent.getIntExtra("input_type", 0)      // 0 Manual, 1 GPS, 2 Automatic
            val activityType = intent.getIntExtra("activity_type", 0)   // 0..N (position in arrays.xml)

            // Build calendar from Date + Time fields
            val cal = buildPickedCalendar(
                fields.find { it.title == "Date" }?.value,
                fields.find { it.title == "Time" }?.value
            )

            // Parse numbers
            val durationSecs   = parseDouble(fields["Duration"])?.let { it * 60.0 } ?: 0.0 // mins → secs
            val distanceMeters = parseDouble(fields["Distance"])?.let { it * 1000.0 } ?: 0.0 // km → m
            val caloriesVal    = parseDouble(fields["Calories"]) ?: 0.0
            val heartRateVal   = parseDouble(fields["Heart Rate"]) ?: 0.0
            val commentVal     = fields["Comment"] ?: ""

            val ex = Exercise(
                inputType      = inputType,
                activityType   = activityType,
                dateTimeMillis = cal.timeInMillis,
                duration       = durationSecs,
                distance       = distanceMeters,
                calorie        = caloriesVal,
                heartRate      = heartRateVal,
                comment        = commentVal
            ).apply {
                avgSpeed = if (durationSecs > 0) distanceMeters / durationSecs else 0.0
                avgPace  = if (distanceMeters > 0) durationSecs / distanceMeters else 0.0
                climb    = 0.0
            }

            val db   = ExerciseDatabase.getInstance(applicationContext)
            val repo = ExerciseRepository(db.exerciseDatabaseDao)
            val vm   = ViewModelProvider(this, ExerciseViewModelFactory(repo))
                .get(ExerciseViewModel::class.java)

            vm.insert(ex) { newId ->
                Toast.makeText(this, "Entry #$newId saved.", Toast.LENGTH_SHORT).show()
                setResult(RESULT_OK)
                finish()
            }
        }

        findViewById<View>(R.id.btnCancel).setOnClickListener {
            Toast.makeText(this, "Entry discarded.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    // ---------- helpers ----------
    private operator fun ArrayList<Field>.get(title: String): String? =
        this.find { it.title == title }?.value?.takeIf { it.isNotBlank() }

    private fun parseDouble(s: String?): Double? =
        s?.toDoubleOrNull()

    private fun buildPickedCalendar(dateStr: String?, timeStr: String?): Calendar {
        val c = Calendar.getInstance()
        if (!dateStr.isNullOrBlank()) {
            try {
                val d = dateFmt.parse(dateStr)!!
                c.time = d
            } catch (_: Exception) {}
        }
        if (!timeStr.isNullOrBlank()) {
            try {
                val t = timeFmt.parse(timeStr)!!
                val h = SimpleDateFormat("HH", Locale.getDefault()).format(t).toInt()
                val m = SimpleDateFormat("mm", Locale.getDefault()).format(t).toInt()
                c.set(Calendar.HOUR_OF_DAY, h)
                c.set(Calendar.MINUTE, m)
                c.set(Calendar.SECOND, 0)
                c.set(Calendar.MILLISECOND, 0)
            } catch (_: Exception) {}
        }
        return c
    }

    private fun pickDate(index: Int) {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, y, m, d ->
                cal.set(y, m, d)
                fields[index].value = dateFmt.format(cal.time)
                adapter.notifyDataSetChanged()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun pickTime(index: Int) {
        val cal = Calendar.getInstance()
        TimePickerDialog(
            this,
            { _, h, min ->
                cal.set(Calendar.HOUR_OF_DAY, h)
                cal.set(Calendar.MINUTE, min)
                fields[index].value = timeFmt.format(cal.time)
                adapter.notifyDataSetChanged()
            },
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            true
        ).show()
    }

    private fun inputNumber(index: Int, hint: String) {
        val et = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setHint(hint)
        }
        AlertDialog.Builder(this)
            .setTitle(fields[index].title)
            .setView(et)
            .setPositiveButton("OK") { _, _ ->
                fields[index].value = et.text.toString()
                adapter.notifyDataSetChanged()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun inputText(index: Int, multiline: Boolean) {
        val et = EditText(this).apply {
            inputType = if (multiline)
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            else
                InputType.TYPE_CLASS_TEXT
            if (multiline) minLines = 3
        }
        AlertDialog.Builder(this)
            .setTitle(fields[index].title)
            .setView(et)
            .setPositiveButton("OK") { _, _ ->
                fields[index].value = et.text.toString()
                adapter.notifyDataSetChanged()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
