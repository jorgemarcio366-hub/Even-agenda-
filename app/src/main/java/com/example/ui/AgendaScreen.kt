package com.example.ui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AgendaProgram
import com.example.data.AgendaTask
import com.example.data.SamplePrograms

// Beautiful Bento Grid Color Palette
private val BackgroundSlate = Color(0xFF1C1B1F) // Deep carbon slate bg
private val CardSurface = Color(0xFF2B2930) // Dark purple-gray container
private val CardMutedPurple = Color(0xFF4A4458) // Medium muted purple-gray container
private val CardPasteSurface = Color(0xFF313033) // Lightest dark purple-gray container
private val PastelLavender = Color(0xFFEADDFF) // Warm creamy pastel purple
private val BrandLavender = Color(0xFFD0BCFF) // Bright radiant lavender accent
private val DeepPurple = Color(0xFF381E72) // Deep royal purple
private val DarkViolet = Color(0xFF21005D) // Intense dark violet for text/actions
private val TextPrimary = Color(0xFFE6E1E5) // Clean off-white
private val TextSecondary = Color(0xFFCCC2DC) // Muted off-white
private val WarningAmber = Color(0xFFF59E0B)

// Aliases for backward compatibility
private val BrandMint = BrandLavender
private val AccentTeal = PastelLavender

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaScreen(
    viewModel: AgendaViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val screenState by viewModel.screenState.collectAsStateWithLifecycle()
    var schedulingTask by remember { mutableStateOf<AgendaTask?>(null) }

    // Android 13+ Notification Permission Launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                Toast.makeText(context, "Notifications enabled! You will now receive task reminders.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Notification permission denied. Reminders will be shown in-app only.", Toast.LENGTH_LONG).show()
            }
        }
    )

    // Automatically request notification permission on startup (Android 13+)
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundSlate)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // Header Bar
            HeaderBar(
                screenState = screenState,
                showKeyWarning = uiState.showKeyWarning,
                onBackClicked = { viewModel.navigateTo(ScreenState.Dashboard) },
                onSettingsClicked = { viewModel.navigateTo(ScreenState.Settings) }
            )

            // Optional Error Banner
            uiState.errorMessage?.let { errorMsg ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("error_banner"),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF7F1D1D)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Error",
                                tint = Color.Red,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = errorMsg,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        IconButton(onClick = { viewModel.clearError() }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // Screen Switcher
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when (val state = screenState) {
                    is ScreenState.Dashboard -> {
                        DashboardScreen(
                            programs = uiState.programs,
                            onProgramClicked = { viewModel.navigateTo(ScreenState.ProgramDetail(it.id)) },
                            onDeleteClicked = { viewModel.deleteProgram(it.id) },
                            onCreateClicked = { viewModel.navigateTo(ScreenState.PasteInput) },
                            dashboardFeaturedTask = uiState.dashboardFeaturedTask,
                            onToggleTask = { viewModel.toggleTaskCompletion(it) }
                        )
                    }
                    is ScreenState.PasteInput -> {
                        PasteInputScreen(
                            onImportClicked = { viewModel.importProgramFromText(it) },
                            onLoadSample = { viewModel.loadSampleProgram(it) }
                        )
                    }
                    is ScreenState.Analyzing -> {
                        AnalyzingScreen()
                    }
                    is ScreenState.ProgramDetail -> {
                        ProgramDetailScreen(
                            program = uiState.activeProgram,
                            tasks = uiState.activeTasks,
                            onToggleTask = { viewModel.toggleTaskCompletion(it) },
                            onRemindTask = { schedulingTask = it }
                        )
                    }
                    is ScreenState.Calendar -> {
                        CalendarScreen(
                            tasks = uiState.allTasks,
                            onToggleTask = { viewModel.toggleTaskCompletion(it) }
                        )
                    }
                    is ScreenState.Archive -> {
                        ArchiveScreen(
                            programs = uiState.programs,
                            onProgramClicked = { viewModel.navigateTo(ScreenState.ProgramDetail(it.id)) },
                            onDeleteClicked = { viewModel.deleteProgram(it.id) }
                        )
                    }
                    is ScreenState.Settings -> {
                        SettingsScreen(
                            showKeyWarning = uiState.showKeyWarning,
                            onBack = { viewModel.navigateTo(ScreenState.Dashboard) }
                        )
                    }
                }
            }
        }

        val showBottomBar = screenState is ScreenState.Dashboard || 
                            screenState is ScreenState.Calendar || 
                            screenState is ScreenState.Archive || 
                            screenState is ScreenState.Settings

        if (showBottomBar) {
            // Floating action menu at bottom center
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { viewModel.navigateTo(ScreenState.Dashboard) }
                                .padding(horizontal = 12.dp)
                                .testTag("nav_agenda")
                        ) {
                            val active = screenState is ScreenState.Dashboard
                            Icon(
                                imageVector = Icons.Default.GridView,
                                contentDescription = "Agenda",
                                tint = if (active) BrandLavender else TextPrimary.copy(alpha = 0.5f),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Agenda",
                                color = if (active) BrandLavender else TextPrimary.copy(alpha = 0.5f),
                                fontSize = 9.sp,
                                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { viewModel.navigateTo(ScreenState.Calendar) }
                                .padding(horizontal = 12.dp)
                                .testTag("nav_calendar")
                        ) {
                            val active = screenState is ScreenState.Calendar
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Calendar",
                                tint = if (active) BrandLavender else TextPrimary.copy(alpha = 0.5f),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Calendar",
                                color = if (active) BrandLavender else TextPrimary.copy(alpha = 0.5f),
                                fontSize = 9.sp,
                                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { viewModel.navigateTo(ScreenState.Archive) }
                                .padding(horizontal = 12.dp)
                                .testTag("nav_archive")
                        ) {
                            val active = screenState is ScreenState.Archive
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = "Archive",
                                tint = if (active) BrandLavender else TextPrimary.copy(alpha = 0.5f),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Archive",
                                color = if (active) BrandLavender else TextPrimary.copy(alpha = 0.5f),
                                fontSize = 9.sp,
                                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable { viewModel.navigateTo(ScreenState.Settings) }
                                .padding(horizontal = 12.dp)
                                .testTag("nav_settings")
                        ) {
                            val active = screenState is ScreenState.Settings
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = if (active) BrandLavender else TextPrimary.copy(alpha = 0.5f),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Settings",
                                color = if (active) BrandLavender else TextPrimary.copy(alpha = 0.5f),
                                fontSize = 9.sp,
                                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // Task Scheduling Dialog
        schedulingTask?.let { task ->
            AlertDialog(
                onDismissRequest = { schedulingTask = null },
                title = {
                    Text(
                        text = "Agendar Lembrete",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Escolha quando deseja ser lembrado da tarefa:\n\"${task.title}\"",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Text(
                            text = "Atraso rápido (Ideal para testar notificações de background):",
                            color = BrandLavender,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    viewModel.scheduleTaskReminder(task, 5000L) // 5 seconds
                                    Toast.makeText(context, "Agendado para daqui a 5 segundos!", Toast.LENGTH_SHORT).show()
                                    schedulingTask = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CardMutedPurple),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Text("5s", color = TextPrimary, fontSize = 12.sp)
                            }
                            
                            Button(
                                onClick = {
                                    viewModel.scheduleTaskReminder(task, 30000L) // 30 seconds
                                    Toast.makeText(context, "Agendado para daqui a 30 segundos!", Toast.LENGTH_SHORT).show()
                                    schedulingTask = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CardMutedPurple),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Text("30s", color = TextPrimary, fontSize = 12.sp)
                            }

                            Button(
                                onClick = {
                                    viewModel.scheduleTaskReminder(task, 60000L) // 1 minute
                                    Toast.makeText(context, "Agendado para daqui a 1 minuto!", Toast.LENGTH_SHORT).show()
                                    schedulingTask = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CardMutedPurple),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Text("1m", color = TextPrimary, fontSize = 12.sp)
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        Text(
                            text = "Longo prazo / Intervalos maiores:",
                            color = BrandLavender,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    viewModel.scheduleTaskReminder(task, 300000L) // 5 minutes
                                    Toast.makeText(context, "Agendado para daqui a 5 minutos!", Toast.LENGTH_SHORT).show()
                                    schedulingTask = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CardMutedPurple),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Text("5 Minutos", color = TextPrimary, fontSize = 12.sp)
                            }
                            
                            Button(
                                onClick = {
                                    viewModel.scheduleTaskReminder(task, 3600000L) // 1 hour
                                    Toast.makeText(context, "Agendado para daqui a 1 hora!", Toast.LENGTH_SHORT).show()
                                    schedulingTask = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CardMutedPurple),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Text("1 Hora", color = TextPrimary, fontSize = 12.sp)
                            }
                        }
                        
                        if (task.scheduledDate != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    viewModel.cancelTaskReminder(task)
                                    Toast.makeText(context, "Lembrete cancelado!", Toast.LENGTH_SHORT).show()
                                    schedulingTask = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(vertical = 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsOff,
                                        contentDescription = "Cancelar",
                                        modifier = Modifier.size(16.dp),
                                        tint = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Cancelar Lembrete", color = Color.White, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { schedulingTask = null }) {
                        Text("Fechar", color = BrandLavender, fontSize = 14.sp)
                    }
                },
                containerColor = CardSurface,
                shape = RoundedCornerShape(24.dp)
            )
        }
    }
}

