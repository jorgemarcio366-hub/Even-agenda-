package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(tableName = "agenda_programs")
data class AgendaProgram(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val durationText: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isCompleted: Boolean = false
)

@Entity(
    tableName = "agenda_tasks",
    foreignKeys = [
        ForeignKey(
            entity = AgendaProgram::class,
            parentColumns = ["id"],
            childColumns = ["programId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class AgendaTask(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val programId: Int,
    val phaseName: String, // e.g. "Week 1", "Day 1"
    val title: String,
    val description: String,
    val isCompleted: Boolean = false,
    val orderIndex: Int = 0,
    val scheduledDate: Long? = null // Timestamp when scheduled
)
