package com.mindmatrix.reshmenamma

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import coil.compose.rememberAsyncImagePainter
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.net.toUri
import com.mindmatrix.reshmenamma.data.local.entities.Batch
import com.mindmatrix.reshmenamma.data.local.entities.ClimateEntry
import com.mindmatrix.reshmenamma.data.local.entities.Harvest
import com.mindmatrix.reshmenamma.domain.model.ClimateStatus
import com.mindmatrix.reshmenamma.domain.model.EntryTime
import com.mindmatrix.reshmenamma.presentation.SericultureViewModel
import com.mindmatrix.reshmenamma.utils.DateUtils
import com.mindmatrix.reshmenamma.utils.ImageCompressor
import com.mindmatrix.reshmenamma.utils.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

private val PrimaryGreen = Color(0xFF4CAF50)
private val PrimaryOrange = Color(0xFFFF9800)
private val PrimaryRed = Color(0xFFF44336)
private val BackgroundLight = Color(0xFFF5F5F5)
private val SurfaceWhite = Color.White
private val TextSecondary = Color(0xFF757575)

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ReshmeNammaAppUi() }
    }
}

@Composable
fun ReshmeNammaAppUi(viewModel: SericultureViewModel = hiltViewModel()) {
    val nav = rememberNavController()
    val ui by viewModel.uiState.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(ui.message) {
        ui.message?.let {
            snackbar.showSnackbar(if (it.filePath == null) it.text else "${it.text}\n${it.filePath}")
            viewModel.clearMessage()
        }
    }
    MaterialTheme {
        Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
            NavHost(navController = nav, startDestination = "splash", modifier = Modifier.padding(padding)) {
                composable("splash") { SplashScreen(nav) }
                composable("onboarding") { OnboardingScreen(nav) }
                composable("home") { HomeScreen(nav, viewModel) }
                composable("batch_new") { NewBatchScreen(nav, viewModel) }
                composable("climate") { ClimateEntryScreen(nav, viewModel) }
                composable("recommendation") { RecommendationScreen(nav, viewModel) }
                composable("details") { BatchDetailsScreen(nav, viewModel) }
                composable("history") { HistoryScreen(nav, viewModel) }
                composable("harvest") { HarvestEntryScreen(nav, viewModel) }
                composable("settings") { SettingsScreen(nav, viewModel) }
            }
        }
    }
}

@Composable
fun SplashScreen(nav: NavHostController) {
    LaunchedEffect(Unit) {
        delay(1600)
        nav.navigate("onboarding") { popUpTo("splash") { inclusive = true } }
    }
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFE8F5E9), Color.White))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(Modifier.size(96.dp).background(PrimaryGreen, CircleShape), contentAlignment = Alignment.Center) {
                Text("RN", color = Color.White, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
            }
            Text("Reshme-Namma Pride", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Sericulture Guard", color = TextSecondary)
            CircularProgressIndicator(color = PrimaryGreen)
        }
    }
}

