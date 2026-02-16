package com.samanbrar.sklabruns2.ui.history

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.Polyline
import com.google.android.gms.maps.model.PolylineOptions
import com.samanbrar.sklabruns2.R
import com.samanbrar.sklabruns2.database.Exercise
import com.samanbrar.sklabruns2.database.ExerciseDatabase
import com.samanbrar.sklabruns2.database.ExerciseRepository
import com.samanbrar.sklabruns2.database.ExerciseViewModel
import com.samanbrar.sklabruns2.database.ExerciseViewModelFactory
import kotlinx.coroutines.launch

class DisplayMapHistoryActivity : AppCompatActivity(), OnMapReadyCallback {

    companion object {
        const val EXTRA_EXERCISE_ID = "extra_exercise_id"
    }

    private lateinit var mMap: GoogleMap
    private lateinit var statsTextView: TextView
    private lateinit var btnDelete: Button

    private lateinit var viewModel: ExerciseViewModel

    private var startMarker: Marker? = null
    private var endMarker: Marker? = null
    private var pathPolyline: Polyline? = null
    private var mapCentered = false

    private var historyExerciseId: Long = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Re-use the SAME layout as MapDisplayActivity so UI matches
        setContentView(R.layout.activity_display_map_history)

        statsTextView = findViewById(R.id.type_stats)

        //1 Delete Button
        btnDelete = findViewById(R.id.btnDelete)

        //clickListener for Delete button such that it invokes the Delete query of Database
        btnDelete.setOnClickListener {
            if (historyExerciseId == -1L) {
                Toast.makeText(this, "Invalid entry.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Run deletion
            viewModel.delete(historyExerciseId)

            Toast.makeText(this, "Entry deleted.", Toast.LENGTH_SHORT).show()

            // Close this screen and return to History list
            finish()
        }


        // ViewModel / Repository setup (same as MapDisplayActivity)
        val dao = ExerciseDatabase.getInstance(application).exerciseDatabaseDao
        val repository = ExerciseRepository(dao)
        val factory = ExerciseViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[ExerciseViewModel::class.java]

        // the row to load as per request
        historyExerciseId = intent.getLongExtra(EXTRA_EXERCISE_ID, -1L)

        // prepare the map
        val mapFragment =
            supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        if (historyExerciseId < 0) {
            Toast.makeText(this, "No exercise id passed.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        loadHistoryExercise(historyExerciseId)
    }

    private fun loadHistoryExercise(rowId: Long) {
        lifecycleScope.launch {
            val exercise = viewModel.getById(rowId)
            if (exercise == null) {
                Toast.makeText(
                    this@DisplayMapHistoryActivity,
                    "Entry not found in database.",
                    Toast.LENGTH_SHORT
                ).show()
                finish()
                return@launch
            }

            updateFromExercise(exercise)
        }
    }

    private fun updateFromExercise(exercise: Exercise) {
        //retrieved the field locationList (received as LatLng ArrayList)
        val locations = exercise.locationList

        // --- Draw route if we have GPS points ---
        if (!locations.isNullOrEmpty()) {
            val start: LatLng = locations.first()

            if (startMarker == null) {
                startMarker = mMap.addMarker(
                    MarkerOptions()
                        .position(start)
                        .title("Start")
                )
            }

            // Polyline for the path
            if (pathPolyline == null) {
                pathPolyline = mMap.addPolyline(
                    PolylineOptions()
                        .width(8f)
                        .color(0xFF000000.toInt())
                        .addAll(locations)
                )
            } else {
                pathPolyline?.points = locations
            }

            // End marker
            val end: LatLng = locations.last()
            if (endMarker == null) {
                endMarker = mMap.addMarker(
                    MarkerOptions()
                        .position(end)
                        .title("End")
                )
            } else {
                endMarker!!.position = end
            }

            // Center camera on the route start once
            if (!mapCentered) {
                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(start, 17f))
                mapCentered = true
            }
        }

        // --- Stats overlay (from DB values) ---
        val distanceKm = exercise.distance / 1000.0
        val durationMin = exercise.duration / 60.0
        val avgSpeedKmh = exercise.avgSpeed * 3.6

        val text = StringBuilder()
        text.append("Type: ").append(activityTypeToString(exercise.activityType)).append("\n")
        text.append(String.format("Avg speed: %.1f km/h\n", avgSpeedKmh))
        text.append("Cur speed: NA\n") // no live speed for history
        text.append(String.format("Distance: %.1f km\n", distanceKm))
        text.append(String.format("Duration: %.1f mins\n", durationMin))
        statsTextView.text = text.toString()
    }

    private fun activityTypeToString(type: Int): String {
        return when (type) {
            0 -> "Standing"
            1 -> "Walking"
            2 -> "Running"
            else -> "Other"
        }
    }
}
