package com.samanbrar.sklabruns2.database

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class ExerciseRepository(private val dao: ExerciseDatabaseDao) {

    val allExercises: Flow<List<Exercise>> = dao.getAllExercises()

    // Fire-and-forget insert
    fun insertAsync(exercise: Exercise) {
        CoroutineScope(IO).launch {
            dao.insertExercise(exercise)
        }
    }
    suspend fun insertSuspend(exercise: Exercise): Long = dao.insertExercise(exercise)

    suspend fun getById(id: Long): Exercise? {
        return dao.getById(id)
    }

    fun delete(id: Long) {
        CoroutineScope(IO).launch { dao.deleteExercise(id) }
    }

    fun deleteAll() {
        CoroutineScope(IO).launch { dao.deleteAll() }
    }
}