@Composable
fun OnboardingScreen(nav: NavHostController) {
    val slides = listOf(
        Triple("Digital Sericulture Assistant", "Monitor silkworm growth, batches, and rearing-house climate easily.", Icons.Default.Info),
        Triple("Track Temperature & Humidity", "Enter readings three times a day and catch risky conditions early.", Icons.Default.Thermostat),
        Triple("Stage-Based Smart Advice", "Advice changes automatically for Instar 1 to Instar 5.", Icons.Default.Check)
    )
    var index by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(1f))
        Icon(slides[index].third, null, modifier = Modifier.size(110.dp), tint = PrimaryGreen)
        Spacer(Modifier.height(32.dp))
        Text(slides[index].first, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(slides[index].second, color = TextSecondary, modifier = Modifier.padding(top = 12.dp))
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            slides.indices.forEach { Box(Modifier.size(if (it == index) 18.dp else 10.dp).background(if (it == index) PrimaryGreen else Color.LightGray, CircleShape)) }
        }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { nav.navigateHome() }) { Text("Skip") }
            Button(onClick = { if (index == slides.lastIndex) nav.navigateHome() else index++ }) { Text(if (index == slides.lastIndex) "Start" else "Next") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(nav: NavHostController, vm: SericultureViewModel) {
    val active by vm.activeBatch.collectAsState()
    val entries by vm.entries.collectAsState()
    val summary by vm.summary.collectAsState()
    val last = entries.firstOrNull()
    AppScaffold(title = "Reshme-Namma", actions = {
        IconButton(onClick = { nav.navigate("settings") }) { Icon(Icons.Default.Settings, "Settings") }
    }) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (active == null) {
                EmptyState("No active batch", "Start a batch to begin climate monitoring.") { nav.navigate("batch_new") }
            } else {
                BatchCard(active!!, last, onClick = { vm.selectBatch(active!!.id); nav.navigate("details") })
                StatusCard(last?.climateStatus ?: "SAFE", last?.temperature ?: 24f, last?.humidity ?: 75f)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    ActionCard("Enter Climate", Icons.Default.Thermostat, Modifier.weight(1f)) { vm.selectBatch(active!!.id); nav.navigate("climate") }
                    ActionCard("New Batch", Icons.Default.Add, Modifier.weight(1f)) { nav.navigate("batch_new") }
                }
                Text("Recent Activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                entries.take(5).forEach { EntryMini(it) }
                SummaryRow(summary.entriesLogged, summary.safeEntries, summary.avgTemp, summary.avgHumidity)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewBatchScreen(nav: NavHostController, vm: SericultureViewModel) {
    var name by remember { mutableStateOf("") }
    var breed by remember { mutableStateOf("Bivoltine") }
    var eggs by remember { mutableStateOf("10000") }
    var stage by remember { mutableIntStateOf(1) }
    var notes by remember { mutableStateOf("") }
    var imagePath by remember { mutableStateOf<String?>(null) }
    val picker = rememberImagePicker("batch_images") { imagePath = it }
    AppScaffold("Start New Batch", back = { nav.popBackStack() }) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(name, { name = it.take(30) }, label = { Text("Batch Name *") }, modifier = Modifier.fillMaxWidth())
            Text("Silkworm Breed *", fontWeight = FontWeight.Bold)
            Segmented(listOf("Bivoltine", "Multivoltine", "Crossbreed"), breed) { breed = it }
            OutlinedTextField(eggs, { eggs = it.filter(Char::isDigit).take(6) }, label = { Text("Number of Eggs/Larvae *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            Text("Initial Stage", fontWeight = FontWeight.Bold)
            (1..5).forEach { RadioLine("Instar $it (${stageRangeText(it)})", selected = stage == it) { stage = it } }
            OutlinedTextField(notes, { notes = it.take(200) }, label = { Text("Notes") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            ImagePickerCard(imagePath, "Batch image", onPick = { picker.launch("image/*") }, onDelete = { ImageCompressor.delete(imagePath); imagePath = null })
            Button(
                onClick = { vm.createBatch(name, breed, System.currentTimeMillis(), eggs, stage, notes, imagePath) { nav.navigateHome() } },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Create Batch") }
        }
    }
}

@Composable
fun ClimateEntryScreen(nav: NavHostController, vm: SericultureViewModel) {
    val context = LocalContext.current
    val batch by vm.selectedBatch.collectAsState()
    val ranges by vm.ranges.collectAsState()
    val ui by vm.uiState.collectAsState()
    val range = ranges.firstOrNull { it.stage == (batch?.currentStage ?: 1) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { vm.setEntryImage(ImageCompressor.compressFromUri(context, it, "climate_images")) }
    }
    
    val cameraPicker = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = cameraUri
        if (success && uri != null) {
            vm.setEntryImage(ImageCompressor.compressFromUri(context, uri, "climate_images"))
        }
    }
    
    AppScaffold("Climate Entry", back = { nav.popBackStack() }) {
        if (batch == null) EmptyState("No batch selected", "Create or select a batch first.") { nav.navigate("batch_new") } else {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Batch: ${batch!!.batchName}", fontWeight = FontWeight.Bold)
                Text("Stage: Instar ${batch!!.currentStage} (Day ${DateUtils.dayNumber(batch!!.startDate)})", color = TextSecondary)
                Text("Entry Time *", fontWeight = FontWeight.Bold)
                Segmented(EntryTime.entries.map { it.label }, ui.entryDraft.entryTime.label) { label -> vm.setEntryTime(EntryTime.entries.first { it.label == label }) }
                ClimateSlider("Temperature", "C", ui.entryDraft.temperature, 10f..45f, range?.minTemp ?: 24f, range?.maxTemp ?: 26f, 69, vm::setTemperature)
                ClimateSlider("Humidity", "%", ui.entryDraft.humidity, 40f..90f, range?.minHumidity ?: 70f, range?.maxHumidity ?: 80f, 49, vm::setHumidity)
                InfoCard("Ideal range for ${range?.stageName ?: "Instar"}: Temp ${range?.minTemp ?: 24}-${range?.maxTemp ?: 26} C, Humidity ${range?.minHumidity ?: 70}-${range?.maxHumidity ?: 80}%")
                OutlinedTextField(ui.entryDraft.notes, vm::setEntryNotes, label = { Text("Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                CameraImagePickerCard(
                    ui.entryDraft.imagePath, 
                    "Climate observation image", 
                    onPickGallery = { picker.launch("image/*") }, 
                    onPickCamera = { 
                        val tempFile = File.createTempFile("camera_", ".jpg", context.cacheDir)
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
                        cameraUri = uri
                        cameraPicker.launch(uri)
                    },
                    onDelete = { ImageCompressor.delete(ui.entryDraft.imagePath); vm.setEntryImage(null) }
                )
                Button(onClick = { vm.saveClimate(context) { nav.navigate("recommendation") } }, modifier = Modifier.fillMaxWidth()) { Text("Analyze & Save") }
            }
        }
    }
}

@Composable
fun RecommendationScreen(nav: NavHostController, vm: SericultureViewModel) {
    val context = LocalContext.current
    val ui by vm.uiState.collectAsState()
    val result = ui.lastAnalysis
    val sharedPref = context.getSharedPreferences("app_settings", android.content.Context.MODE_PRIVATE)
    val expertPhone = sharedPref.getString("expert_phone", "") ?: ""
    
    AppScaffold("Climate Analysis", back = { nav.navigateHome() }) {
        if (result == null) EmptyState("No recent analysis", "Enter climate readings to see recommendations.") { nav.navigate("climate") } else {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ClimateDialGauge(toClimateStatus(result.entry.climateStatus), Modifier.size(220.dp))
                CardBlock {
                    Text(result.recommendation.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = statusColor(result.entry.climateStatus))
                    Text(result.recommendation.message)
                    Text("Temperature: ${result.entry.temperature} C")
                    Text("Humidity: ${result.entry.humidity}%")
                    Text("Ideal: ${result.range.minTemp}-${result.range.maxTemp} C, ${result.range.minHumidity}-${result.range.maxHumidity}%")
                    result.entry.imagePath?.let { LocalImage(it) }
                }
                CardBlock {
                    Text(if (result.entry.climateStatus == "SAFE") "Recommendations" else "Action Required", fontWeight = FontWeight.Bold)
                    result.recommendation.actions.forEachIndexed { index, action -> Text("${index + 1}. $action") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { nav.navigate("history") }, modifier = Modifier.weight(1f)) { Text("View History") }
                    if (result.entry.climateStatus != "SAFE") OutlinedButton(onClick = { NotificationHelper.scheduleClimateReminder(context, 8) }, modifier = Modifier.weight(1f)) { Text("Set Reminder") }
                }
                
                if (result.entry.climateStatus == "DANGER") {
                    Button(
                        onClick = { 
                            if (expertPhone.isNotEmpty()) {
                                context.startActivity(Intent(Intent.ACTION_DIAL, "tel:$expertPhone".toUri()))
                            } else {
                                context.startActivity(Intent(Intent.ACTION_DIAL, "tel:18004258800".toUri()))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                    ) { 
                        Icon(Icons.Default.Call, null, modifier = Modifier.padding(end = 8.dp))
                        Text("CALL EXPERT - URGENT", fontWeight = FontWeight.Bold)
                    }
                }
                
                Button(onClick = { nav.navigateHome() }, modifier = Modifier.fillMaxWidth()) { Text("Done") }
            }
        }
    }
}

@Composable
fun BatchDetailsScreen(nav: NavHostController, vm: SericultureViewModel) {
    val batch by vm.selectedBatch.collectAsState()
    val entries by vm.entries.collectAsState()
    val harvest by vm.harvest.collectAsState()
    val summary by vm.summary.collectAsState()
    var confirmDelete by remember { mutableStateOf(false) }
    AppScaffold("Batch Details", back = { nav.popBackStack() }) {
        if (batch == null) EmptyState("No batch selected", "Choose a batch from home.") { nav.navigateHome() } else {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                batch!!.imagePath?.let { LocalImage(it) }
                Text(batch!!.batchName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("${batch!!.breed} - Started ${DateUtils.shortDate(batch!!.startDate)}", color = TextSecondary)
                CardBlock {
                    Text("Instar ${batch!!.currentStage}", fontWeight = FontWeight.Bold)
                    Text("Day ${DateUtils.dayNumber(batch!!.startDate)} of 25")
                    LinearProgressIndicator(progress = { DateUtils.progress(batch!!.startDate) }, modifier = Modifier.fillMaxWidth())
                }
                CardBlock {
                    Text("Growth Timeline", fontWeight = FontWeight.Bold)
                    (1..5).forEach { Text("${if (it < batch!!.currentStage) "Done" else if (it == batch!!.currentStage) "Current" else "Pending"} - Instar $it (${stageRangeText(it)})") }
                    Text("Pending - Spinning trays after day 25")
                }
                SummaryRow(summary.entriesLogged, summary.safeEntries, summary.avgTemp, summary.avgHumidity)
                MiniChart(entries.take(14).reversed())
                harvest?.let { HarvestSummary(it, batch!!.totalEggs) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { nav.navigate("history") }, modifier = Modifier.weight(1f)) { Text("View Full History") }
                    Button(onClick = { nav.navigate("harvest") }, modifier = Modifier.weight(1f)) { Text("Complete Batch") }
                }
                OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Delete, null); Text("Delete Batch") }
            }
        }
    }
    if (confirmDelete && batch != null) ConfirmDialog("Delete batch?", "This removes the batch, climate entries, and harvest.") {
        if (it) vm.deleteBatch(batch!!) { nav.navigateHome() }
    }
}

@Composable
fun HistoryScreen(nav: NavHostController, vm: SericultureViewModel) {
    val entries by vm.entries.collectAsState()
    val ui by vm.uiState.collectAsState()
    val visible = entries.filter { (ui.filter == "ALL" || it.climateStatus == ui.filter) && (ui.search.isBlank() || it.notes.contains(ui.search, true) || it.entryTime.contains(ui.search, true)) }
    AppScaffold("Climate History", back = { nav.popBackStack() }) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(ui.search, vm::setSearch, label = { Text("Search date, status, or notes") }, modifier = Modifier.fillMaxWidth())
            Segmented(listOf("ALL", "SAFE", "CAUTION", "DANGER"), ui.filter) { vm.setFilter(it) }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(visible, key = { it.id }) { entry -> EntryCard(entry, onDelete = { vm.deleteEntry(entry) }) }
            }
        }
    }
}

@Composable
fun HarvestEntryScreen(nav: NavHostController, vm: SericultureViewModel) {
    val batch by vm.selectedBatch.collectAsState()
    var cocoons by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var quality by remember { mutableStateOf("Good") }
    var notes by remember { mutableStateOf("") }
    var imagePath by remember { mutableStateOf<String?>(null) }
    val picker = rememberImagePicker("harvest_images") { imagePath = it }
    AppScaffold("Record Harvest", back = { nav.popBackStack() }) {
        if (batch == null) EmptyState("No batch selected", "Select a batch first.") { nav.navigateHome() } else {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Congratulations!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Batch: ${batch!!.batchName} - Duration: ${DateUtils.dayNumber(batch!!.startDate)} days")
                OutlinedTextField(cocoons, { cocoons = it.filter(Char::isDigit) }, label = { Text("Number of Cocoons *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                val survival = cocoons.toIntOrNull()?.let { if (batch!!.totalEggs == 0) 0 else (it * 100 / batch!!.totalEggs) } ?: 0
                Text("Initial count: ${batch!!.totalEggs} - Survival rate: $survival%")
                OutlinedTextField(weight, { weight = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Total Weight (kg) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                Text("Cocoon Quality *", fontWeight = FontWeight.Bold)
                listOf("Excellent", "Good", "Fair", "Poor").forEach { RadioLine(it, quality == it) { quality = it } }
                OutlinedTextField(notes, { notes = it.take(300) }, label = { Text("Additional Notes") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                ImagePickerCard(imagePath, "Harvest image", onPick = { picker.launch("image/*") }, onDelete = { ImageCompressor.delete(imagePath); imagePath = null })
                Button(onClick = { vm.saveHarvest(batch!!, System.currentTimeMillis(), cocoons, weight, quality, notes, imagePath) { nav.navigateHome() } }, modifier = Modifier.fillMaxWidth()) { Text("Save Harvest") }
            }
        }
    }
}

@Composable
fun SettingsScreen(nav: NavHostController, vm: SericultureViewModel) {
    val context = LocalContext.current
    val sharedPref = context.getSharedPreferences("app_settings", android.content.Context.MODE_PRIVATE)
    var reminders by remember { mutableStateOf(sharedPref.getBoolean("reminders_enabled", true)) }
    var alerts by remember { mutableStateOf(sharedPref.getBoolean("alerts_enabled", true)) }
    var frequency by remember { mutableStateOf(sharedPref.getString("reminder_frequency", "8 hours") ?: "8 hours") }
    var tempUnit by remember { mutableStateOf(sharedPref.getString("temp_unit", "Celsius (C)") ?: "Celsius (C)") }
    var defaultBreed by remember { mutableStateOf(sharedPref.getString("default_breed", "Bivoltine") ?: "Bivoltine") }
    var expertPhone by remember { mutableStateOf(sharedPref.getString("expert_phone", "") ?: "") }

    var editingFrequency by remember { mutableStateOf(false) }
    var editingTempUnit by remember { mutableStateOf(false) }
    var editingBreed by remember { mutableStateOf(false) }
    var editingExpertPhone by remember { mutableStateOf(false) }

    AppScaffold("Settings", back = { nav.popBackStack() }) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("NOTIFICATIONS", color = TextSecondary, fontWeight = FontWeight.Bold)
            SettingSwitch("Climate Reminders", "Remind me to log climate", reminders) {
                reminders = it
                sharedPref.edit { putBoolean("reminders_enabled", it) }
                if (it) NotificationHelper.scheduleClimateReminder(context, frequency.filter(Char::isDigit).toIntOrNull()?.toLong() ?: 8L)
            }
            EditableSettingRow("Reminder Frequency", frequency, editingFrequency, { editingFrequency = it }) { newValue ->
                frequency = newValue
                sharedPref.edit { putString("reminder_frequency", newValue) }
            }
            SettingSwitch("Critical Alerts", "Alert on danger status", alerts) {
                alerts = it
                sharedPref.edit { putBoolean("alerts_enabled", it) }
            }

            Text("PREFERENCES", color = TextSecondary, fontWeight = FontWeight.Bold)
            EditableSettingRow("Temperature Unit", tempUnit, editingTempUnit, { editingTempUnit = it }) { newValue ->
                tempUnit = newValue
                sharedPref.edit { putString("temp_unit", newValue) }
            }
            EditableSettingRow("Default Breed", defaultBreed, editingBreed, { editingBreed = it }) { newValue ->
                defaultBreed = newValue
                sharedPref.edit { putString("default_breed", newValue) }
            }

            Text("PROFILE", color = TextSecondary, fontWeight = FontWeight.Bold)
            EditableSettingRow("Expert Contact", if (expertPhone.isEmpty()) "Not set" else expertPhone, editingExpertPhone, { editingExpertPhone = it }) { newValue ->
                expertPhone = newValue
                sharedPref.edit { putString("expert_phone", newValue) }
            }

            Text("DATA & STORAGE", color = TextSecondary, fontWeight = FontWeight.Bold)
            SettingRow("Export Report", "PDF") { vm.exportPdf(context) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(title: String, back: (() -> Unit)? = null, actions: @Composable () -> Unit = {}, content: @Composable () -> Unit) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = { if (back != null) IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = { actions() }
            )
        },
        containerColor = BackgroundLight
    ) { padding -> Box(Modifier.padding(padding)) { content() } }
}

@Composable
fun BatchCard(batch: Batch, last: ClimateEntry?, onClick: () -> Unit) = CardBlock(Modifier.clickable(onClick = onClick)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(batch.batchName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
            Text("Breed: ${batch.breed}")
            Text("Stage: Instar ${batch.currentStage}")
            Text("Day: ${DateUtils.dayNumber(batch.startDate)} of 25")
            LinearProgressIndicator(progress = { DateUtils.progress(batch.startDate) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            Text("Last Entry: ${last?.let { DateUtils.time(it.timestamp) } ?: "Not logged"}", color = TextSecondary)
        }
    }
}

@Composable
fun StatusCard(status: String, temp: Float, humidity: Float) = CardBlock {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        ClimateDialGauge(toClimateStatus(status), Modifier.size(170.dp))
        Text("${status} CONDITIONS", color = statusColor(status), fontWeight = FontWeight.Bold)
        Text("Temp: $temp C   Humidity: $humidity%")
    }
}

@Composable
fun ClimateDialGauge(status: ClimateStatus, modifier: Modifier = Modifier) {
    val target = when (status) { ClimateStatus.SAFE -> 60f; ClimateStatus.CAUTION -> 180f; ClimateStatus.DANGER -> 300f }
    val angle by animateFloatAsState(target, animationSpec = tween(800, easing = FastOutSlowInEasing), label = "dial")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(12.dp)) {
            val radius = size.minDimension / 2.4f
            val center = Offset(size.width / 2, size.height / 2)
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2, radius * 2)
            drawArc(PrimaryGreen, 180f, 120f, false, topLeft, arcSize, style = Stroke(22f, cap = StrokeCap.Round))
            drawArc(PrimaryOrange, 300f, 120f, false, topLeft, arcSize, style = Stroke(22f, cap = StrokeCap.Round))
            drawArc(PrimaryRed, 60f, 120f, false, topLeft, arcSize, style = Stroke(22f, cap = StrokeCap.Round))
            val needleAngle = Math.toRadians((180f + angle).toDouble())
            val end = Offset(center.x + radius * 0.7f * cos(needleAngle).toFloat(), center.y + radius * 0.7f * sin(needleAngle).toFloat())
            drawLine(Color.Black, center, end, 7f, cap = StrokeCap.Round)
            drawCircle(Color.Black, 10f, center)
        }
    }
}

@Composable
fun ClimateSlider(title: String, unit: String, value: Float, range: ClosedFloatingPointRange<Float>, idealMin: Float, idealMax: Float, steps: Int, onChange: (Float) -> Unit) {
    CardBlock {
        val ok = value in idealMin..idealMax
        Text(title, fontWeight = FontWeight.Bold)
        Text("${value.toInt()} $unit", style = MaterialTheme.typography.headlineMedium, color = if (ok) PrimaryGreen else PrimaryRed, fontWeight = FontWeight.Bold)
        Slider(value = value, onValueChange = onChange, valueRange = range, steps = steps)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("${range.start.toInt()} $unit"); Text("${range.endInclusive.toInt()} $unit") }
    }
}

@Composable
fun EntryCard(entry: ClimateEntry, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    CardBlock(Modifier.clickable { expanded = !expanded }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("${entry.entryTime} - ${DateUtils.time(entry.timestamp)}", fontWeight = FontWeight.Bold)
                Text("Temp: ${entry.temperature} C   Humidity: ${entry.humidity}%")
                Text("Status: ${entry.climateStatus}", color = statusColor(entry.climateStatus))
            }
            IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, "Delete entry") }
        }
        if (expanded) {
            Text("Stage: Instar ${entry.stage} (Day ${entry.dayNumber})")
            if (entry.notes.isNotBlank()) Text("Notes: ${entry.notes}")
            entry.imagePath?.let { LocalImage(it) }
        }
    }
}

