package com.example.pomorado.presentation

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.*
import androidx.core.app.NotificationCompat
import com.example.pomorado.R
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow

class TimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var timerJob: Job? = null

    companion object {
        val timerSeconds = MutableStateFlow(0)
        val isRunning = MutableStateFlow(false)
        val isFocusMode = MutableStateFlow(true)
        var onTimerFinished: (() -> Unit)? = null

        const val CHANNEL_ID = "TimerServiceChannel"
        const val NOTIFICATION_ID = 1
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        when (action) {
            "START" -> startTimer()
            "PAUSE" -> pauseTimer()
            "STOP" -> stopTimer()
        }
        return START_STICKY
    }

    private fun startTimer() {
        if (isRunning.value) return
        isRunning.value = true
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())

        timerJob = serviceScope.launch {
            while (timerSeconds.value > 0) {
                delay(1000)
                timerSeconds.value -= 1
                updateNotification()
            }
            isRunning.value = false
            onTimerFinished?.invoke()
            stopForeground(STOP_FOREGROUND_DETACH)
            stopSelf()
        }
    }

    private fun pauseTimer() {
        timerJob?.cancel()
        isRunning.value = false
        stopForeground(STOP_FOREGROUND_DETACH)
    }

    private fun stopTimer() {
        timerJob?.cancel()
        isRunning.value = false
        timerSeconds.value = 0
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotification(): Notification {
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val mode = if (isFocusMode.value) "Focus" else "Break"
        val time = "%02d:%02d".format(timerSeconds.value / 60, timerSeconds.value % 60)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Pomorado - $mode")
            .setContentText("Time remaining: $time")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, createNotification())
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                CHANNEL_ID, "Timer Service Channel",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(serviceChannel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
