package com.samanbrar.sklabruns2.ui.start

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng
import com.samanbrar.sklabruns2.R
import com.samanbrar.sklabruns2.database.Exercise

/**
 * TrackingService:
 * - Creates and owns an Exercise object while a workout is being recorded.
 * - Listens for location updates and maintains a route (list of RoutePoint).
 * - Updates exercise metrics: distance, avg speed, current speed, climb, calories, etc.
 * - Exposes LiveData<Exercise> so MapDisplayActivity can render the map and stats.
 * - Shows a notification icon at the top while tracking (non-foreground as per assignment).
 */
class TrackingService : Service(), SensorEventListener {

    // For activity recognition
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null

    private val accBlock = DoubleArray(64)      // 64-sample block
    private var accBlockIndex = 0
    private val fft = FFT(64)

    private val labelCounts = intArrayOf(0, 0, 0) // [still, walk, run] counts
    companion object {
        private const val NOTIFICATION_CHANNEL_ID = "tracking_channel"
        private const val NOTIFICATION_ID = 1001
    }

    // Binder given to clients
    inner class TrackingBinder : Binder() {
        fun getService(): TrackingService = this@TrackingService
    }

    private val binder = TrackingBinder()

    // LiveData for the current exercise entry being recorded
    private val _currentExercise = MutableLiveData<Exercise>()
    val currentExercise: LiveData<Exercise> get() = _currentExercise

    // Internal mutable state
    private var exercise: Exercise? = null
    // Holds the live GPS path while tracking

    //Local variable (ArrayList) for this particular exercise
    private val locationList = arrayListOf<LatLng>()

    // Location client
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var locationCallback: LocationCallback? = null

