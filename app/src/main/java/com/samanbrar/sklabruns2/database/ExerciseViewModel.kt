package com.samanbrar.sklabruns2.database

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class ExerciseViewModel(private val repository: ExerciseRepository) : ViewModel() {

    val allExercisesLiveData: LiveData<List<Exercise>> =
        repository.allExercises.asLiveData()

    // Insert and report back the new rowId 
    fun insert(exercise: Exercise, onInserted: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.insertSuspend(exercise)
            onInserted(id)
        }
    }
    fun delete(id: Long) {
        repository.delete(id)
    }

    fun deleteAll() {
        repository.deleteAll()
    }
    
    //function named getById that is used by MapDisplayActivity to show past workout data; that returns an Exercise
    suspend fun getById(id: Long): Exercise? {
        return repository.getById(id)
    }
}

class ExerciseViewModelFactory(private val repository: ExerciseRepository) :
    ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ExerciseViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ExerciseViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
