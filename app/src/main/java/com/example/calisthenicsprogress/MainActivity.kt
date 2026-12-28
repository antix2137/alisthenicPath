package com.example.calisthenicsprogress

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.calisthenicsprogress.data.AppDatabase
import com.example.calisthenicsprogress.data.Exercise
import com.example.calisthenicsprogress.data.ProgressDao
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
import com.example.calisthenicsprogress.workouts.SkillProgress
import com.example.calisthenicsprogress.workouts.WorkoutGenerator
import com.example.calisthenicsprogress.workouts.WorkoutRequest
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
    var selectedTab by remember { mutableStateOf("Home") }
    var selectedTree by remember { mutableStateOf("Push") }
    val exercises by dao.observeExercises().collectAsState(initial = emptyList())
    val progress by dao.observeProgress().collectAsState(initial = emptyList())
    val progressById = remember(progress) { progress.associateBy { it.exerciseId } }

    LaunchedEffect(Unit) {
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
                    dao.saveProgress(
                        UserProgress(
                            exerciseId = newId,
                            bestValue = maxOf(old.bestValue, current?.bestValue ?: 0),
                            mastered = old.mastered || current?.mastered == true,
                            updatedAt = maxOf(old.updatedAt, current?.updatedAt ?: 0L)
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
    }

    fun markMastered(exercise: Exercise) {
        scope.launch {
            val old = dao.getProgress(exercise.id)
            dao.saveProgress(
                UserProgress(
                    exerciseId = exercise.id,
                    bestValue = maxOf(old?.bestValue ?: 0, exercise.targetValue),
                    mastered = true,
                    updatedAt = System.currentTimeMillis()
                )
            )
            Toast.makeText(context, "${exercise.name}: mastery confirmed", Toast.LENGTH_SHORT).show()
        }
    }

    fun saveResult(exercise: Exercise, value: Int) {
        if (value <= 0) return
        scope.launch {
            val old = dao.getProgress(exercise.id)
            val best = maxOf(old?.bestValue ?: 0, value)
            dao.saveProgress(
                UserProgress(
                    exerciseId = exercise.id,
                    bestValue = best,
                    mastered = old?.mastered == true || best >= exercise.targetValue
                )
            )
            if (best >= exercise.targetValue) markMastered(exercise)
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                val destinations = listOf(
                    Triple("Home", Icons.Filled.Home, "Home"),
                    Triple("Skills", Icons.Filled.FitnessCenter, "Skills"),
                    Triple("Workout", Icons.Filled.Timer, "Workout"),
                    Triple("Progress", Icons.Filled.Insights, "Progress"),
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
            Text(selectedTab, style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(14.dp))
            when (selectedTab) {
                "Home" -> HomeScreen(exercises, progressById, onOpenSkills = { selectedTab = "Skills" })
                "Skills" -> SkillsScreen(
                    exercises = exercises,
                    progressById = progressById,
                    selectedTree = selectedTree,
                    onTreeSelected = { selectedTree = it },
                    onMarkMastered = ::markMastered,
                    onSaveResult = ::saveResult
                )
                "Workout" -> WorkoutScreen(exercises, progressById, dao)
                "Progress" -> ProgressScreen(exercises, progressById)
                "Profile" -> ProfileScreen(exercises, progressById)
                else -> AIFormScreen()
            }
        }
    }
}

@Composable
private fun HomeScreen(
    exercises: List<Exercise>,
    progress: Map<String, UserProgress>,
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
    var selectedDetailExercise by remember { mutableStateOf<Exercise?>(null) }
    val definitions = remember(exercises) { exercises.map { it.toSkillDefinition() } }
    val progressModels = remember(progressById) { progressById.mapValues { it.value.toSkillProgress() } }
    val unlockedIds = remember(definitions, progressModels) { SkillUnlockEngine.unlockedSkills(definitions, progressModels).map { it.id }.toSet() }
    Column(Modifier.fillMaxSize()) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            skillTrees.forEach { tree ->
                FilterChip(
                    selected = selectedTree == tree,
                    onClick = { onTreeSelected(tree) },
                    label = { Text(tree) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        val treeItems = exercises.filter { it.tree == selectedTree }.sortedBy { it.orderIndex }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(treeItems, key = { it.id }) { exercise ->
                val saved = progressById[exercise.id]
                val unlocked = exercise.id in unlockedIds
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            modifier = Modifier.size(34.dp),
                            shape = CircleShape,
                            color = when {
                                saved?.mastered == true -> MaterialTheme.colorScheme.primary
                                unlocked -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("${exercise.orderIndex}", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Box(Modifier.padding(top = 4.dp).width(2.dp).height(92.dp).background(MaterialTheme.colorScheme.outlineVariant))
                    }
                    Card(onClick = { selectedDetailExercise = exercise }, modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${exercise.orderIndex}. ${exercise.name}", style = MaterialTheme.typography.titleMedium)
                                Text("${if (exercise.targetIsMasteryBenchmark) "Benchmark" else "Target"}: ${exercise.targetValue} ${exercise.targetUnit}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                when {
                                    saved?.mastered == true -> "MASTERED"
                                    unlocked -> "AVAILABLE"
                                    else -> "LOCKED PATH"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (saved?.mastered == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(exercise.trainingNote.ifBlank { exercise.description }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${exercise.difficulty} • ${exercise.equipment}${if (exercise.requiresBothSides) " • both sides" else ""}", style = MaterialTheme.typography.labelSmall)
                        Text("Requires: ${exercise.prerequisiteDisplay(exercises)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (exercise.requiresTechniqueReview) Text("Technique note: ${exercise.reviewLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                        if (saved != null) Text("Best: ${saved.bestValue} ${exercise.targetUnit}")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { selectedExercise = exercise }, enabled = unlocked, modifier = Modifier.weight(1f)) {
                                Text("Log result")
                            }
                            Button(onClick = { onMarkMastered(exercise) }, enabled = unlocked, modifier = Modifier.weight(1f)) {
                                Text(if (saved?.mastered == true) "Reconfirm" else "I can do this")
                            }
                        }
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
    selectedDetailExercise?.let { exercise ->
        SkillDetailDialog(
            exercise = exercise,
            progress = progressById[exercise.id],
            prerequisiteText = exercise.prerequisiteDisplay(exercises),
            onDismiss = { selectedDetailExercise = null },
            onLogResult = {
                selectedDetailExercise = null
                selectedExercise = exercise
            },
            onConfirmMastery = {
                onMarkMastered(exercise)
                selectedDetailExercise = null
            }
        )
    }
}

@Composable
private fun SkillDetailDialog(
    exercise: Exercise,
    progress: UserProgress?,
    prerequisiteText: String,
    onDismiss: () -> Unit,
    onLogResult: () -> Unit,
    onConfirmMastery: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(exercise.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${exercise.tree} • ${exercise.difficulty}")
                Text(exercise.description.ifBlank { exercise.trainingNote })
                Text("Target: ${exercise.targetValue} ${exercise.targetUnit}")
                Text("Equipment: ${exercise.equipment}")
                Text("Requires: $prerequisiteText")
                if (exercise.requiresBothSides) Text("Both sides required")
                if (exercise.requiresTechniqueReview) Text("Technique review: ${exercise.reviewLabel}")
                Text(if (progress?.mastered == true) "Status: MASTERED" else "Status: ${progress?.bestValue ?: 0} ${exercise.targetUnit} recorded")
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onLogResult) { Text("Log result") }
                Button(onClick = onConfirmMastery) { Text(if (progress?.mastered == true) "Reconfirm" else "I can do this") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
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
    dao: ProgressDao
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
                                completedSkillIds = completedIds.joinToString(",")
                            )
                        )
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
private fun ProgressScreen(exercises: List<Exercise>, progress: Map<String, UserProgress>) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val totalMastered = progress.values.count { it.mastered }
        Text("${totalMastered} skills mastered", style = MaterialTheme.typography.titleLarge)
        skillTrees.forEach { tree ->
            val treeItems = exercises.filter { it.tree == tree }
            val mastered = treeItems.count { progress[it.id]?.mastered == true }
            val score = if (treeItems.isEmpty()) 0 else mastered * 100 / treeItems.size
            val rank = rankFor(score)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tree, style = MaterialTheme.typography.titleMedium)
                        Text("Rank $rank", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    LinearProgressIndicator(progress = { score / 100f }, modifier = Modifier.fillMaxWidth())
                    Text("$score / 100 • $mastered of ${treeItems.size} skills")
                }
            }
        }
        Text("Ranks in this prototype are calculated from the share of sample skills mastered. Official app thresholds have not been independently verified.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Your records stay on this device in offline mode.", style = MaterialTheme.typography.bodySmall)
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
private fun ProfileScreen(exercises: List<Exercise>, progress: Map<String, UserProgress>) {
    val mastered = progress.values.count { it.mastered }
    val completion = if (exercises.isEmpty()) 0 else mastered * 100 / exercises.size
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Your profile", style = MaterialTheme.typography.titleLarge)
                Text("Calisthenics Path • Offline profile", style = MaterialTheme.typography.bodyMedium)
                Text("$mastered / ${exercises.size} skills mastered", style = MaterialTheme.typography.headlineSmall)
                LinearProgressIndicator(progress = { completion / 100f }, modifier = Modifier.fillMaxWidth())
                Text("$completion% overall completion", style = MaterialTheme.typography.bodySmall)
            }
        }
        Text("PATH OVERVIEW", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        skillTrees.forEach { tree ->
            val items = exercises.filter { it.tree == tree }
            val done = items.count { progress[it.id]?.mastered == true }
            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tree, style = MaterialTheme.typography.titleMedium)
                    Text("$done / ${items.size}")
                }
            }
        }
        Text("ACHIEVEMENTS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(if (mastered > 0) "First steps" else "Your journey starts here", style = MaterialTheme.typography.titleMedium)
                Text(if (mastered > 0) "You have recorded your first mastered skill." else "Master your first skill to unlock your first achievement.")
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Data & privacy", style = MaterialTheme.typography.titleMedium)
                Text("Your current progress is stored locally on this device. Cloud sync is not available in this build.")
            }
        }
        Text("More profile settings and achievements will be added in a future update.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AIFormScreen() {
    var mode by remember { mutableStateOf("Live") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("AI Form Checker", style = MaterialTheme.typography.titleLarge)
        Text("Choose how you want to review your movement.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = mode == "Live", onClick = { mode = "Live" }, label = { Text("Live") })
            FilterChip(selected = mode == "Video", onClick = { mode = "Video" }, label = { Text("Recorded video") })
        }
        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (mode == "Live") "Live camera analysis" else "Recorded video analysis", style = MaterialTheme.typography.titleMedium)
                Text(if (mode == "Live") "The planned live mode will show a camera preview and provide movement cues while you exercise." else "The planned video mode will let you choose a clip and review movement cues after recording.")
                Text("Camera and pose-model integration: next development step", color = MaterialTheme.colorScheme.primary)
            }
        }
        Text("Privacy", style = MaterialTheme.typography.titleMedium)
        Text("The design is on-device first: pose landmarks and feedback should be processed locally. A clip will not be uploaded by default.")
        Text("Important", style = MaterialTheme.typography.titleMedium)
        Text("Camera-based feedback is an estimate, not a medical assessment or a guarantee of safe technique. Use a clear view of the movement and stop if you feel pain or dizziness.")
    }
}