@Composable
fun ImagePickerCard(path: String?, title: String, onPick: () -> Unit, onDelete: () -> Unit) = CardBlock {
    Text(title, fontWeight = FontWeight.Bold)
    if (path == null) {
        OutlinedButton(onClick = onPick) { Icon(Icons.Default.Image, null); Text("Add Image") }
    } else {
        LocalImage(path)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onPick) { Text("Replace") }
            OutlinedButton(onClick = onDelete) { Icon(Icons.Default.Delete, null); Text("Remove") }
        }
    }
}

@Composable
fun CameraImagePickerCard(path: String?, title: String, onPickGallery: () -> Unit, onPickCamera: () -> Unit, onDelete: () -> Unit) = CardBlock {
    Text(title, fontWeight = FontWeight.Bold)
    if (path == null) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onPickGallery, modifier = Modifier.fillMaxWidth()) { 
                Icon(Icons.Default.Image, null, modifier = Modifier.padding(end = 8.dp))
                Text("Add Image from Gallery") 
            }
            OutlinedButton(onClick = onPickCamera, modifier = Modifier.fillMaxWidth()) { 
                Icon(Icons.Default.Camera, null, modifier = Modifier.padding(end = 8.dp))
                Text("Capture from Camera") 
            }
        }
    } else {
        LocalImage(path)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onPickGallery, modifier = Modifier.weight(1f)) { Text("Gallery") }
            OutlinedButton(onClick = onPickCamera, modifier = Modifier.weight(1f)) { Text("Camera") }
            OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) { Icon(Icons.Default.Delete, null); Text("Remove") }
        }
    }
}

