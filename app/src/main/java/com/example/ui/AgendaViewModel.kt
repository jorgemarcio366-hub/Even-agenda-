package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.data.api.GeminiClient
import com.example.util.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ScreenState {
    object Dashboard : ScreenState
    data class ProgramDetail(val programId: Int) : ScreenState
    object PasteInput : ScreenState
    object Analyzing : ScreenState
    object Calendar : ScreenState
    object Archive : ScreenState
    object Settings : ScreenState
}

data class AgendaUiState(
    val programs: List<AgendaProgram> = emptyList(),
    val activeProgram: AgendaProgram? = null,
    val activeTasks: List<AgendaTask> = emptyList(),
    val allTasks: List<AgendaTask> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val showKeyWarning: Boolean = false,
    val dashboardFeaturedTask: AgendaTask? = null
)

class AgendaViewModel(application: Application) : AndroidViewModel(application) {
    private val agendaDao = AppDatabase.getDatabase(application).agendaDao()
    private val repository = AgendaRepository(agendaDao)

    private val _screenState = MutableStateFlow<ScreenState>(ScreenState.Dashboard)
    val screenState: StateFlow<ScreenState> = _screenState.asStateFlow()

    private val _activeProgramId = MutableStateFlow<Int?>(null)

    // Reactive pipeline for programs
    val programs: StateFlow<List<AgendaProgram>> = repository.allPrograms
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _uiState = MutableStateFlow(AgendaUiState())
    val uiState: StateFlow<AgendaUiState> = _uiState.asStateFlow()

