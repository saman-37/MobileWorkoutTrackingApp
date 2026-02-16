package com.samanbrar.sklabruns2.database

import androidx.room.TypeConverter
import com.google.android.gms.maps.model.LatLng
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Converts between ArrayList<LatLng> and ByteArray (stored as BLOB in SQLite).
 *
 * Used for the locationList field which stores all GPS coordinates.
 * We encode the list as JSON, then store the JSON bytes as a BLOB.
 */
class RouteTypeConverter {

    private val gson = Gson()

    /**
     * Convert a list of LatLng objects into a ByteArray (BLOB) for Room.
     */
    @TypeConverter
    fun fromLatLngListToBytes(locationList: ArrayList<LatLng>?): ByteArray? {
        if (locationList == null) return null
        val json = gson.toJson(locationList)
        return json.toByteArray(Charsets.UTF_8)
    }

    /**
     * Convert a ByteArray (BLOB) from Room back into a list of LatLng.
     */
    @TypeConverter
    fun fromBytesToLatLngList(bytes: ByteArray?): ArrayList<LatLng>? {
        if (bytes == null) return null
        val json = bytes.toString(Charsets.UTF_8)
        val type = object : TypeToken<ArrayList<LatLng>>() {}.type
        return gson.fromJson<ArrayList<LatLng>>(json, type)
    }
}