@Composable
fun rememberImagePicker(folder: String, onPath: (String) -> Unit): androidx.activity.result.ActivityResultLauncher<String> {
    val context = LocalContext.current
    return rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { onPath(ImageCompressor.compressFromUri(context, it, folder)) }
    }
}

@Composable
fun LocalImage(path: String) {
    Image(
        painter = rememberAsyncImagePainter(File(path)),
        contentDescription = "Uploaded image",
        modifier = Modifier.fillMaxWidth().height(180.dp).background(Color(0xFFE0E0E0), RoundedCornerShape(8.dp))
    )
}

@Composable
fun CardBlock(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
fun ActionCard(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier.clickable(onClick = onClick), shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
        Column(Modifier.padding(18.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, text, tint = PrimaryGreen, modifier = Modifier.size(34.dp))
            Text(text, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun EmptyState(title: String, body: String, action: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(body, color = TextSecondary, modifier = Modifier.padding(vertical = 12.dp))
        Button(onClick = action) { Text("Start") }
    }
}

@Composable
fun Segmented(items: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        items.forEach { FilterChip(selected = selected == it, onClick = { onSelect(it) }, label = { Text(it) }) }
    }
}

@Composable
fun RadioLine(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected, onClick)
        Text(text)
    }
}

@Composable
fun InfoCard(text: String) = CardBlock {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Info, null, tint = PrimaryGreen)
        Spacer(Modifier.width(8.dp))
        Text(text)
    }
}

