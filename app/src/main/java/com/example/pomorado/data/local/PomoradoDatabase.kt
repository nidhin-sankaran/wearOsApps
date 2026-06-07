package com.example.pomorado.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.pomorado.data.model.FocusSession
import com.example.pomorado.data.model.Task

@Database(entities = [Task::class, FocusSession::class], version = 1, exportSchema = false)
abstract class PomoradoDatabase : RoomDatabase() {
    abstract fun dao(): PomoradoDao
}