    // Tracking state
    private var isTracking = false
    private var startTimeMillis: Long = 0L
    private var lastLocation: Location? = null
    //so that we dont use the very first location retrieved, which may be very far
    var hasGoodFix = false


    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        createNotificationChannel()
        showTrackingNotification()
    }

    override fun onBind(intent: Intent?): IBinder {
        // Return binder so the activity can interact with the service
        return binder
    }

    override fun onDestroy() {
        super.onDestroy()
        stopLocationUpdates()
        cancelTrackingNotification()
    }

    /**
     * Initialize a new Exercise entry and start receiving location updates.
     * Call this from MapDisplayActivity once permissions are granted and user taps "Start".
     */
    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    fun startTracking(inputType: Int, activityType: Int) {
        if (isTracking) return

        isTracking = true
        startTimeMillis = System.currentTimeMillis()
        lastLocation = null
        locationList.clear()

        //extra sensor for automatic type
        if (inputType == INPUT_TYPE_AUTOMATIC) {
            startAccelerometerUpdates()
        }
        //same for both input types
        startLocationUpdates()

        // Create a fresh exercise entry with zeros; we will update it as we get data
        exercise = Exercise(
            id = 0L, // will be assigned when inserted into DB later
            inputType = inputType,
            activityType = activityType,
            dateTimeMillis = startTimeMillis,
            duration = 0.0,
            distance = 0.0,
            avgSpeed = 0.0,
            avgPace = 0.0,
            climb = 0.0,
            calories = 0.0,
            locationList = arrayListOf<LatLng>()
        )

        // Push initial value
        _currentExercise.value = exercise!!

        // reset label counts
        labelCounts[0] = 0
        labelCounts[1] = 0
        labelCounts[2] = 0
        accBlockIndex = 0
    }

    private fun startAccelerometerUpdates() {
        accelerometer?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_GAME
            )
        }
    }

    private fun stopAccelerometerUpdates() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!isTracking) return
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) return

        val x = event.values[0].toDouble()
        val y = event.values[1].toDouble()
        val z = event.values[2].toDouble()

        val mag = Math.sqrt(x * x + y * y + z * z)

        accBlock[accBlockIndex++] = mag

        if (accBlockIndex == accBlock.size) {
            // We have 64 samples → build feature vector
            runClassificationOnBlock()
            accBlockIndex = 0
        }
    }


    //Professor mentioned to skip implementation of this part
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun runClassificationOnBlock() {
        val n = accBlock.size

        // Prepare re & im for FFT
        val re = accBlock.copyOf()
        val im = DoubleArray(n) { 0.0 }

        // Apply FFT in place
        fft.fft(re, im)

        // Build feature vector: 64 magnitudes + MAX magnitude
        val features = Array<Any>(65) { 0.0 }
        var maxMag = Double.NEGATIVE_INFINITY

        for (i in 0 until n) {
            val mag = Math.sqrt(re[i] * re[i] + im[i] * im[i])
            features[i] = mag
            if (mag > maxMag) maxMag = mag
        }
        features[64] = maxMag

        // Classify with Weka model
        val label = try {
            WekaClassifier.classify(features).toInt()   // 0,1,2
        } catch (e: Exception) {
            e.printStackTrace()
            return
        }

        if (label in 0..2) {
            labelCounts[label]++
            updateActivityTypeFromLabels()
        }
    }

    private fun updateActivityTypeFromLabels() {
        val ex = exercise ?: return

        val bestLabel = labelCounts.indices.maxBy { labelCounts[it] }

        val updated = ex.copy(activityType = bestLabel)
        exercise = updated
        _currentExercise.value = updated   // MapDisplayActivity sees new Type: ...
    }




    /**
     * Stop tracking. The Activity should then take the final Exercise from LiveData and insert it
     * into the database via ViewModel/Repository.
     */
    fun stopTracking() {
        if (!isTracking) return

        isTracking = false
        stopLocationUpdates()
        stopAccelerometerUpdates()
        // We keep the final exercise in LiveData for the Activity to save into DB
        // After Activity saves, it may call clearTrackingState() if desired.
    }

    /**
     * Return a snapshot of the current exercise (for saving to DB).
     */
    fun getCurrentExerciseSnapshot(): Exercise? {
        return exercise?.copy(locationList = ArrayList(locationList))
    }

    /**
     * Optional: clear internal state after saving to DB.
    fun clearTrackingState() {
        exercise = null
        route.clear()
        //was having input type mismatch
        _currentExercise.value = null
    }
     */

    // ---------------- Location Updates ---------------- //

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    private fun startLocationUpdates() {
        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY, // high accuracy for tracking
            2000L // 2 seconds interval (tweak as needed)
        ).setMinUpdateIntervalMillis(1000L)
            .setMinUpdateDistanceMeters(1f)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                for (location in result.locations) {
                    processNewLocation(location)
                }
            }
        }

        // Make sure location permission is granted before calling this in Activity
        fusedLocationClient.requestLocationUpdates(
            request,
            locationCallback!!,
            mainLooper
        )
    }

    private fun stopLocationUpdates() {
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
            locationCallback = null
        }
    }

    /**
     * Process new location, update route, and recompute exercise metrics.
     * All state mutation happens here in the service.
     */
    private fun processNewLocation(location: Location) {
        val ex = exercise ?: return

        // Skip the first location fix to avoid using stale/cached GPS point
        if (!hasGoodFix) {
            lastLocation = location
            hasGoodFix = true
            // Also add this first point to the route but do NOT calculate distance
            locationList.add(LatLng(location.latitude, location.longitude))
            return
        }

        val latLng = LatLng(location.latitude, location.longitude)
        locationList.add(latLng)

        val now = System.currentTimeMillis()
        val durationSeconds = (now - startTimeMillis) / 1000.0

        var distanceMeters = ex.distance
        var climbMeters = ex.climb
        var curSpeed = 0.0

        lastLocation?.let { last ->
            val segmentDistance = last.distanceTo(location).toDouble() // meters
            distanceMeters += segmentDistance

            // If altitude is available, accumulate climb (simple version)
            if (location.hasAltitude() && last.hasAltitude()) {
                val deltaAlt = location.altitude - last.altitude
                if (deltaAlt > 0) {
                    climbMeters += deltaAlt
                }
            }

            // current speed (m/s) from API if available, else approximate
            curSpeed = if (location.hasSpeed()) {
                location.speed.toDouble()
            } else {
                // approx speed = distance / time; you could use timestamps
                segmentDistance / 2.0 // assuming 2 s interval
            }
        }

        lastLocation = location

        val avgSpeed = if (durationSeconds > 0) distanceMeters / durationSeconds else 0.0

        // Simple calorie estimation; replace with your assignment formula if needed
        val calories = distanceMeters * 0.06 // placeholder

        // Update the exercise with new metrics and route
        val updatedExercise = ex.copy(
            duration = durationSeconds,
            distance = distanceMeters,
            avgSpeed = avgSpeed,
            avgPace = curSpeed,
            climb = climbMeters,
            calories = calories,
            locationList = ArrayList(locationList)
        )

        exercise = updatedExercise
        _currentExercise.value = updatedExercise
    }

    // ---------------- Notification Management ---------------- //

    /**
     * Create the notification channel for showing GPS tracking icon.
     */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "GPS Tracking"
            val descriptionText = "Shows when GPS tracking is active."
            val importance = NotificationManager.IMPORTANCE_LOW
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                name,
                importance
            ).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Show a persistent notification (icon) while tracking is active.
     * This is NOT a foreground service, as requested by your professor.
     */
    private fun showTrackingNotification() {
        val notification: Notification = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_gps_notification) // TODO: this icon in /res/drawable
            .setContentTitle("MyRuns GPS")
            .setContentText("Tracking GPS activity...")
            .setOngoing(true) // makes it feel persistent
            .build()

        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    /**
     * Remove the notification icon when the service is destroyed.
     */
    private fun cancelTrackingNotification() {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(NOTIFICATION_ID)
    }

    fun clearTrackingState() {
        currentExercise.value?.locationList?.clear()
        currentExercise.value?.distance = 0.0
        currentExercise.value?.avgSpeed = 0.0
        currentExercise.value?.calories = 0.0
        currentExercise.value?.climb = 0.0
        currentExercise.value?.duration = 0.0
    }

}
