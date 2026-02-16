package com.samanbrar.sklabruns2.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
//assuming we wont need to deal with version numbers as user will download new app
@Database(
    entities = [Exercise::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(RouteTypeConverter::class)
abstract class ExerciseDatabase : RoomDatabase() {

    abstract val exerciseDatabaseDao: ExerciseDatabaseDao

    companion object {
        @Volatile
        private var INSTANCE: ExerciseDatabase? = null

        fun getInstance(context: Context): ExerciseDatabase {
            synchronized(this) {
                var instance = INSTANCE
                if (instance == null) {
                    instance = Room.databaseBuilder(
                        context.applicationContext,
                        ExerciseDatabase::class.java,
                        "exercise_table"
                    )
                        .build()
                    INSTANCE = instance
                }
                return instance
            }
        }
    }
}
