package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getIntExtra("task_id", -1)
        val taskTitle = intent.getStringExtra("task_title") ?: "Task Reminder"
        val taskDescription = intent.getStringExtra("task_description") ?: ""
        val programTitle = intent.getStringExtra("program_title") ?: "EVEN"

        Log.d("TaskReminderReceiver", "onReceive: task_id=$taskId")
        if (taskId == -1) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getDatabase(context)
                val dao = db.agendaDao()
                val task = dao.getTaskById(taskId)
                
                if (task != null && !task.isCompleted && task.scheduledDate != null) {
                    val program = dao.getProgramById(task.programId)
                    val progTitle = program?.title ?: programTitle
                    
                    NotificationHelper.sendTaskNotification(
                        context,
                        taskTitle = task.title,
                        taskDescription = task.description,
                        programTitle = progTitle
                    )
                    
                    // Clear the scheduled date as it is now triggered
                    dao.updateTask(task.copy(scheduledDate = null))
                    Log.d("TaskReminderReceiver", "Notification fired and cleared for task_id=$taskId")
                } else {
                    Log.d("TaskReminderReceiver", "Notification skipped: task null, completed, or no schedule date")
                }
            } catch (e: Exception) {
                Log.e("TaskReminderReceiver", "Error firing notification: ${e.message}", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