@Composable
fun EntryMini(entry: ClimateEntry) {
    Text("${entry.entryTime} - ${DateUtils.time(entry.timestamp)} - ${entry.climateStatus}", color = statusColor(entry.climateStatus))
}

@Composable
fun SummaryRow(entries: Int, safe: Int, avgTemp: Float, avgHumidity: Float) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        StatCard("Entries", entries.toString(), Modifier.weight(1f))
        StatCard("Safe", "$safe/$entries", Modifier.weight(1f))
        StatCard("Avg Temp", "%.1f C".format(avgTemp), Modifier.weight(1f))
        StatCard("Avg Hum", "%.0f%%".format(avgHumidity), Modifier.weight(1f))
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier) = Card(modifier, shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
    Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold)
        Text(label, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun MiniChart(entries: List<ClimateEntry>) = CardBlock {
    Text("Climate Summary", fontWeight = FontWeight.Bold)
    Canvas(Modifier.fillMaxWidth().height(130.dp)) {
        if (entries.size > 1) {
            val step = size.width / (entries.size - 1)
            fun yTemp(v: Float) = size.height - ((v - 10f) / 35f * size.height)
            fun yHum(v: Float) = size.height - ((v - 40f) / 50f * size.height)
            entries.zipWithNext().forEachIndexed { i, (a, b) ->
                drawLine(PrimaryRed, Offset(i.toFloat() * step, yTemp(a.temperature)), Offset((i + 1).toFloat() * step, yTemp(b.temperature)), 4f)
                drawLine(Color(0xFF1976D2), Offset(i.toFloat() * step, yHum(a.humidity)), Offset((i + 1).toFloat() * step, yHum(b.humidity)), 4f)
            }
        }
    }
    Text("Red: temperature, Blue: humidity", color = TextSecondary)
}

@Composable
fun HarvestSummary(harvest: Harvest, totalEggs: Int) = CardBlock {
    Text("Harvest Recorded", fontWeight = FontWeight.Bold, color = PrimaryGreen)
    Text("Cocoons: ${harvest.cocoonsCount}")
    Text("Weight: ${harvest.weight} kg")
    Text("Quality: ${harvest.quality}")
    Text("Survival: ${if (totalEggs == 0) 0 else harvest.cocoonsCount * 100 / totalEggs}%")
    harvest.imagePath?.let { LocalImage(it) }
}

@Composable
fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit) = CardBlock {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Bold); Text(subtitle, color = TextSecondary) }
        Switch(checked, onChecked)
    }
}