    init {
        // Initialize notification channel
        NotificationHelper.createNotificationChannel(application)

        // Start a background coroutine timer that monitors scheduled tasks in real-time
        viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                kotlinx.coroutines.delay(1000) // check every 1 second
                val now = System.currentTimeMillis()
                val tasksToCheck = _uiState.value.allTasks
                for (task in tasksToCheck) {
                    val scheduledTime = task.scheduledDate
                    if (scheduledTime != null && scheduledTime <= now && !task.isCompleted) {
                        // Find program title
                        val program = repository.getProgramById(task.programId)
                        val programTitle = program?.title ?: "EVEN"
                        
                        // Trigger notification
                        withContext(Dispatchers.Main) {
                            NotificationHelper.sendTaskNotification(
                                getApplication(),
                                taskTitle = task.title,
                                taskDescription = task.description,
                                programTitle = programTitle
                            )
                        }
                        
                        // Clear the scheduledDate so it won't trigger again
                        repository.updateTask(task.copy(scheduledDate = null))
                        android.util.Log.d("AgendaViewModel", "Background Coroutine Timer triggered for task ${task.id}")
                    }
                }
            }
        }

        // Observe programs list and update state
        viewModelScope.launch {
            programs.collect { progList ->
                _uiState.update { it.copy(programs = progList) }
            }
        }

        // Observe all tasks list and update state
        viewModelScope.launch {
            repository.allTasks.collect { taskList ->
                _uiState.update { it.copy(allTasks = taskList) }
            }
        }

        // Observe first program's tasks for dashboard featured task
        viewModelScope.launch {
            var activeJob: kotlinx.coroutines.Job? = null
            programs.collect { progList ->
                activeJob?.cancel()
                if (progList.isNotEmpty()) {
                    val firstProgId = progList.first().id
                    activeJob = launch {
                        repository.getTasksForProgram(firstProgId).collect { tasks ->
                            val featured = tasks.firstOrNull { !it.isCompleted } ?: tasks.firstOrNull()
                            _uiState.update { it.copy(dashboardFeaturedTask = featured) }
                        }
                    }
                } else {
                    _uiState.update { it.copy(dashboardFeaturedTask = null) }
                }
            }
        }

        // Check if Gemini API Key is missing or default
        val apiKey = com.example.BuildConfig.GEMINI_API_KEY
        val keyMissing = apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY"
        _uiState.update { it.copy(showKeyWarning = keyMissing) }

        // Reactively load tasks when activeProgramId changes
        viewModelScope.launch {
            _activeProgramId.collect { id ->
                if (id != null) {
                    val program = repository.getProgramById(id)
                    _uiState.update { it.copy(activeProgram = program) }
                    
                    repository.getTasksForProgram(id).collect { taskList ->
                        _uiState.update { it.copy(activeTasks = taskList) }
                    }
                } else {
                    _uiState.update { it.copy(activeProgram = null, activeTasks = emptyList()) }
                }
            }
        }
    }

    fun navigateTo(state: ScreenState) {
        _screenState.value = state
        if (state is ScreenState.ProgramDetail) {
            _activeProgramId.value = state.programId
        } else {
            _activeProgramId.value = null
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    /**
     * Parses an unstructured program via Gemini and saves it to Room database.
     */
    fun importProgramFromText(text: String) {
        if (text.trim().isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please paste some program text to analyze.") }
            return
        }

        navigateTo(ScreenState.Analyzing)
        viewModelScope.launch {
            try {
                val parsed = withContext(Dispatchers.IO) {
                    GeminiClient.parseProgram(text)
                }

                // Map to Room entities
                val program = AgendaProgram(
                    title = parsed.title,
                    description = parsed.description,
                    durationText = parsed.durationText
                )

                val tasks = parsed.tasks.map {
                    AgendaTask(
                        programId = 0, // Will be set by repository transaction
                        phaseName = it.phaseName,
                        title = it.title,
                        description = it.description,
                        orderIndex = it.orderIndex
                    )
                }

                val newProgramId = withContext(Dispatchers.IO) {
                    repository.insertProgramWithTasks(program, tasks)
                }

                // Navigate to detail view of the newly imported program
                navigateTo(ScreenState.ProgramDetail(newProgramId))
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        errorMessage = "Gemini API failed: ${e.localizedMessage}. Try setting your GEMINI_API_KEY or load one of the beautiful Sample Programs below."
                    )
                }
                // Fall back to paste input screen so user can see error and try again
                navigateTo(ScreenState.PasteInput)
            }
        }
    }

    /**
     * Instantly loads one of the pre-designed rich sample programs into the database.
     */
    fun loadSampleProgram(sample: ParsedProgramData) {
        viewModelScope.launch {
            try {
                val program = AgendaProgram(
                    title = sample.title,
                    description = sample.description,
                    durationText = sample.durationText
                )

                val tasks = sample.tasks.map {
                    AgendaTask(
                        programId = 0,
                        phaseName = it.phaseName,
                        title = it.title,
                        description = it.description,
                        orderIndex = it.orderIndex
                    )
                }

                val newProgramId = withContext(Dispatchers.IO) {
                    repository.insertProgramWithTasks(program, tasks)
                }

                navigateTo(ScreenState.ProgramDetail(newProgramId))
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Failed to load sample: ${e.localizedMessage}") }
            }
        }
    }

    fun toggleTaskCompletion(task: AgendaTask) {
        viewModelScope.launch {
            val updatedTask = task.copy(isCompleted = !task.isCompleted)
            withContext(Dispatchers.IO) {
                repository.updateTask(updatedTask)
            }

            // Send notification when a task is completed as visual confirmation!
            if (updatedTask.isCompleted) {
                val programTitle = _uiState.value.activeProgram?.title ?: "EVEN"
                NotificationHelper.sendTaskNotification(
                    getApplication(),
                    taskTitle = "Task Completed! 🎉",
                    taskDescription = "\"${task.title}\" has been marked complete.",
                    programTitle = programTitle
                )
            }
        }
    }

    fun deleteProgram(programId: Int) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.deleteProgram(programId)
            }
            if (_activeProgramId.value == programId) {
                navigateTo(ScreenState.Dashboard)
            }
        }
    }

    fun simulateNotificationForTask(task: AgendaTask) {
        val programTitle = _uiState.value.activeProgram?.title ?: "EVEN"
        NotificationHelper.sendTaskNotification(
            getApplication(),
            taskTitle = task.title,
            taskDescription = task.description,
            programTitle = programTitle
        )
    }

    fun scheduleTaskReminder(task: AgendaTask, delayMillis: Long) {
        viewModelScope.launch {
            val triggerTime = System.currentTimeMillis() + delayMillis
            val updatedTask = task.copy(scheduledDate = triggerTime)
            withContext(Dispatchers.IO) {
                repository.updateTask(updatedTask)
                
                // Fetch the program name
                val program = repository.getProgramById(task.programId)
                val programTitle = program?.title ?: "EVEN"
                
                // Set the system alarm for background
                NotificationHelper.scheduleTaskReminder(
                    getApplication(),
                    taskId = task.id,
                    taskTitle = task.title,
                    taskDescription = task.description,
                    programTitle = programTitle,
                    triggerAtMillis = triggerTime
                )
            }
        }
    }

    fun cancelTaskReminder(task: AgendaTask) {
        viewModelScope.launch {
            val updatedTask = task.copy(scheduledDate = null)
            withContext(Dispatchers.IO) {
                repository.updateTask(updatedTask)
                NotificationHelper.cancelTaskReminder(getApplication(), task.id)
            }
        }
    }
}
