package com.example.calisthenicsprogress

import android.os.Bundle
import android.widget.Toast
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.core.content.ContextCompat
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.calisthenicsprogress.data.AppDatabase
import com.example.calisthenicsprogress.data.Exercise
import com.example.calisthenicsprogress.data.ProgressDao
import com.example.calisthenicsprogress.data.ProgressionRepository
import com.example.calisthenicsprogress.data.AccountProgressEntity
import com.example.calisthenicsprogress.data.XpEventEntity
import com.example.calisthenicsprogress.data.ExerciseResultEntity
import com.example.calisthenicsprogress.data.AchievementUnlockEntity
import com.example.calisthenicsprogress.form.LivePoseCamera
import com.example.calisthenicsprogress.form.FormAnalysis
import com.example.calisthenicsprogress.form.FeedbackSeverity
import com.example.calisthenicsprogress.form.VideoPoseAnalyzer
import com.example.calisthenicsprogress.data.SkillCatalogueLoader
import com.example.calisthenicsprogress.data.UserProgress
import com.example.calisthenicsprogress.data.WorkoutSessionEntity
import com.example.calisthenicsprogress.workouts.GeneratedWorkout
import com.example.calisthenicsprogress.workouts.SkillCategory
import com.example.calisthenicsprogress.workouts.SkillDifficulty
import com.example.calisthenicsprogress.workouts.SkillUnlockEngine
import com.example.calisthenicsprogress.workouts.toSkillDefinition
import com.example.calisthenicsprogress.workouts.toSkillProgress
import com.example.calisthenicsprogress.workouts.prerequisiteDisplay
import com.example.calisthenicsprogress.workouts.prerequisiteGroups
import com.example.calisthenicsprogress.workouts.SkillProgress
import com.example.calisthenicsprogress.workouts.WorkoutGenerator
import com.example.calisthenicsprogress.workouts.WorkoutRequest
import com.example.calisthenicsprogress.workouts.ProgressionRules
import com.example.calisthenicsprogress.workouts.AchievementCatalog
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val skillTrees = listOf("Push", "Pull", "Core", "Legs")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = AppDatabase.get(applicationContext)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                CalisthenicsApp(database.progressDao())
            }
        }
    }
}

