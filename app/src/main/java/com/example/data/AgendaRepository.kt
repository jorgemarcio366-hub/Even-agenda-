package com.example.data

import kotlinx.coroutines.flow.Flow

class AgendaRepository(private val agendaDao: AgendaDao) {
    val allPrograms: Flow<List<AgendaProgram>> = agendaDao.getAllPrograms()
    val allTasks: Flow<List<AgendaTask>> = agendaDao.getAllTasks()

    fun getTasksForProgram(programId: Int): Flow<List<AgendaTask>> {
        return agendaDao.getTasksForProgram(programId)
    }

    suspend fun getProgramById(id: Int): AgendaProgram? {
        return agendaDao.getProgramById(id)
    }

    suspend fun insertProgramWithTasks(program: AgendaProgram, tasks: List<AgendaTask>): Int {
        val programId = agendaDao.insertProgram(program).toInt()
        val tasksWithProgramId = tasks.map { it.copy(programId = programId) }
        agendaDao.insertTasks(tasksWithProgramId)
        return programId
    }

    suspend fun updateProgram(program: AgendaProgram) {
        agendaDao.updateProgram(program)
    }

    suspend fun updateTask(task: AgendaTask) {
        agendaDao.updateTask(task)
        
        // Auto-update program completion status when all tasks are complete
        val tasks = agendaDao.getTasksForProgramSync(task.programId)
        val allDone = tasks.isNotEmpty() && tasks.all { it.isCompleted }
        val program = agendaDao.getProgramById(task.programId)
        if (program != null && program.isCompleted != allDone) {
            agendaDao.updateProgram(program.copy(isCompleted = allDone))
        }
    }

    suspend fun deleteProgram(programId: Int) {
        agendaDao.deleteProgramById(programId)
    }
}
