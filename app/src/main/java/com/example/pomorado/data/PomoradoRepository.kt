package com.example.pomorado.data

import com.example.pomorado.data.local.PomoradoDao
import com.example.pomorado.data.model.FocusSession
import com.example.pomorado.data.model.Task
import kotlinx.coroutines.flow.Flow
import java.util.*

class PomoradoRepository(private val dao: PomoradoDao) {

    val allTasks: Flow<List<Task>> = dao.getAllTasks()

    suspend fun updateTaskName(id: Int, newName: String) {
        dao.updateTask(Task(id, newName))
    }

    suspend fun addFocusSession(taskId: Int, durationMillis: Long) {
        dao.insertSession(FocusSession(taskId = taskId, timestamp = System.currentTimeMillis(), durationMillis = durationMillis))
    }

    fun getSessionsForLastWeek(): Flow<List<FocusSession>> {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -7)
        return dao.getSessionsSince(calendar.timeInMillis)
    }

    suspend fun resetTaskSessions(taskId: Int) {
        dao.deleteSessionsForTask(taskId)
    }

    suspend fun resetAllSessions() {
        dao.deleteAllSessions()
    }

    suspend fun cleanupOldSessions() {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -7)
        dao.deleteOldSessions(calendar.timeInMillis)
    }

    suspend fun ensureInitialTasks() {
        val defaultNames = listOf("Work", "Study", "Task 3", "Task 4", "Task 5")
        for (i in 1..5) {
            dao.insertTask(Task(i, defaultNames[i - 1]))
        }
    }
}