@Composable
private fun CalisthenicsApp(dao: ProgressDao) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val progressionRepository = remember(dao) { ProgressionRepository(AppDatabase.get(context), dao) }
    val accountProgress by dao.observeAccountProgress().collectAsState(initial = null)
    val xpEvents by dao.observeXpEvents().collectAsState(initial = emptyList())
    val exerciseResults by dao.observeExerciseResults().collectAsState(initial = emptyList())
    val achievementUnlocks by dao.observeAchievementUnlocks().collectAsState(initial = emptyList())
    val workoutSessions by dao.observeWorkoutSessions().collectAsState(initial = emptyList())
    var selectedTab by remember { mutableStateOf("Home") }
    var selectedTree by remember { mutableStateOf("Push") }
    val exercises by dao.observeExercises().collectAsState(initial = emptyList())
    val progress by dao.observeProgress().collectAsState(initial = emptyList())
    val progressById = remember(progress) { progress.associateBy { it.exerciseId } }

    LaunchedEffect(Unit) {
        progressionRepository.ensureAccount()
        if (dao.exerciseCount() < 125) {
            // Preserve any progress from the earlier 32-item prototype while moving to stable 0.2 IDs.
            val legacyIdMap = mapOf(
                "push-wall" to "push_001", "push-incline" to "push_002", "push-knee" to "push_003",
                "push-standard" to "push_004", "push-diamond" to "push_007", "push-pike" to "push_009",
                "push-decline" to "push_008", "push-archer" to "push_013",
                "pull-hang" to "pull_002", "pull-scapular" to "pull_003", "pull-row" to "pull_004",
                "pull-negative" to "pull_005", "pull-chin" to "pull_006", "pull-up" to "pull_007",
                "pull-wide" to "pull_009", "pull-archer" to "pull_013",
                "core-plank" to "core_001", "core-hollow" to "core_004", "core-knee" to "core_008",
                "core-leg" to "core_007", "core-hang-knee" to "core_011", "core-lsit-tuck" to "core_014",
                "core-lsit" to "core_016", "core-toes" to "core_013",
                "legs-squat" to "legs_001", "legs-lunge" to "legs_002", "legs-split" to "legs_007",
                "legs-calf" to "legs_019", "legs-step" to "legs_009", "legs-shrimp" to "legs_015",
                "legs-pistol-box" to "legs_013", "legs-pistol" to "legs_014"
            )
            legacyIdMap.forEach { (oldId, newId) ->
                val old = dao.getProgress(oldId)
                if (old != null) {
                    val current = dao.getProgress(newId)
                    val migratedBest = maxOf(old.bestValue, current?.bestValue ?: 0)
                    val migratedMastered = old.mastered || current?.mastered == true
                    dao.saveProgress(
                        UserProgress(
                            exerciseId = newId,
                            bestValue = migratedBest,
                            mastered = migratedMastered,
                            updatedAt = maxOf(old.updatedAt, current?.updatedAt ?: 0L),
                            masteryStage = if (migratedMastered) "MASTERED" else if (migratedBest > 0) "PRACTICED" else "UNLEARNED"
                        )
                    )
                }
            }
            val catalogue = SkillCatalogueLoader.load(context)
            dao.deleteAllExercises()
            dao.insertExercises(catalogue)
            dao.deleteOrphanProgress()
        } else {
            // Refresh catalogue metadata on app updates without touching user_progress.
            dao.insertExercises(SkillCatalogueLoader.load(context))
        }
        progressionRepository.refreshAchievements()
        val cloud = com.example.calisthenicsprogress.data.CloudAccount.get(context)
        cloud.schedule()
        AppDatabase.get(context).invalidationTracker.createFlow(
            "user_progress", "workout_sessions", "xp_events", "achievement_unlocks",
            "exercise_result_history", emitInitialState = false
        ).collect { cloud.queue() }
    }

    fun markMastered(exercise: Exercise) {
        scope.launch {
            progressionRepository.confirmMastered(exercise)
            Toast.makeText(context, "${exercise.name}: mastery confirmed", Toast.LENGTH_SHORT).show()
        }
    }

    fun saveResult(exercise: Exercise, value: Int) {
        if (value <= 0) return
        scope.launch { progressionRepository.recordResult(exercise, value) }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                val destinations = listOf(
                    Triple("Home", Icons.Filled.Home, "Home"),
                    Triple("Skills", Icons.Filled.FitnessCenter, "Skills"),
                    Triple("Workout", Icons.Filled.Timer, "Workout"),
                    Triple("Stats", Icons.Filled.Insights, "Progress"),
                    Triple("AI Form", Icons.Filled.Videocam, "AI Form"),
                    Triple("Profile", Icons.Filled.AccountCircle, "Profile")
                )
                destinations.forEach { (label, icon, route) ->
                    NavigationBarItem(
                        selected = selectedTab == route,
                        onClick = { selectedTab = route },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Text("CALISTHENICS PATH", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(if (selectedTab == "Progress") "Stats" else selectedTab, style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(14.dp))
            when (selectedTab) {
                "Home" -> HomeScreen(exercises, progressById, accountProgress, onOpenSkills = { selectedTab = "Skills" })
                "Skills" -> SkillsScreen(
                    exercises = exercises,
                    progressById = progressById,
                    selectedTree = selectedTree,
                    onTreeSelected = { selectedTree = it },
                    onMarkMastered = ::markMastered,
                    onSaveResult = ::saveResult
                )
                "Workout" -> WorkoutScreen(exercises, progressById, dao, progressionRepository)
                "Progress" -> ProgressScreen(exercises, progressById, accountProgress, xpEvents, exerciseResults, workoutSessions)
                "AI Form" -> AIFormScreen()
                "Profile" -> ProfileScreen(exercises, progressById, accountProgress, achievementUnlocks, xpEvents)
                else -> HomeScreen(exercises, progressById, accountProgress, onOpenSkills = { selectedTab = "Skills" })
            }
        }
    }
}

@Composable
private fun HomeScreen(
    exercises: List<Exercise>,
    progress: Map<String, UserProgress>,
    accountProgress: AccountProgressEntity?,
    onOpenSkills: () -> Unit
) {
    val mastered = progress.values.count { it.mastered }
    val percent = if (exercises.isEmpty()) 0 else (mastered * 100 / exercises.size)
    val definitions = remember(exercises) { exercises.map { it.toSkillDefinition() } }
    val progressModels = remember(progress) { progress.mapValues { it.value.toSkillProgress() } }
    val unlockedIds = remember(definitions, progressModels) { SkillUnlockEngine.unlockedSkills(definitions, progressModels).map { it.id }.toSet() }
    val next = exercises.firstOrNull { it.id in unlockedIds && progress[it.id]?.mastered != true }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Your calisthenics journey", style = MaterialTheme.typography.titleLarge)
                Text("$mastered / ${exercises.size} skills mastered")
                LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
                Text("$percent% complete", style = MaterialTheme.typography.labelMedium)
            }
        }
        LevelProgressCard(accountProgress)
        Text("FOUR SKILL PATHS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        skillTrees.forEach { tree ->
            val treeItems = exercises.filter { it.tree == tree }
            val done = treeItems.count { progress[it.id]?.mastered == true }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tree, style = MaterialTheme.typography.titleMedium)
                        Text("$done / ${treeItems.size}")
                    }
                    LinearProgressIndicator(
                        progress = { if (treeItems.isEmpty()) 0f else done.toFloat() / treeItems.size },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    )
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("NEXT UP", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(next?.name ?: "All currently available skills completed", style = MaterialTheme.typography.titleMedium)
                Text(next?.let { "${it.tree} • Target: ${it.targetValue} ${it.targetUnit}" } ?: "Explore the skill paths.")
                Button(onClick = onOpenSkills, modifier = Modifier.fillMaxWidth()) { Text("Open skill trees") }
            }
        }
        Text("Training note: use controlled reps, take rest days, and stop if something hurts.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SkillsScreen(
    exercises: List<Exercise>,
    progressById: Map<String, UserProgress>,
    selectedTree: String,
    onTreeSelected: (String) -> Unit,
    onMarkMastered: (Exercise) -> Unit,
    onSaveResult: (Exercise, Int) -> Unit
) {
    var selectedExercise by remember { mutableStateOf<Exercise?>(null) }
    var selectedDetail by remember { mutableStateOf<Exercise?>(null) }
    val definitions = remember(exercises) { exercises.map { it.toSkillDefinition() } }
    val progressModels = remember(progressById) { progressById.mapValues { it.value.toSkillProgress() } }
    val unlockedIds = remember(definitions, progressModels) {
        SkillUnlockEngine.unlockedSkills(definitions, progressModels).map { it.id }.toSet()
    }
    val treeItems = remember(exercises, selectedTree) {
        exercises.filter { it.tree == selectedTree }.sortedBy { it.orderIndex }
    }
    var showMap by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val indexById = remember(treeItems) { treeItems.mapIndexed { index, exercise -> exercise.id to index + 1 }.toMap() }
    val masteredCount = treeItems.count { progressById[it.id]?.let { saved -> saved.mastered || saved.masteryStage == "MASTERED" } == true }
    val availableCount = treeItems.count { it.id in unlockedIds }

    fun openNode(id: String) {
        val index = indexById[id] ?: return
        scope.launch { listState.animateScrollToItem(index) }
    }

    Column(Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            skillTrees.forEach { tree ->
                FilterChip(
                    selected = selectedTree == tree,
                    onClick = {
                        onTreeSelected(tree)
                        if (!showMap) scope.launch { listState.scrollToItem(0) }
                    },
                    label = { Text(tree) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("$masteredCount / ${treeItems.size} mastered", Modifier.weight(1f))
            TextButton(onClick = { showMap = !showMap }) {
                Text(if (showMap) "Show list" else "Show map")
            }
        }
        if (showMap) {
            key(selectedTree) {
                SkillMap(treeItems, progressById, unlockedIds, Modifier.weight(1f)) { selectedDetail = it }
            }
        } else LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(9.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            item(key = "tree-overview-$selectedTree") {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("$selectedTree SKILL MAP", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("$masteredCount / ${treeItems.size} mastered", style = MaterialTheme.typography.titleMedium)
                            Text("$availableCount available", style = MaterialTheme.typography.labelMedium)
                        }
                        LinearProgressIndicator(
                            progress = { if (treeItems.isEmpty()) 0f else masteredCount.toFloat() / treeItems.size },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Tap a node or one of its prerequisite links to navigate the skill network.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(treeItems, key = { it.id }) { exercise ->
                val saved = progressById[exercise.id]
                val unlocked = exercise.id in unlockedIds
                val isMastered = saved?.mastered == true || saved?.masteryStage == "MASTERED"
                val masteryLabel = saved?.masteryStage?.takeIf { it != "UNLEARNED" }
                    ?: if (isMastered) "MASTERED" else if ((saved?.bestValue ?: 0) > 0) "PRACTICED" else "UNLEARNED"
                val ratio = if (exercise.targetValue <= 0) 0f else
                    ((saved?.bestValue ?: 0).toFloat() / exercise.targetValue).coerceIn(0f, 1f)
                val prerequisiteGroups = exercise.prerequisiteGroups()
                val children = treeItems.filter { candidate ->
                    candidate.prerequisiteGroups().any { group -> exercise.id in group }
                }
                val statusColor = when {
                    isMastered -> MaterialTheme.colorScheme.primary
                    unlocked -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.outline
                }

                Card(
                    modifier = Modifier.fillMaxWidth().clickable { selectedDetail = exercise },
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (unlocked) 1.dp else 0.5.dp,
                        color = if (isMastered) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                modifier = Modifier.size(42.dp),
                                shape = CircleShape,
                                color = when {
                                    isMastered -> MaterialTheme.colorScheme.primaryContainer
                                    unlocked -> MaterialTheme.colorScheme.tertiaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("${exercise.orderIndex}", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(exercise.name, style = MaterialTheme.typography.titleMedium)
                                Text("${exercise.difficulty} • ${exercise.targetValue} ${exercise.targetUnit}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    when {
                                        isMastered -> "MASTERED"
                                        unlocked -> "AVAILABLE"
                                        else -> "LOCKED"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor
                                )
                                Text(masteryLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier.fillMaxWidth(),
                            color = statusColor
                        )
                        Text(
                            if (saved == null || saved.bestValue == 0) "No result recorded yet"
                            else "Best: ${saved.bestValue} / ${exercise.targetValue} ${exercise.targetUnit}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (prerequisiteGroups.isNotEmpty()) {
                            Text("REQUIRES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            prerequisiteGroups.forEachIndexed { groupIndex, group ->
                                if (groupIndex > 0) {
                                    Text("OR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    group.forEachIndexed { prereqIndex, id ->
                                        if (prereqIndex > 0) Text("+", style = MaterialTheme.typography.labelSmall)
                                        val prerequisite = exercises.firstOrNull { it.id == id }
                                        AssistChip(
                                            onClick = { openNode(id) },
                                            label = { Text(prerequisite?.name ?: id, maxLines = 1) },
                                            enabled = id in indexById
                                        )
                                    }
                                }
                            }
                        }
                        if (children.isNotEmpty()) {
                            Text("UNLOCKS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                children.take(4).forEach { child ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { openNode(child.id) },
                                        label = { Text(child.name, maxLines = 1) }
                                    )
                                }
                                if (children.size > 4) {
                                    Text("+${children.size - 4} more", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        Text(exercise.trainingNote.ifBlank { exercise.description }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { selectedExercise = exercise },
                                enabled = unlocked,
                                modifier = Modifier.weight(1f)
                            ) { Text("Log result") }
                            Button(
                                onClick = { onMarkMastered(exercise) },
                                enabled = unlocked || isMastered,
                                modifier = Modifier.weight(1f)
                            ) { Text(if (isMastered) "Reconfirm" else "I can do this") }
                        }
                    }
                }
            }
        }
    }

    selectedExercise?.let { exercise ->
        ResultDialog(exercise = exercise, onDismiss = { selectedExercise = null }, onSave = { value ->
            onSaveResult(exercise, value)
            selectedExercise = null
        })
    }
    selectedDetail?.let { exercise ->
        val saved = progressById[exercise.id]
        val unlocked = exercise.id in unlockedIds
        val isMastered = saved?.mastered == true || saved?.masteryStage == "MASTERED"
        AlertDialog(
            onDismissRequest = { selectedDetail = null },
            title = { Text(exercise.name) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkillPicture(exercise.id, Modifier.size(82.dp).align(androidx.compose.ui.Alignment.CenterHorizontally))
                    Text("${exercise.tree} • ${exercise.difficulty}")
                    Text("Target: ${exercise.targetValue} ${exercise.targetUnit}")
                    Text("Equipment: ${exercise.equipment}")
                    Text(exercise.description.ifBlank { exercise.trainingNote })
                    Text("Requires: ${exercise.prerequisiteDisplay(exercises)}")
                    Text(
                        if (isMastered) "Status: MASTERED"
                        else "Best recorded: ${saved?.bestValue ?: 0} ${exercise.targetUnit}"
                    )
                    if (exercise.requiresBothSides) Text("Train both sides evenly.")
                    if (exercise.requiresTechniqueReview) Text("Technique note: ${exercise.reviewLabel}")
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(
                        onClick = {
                            selectedExercise = exercise
                            selectedDetail = null
                        },
                        enabled = unlocked
                    ) { Text("Log result") }
                    Button(
                        onClick = {
                            onMarkMastered(exercise)
                            selectedDetail = null
                        },
                        enabled = unlocked || isMastered
                    ) { Text(if (isMastered) "Reconfirm" else "I can do this") }
                }
            },
            dismissButton = { TextButton(onClick = { selectedDetail = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun ResultDialog(exercise: Exercise, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var value by remember(exercise.id) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log ${exercise.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Target: ${exercise.targetValue} ${exercise.targetUnit}")
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it.filter(Char::isDigit).take(4) },
                    label = { Text("Your best ${exercise.targetUnit}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Text("Only log a clean, comfortable set. There is no need to rush progression.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = { value.toIntOrNull()?.let(onSave) }, enabled = (value.toIntOrNull() ?: 0) > 0) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun WorkoutScreen(
    exercises: List<Exercise>,
    progress: Map<String, UserProgress>,
    dao: ProgressDao,
    progressionRepository: ProgressionRepository
) {
    val scope = rememberCoroutineScope()
    val selectedTrees = remember { mutableStateListOf("Push", "Pull", "Core", "Legs") }
    var minutes by remember { mutableIntStateOf(20) }
    var generated by remember { mutableStateOf<GeneratedWorkout?>(null) }
    var generationError by remember { mutableStateOf<String?>(null) }
    val completedSets = remember { mutableStateMapOf<String, Int>() }
    var restSeconds by remember { mutableIntStateOf(0) }
    var startedAt by remember { mutableLongStateOf(0L) }
    val history by dao.observeWorkoutSessions().collectAsState(initial = emptyList())

    LaunchedEffect(restSeconds) {
        if (restSeconds > 0) {
            delay(1000)
            restSeconds -= 1
        }
    }

    fun buildPlan() {
        val selectedCategories = selectedTrees.mapNotNull { tree ->
            runCatching { SkillCategory.valueOf(tree.uppercase()) }.getOrNull()
        }.toSet()
        val definitions = exercises.map { it.toSkillDefinition() }
        val progressModels = progress.mapValues { (_, value) -> value.toSkillProgress() }
        val unlockedIds = SkillUnlockEngine.unlockedSkills(definitions, progressModels).map { it.id }.toSet()
        val result = runCatching {
            WorkoutGenerator.generate(
                request = WorkoutRequest(
                    durationMinutes = minutes.coerceIn(10, 60),
                    focus = selectedCategories,
                    unlockedSkillIds = unlockedIds,
                    preferredDifficulty = SkillDifficulty.INTERMEDIATE
                ),
                catalogue = definitions,
                progress = progress.mapValues { (id, value) ->
                    SkillProgress(skillId = id, bestResult = value.bestValue, unlocked = id in unlockedIds)
                },
                id = UUID.randomUUID().toString()
            )
        }
        generated = result.getOrNull()
        generationError = result.exceptionOrNull()?.message
        completedSets.clear()
        restSeconds = 0
        startedAt = System.currentTimeMillis()
    }

    Column(Modifier.fillMaxSize()) {
        if (generated == null) {
            Text("Choose what you want to train", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                skillTrees.forEach { tree ->
                    FilterChip(
                        selected = tree in selectedTrees,
                        onClick = { if (tree in selectedTrees) selectedTrees.remove(tree) else selectedTrees.add(tree) },
                        label = { Text(tree) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Available time")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(10, 15, 20, 30, 45, 60).forEach { value ->
                    FilterChip(selected = minutes == value, onClick = { minutes = value }, label = { Text("${value}m") })
                }
            }
            Button(
                onClick = ::buildPlan,
                enabled = selectedTrees.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            ) { Text("Build my workout") }
            generationError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Text(
                "Sessions use unlocked beginner and intermediate skills only. Advanced skills are not added automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (history.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text("RECENT SESSIONS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                history.take(3).forEach { session ->
                    Text("${session.title} • ${session.plannedDurationMinutes} min • ${session.completedSkillIds.split(',').count { it.isNotBlank() }} skills")
                }
            }
        } else {
            val workout = generated!!
            val allSetsDone = workout.exercises.all { (completedSets[it.skillId] ?: 0) >= it.sets }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(workout.title, style = MaterialTheme.typography.titleLarge)
                    Text("${workout.plannedDurationMinutes} min • ${workout.exercises.size} movements")
                }
                TextButton(onClick = { generated = null; completedSets.clear(); restSeconds = 0 }) { Text("Edit") }
            }
            Text("Warm-up ${workout.warmUpMinutes} min  •  Cool-down ${workout.coolDownMinutes} min", style = MaterialTheme.typography.bodySmall)
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                items(workout.exercises, key = { it.skillId }) { item ->
                    val done = completedSets[item.skillId] ?: 0
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(item.skillName, style = MaterialTheme.typography.titleMedium)
                                Text(item.category.name, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                            }
                            Text(item.workLabel)
                            Text("Rest: ${item.restSeconds}s • estimate: ${item.estimatedMinutes} min", style = MaterialTheme.typography.bodySmall)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Sets: $done / ${item.sets}")
                                Button(onClick = {
                                    if (done < item.sets) completedSets[item.skillId] = done + 1
                                    restSeconds = item.restSeconds
                                }, enabled = done < item.sets) { Text(if (done == item.sets) "Complete" else "Finish set") }
                            }
                        }
                    }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Rest timer", style = MaterialTheme.typography.titleMedium)
                        Text(if (restSeconds > 0) "${restSeconds / 60}:${(restSeconds % 60).toString().padStart(2, '0')}" else "Ready")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        OutlinedButton(onClick = { restSeconds += 30 }) { Text("+30s") }
                        TextButton(onClick = { restSeconds = 0 }) { Text("Skip") }
                    }
                }
            }
            Button(
                onClick = {
                    val completedIds = workout.exercises.filter { (completedSets[it.skillId] ?: 0) >= it.sets }.map { it.skillId }
                    scope.launch {
                        dao.saveWorkoutSession(
                            WorkoutSessionEntity(
                                id = workout.id,
                                title = workout.title,
                                startedAtEpochMillis = startedAt,
                                completedAtEpochMillis = System.currentTimeMillis(),
                                plannedDurationMinutes = workout.plannedDurationMinutes,
                                completedSkillIds = completedIds.joinToString(","),
                                completedFully = allSetsDone
                            )
                        )
                        if (allSetsDone) progressionRepository.awardWorkoutCompletion(workout.id)
                        generated = null
                        generationError = null
                        completedSets.clear()
                        restSeconds = 0
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (allSetsDone) "Finish workout" else "Save partial workout") }
        }
    }
}

@Composable
private fun ProgressScreen(
    exercises: List<Exercise>,
    progress: Map<String, UserProgress>,
    accountProgress: AccountProgressEntity?,
    xpEvents: List<XpEventEntity>,
    resultHistory: List<ExerciseResultEntity>,
    workoutHistory: List<WorkoutSessionEntity>
) {
    val totalMastered = progress.values.count { it.mastered || it.masteryStage == "MASTERED" }
    val totalXp = accountProgress?.totalXp ?: 0
    var selectedPeriod by remember { mutableStateOf("Week") }
    val now = System.currentTimeMillis()
    val cutoff = when (selectedPeriod) {
        "Week" -> now - 7L * 24 * 60 * 60 * 1000
        "Month" -> now - 30L * 24 * 60 * 60 * 1000
        "Year" -> now - 365L * 24 * 60 * 60 * 1000
        else -> 0L
    }
    val periodResults = resultHistory.filter { it.recordedAtEpochMillis >= cutoff }
    val periodWorkouts = workoutHistory.filter { it.completedAtEpochMillis >= cutoff }
    val periodXp = xpEvents.filter { it.createdAtEpochMillis >= cutoff }.sumOf { it.amount }
    val personalRecords = resultHistory.filter { it.wasPersonalRecord }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LevelProgressCard(accountProgress)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Week", "Month", "Year", "All").forEach { period ->
                FilterChip(
                    selected = selectedPeriod == period,
                    onClick = { selectedPeriod = period },
                    label = { Text(period) }
                )
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("${selectedPeriod.uppercase()} OVERVIEW", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text("${periodWorkouts.size} sessions • ${periodResults.size} skill results", style = MaterialTheme.typography.titleMedium)
                Text("+${periodXp} XP earned in this period", style = MaterialTheme.typography.bodySmall)
            }
        }
        Text("${totalMastered} of ${exercises.size} skills mastered", style = MaterialTheme.typography.titleLarge)
        skillTrees.forEach { tree ->
            val treeItems = exercises.filter { it.tree == tree }
            val mastered = treeItems.count { progress[it.id]?.let { saved -> saved.mastered || saved.masteryStage == "MASTERED" } == true }
            val score = if (treeItems.isEmpty()) 0 else mastered * 100 / treeItems.size
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tree, style = MaterialTheme.typography.titleMedium)
                        Text("Rank ${rankFor(score)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    LinearProgressIndicator(progress = { score / 100f }, modifier = Modifier.fillMaxWidth())
                    Text("$score / 100 • $mastered of ${treeItems.size} skills")
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("RESULT TREND", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                if (periodResults.isEmpty()) {
                    Text("No skill results in this period yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    val trend = periodResults.take(12).asReversed().map { result ->
                        if (result.targetValue <= 0) 0f else (result.resultValue.toFloat() / result.targetValue).coerceIn(0f, 1.25f)
                    }
                    MiniProgressChart(trend)
                    Text("Results compared with each skill's target", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("TRAINING HISTORY", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text("${periodWorkouts.size} sessions in this period • ${periodWorkouts.count { it.completedFully }} completed")
                periodWorkouts.take(5).forEach { session ->
                    Text("${session.title} • ${session.plannedDurationMinutes} min • ${if (session.completedFully) "Completed" else "Partial"}", style = MaterialTheme.typography.bodySmall)
                }
                if (periodWorkouts.isEmpty()) Text("Completed and partial sessions will be listed here.", style = MaterialTheme.typography.bodySmall)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("PERSONAL RECORDS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text("${personalRecords.size} recorded personal bests", style = MaterialTheme.typography.titleMedium)
                personalRecords.take(6).forEach { record ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(record.exerciseName, style = MaterialTheme.typography.bodyMedium)
                            Text("${record.tree} • Target ${record.targetValue}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${record.resultValue}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (personalRecords.isEmpty()) Text("Your first personal bests will appear here.", style = MaterialTheme.typography.bodySmall)
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("RECENT XP", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                if (xpEvents.isEmpty()) {
                    Text("No XP events yet. Log a skill result or complete a workout to start.", style = MaterialTheme.typography.bodySmall)
                } else {
                    xpEvents.take(6).forEach { event ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(event.reason, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            Text("+${event.amount} XP", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Text("All-time XP: $totalXp", style = MaterialTheme.typography.labelMedium)
            }
        }
        Text("Your records and progression are stored locally on this device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProfileScreen(
    exercises: List<Exercise>,
    progress: Map<String, UserProgress>,
    accountProgress: AccountProgressEntity?,
    achievementUnlocks: List<AchievementUnlockEntity>,
    xpEvents: List<XpEventEntity>
) {
    val mastered = progress.values.count { it.mastered || it.masteryStage == "MASTERED" }
    val total = exercises.size
    val unlockedIds = achievementUnlocks.map { it.achievementId }.toSet()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(accountProgress?.displayName ?: "Athlete", style = MaterialTheme.typography.titleLarge)
                Text("Level ${accountProgress?.level ?: 1}", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                Text("${accountProgress?.totalXp ?: 0} total XP • $mastered / $total skills mastered")
                LevelProgressCard(accountProgress)
            }
        }
        CloudPanel()
        Text("ACHIEVEMENTS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        AchievementCatalog.all.forEach { achievement ->
            val unlocked = achievement.id in unlockedIds
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(13.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (unlocked) "🏆" else "◇", style = MaterialTheme.typography.headlineSmall)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(achievement.title, style = MaterialTheme.typography.titleMedium)
                        Text(achievement.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(if (unlocked) "UNLOCKED" else "LOCKED", style = MaterialTheme.typography.labelSmall, color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("+${achievement.rewardXp} XP", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        Text("SKILL PATHS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        skillTrees.forEach { tree ->
            val items = exercises.filter { it.tree == tree }
            val done = items.count { progress[it.id]?.let { saved -> saved.mastered || saved.masteryStage == "MASTERED" } == true }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tree, style = MaterialTheme.typography.titleMedium)
                        Text("$done / ${items.size}")
                    }
                    LinearProgressIndicator(
                        progress = { if (items.isEmpty()) 0f else done.toFloat() / items.size },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        if (xpEvents.isNotEmpty()) {
            Text("LATEST REWARDS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            xpEvents.take(5).forEach { event ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(event.reason, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    Text("+${event.amount} XP", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun LevelProgressCard(account: AccountProgressEntity?) {
    val state = ProgressionRules.levelState(account?.totalXp ?: 0)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("LEVEL ${state.level}", style = MaterialTheme.typography.titleMedium)
                Text("${state.totalXp} XP", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
            Text("${state.xpIntoLevel} / ${state.xpToNextLevel} XP to level ${state.level + 1}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun MiniProgressChart(values: List<Float>) {
    val lineColor = MaterialTheme.colorScheme.primary
    val pointColor = MaterialTheme.colorScheme.tertiary
    Canvas(Modifier.fillMaxWidth().height(120.dp)) {
        if (values.isEmpty()) return@Canvas
        val pad = 12.dp.toPx()
        val usableWidth = (size.width - pad * 2).coerceAtLeast(1f)
        val usableHeight = (size.height - pad * 2).coerceAtLeast(1f)
        val maxValue = 1.25f
        val points = values.mapIndexed { index, value ->
            val x = if (values.size == 1) size.width / 2f else pad + usableWidth * index / (values.size - 1)
            val y = size.height - pad - (value.coerceIn(0f, maxValue) / maxValue) * usableHeight
            Offset(x, y)
        }
        for (index in 0 until points.lastIndex) {
            drawLine(lineColor, points[index], points[index + 1], strokeWidth = 3.dp.toPx())
        }
        points.forEach { drawCircle(pointColor, radius = 4.dp.toPx(), center = it) }
    }
}
private fun rankFor(score: Int): String = when (score) {
    in 97..100 -> "X"
    in 85..96 -> "S"
    in 70..84 -> "A"
    in 55..69 -> "B"
    in 40..54 -> "C"
    in 25..39 -> "D"
    in 12..24 -> "E"
    else -> "F"
}


@Composable
private fun AIFormScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf("Live") }
    var useFrontCamera by remember { mutableStateOf(true) }
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var analysis by remember { mutableStateOf<FormAnalysis?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var isAnalyzing by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraGranted = granted
        if (!granted) message = "Camera permission was not granted. You can still analyze a saved video."
    }
    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isAnalyzing = true
                analysis = null
                message = "Analyzing video on this device…"
                val result = runCatching { VideoPoseAnalyzer.analyzePushUpVideo(context, uri) }
                analysis = result.getOrNull()
                message = result.exceptionOrNull()?.localizedMessage
                    ?: if (analysis?.isUsable == true) "Video analysis finished on this device." else "The selected video did not contain enough usable pose information."
                isAnalyzing = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("AI Form Checker", style = MaterialTheme.typography.titleLarge)
        Text("On-device pose estimation for general movement feedback.")
        Text("Choose one mode. The camera is only shown in Live mode.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                modifier = Modifier.weight(1f),
                selected = mode == "Live",
                onClick = { mode = "Live"; analysis = null; message = null },
                label = { Text("Live camera") }
            )
            FilterChip(
                modifier = Modifier.weight(1f),
                selected = mode == "Video",
                onClick = { mode = "Video"; analysis = null; message = null },
                label = { Text("Recorded video") }
            )
        }

        if (mode == "Live") {
            if (cameraGranted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (useFrontCamera) "Front camera" else "Back camera",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall
                    )
                    OutlinedButton(
                        onClick = {
                            useFrontCamera = !useFrontCamera
                            analysis = null
                            message = null
                        }
                    ) {
                        Text("Switch camera")
                    }
                }
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LivePoseCamera(
                            useFrontCamera = useFrontCamera,
                            onAnalysis = {
                                analysis = it
                                message = if (it.isUsable) "Body detected • live analysis active" else "Move into view and keep your side profile visible."
                            },
                            onFailure = { message = it }
                        )
                        Text(
                            "Keep the phone stable and your full side profile in frame. You can switch cameras above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Camera permission required", style = MaterialTheme.typography.titleMedium)
                        Text("The camera starts only after you grant permission. Video analysis does not require camera access.")
                        Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                            Text("Allow camera")
                        }
                    }
                }
            }
        } else {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Analyze a saved video", style = MaterialTheme.typography.titleMedium)
                    Text("Choose a video showing one person from the side. The app samples up to 160 frames and analyzes them locally.")
                    Button(
                        onClick = { videoPicker.launch("video/*") },
                        enabled = !isAnalyzing,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isAnalyzing) "Analyzing…" else "Choose video")
                    }
                    if (isAnalyzing) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        analysis?.let { result ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Live feedback • ${result.exercise}", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (result.isUsable) "Pose detected • confidence ${(result.confidence * 100).toInt()}%"
                        else "Not enough pose data • confidence ${(result.confidence * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (result.isUsable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    Text(
                        "Detected repetitions: ${result.repetitionCount}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    result.feedback.forEach { item ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(result.disclaimer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        message?.let {
            Card(Modifier.fillMaxWidth()) {
                Text(it, modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
        }

        Text("Currently supported movement", style = MaterialTheme.typography.titleMedium)
        Text("Push-up, using a side view. The current analyzer checks a small set of visible alignment cues; live mode also estimates repetitions. It is not a universal exercise coach.", style = MaterialTheme.typography.bodySmall)
        Text("Privacy", style = MaterialTheme.typography.titleMedium)
        Text("Pose detection runs on-device. The selected video is read for analysis and is not uploaded or saved by this feature.")
        Text("Important", style = MaterialTheme.typography.titleMedium)
        Text("This is an experimental estimate, not medical advice or a guarantee of safe technique. Use a clear view, keep the phone stable, and stop if something hurts or feels wrong.")
    }
}
