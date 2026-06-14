package com.example.pomorado.presentation

import android.app.Application
import android.content.Context
import android.content.Intent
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

    val timerSeconds: StateFlow<Int> = TimerService.timerSeconds.asStateFlow()
    val isFocusMode: StateFlow<Boolean> = TimerService.isFocusMode.asStateFlow()
    val isRunning: StateFlow<Boolean> = TimerService.isRunning.asStateFlow()

    private var selectedTaskId: Int? = null

    init {
        viewModelScope.launch {
            repository.ensureInitialTasks()
            repository.cleanupOldSessions()
        }
        TimerService.onTimerFinished = {
            viewModelScope.launch { onTimerFinished() }
        }
    }

    fun startTimer(taskId: Int) {
        selectedTaskId = taskId
        if (isRunning.value) return
        
        if (TimerService.timerSeconds.value <= 0) {
            val totalSeconds = if (isFocusMode.value) 25 * 60 else 5 * 60
            TimerService.timerSeconds.value = totalSeconds
        }

        val intent = Intent(getApplication(), TimerService::class.java).apply {
            action = "START"
        }
        getApplication<Application>().startForegroundService(intent)
    }

    private suspend fun onTimerFinished() {
        vibrate()
        
        if (isFocusMode.value) {
            selectedTaskId?.let {
                repository.addFocusSession(it, 25L * 60 * 1000)
            }
            TimerService.isFocusMode.value = false
        } else {
            TimerService.isFocusMode.value = true
        }
    }

    fun pauseTimer() {
        val intent = Intent(getApplication(), TimerService::class.java).apply {
            action = "PAUSE"
        }
        getApplication<Application>().startService(intent)
    }

    fun stopTimer() {
        val intent = Intent(getApplication(), TimerService::class.java).apply {
            action = "STOP"
        }
        getApplication<Application>().startService(intent)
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
