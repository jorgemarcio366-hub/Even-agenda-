package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AgendaDao {
    @Query("SELECT * FROM agenda_programs ORDER BY createdAt DESC")
    fun getAllPrograms(): Flow<List<AgendaProgram>>

    @Query("SELECT * FROM agenda_programs WHERE id = :id")
    suspend fun getProgramById(id: Int): AgendaProgram?

    @Query("SELECT * FROM agenda_tasks WHERE programId = :programId ORDER BY orderIndex ASC")
    fun getTasksForProgram(programId: Int): Flow<List<AgendaTask>>

    @Query("SELECT * FROM agenda_tasks WHERE programId = :programId ORDER BY orderIndex ASC")
    suspend fun getTasksForProgramSync(programId: Int): List<AgendaTask>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgram(program: AgendaProgram): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<AgendaTask>)

    @Update
    suspend fun updateProgram(program: AgendaProgram)

    @Update
    suspend fun updateTask(task: AgendaTask)

    @Query("DELETE FROM agenda_programs WHERE id = :id")
    suspend fun deleteProgramById(id: Int)

    @Query("DELETE FROM agenda_tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Int)

    @Query("SELECT * FROM agenda_tasks WHERE id = :id")
    suspend fun getTaskById(id: Int): AgendaTask?

    @Query("SELECT * FROM agenda_tasks ORDER BY orderIndex ASC")
    fun getAllTasks(): Flow<List<AgendaTask>>
}
