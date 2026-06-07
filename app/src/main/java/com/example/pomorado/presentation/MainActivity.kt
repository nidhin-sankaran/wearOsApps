package com.example.pomorado.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.*
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.example.pomorado.presentation.theme.PomoradoTheme
import java.util.concurrent.TimeUnit

import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PomoradoApp()
        }
    }
}

@Composable
fun PomoradoApp() {
    val navController = rememberSwipeDismissableNavController()
    val viewModel: PomoradoViewModel = viewModel()

    PomoradoTheme {
        AppScaffold {
            SwipeDismissableNavHost(
                navController = navController,
                startDestination = "task_list"
            ) {
                composable("task_list") {
                    TaskListScreen(
                        viewModel = viewModel,
                        onTaskSelected = { taskId ->
                            navController.navigate("timer/$taskId")
                        },
                        onStatsClicked = {
                            navController.navigate("stats")
                        },
                        onEditClicked = { taskId ->
                            navController.navigate("edit/$taskId")
                        }
                    )
                }
                composable(
                    "timer/{taskId}",
                    arguments = listOf(navArgument("taskId") { type = NavType.IntType })
                ) { backStackEntry ->
                    val taskId = backStackEntry.arguments?.getInt("taskId") ?: 1
                    TimerScreen(viewModel = viewModel, taskId = taskId)
                }
                composable("stats") {
                    StatsScreen(viewModel = viewModel)
                }
                composable(
                    "edit/{taskId}",
                    arguments = listOf(navArgument("taskId") { type = NavType.IntType })
                ) { backStackEntry ->
                    val taskId = backStackEntry.arguments?.getInt("taskId") ?: 1
                    EditTaskScreen(viewModel = viewModel, taskId = taskId, onDone = {
                        navController.popBackStack()
                    })
                }
            }
        }
    }
}

@Composable
fun TaskListScreen(
    viewModel: PomoradoViewModel,
    onTaskSelected: (Int) -> Unit,
    onStatsClicked: () -> Unit,
    onEditClicked: (Int) -> Unit
) {
    val tasks by viewModel.tasks.collectAsState()
    val listState = rememberTransformingLazyColumnState()

    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                ListHeader {
                    Text("Pomorado Tasks")
                }
            }
            items(tasks.size) { index ->
                val task = tasks[index]
                Button(
                    onClick = { onTaskSelected(task.id) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(task.name, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onEditClicked(task.id) }) {
                            Text("✎", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = onStatsClicked,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("View Stats")
                }
            }
        }
    }
}

@Composable
fun TimerScreen(viewModel: PomoradoViewModel, taskId: Int) {
    val timerSeconds by viewModel.timerSeconds.collectAsState()
    val isRunning by viewModel.isRunning.collectAsState()
    val isFocusMode by viewModel.isFocusMode.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val task = tasks.find { it.id == taskId }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = task?.name ?: "Task $taskId",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = if (isFocusMode) "Focus" else "Break",
                color = if (isFocusMode) Color.Red else Color.Green,
                style = MaterialTheme.typography.labelMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formatTime(timerSeconds),
                style = MaterialTheme.typography.displayMedium
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!isRunning) {
                    Button(onClick = { viewModel.startTimer(taskId) }) {
                        Text(if (timerSeconds > 0) "Resume" else "Start")
                    }
                    if (timerSeconds > 0) {
                        Button(
                            onClick = { viewModel.stopTimer() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Gray)
                        ) {
                            Text("Reset")
                        }
                    }
                } else {
                    Button(onClick = { viewModel.pauseTimer() }) {
                        Text("Pause")
                    }
                    Button(
                        onClick = { viewModel.stopTimer() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray)
                    ) {
                        Text("Stop")
                    }
                }
            }
        }
    }
}

@Composable
fun StatsScreen(viewModel: PomoradoViewModel) {
    val stats by viewModel.weeklyStats.collectAsState()
    val listState = rememberTransformingLazyColumnState()

    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = contentPadding,
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                ListHeader {
                    Text("Weekly Stats (Hours)")
                }
            }
            // Display stats for each day of the week
            val days = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
            items(7) { index ->
                // Calendar.SUNDAY is 1, so index + 1
                val dayOfWeek = index + 1
                val hours = stats[dayOfWeek] ?: 0.0
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(days[index])
                    Text("%.2f h".format(hours))
                }
            }
            item {
                Button(
                    onClick = { 
                        viewModel.resetAllStats()
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Reset All Stats")
                }
            }
        }
    }
}

@Composable
fun EditTaskScreen(viewModel: PomoradoViewModel, taskId: Int, onDone: () -> Unit) {
    val tasks by viewModel.tasks.collectAsState()
    val task = tasks.find { it.id == taskId }
    var name by remember { mutableStateOf(task?.name ?: "") }

    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Edit Name")
            // Simple text input for Wear OS is tricky without a keyboard.
            // Usually, we'd use a RemoteInput or a specialized picker.
            // For this demo, we'll just have a few preset options or a simple toggle
            // because implementing a full keyboard input is complex here.
            // But let's assume we use a basic Button based "keyboard" or just 
            // a simple name incrementer for demonstration.
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { name = "Focus $taskId" }) { Text("A") }
                Button(onClick = { name = "Work $taskId" }) { Text("B") }
                Button(onClick = { name = "Study $taskId" }) { Text("C") }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            Text("New: $name")
            Spacer(modifier = Modifier.height(8.dp))
            
            Button(onClick = {
                viewModel.updateTaskName(taskId, name)
                onDone()
            }) {
                Text("Save")
            }
            
            Button(
                onClick = { 
                    viewModel.resetSessions(taskId)
                    onDone()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Gray)
            ) {
                Text("Reset Sessions")
            }
        }
    }
}

fun formatTime(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%02d:%02d".format(mins, secs)
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
fun TaskListPreview() {
    PomoradoTheme {
        AppScaffold {
            // Mocking views for preview
            Text("Task List Preview", modifier = Modifier.fillMaxSize(), textAlign = TextAlign.Center)
        }
    }
}
