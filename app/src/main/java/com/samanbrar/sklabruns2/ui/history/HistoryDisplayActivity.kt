package com.samanbrar.sklabruns2.ui.history

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.google.android.material.appbar.MaterialToolbar
import com.samanbrar.sklabruns2.R
import com.samanbrar.sklabruns2.database.ExerciseDatabase
import com.samanbrar.sklabruns2.database.ExerciseRepository
import com.samanbrar.sklabruns2.database.ExerciseViewModel
import com.samanbrar.sklabruns2.database.ExerciseViewModelFactory
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryDisplayActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_EXERCISE_ID = "extra_exercise_id"
    }
    private lateinit var viewModel: ExerciseViewModel
    private lateinit var repository: ExerciseRepository
    private var exerciseId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_display_history)

        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))

        exerciseId = intent.getLongExtra("exercise_id", -1L)
        if (exerciseId <= 0L) {
            Toast.makeText(this, "Invalid entry.", Toast.LENGTH_SHORT).show()
            finish(); return
        }

        val db = ExerciseDatabase.getInstance(this)
        repository = ExerciseRepository(db.exerciseDatabaseDao)
        viewModel = ViewModelProvider(this, ExerciseViewModelFactory(repository))
            .get(ExerciseViewModel::class.java)

        lifecycleScope.launch {
            val e = repository.getById(exerciseId)
            if (e == null) {
                Toast.makeText(this@HistoryDisplayActivity, "Entry not found.", Toast.LENGTH_SHORT).show()
                finish(); return@launch
            }

            // labels are taken from arrays.xml
            val inputLabels = runCatching { resources.getStringArray(R.array.input_types) }.getOrNull()
            val inputText = inputLabels?.getOrNull(e.inputType) ?: when (e.inputType) {
                0 -> "Manual Entry"; 1 -> "GPS"; 2 -> "Automatic"; else -> "Unknown"
            }

            val actLabels = resources.getStringArray(R.array.activity_types)
            val activityText = actLabels.getOrNull(e.activityType) ?: "Other"

            val dateStr = SimpleDateFormat("HH:mm:ss MMM dd yyyy", Locale.getDefault())
                .format(Date(e.dateTimeMillis))
            val mins = (e.duration / 60.0).toInt()
            val secs = (e.duration % 60.0).toInt()
            val km   = e.distance / 1000.0

            findViewById<TextView>(R.id.tvInputType).text   = inputText
            findViewById<TextView>(R.id.tvActivityType).text = activityText
            findViewById<TextView>(R.id.tvDateTime).text     = dateStr
            findViewById<TextView>(R.id.tvDuration).text     = "${mins}mins ${secs}secs"
            findViewById<TextView>(R.id.tvDistance).text     = String.format(Locale.getDefault(), "%.2f Kilometers", km)
            findViewById<TextView>(R.id.tvCalories).text     = "${e.calorie.toInt()} cals"
            findViewById<TextView>(R.id.tvHeartRate).text    = "${e.heartRate.toInt()} bpm"
            findViewById<TextView>(R.id.tvComment).text      = e.comment
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_display_history, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return if (item.itemId == R.id.action_delete) {
            lifecycleScope.launch {
                viewModel.delete(exerciseId)
                Toast.makeText(this@HistoryDisplayActivity, "Entry #$exerciseId deleted.", Toast.LENGTH_SHORT).show()
                finish()
            }
            true
        } else super.onOptionsItemSelected(item)
    }
}
