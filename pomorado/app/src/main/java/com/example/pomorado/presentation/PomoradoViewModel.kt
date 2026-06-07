package com.example.pomorado.presentation

import android.app.Application
import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pomorado.data.PomoradoRepository
import com.example.pomorado.data.local.PomoradoDatabase
import com.example.pomorado.data.model.FocusSession
import com.example.pomorado.data.model.Task
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

class PomoradoViewModel(application: Application) : AndroidViewModel(application) {

    private val database = PomoradoDatabase::class.java.let { 
        androidx.room.Room.databaseBuilder(application, it, "pomorado_db").build()
    }
    private val repository = PomoradoRepository(database.dao())

    val tasks: StateFlow<List<Task>> = repository.allTasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    
    private val _sessions = repository.getSessionsForLastWeek()
    val weeklyStats: StateFlow<Map<Int, Double>> = _sessions.map { sessions ->
        sessions.groupBy { session ->
            val cal = Calendar.getInstance().apply { timeInMillis = session.timestamp }
            cal.get(Calendar.DAY_OF_WEEK)
        }.mapValues { entry ->
            entry.value.sumOf { it.durationMillis }.toDouble() / (1000 * 60 * 60)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _timerSeconds = MutableStateFlow(0)
    val timerSeconds: StateFlow<Int> = _timerSeconds.asStateFlow()

    private val _isFocusMode = MutableStateFlow(true)
    val isFocusMode: StateFlow<Boolean> = _isFocusMode.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private var timerJob: Job? = null
    private var selectedTaskId: Int? = null

    init {
        viewModelScope.launch {
            repository.ensureInitialTasks()
            repository.cleanupOldSessions()
        }
    }

    fun startTimer(taskId: Int) {
        selectedTaskId = taskId
        if (_isRunning.value) return
        
        _isRunning.value = true
        // Only reset time if it's currently 0 (starting fresh)
        if (_timerSeconds.value <= 0) {
            val totalSeconds = if (_isFocusMode.value) 25 * 60 else 5 * 60
            _timerSeconds.value = totalSeconds
        }

        timerJob = viewModelScope.launch {
            while (_timerSeconds.value > 0) {
                delay(1000)
                _timerSeconds.value -= 1
            }
            onTimerFinished()
        }
    }

    private suspend fun onTimerFinished() {
        _isRunning.value = false
        _timerSeconds.value = 0
        vibrate()
        
        if (_isFocusMode.value) {
            selectedTaskId?.let {
                repository.addFocusSession(it, 25L * 60 * 1000)
            }
            _isFocusMode.value = false
        } else {
            _isFocusMode.value = true
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        _isRunning.value = false
    }

    fun stopTimer() {
        timerJob?.cancel()
        _isRunning.value = false
        _timerSeconds.value = 0
    }

    fun updateTaskName(id: Int, name: String) {
        viewModelScope.launch {
            repository.updateTaskName(id, name)
        }
    }

    fun resetSessions(taskId: Int) {
        viewModelScope.launch {
            repository.resetTaskSessions(taskId)
        }
    }

    fun resetAllStats() {
        viewModelScope.launch {
            repository.resetAllSessions()
        }
    }

    private fun vibrate() {
        val vibrator = getApplication<Application>().getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (vibrator.hasVibrator()) {
            vibrator.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
