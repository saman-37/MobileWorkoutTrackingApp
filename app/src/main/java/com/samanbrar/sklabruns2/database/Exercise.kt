package com.samanbrar.sklabruns2.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.google.android.gms.maps.model.LatLng
import java.util.Calendar

@Entity(tableName = "exercise_table")
data class Exercise(
    @PrimaryKey(autoGenerate = true)
    var id: Long = 0L,

    @ColumnInfo(name = "input_type")    // 0 = Manual, 1 = GPS, 2 = Automatic
    var inputType: Int = 0,

    @ColumnInfo(name = "activity_type") // Running, Walking, Cycling, etc.
    var activityType: Int = 0,

    // Store time as epoch millis (Room-friendly)
    @ColumnInfo(name = "date_time_millis")
    var dateTimeMillis: Long = System.currentTimeMillis(),

    // Core metrics (in SI units)
    @ColumnInfo(name = "duration_secs")
    var duration: Double = 0.0,         // seconds

    @ColumnInfo(name = "distance_m")
    var distance: Double = 0.0,         // meters

    @ColumnInfo(name = "calorie")
    var calorie: Double = 0.0,

    @ColumnInfo(name = "heart_rate")
    var heartRate: Double = 0.0,

    @ColumnInfo(name = "comment")
    var comment: String = "",

    // Derived values (optional)
    @ColumnInfo(name = "avg_pace_s_per_m")
    var avgPace: Double = 0.0,

    @ColumnInfo(name = "avg_speed_m_per_s")
    var avgSpeed: Double = 0.0,

    @ColumnInfo(name = "climb_m")
    var climb: Double = 0.0,

    @ColumnInfo(name = "calories")
    var calories: Double = 0.0,

    // locationList: ArrayList <LatLng>
    /*The field locationList stores all the GPS coordinates.
    We use BLOB to save all the coordinates*/
    @TypeConverters(RouteTypeConverter::class)
    var locationList: ArrayList<LatLng>? = null

) {
    fun setDateTime(cal: Calendar) {
        dateTimeMillis = cal.timeInMillis
    }

    fun getDateTimeCalendar(): Calendar =
        Calendar.getInstance().apply { timeInMillis = dateTimeMillis }
}
