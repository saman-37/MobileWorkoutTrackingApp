package com.samanbrar.sklabruns2.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDatabaseDao {
    @Insert
    suspend fun insertExercise(exercise: Exercise): Long  // return new rowId

    @Query("SELECT * FROM exercise_table ORDER BY date_time_millis DESC")
    fun getAllExercises(): Flow<List<Exercise>>

    @Query("SELECT * FROM exercise_table WHERE id = :key LIMIT 1")
    suspend fun getExerciseById(key: Long): Exercise?

    @Query("DELETE FROM exercise_table")
    suspend fun deleteAll()

    @Query("DELETE FROM exercise_table WHERE id = :key")
    suspend fun deleteExercise(key: Long)

    @Query("SELECT * FROM exercise_table WHERE id = :id")
    suspend fun getById(id: Long): Exercise?
}