@Composable
fun SettingRow(title: String, value: String, onClick: () -> Unit) = CardBlock(Modifier.clickable(onClick = onClick)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Bold); Text(value, color = TextSecondary) }
        Icon(Icons.Default.Download, null, tint = TextSecondary)
    }
}

@Composable
fun EditableSettingRow(title: String, value: String, isEditing: Boolean, setEditing: (Boolean) -> Unit, onSave: (String) -> Unit) {
    var tempValue by remember(value, isEditing) { mutableStateOf(if (value == "Not set") "" else value) }

    CardBlock(Modifier.clickable { setEditing(true) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { 
                Text(title, fontWeight = FontWeight.Bold)
                Text(value, color = TextSecondary)
            }
            Icon(Icons.Default.Edit, null, tint = TextSecondary)
        }
    }
    
    if (isEditing) {
        AlertDialog(
            onDismissRequest = { setEditing(false) },
            title = { Text("Edit $title") },
            text = { 
                OutlinedTextField(
                    value = tempValue,
                    onValueChange = { tempValue = it },
                    label = { Text(title) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (tempValue.isNotBlank()) {
                        onSave(tempValue)
                        setEditing(false)
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { setEditing(false) }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun ConfirmDialog(title: String, body: String, onResult: (Boolean) -> Unit) {
    AlertDialog(onDismissRequest = { onResult(false) }, title = { Text(title) }, text = { Text(body) }, confirmButton = { TextButton(onClick = { onResult(true) }) { Text("Delete") } }, dismissButton = { TextButton(onClick = { onResult(false) }) { Text("Cancel") } })
}

fun statusColor(status: String) = when (status) {
    "SAFE" -> PrimaryGreen
    "CAUTION" -> PrimaryOrange
    else -> PrimaryRed
}

fun toClimateStatus(rawStatus: String): ClimateStatus {
    return runCatching { ClimateStatus.valueOf(rawStatus.trim().uppercase()) }.getOrDefault(ClimateStatus.SAFE)
}

fun stageRangeText(stage: Int) = when (stage) {
    1 -> "Day 1-5"
    2 -> "Day 6-9"
    3 -> "Day 10-14"
    4 -> "Day 15-20"
    else -> "Day 21-25"
}

fun NavHostController.navigateHome() {
    navigate("home") { popUpTo(0) { inclusive = true } }
}