@Composable
fun HeaderBar(
    screenState: ScreenState,
    showKeyWarning: Boolean,
    onBackClicked: () -> Unit,
    onSettingsClicked: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val isRootTab = screenState is ScreenState.Dashboard || 
                            screenState is ScreenState.Calendar || 
                            screenState is ScreenState.Archive || 
                            screenState is ScreenState.Settings

            if (!isRootTab) {
                IconButton(
                    onClick = onBackClicked,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CardSurface)
                        .size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column {
                Text(
                    text = when (screenState) {
                        is ScreenState.Dashboard -> "My Progress"
                        is ScreenState.PasteInput -> "New Program"
                        is ScreenState.Analyzing -> "AI Parsing"
                        is ScreenState.ProgramDetail -> "My Agenda"
                        is ScreenState.Calendar -> "Calendar"
                        is ScreenState.Archive -> "Archive"
                        is ScreenState.Settings -> "Settings"
                    },
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "EVEN AGENDA",
                    color = BrandLavender,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showKeyWarning) {
                Surface(
                    color = WarningAmber.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Warning",
                            tint = WarningAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Demo Mode",
                            color = WarningAmber,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            }

            // Bento Profile Avatar matching HTML - displaying the custom EVEN logo image
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable { onSettingsClicked() },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = com.example.R.drawable.img_app_icon_1783008634656),
                    contentDescription = "EVEN Logo",
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
fun DashboardScreen(
    programs: List<AgendaProgram>,
    onProgramClicked: (AgendaProgram) -> Unit,
    onDeleteClicked: (AgendaProgram) -> Unit,
    onCreateClicked: () -> Unit,
    dashboardFeaturedTask: AgendaTask? = null,
    onToggleTask: (AgendaTask) -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
            if (programs.isEmpty()) {
                // Empty State Bento Layout
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CardMutedPurple),
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        Column(modifier = Modifier.padding(24.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = BrandLavender,
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text(
                                        text = "Get Started",
                                        color = DarkViolet,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = "AI Ready",
                                    tint = BrandLavender,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = com.example.R.drawable.img_app_icon_1783008634656),
                                        contentDescription = "EVEN Logo",
                                        modifier = Modifier.size(46.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "EVEN Agenda",
                                        color = TextPrimary,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "No Active Programs",
                                        color = BrandLavender,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Ask ChatGPT or Claude to write a study course, training block, or chore guide. Paste the raw text here and watch AI build your scheduled, automatic agenda in seconds!",
                                color = BrandLavender.copy(alpha = 0.8f),
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = CardSurface),
                            shape = RoundedCornerShape(28.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .height(110.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(DeepPurple),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = "Alerts",
                                        tint = BrandLavender,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column {
                                    Text(text = "Next Alert", color = TextPrimary.copy(alpha = 0.6f), fontSize = 11.sp)
                                    Text(text = "--:--", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = CardSurface),
                            shape = RoundedCornerShape(28.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .height(110.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.05f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "Optimize",
                                        tint = BrandLavender,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column {
                                    Text(text = "AI Engine", color = TextPrimary.copy(alpha = 0.6f), fontSize = 11.sp)
                                    Text(text = "Active", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CardPasteSurface),
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "New Program?", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                Text(text = "Paste ChatGPT output to sync", color = TextPrimary.copy(alpha = 0.6f), fontSize = 11.sp)
                            }
                            Button(
                                onClick = onCreateClicked,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandLavender),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("create_agenda_button")
                            ) {
                                Icon(imageVector = Icons.Default.ContentPaste, contentDescription = "Import", tint = DarkViolet)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("IMPORT", color = DarkViolet, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }

            } else {
                // Active Bento Grid Dashboard
                val activeProg = programs.first()

                item {
                    // Bento Item 1: Active Program Hero Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onProgramClicked(activeProg) },
                        colors = CardDefaults.cardColors(containerColor = CardMutedPurple),
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Surface(
                                    color = BrandLavender,
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text(
                                        text = "Active Program",
                                        color = DarkViolet,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteClicked(activeProg) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = BrandLavender,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = activeProg.title,
                                color = TextPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = activeProg.description,
                                color = BrandLavender,
                                fontSize = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp),
                                lineHeight = 18.sp
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            // Custom progress indicator matching HTML
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color.Black.copy(alpha = 0.2f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.33f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(BrandLavender)
                                )
                            }
                        }
                    }
                }

                item {
                    // Bento Items 2 & 3: Info Row (Alerts and AI Logic check)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = CardSurface),
                            shape = RoundedCornerShape(28.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .height(110.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(DeepPurple),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = "Alerts",
                                        tint = BrandLavender,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column {
                                    Text(text = "Next Alert", color = TextPrimary.copy(alpha = 0.6f), fontSize = 11.sp)
                                    Text(text = "14:30 PM", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = CardSurface),
                            shape = RoundedCornerShape(28.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .height(110.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.05f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "Optimize",
                                        tint = BrandLavender,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column {
                                    Text(text = "AI Analysis", color = TextPrimary.copy(alpha = 0.6f), fontSize = 11.sp)
                                    Text(text = "92% Logic", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Bento Item 4: Current Task Highlight
                dashboardFeaturedTask?.let { task ->
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = PastelLavender),
                            shape = RoundedCornerShape(28.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TaskAlt,
                                        contentDescription = "Task Alt",
                                        tint = DarkViolet,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "CURRENT TASK",
                                        color = DarkViolet,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    text = "\"${task.title}\"",
                                    color = DarkViolet,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Light,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                    ),
                                    lineHeight = 26.sp
                                )
                                Text(
                                    text = task.description,
                                    color = DarkViolet.copy(alpha = 0.7f),
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(CardMutedPurple)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(DeepPurple)
                                        )
                                    }

                                    Button(
                                        onClick = { onToggleTask(task) },
                                        colors = ButtonDefaults.buttonColors(containerColor = DarkViolet),
                                        shape = RoundedCornerShape(16.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = "COMPLETE",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bento Item 5: Paste Prompt Quick Link
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = CardPasteSurface),
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "New Program?", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                Text(text = "Paste ChatGPT output to sync", color = TextPrimary.copy(alpha = 0.6f), fontSize = 11.sp)
                            }
                            Button(
                                onClick = onCreateClicked,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandLavender),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.testTag("create_agenda_button")
                            ) {
                                Icon(imageVector = Icons.Default.ContentPaste, contentDescription = "Import", tint = DarkViolet)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("IMPORT", color = DarkViolet, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }

                // Other active roadmaps list
                if (programs.size > 1) {
                    item {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "More Active Roadmaps",
                            color = BrandLavender,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 4.dp, start = 4.dp)
                        )
                    }

                    items(programs.drop(1)) { prog ->
                        ProgramCard(
                            program = prog,
                            onClicked = { onProgramClicked(prog) },
                            onDelete = { onDeleteClicked(prog) }
                        )
                    }
                }
            }
        }
    }

@Composable
fun ProgramCard(
    program: AgendaProgram,
    onClicked: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClicked),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = program.title,
                        color = TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = program.description,
                        color = TextSecondary,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Program",
                        tint = Color.Red.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    color = AccentTeal.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = program.durationText,
                        color = BrandLavender,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (program.isCompleted) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Completed",
                            tint = BrandLavender,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Completed",
                            color = BrandLavender,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Text(
                        text = "In Progress",
                        color = WarningAmber,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasteInputScreen(
    onImportClicked: (String) -> Unit,
    onLoadSample: (com.example.data.ParsedProgramData) -> Unit
) {
    var pastedText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(BrandLavender.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "AI Tip",
                            tint = BrandLavender,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "How to generate a program?",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Paste any curriculum, syllabus, or plan. The AI parses topics into a scheduled, trackable agenda.",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = pastedText,
                onValueChange = { pastedText = it },
                label = { Text("Paste study / activity program text block here...") },
                placeholder = { Text("Example:\nWeek 1: Introduction to Python. Complete variables.\nWeek 2: Control flow. Build calculator project...\nMonth 1: Cardio kickstart...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .testTag("paste_text_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = CardSurface,
                    unfocusedContainerColor = CardSurface,
                    focusedBorderColor = BrandLavender,
                    unfocusedBorderColor = CardSurface,
                    focusedLabelColor = BrandLavender,
                    unfocusedLabelColor = TextSecondary
                ),
                shape = RoundedCornerShape(20.dp)
            )
        }

        item {
            Button(
                onClick = { onImportClicked(pastedText) },
                colors = ButtonDefaults.buttonColors(containerColor = BrandLavender),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("btn_analyze")
            ) {
                Icon(imageVector = Icons.Default.OfflineBolt, contentDescription = "Parse", tint = DarkViolet)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Analyze & Schedule with AI", fontWeight = FontWeight.Bold, color = DarkViolet, fontSize = 15.sp)
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = CardSurface, thickness = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Or Quick Load a Rich Sample:",
                color = BrandLavender,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        items(SamplePrograms.allSamples) { sample ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLoadSample(sample) },
                colors = CardDefaults.cardColors(containerColor = CardSurface.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(DeepPurple.copy(alpha = 0.4f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                sample.title.contains("Kotlin") -> Icons.Default.Code
                                sample.title.contains("Finance") -> Icons.Default.AccountBalanceWallet
                                else -> Icons.Default.FitnessCenter
                            },
                            contentDescription = "Icon",
                            tint = BrandLavender,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sample.title,
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${sample.durationText} • ${sample.tasks.size} structured milestones",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Load",
                        tint = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun AnalyzingScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(
            color = BrandLavender,
            strokeWidth = 4.dp,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Gemini AI is parsing...",
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Analyzing course content, organizing milestones, and structuring your dynamic study schedule.",
            color = TextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramDetailScreen(
    program: AgendaProgram?,
    tasks: List<AgendaTask>,
    onToggleTask: (AgendaTask) -> Unit,
    onRemindTask: (AgendaTask) -> Unit
) {
    if (program == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = BrandLavender)
        }
        return
    }

    val completedCount = tasks.count { it.isCompleted }
    val totalCount = tasks.size
    val progress = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f
    val progressPercent = (progress * 100).toInt()

    // Group tasks dynamically by Phase/Period
    val groupedTasks = remember(tasks) {
        tasks.groupBy { it.phaseName }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Program Header Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = CardSurface),
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = program.title,
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = program.description,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$completedCount of $totalCount tasks ($progressPercent%)",
                        color = BrandLavender,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = DeepPurple.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = program.durationText,
                            color = BrandLavender,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = BrandLavender,
                    trackColor = Color.White.copy(alpha = 0.1f)
                )
            }
        }

        // Tasks List
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            groupedTasks.forEach { (phaseName, phaseTasks) ->
                item {
                    Text(
                        text = phaseName.uppercase(),
                        color = BrandLavender,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
                    )
                }

                items(phaseTasks) { task ->
                    TaskRowCard(
                        task = task,
                        onToggle = { onToggleTask(task) },
                        onRemind = { onRemindTask(task) }
                    )
                }
            }
        }
    }
}

@Composable
fun TaskRowCard(
    task: AgendaTask,
    onToggle: () -> Unit,
    onRemind: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        colors = CardDefaults.cardColors(
            containerColor = if (task.isCompleted) CardSurface.copy(alpha = 0.4f) else CardSurface
        ),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = BrandLavender,
                    uncheckedColor = TextSecondary,
                    checkmarkColor = DarkViolet
                ),
                modifier = Modifier.testTag("task_checkbox_${task.id}")
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    color = if (task.isCompleted) TextSecondary else TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (task.isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = task.description,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    textDecoration = if (task.isCompleted) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                )
                if (task.scheduledDate != null) {
                    val scheduledText = remember(task.scheduledDate) {
                        val diff = task.scheduledDate - System.currentTimeMillis()
                        if (diff <= 0) "Agora mesmo"
                        else if (diff < 60_000) "em ${(diff / 1000)}s"
                        else if (diff < 3600_000) "em ${(diff / 60_000)}m"
                        else {
                            val sdf = java.text.SimpleDateFormat("dd/MM HH:mm", java.util.Locale.getDefault())
                            "para " + sdf.format(java.util.Date(task.scheduledDate))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(BrandLavender.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = "Agendado",
                            tint = BrandLavender,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "Agendado $scheduledText",
                            color = BrandLavender,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onRemind,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (task.scheduledDate != null) BrandLavender else BrandLavender.copy(alpha = 0.1f))
                    .size(36.dp)
            ) {
                Icon(
                    imageVector = if (task.scheduledDate != null) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                    contentDescription = "Simulate Notification",
                    tint = if (task.scheduledDate != null) DarkViolet else BrandLavender,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun CalendarScreen(
    tasks: List<AgendaTask>,
    onToggleTask: (AgendaTask) -> Unit
) {
    var selectedDay by remember { mutableStateOf(2) } // July 2nd, 2026 (matching current time metadata)
    val context = androidx.compose.ui.platform.LocalContext.current

    // Group tasks by day of July dynamically for display purposes
    // We can map tasks to a day of month using (task.id % 28) + 1 so they are nicely distributed
    val tasksByDay = remember(tasks) {
        tasks.groupBy { (it.id % 28) + 1 }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // July 2026 Header Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { 
                            Toast.makeText(context, "Previous month is locked in Demo Mode", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(imageVector = Icons.Default.ChevronLeft, contentDescription = "Prev", tint = BrandLavender)
                        }
                        Text(
                            text = "JULY 2026",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                        IconButton(onClick = { 
                            Toast.makeText(context, "Next month is locked in Demo Mode", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(imageVector = Icons.Default.ChevronRight, contentDescription = "Next", tint = BrandLavender)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Days of Week Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val weekdays = listOf("S", "M", "T", "W", "T", "F", "S")
                        weekdays.forEach { day ->
                            Text(
                                text = day,
                                color = BrandLavender.copy(alpha = 0.5f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(32.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Calendar Days Grid (31 Days)
                    // July 1st, 2026 starts on Wednesday (which is index 3 in Sunday-based weekdays 0-indexed)
                    val startOffset = 3
                    val daysInMonth = 31
                    val totalCells = startOffset + daysInMonth
                    val rows = (totalCells + 6) / 7

                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - startOffset + 1

                                if (dayNum in 1..daysInMonth) {
                                    val isSelected = dayNum == selectedDay
                                    val hasTasks = tasksByDay[dayNum]?.isNotEmpty() == true

                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) BrandLavender else Color.Transparent
                                            )
                                            .clickable { selectedDay = dayNum }
                                            .testTag("calendar_day_$dayNum"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = dayNum.toString(),
                                                color = if (isSelected) DarkViolet else TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                            if (hasTasks && !isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(4.dp)
                                                        .clip(CircleShape)
                                                        .background(BrandLavender)
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.size(36.dp))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }
        }

        // Selected Day Details Header
        item {
            Text(
                text = "Milestones for July $selectedDay",
                color = BrandLavender,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
            )
        }

        // Tasks for the selected day
        val selectedDayTasks = tasksByDay[selectedDay] ?: emptyList()
        if (selectedDayTasks.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardSurface.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.03f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.TaskAlt,
                            contentDescription = "No tasks",
                            tint = BrandLavender.copy(alpha = 0.3f),
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No milestones scheduled for this day",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else {
            items(selectedDayTasks) { task ->
                TaskRowCard(
                    task = task,
                    onToggle = { onToggleTask(task) },
                    onRemind = {
                        val helper = com.example.util.NotificationHelper
                        helper.sendTaskNotification(
                            context.applicationContext as android.app.Application,
                            taskTitle = task.title,
                            taskDescription = task.description,
                            programTitle = "July $selectedDay Schedule"
                        )
                        Toast.makeText(context, "Notification simulated for \"${task.title}\"!", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}

@Composable
fun ArchiveScreen(
    programs: List<AgendaProgram>,
    onProgramClicked: (AgendaProgram) -> Unit,
    onDeleteClicked: (AgendaProgram) -> Unit
) {
    val completedPrograms = remember(programs) {
        programs.filter { it.isCompleted }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Bento Archive Summary Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "COMPLETED ROADMAPS",
                            color = BrandLavender,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${completedPrograms.size} Finished",
                            color = TextPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(DeepPurple.copy(alpha = 0.4f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Archive",
                            tint = BrandLavender,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Archived Roadmaps (${completedPrograms.size})",
                color = BrandLavender,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp)
            )
        }

        if (completedPrograms.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardSurface.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.03f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = "Empty Archive",
                            tint = BrandLavender.copy(alpha = 0.3f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No completed programs yet",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Complete all tasks in a roadmap to automatically archive it here.",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        } else {
            items(completedPrograms) { prog ->
                ProgramCard(
                    program = prog,
                    onClicked = { onProgramClicked(prog) },
                    onDelete = { onDeleteClicked(prog) }
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(
    showKeyWarning: Boolean,
    onBack: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var isPushEnabled by remember { mutableStateOf(true) }
    var isSoundEnabled by remember { mutableStateOf(true) }
    var selectedTheme by remember { mutableStateOf("Deep Lavender") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // AI Status Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GEMINI AI STATUS",
                            color = BrandLavender,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )

                        Surface(
                            color = if (showKeyWarning) WarningAmber.copy(alpha = 0.15f) else AccentTeal.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (showKeyWarning) "Demo Mode" else "Connected",
                                color = if (showKeyWarning) WarningAmber else AccentTeal,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "The AI parsing engine uses Google's server-side Gemini 2.5 Flash model.",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "To customize your API Key, configure your project secrets inside the AI Studio console. No local.properties config required.",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Toggles Preferences Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "APP PREFERENCES",
                        color = BrandLavender,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Push Reminders Switch Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                isPushEnabled = !isPushEnabled
                                Toast.makeText(context, "Push Notifications " + (if (isPushEnabled) "Enabled" else "Disabled"), Toast.LENGTH_SHORT).show()
                            }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.NotificationsActive, contentDescription = null, tint = BrandLavender, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(text = "Push Reminders", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text(text = "Notify when a task is completed", color = TextSecondary, fontSize = 11.sp)
                            }
                        }
                        Switch(
                            checked = isPushEnabled,
                            onCheckedChange = {
                                isPushEnabled = it
                                Toast.makeText(context, "Push Notifications " + (if (isPushEnabled) "Enabled" else "Disabled"), Toast.LENGTH_SHORT).show()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkViolet,
                                checkedTrackColor = BrandLavender,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = CardSurface
                            )
                        )
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.05f), thickness = 1.dp)

                    // Sound switch Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                isSoundEnabled = !isSoundEnabled
                                Toast.makeText(context, "Sound Feedback " + (if (isSoundEnabled) "Enabled" else "Disabled"), Toast.LENGTH_SHORT).show()
                            }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Campaign, contentDescription = null, tint = BrandLavender, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(text = "Sound Feedback", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text(text = "Play dynamic complete sound effect", color = TextSecondary, fontSize = 11.sp)
                            }
                        }
                        Switch(
                            checked = isSoundEnabled,
                            onCheckedChange = {
                                isSoundEnabled = it
                                Toast.makeText(context, "Sound Feedback " + (if (isSoundEnabled) "Enabled" else "Disabled"), Toast.LENGTH_SHORT).show()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkViolet,
                                checkedTrackColor = BrandLavender,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = CardSurface
                            )
                        )
                    }
                }
            }
        }

        // Color Theme Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardSurface),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "AESTHETIC STYLE",
                        color = BrandLavender,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    val themes = listOf("Deep Lavender", "Midnight Slate", "Cosmic Onyx")
                    themes.forEach { theme ->
                        val active = theme == selectedTheme
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { 
                                    selectedTheme = theme
                                    Toast.makeText(context, "$theme activated", Toast.LENGTH_SHORT).show()
                                }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when (theme) {
                                                "Deep Lavender" -> BrandLavender
                                                "Midnight Slate" -> Color(0xFF64748B)
                                                else -> Color(0xFF1E293B)
                                            }
                                        )
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = theme,
                                    color = if (active) BrandLavender else TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                            if (active) {
                                Icon(imageVector = Icons.Default.Check, contentDescription = "Active", tint = BrandLavender, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

