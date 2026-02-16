package com.samanbrar.sklabruns2.ui.start

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.os.IBinder
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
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

class MapDisplayActivity : AppCompatActivity(), OnMapReadyCallback {
    private val locationPermissions = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true
                    || results[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (granted) {
                centerMapOnLastKnownLocation()
                startAndBindTrackingService()
            } else {
                Toast.makeText(this, "Location permission required.", Toast.LENGTH_LONG).show()
                finish()
            }
        }

    companion object {
        const val EXTRA_INPUT_TYPE = "extra_input_type"
        const val EXTRA_ACTIVITY_TYPE = "extra_activity_type"
        const val EXTRA_EXERCISE_ID = "extra_exercise_id"
    }
    private lateinit var viewModel: ExerciseViewModel

    // Google Map objects
    private var googleMap: GoogleMap? = null
    private var routePolyline: Polyline? = null
    private var startMarker: Marker? = null
    private var endMarker: Marker? = null
    private var mapCentered: Boolean = false   // only center/zoom once

    // Service
    private var trackingService: TrackingService? = null
    private var isBound: Boolean = false

    // UI elements from activity_map_display.xml
    private lateinit var btnSave: Button
    private lateinit var btnCancel: Button
    private lateinit var tvStats: TextView     // single TextView for all stats (type_stats)
    private lateinit var fusedLocationClient: FusedLocationProviderClient


    /**
     * Connection for binding to TrackingService.
     * This is effectively where we  are hooking into "location changed" events,
     * via observing the LiveData<Exercise> exposed by the service.
     */
    private val serviceConnection = object : ServiceConnection {
        @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
        override fun onServiceConnected(name: ComponentName?, serviceBinder: IBinder?) {
            val binder = serviceBinder as TrackingService.TrackingBinder
            trackingService = binder.getService()
            isBound = true

            // Observe exercise updates from the service
            trackingService?.currentExercise?.observe(this@MapDisplayActivity) { exercise ->
                exercise?.let {
                    updateMapWithExercise(it)
                    updateStatusViews(it)
                }
            }

            // Start tracking automatically once we are bound
            val inputType = intent.getIntExtra(EXTRA_INPUT_TYPE, 1)
            val activityType = intent.getIntExtra(EXTRA_ACTIVITY_TYPE, 0)
            trackingService?.startTracking(inputType, activityType)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            isBound = false
            trackingService = null
        }
    }

    // Lifecycle
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map_display)

        //for the very first pin's location
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        //  ViewModel wired with factory
        val dao = ExerciseDatabase.getInstance(application).exerciseDatabaseDao
        val repository = ExerciseRepository(dao)
        val factory = ExerciseViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[ExerciseViewModel::class.java]

        // Map fragment
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        // Bind UI elements from XML
        btnSave = findViewById(R.id.btnSave)
        btnCancel = findViewById(R.id.btnCancel)
        tvStats = findViewById(R.id.type_stats)

        // SAVE: stop tracking, save to DB, toast
        btnSave.setOnClickListener {
            trackingService?.stopTracking()
            val snapshot: Exercise? = trackingService?.getCurrentExerciseSnapshot()
            if (snapshot != null) {
                viewModel.insert(snapshot)
                Toast.makeText(this, "Saved!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "No information saved", Toast.LENGTH_SHORT).show()
            }
            finish()
        }

        // CANCEL: stop tracking, clear service state
        btnCancel.setOnClickListener {
            trackingService?.stopTracking()
            trackingService?.clearTrackingState()
            Toast.makeText(this, "No information saved", Toast.LENGTH_SHORT).show()
            finish()
        }

        ensureLocationPermissionAndStart()
    }

    private fun ensureLocationPermissionAndStart() {

        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            // Permission already granted
            centerMapOnLastKnownLocation()
            startAndBindTrackingService()
        } else {
            // Ask user for permission
            locationPermissionLauncher.launch(locationPermissions)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isBound) {
            unbindService(serviceConnection)
            isBound = false
        }
    }

    // Map
    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        map.uiSettings.isZoomControlsEnabled = true
    }

    private fun updateMapWithExercise(exercise: Exercise) {
        val map = googleMap ?: return

        // locationList is already an ArrayList<LatLng>
        val location_list: ArrayList<LatLng> = exercise.locationList ?: return
        if (location_list.isEmpty()) return

        // First point: center the map & add "Start" marker only once
        if (!mapCentered) {
            val firstLatLng: LatLng = location_list.first()

            val cameraUpdate = CameraUpdateFactory.newLatLngZoom(firstLatLng, 17f)
            map.animateCamera(cameraUpdate)

            startMarker = map.addMarker(
                MarkerOptions()
                    .position(firstLatLng)
                    .title("Start")
            )

            mapCentered = true
        }

        // Every update: one polyline + end marker
        routePolyline?.remove()
        endMarker?.remove()

        val polylineOptions = PolylineOptions()
            .width(10f)
            .geodesic(true)

        val boundsBuilder = LatLngBounds.Builder()

        location_list.forEach { latLng ->
            polylineOptions.add(latLng)
            boundsBuilder.include(latLng)
        }

        // Polyline for the entire trace
        routePolyline = map.addPolyline(polylineOptions)

        // End marker at the last location
        val lastLatLng: LatLng = location_list.last()
        endMarker = map.addMarker(
            MarkerOptions()
                .position(lastLatLng)
                .title("End")
        )

        // adjusting camera to keep whole route visible (a later TO-DO work)
        val bounds = boundsBuilder.build()
        val padding = 100
        map.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, padding))
    }

    private fun updateStatusViews(exercise: Exercise) {

        // 1) Use the index stored in the Exercise
        val activityIndex = exercise.activityType

        val activityName = when (activityIndex) {
            0 -> "Standing"
            1 -> "Walking"
            2 -> "Running"
            else -> "OTHER"
        }
        //need to keep updating activityName dynamically in case of Automatic activity

        //convert from meters to kms
        val distanceKm   = exercise.distance / 1000.0        // meters -> km
        val avgSpeedKmh  = exercise.avgSpeed * 3.6           // m/s -> km/h
        val curSpeedKmh  = exercise.avgPace * 3.6            // m/s -> km/h

        // 3) Build the stats string
        val statsText = """
        Type: $activityName
        Avg speed: ${"%.1f".format(avgSpeedKmh)} km/h
        Cur speed: ${"%.1f".format(curSpeedKmh)} km/h
        Climb: ${"%.1f".format(exercise.climb)} km
        Calorie: ${"%.1f".format(exercise.calories)}
        Distance: ${"%.1f".format(distanceKm)} km
    """.trimIndent()

        tvStats.text = statsText
    }

    // ======2 Helper Functions=====//
    private fun centerMapOnLastKnownLocation() {
        val map = googleMap ?: return
        try {
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location: Location? ->
                    if (location != null && !mapCentered) {
                        val latLng = LatLng(location.latitude, location.longitude)

                        val cameraUpdate =
                            CameraUpdateFactory.newLatLngZoom(latLng, 17f)
                        map.animateCamera(cameraUpdate)

                        // Optional: drop an initial marker
                        startMarker = map.addMarker(
                            MarkerOptions()
                                .position(latLng)
                                .title("Start")
                        )

                        mapCentered = true
                    }
                }
        } catch (e: SecurityException) {
        }
    }
    private fun startAndBindTrackingService() {
        val serviceIntent = Intent(this, TrackingService::class.java)
        startService(serviceIntent)  // explicit start as required by assignment
        bindService(serviceIntent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

}
