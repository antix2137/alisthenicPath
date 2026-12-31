package com.example.calisthenicsprogress

import androidx.activity.compose.BackHandler
import com.example.calisthenicsprogress.data.*
import androidx.compose.foundation.border
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.res.painterResource
import java.time.LocalDate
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
import com.example.calisthenicsprogress.form.Checks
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
    private val session by viewModels<SessionState>()
    override fun onCreate(savedInstanceState: Bundle?) {
        Style.load(this)
        setTheme(R.style.Night)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle=SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), navigationBarStyle=SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        val database = AppDatabase.get(applicationContext)
        setContent {
            MaterialTheme(colorScheme = palette) {
                CalisthenicsApp(database.progressDao(),session)
            }
        }
    }
}

@Composable
private fun CalisthenicsApp(dao: ProgressDao,session:SessionState) {
    Welcome()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val progressionRepository = remember(dao) { ProgressionRepository(AppDatabase.get(context), dao) }
    val accountProgress by dao.observeAccountProgress().collectAsState(initial = null)
    val xpEvents by dao.observeXpEvents().collectAsState(initial = emptyList())
    val exerciseResults by dao.observeExerciseResults().collectAsState(initial = emptyList())
    val achievementUnlocks by dao.observeAchievementUnlocks().collectAsState(initial = emptyList())
    val workoutSessions by dao.observeWorkoutSessions().collectAsState(initial = emptyList())
    var selectedTab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("Home") }
    var selectedTree by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("Push") }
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

    val reviews by dao.reviews().collectAsState(initial=emptyList())
    val verified=remember(exerciseResults){ exerciseResults.filter{it.verified()}.map{it.exerciseId}.toSet() }
    fun submit(result:FormAnalysis,attempt:String,mode:String){
        scope.launch {
            val status=runCatching{progressionRepository.review(result,attempt,mode)}.getOrElse{"Save failed"}
            Toast.makeText(context,words(status),Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(session.until,session.paused){
        TrainingAlarm.rest(context,if(session.paused>0 || session.left()==0)0L else session.until)
    }
    LaunchedEffect(accountProgress,progress,workoutSessions){
        if(accountProgress!=null){
            context.prefs().edit().putString("widget","Lv ${accountProgress?.level} · ${accountProgress?.totalXp} XP · ${progress.count{isDone(it)}} / 125").apply()
            PathWidget.refresh(context)
        }
    }
    val formPrefs=remember{context.getSharedPreferences("ui_prefs",0)}
    var formId by androidx.compose.runtime.saveable.rememberSaveable {
        mutableStateOf(formPrefs.getString("form_id",null)?.takeIf{it in Checks.all}?:"push_004")
    }
    fun selectCheck(id:String){formId=id;formPrefs.edit().putString("form_id",id).apply()}
    var leaveTo by remember { mutableStateOf<String?>(null) }
    fun go(route:String) {
        if(selectedTab=="Workout" && session.generated!=null && route!="Workout") leaveTo=route
        else selectedTab=route
    }
    fun openTree(tree:String){selectedTree=tree;go("Skills")}
    BackHandler(selectedTab!="Home"){go("Home")}
    if(leaveTo!=null) AlertDialog(onDismissRequest={leaveTo=null},title={Text(words("Leave workout?"))},
        text={Text(words("Your current session will stay open. Return with Resume workout. The rest clock keeps running."))},
        confirmButton={TextButton({selectedTab=leaveTo!!;leaveTo=null}){Text(words("Leave"))}},
        dismissButton={TextButton({leaveTo=null}){Text(words("Stay"))}})
    Scaffold(containerColor=Ink,bottomBar={Dock(selectedTab,::go)}) { padding ->
        Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(if(Style.black)Ink else Color(0xff160b24),Ink,Ink)))
            .padding(padding).padding(horizontal=14.dp)) {
            Top(selectedTab,::go)
            if(accountProgress!=null && exercises.isNotEmpty()){
                val available=remember(exercises,progressById){SkillUnlockEngine.unlockedSkills(exercises.map{it.toSkillDefinition()},
                    progressById.mapValues{it.value.toSkillProgress()}).map{it.id}.toSet()}
                RewardBanner(accountProgress!!.totalXp,accountProgress!!.level,achievementUnlocks.map{it.achievementId}.toSet(),available)
            }
            androidx.compose.animation.Crossfade(targetState=selectedTab,animationSpec=androidx.compose.animation.core.tween(if(Style.motion)220 else 0),modifier=Modifier.weight(1f),label="Screen"){screen->
            when(screen){
                "Home" -> HomeScreen(exercises,progressById,accountProgress,workoutSessions,session.generated!=null,::openTree){go("Workout")}
                "Skills" -> SkillsScreen(exercises,progressById,selectedTree,{selectedTree=it},verified){selectCheck(it);go("AI Form")}
                "Workout" -> WorkoutScreen(exercises,progressById,dao,progressionRepository,session)
                "Progress" -> ProgressScreen(exercises,progressById,accountProgress,xpEvents,exerciseResults,workoutSessions,reviews)
                "AI Form" -> AIFormScreen(exercises,formId,::selectCheck,reviews,::submit)
                "Profile" -> ProfileScreen(exercises,progressById,accountProgress,achievementUnlocks,xpEvents,::openTree)
            }
            }
        }
    }
}

@Composable
private fun HomeScreen(exercises:List<Exercise>,progress:Map<String,UserProgress>,account:AccountProgressEntity?,
    history:List<WorkoutSessionEntity>,resume:Boolean,open:(String)->Unit,start:()->Unit){
    val today=LocalDate.now()
    val days=history.map{day(it.completedAtEpochMillis)}.filter{it in today.minusDays(6)..today}.distinct().size
    val done=exercises.count{isDone(progress[it.id])}
    val unlocked=remember(exercises,progress){SkillUnlockEngine.unlockedSkills(exercises.map{it.toSkillDefinition()},
        progress.mapValues{it.value.toSkillProgress()}).map{it.id}.toSet()}
    val next=exercises.firstOrNull{it.id in unlocked && !isDone(progress[it.id])}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom=18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        LevelHero(account)
        Action(if(resume)"Resume workout" else "Start workout",Modifier.fillMaxWidth(),Icons.Outlined.PlayArrow,click=start)
        Pane{
            DashTitle(Icons.Outlined.BarChart,"Weekly activity","$days / 7 days")
            Bars(activityBars(history,"Week",today))
            if(days==0) Label("Your first saved workout will appear here.",size=12,color=Mist)
        }
        Mission(history,start)
        Paths(exercises,progress,open)
        Pane{
            DashTitle(Icons.Outlined.Stars,"Completed skills","$done / ${exercises.size}   ·   ${Math.round(ratio(done,exercises.size)*100)}%")
            Meter(ratio(done,exercises.size))
        }
        if(next!=null) Pane{DashTitle(Icons.Outlined.Flag,"Next up",next.tree){open(next.tree)}
            Label(next.name,size=17,heavy=true)
            Label("Target  ·  ${next.targetValue} ${next.targetUnit}",size=12,color=Mist)}
        Label("Use controlled movement, take rest days and stop if something hurts.",size=12,color=Mist)
    }
}


@Composable
private fun SkillsScreen(
    exercises: List<Exercise>,
    progressById: Map<String, UserProgress>,
    selectedTree: String,
    onTreeSelected: (String) -> Unit,
    verified:Set<String>,
    checkSkill:(String)->Unit
) {
    var selectedDetail by remember { mutableStateOf<Exercise?>(null) }
    var searching by remember { mutableStateOf(false) }
    val definitions = remember(exercises) { exercises.map { it.toSkillDefinition() } }
    val progressModels = remember(progressById) { progressById.mapValues { it.value.toSkillProgress() } }
    val unlockedIds = remember(definitions, progressModels) {
        SkillUnlockEngine.unlockedSkills(definitions, progressModels).map { it.id }.toSet()
    }
    if(searching) SkillSearch(exercises,progressById,unlockedIds={ex->ex.id in unlockedIds},dismiss={searching=false}){ onTreeSelected(it.tree);selectedDetail=it;searching=false }
    val treeItems = remember(exercises, selectedTree) {
        exercises.filter { it.tree == selectedTree }.sortedBy { it.orderIndex }
    }
    val prefs=LocalContext.current.getSharedPreferences("ui_prefs",0)
    val goalKey="goal_$selectedTree"
    var goal by remember(goalKey){mutableStateOf(prefs.getString(goalKey,null))}
    var showMap by remember { mutableStateOf(prefs.getBoolean("map",true)) }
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
        Choices(skillTrees,{it==selectedTree}){tree->
            onTreeSelected(tree)
            if(!showMap)scope.launch{listState.scrollToItem(0)}
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Label("$masteredCount / ${treeItems.size} mastered",Modifier.weight(1f),12,Mist)
            IconButton({searching=true}){Icon(Icons.Outlined.Search,"Search skills")}
            TextButton(onClick = { showMap = !showMap }) {
                Text(words(if (showMap) "Show list" else "Show map"))
            }
        }
        if (showMap) {
            key(selectedTree) {
                SkillMap(treeItems, progressById, unlockedIds, Modifier.weight(1f),goal) { selectedDetail = it }
            }
            Row(Modifier.fillMaxWidth().padding(vertical=10.dp),horizontalArrangement=Arrangement.SpaceEvenly){
                Label("✓ Mastered",size=12,color=Mint)
                Label("○ Available",size=12,color=Lilac)
                Label("Locked",size=12,color=Mist)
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
                        Text(words("Tap a node or one of its prerequisite links to navigate the skill network."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            SkillPicture(exercise.id,Modifier.size(58.dp))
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
                            Text(words("REQUIRES"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            prerequisiteGroups.forEachIndexed { groupIndex, group ->
                                if (groupIndex > 0) {
                                    Text(words("OR"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    group.forEachIndexed { prereqIndex, id ->
                                        if (prereqIndex > 0) Text(words("+"), style = MaterialTheme.typography.labelSmall)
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
                            Text(words("UNLOCKS"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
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
                        Text(words(exercise.trainingNote.ifBlank { exercise.description }), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Label("${(ratio*100).toInt()}% · "+if(exercise.id in verified)"Verified by AI" else if(isMastered)"Legacy" else if(exercise.id in Checks.all)"AI Form" else "Practice only",color=Lilac)
                    }
                }
            }
        }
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
                    Box(Modifier.fillMaxWidth().height(144.dp).background(Brush.radialGradient(listOf(Color(0xff51198b),Color.Transparent))),contentAlignment=Alignment.Center){
                        SkillPicture(exercise.id,Modifier.fillMaxWidth().height(138.dp))
                    }
                    Label("${(ratio(saved?.bestValue?:0,exercise.targetValue)*100).toInt()}%  ·  "+when {
                        exercise.id in verified -> "Verified by AI"
                        isMastered -> "Legacy"
                        exercise.id !in Checks.all -> "Practice only · AI unavailable"
                        unlocked -> "Available"
                        else -> "Locked"
                    },color=if(isMastered)Mint else Lilac,heavy=true)
                    if(!unlocked) {
                        val missing=SkillUnlockEngine.unmetPrerequisiteGroups(exercise.toSkillDefinition(),progressModels)
                        Label("Missing · "+missing.joinToString(" OR "){ group->group.joinToString(" + "){id->exercises.find{it.id==id}?.name?:id}},color=Ember)
                    }
                    if(exercise.id in Checks.all)Action(if(unlocked)"Verify with AI" else "Practice only",Modifier.fillMaxWidth(),Icons.Outlined.CenterFocusStrong){
                        selectedDetail=null;checkSkill(exercise.id)
                    }
                    Action(if(goal==exercise.id)"Clear goal" else "Set as goal",Modifier.fillMaxWidth(),Icons.Outlined.Flag,primary=false){
                        goal=if(goal==exercise.id)null else exercise.id
                        prefs.edit().putString(goalKey,goal).apply()
                        showMap=true;selectedDetail=null
                    }
                    Text("${exercise.tree} • ${exercise.difficulty}")
                    Text((if(Style.pl)"Cel · " else "Target · ")+"${exercise.targetValue} ${exercise.targetUnit.replace('_',' ')}")
                    Text(words("Equipment")+" · "+exercise.equipment)
                    BodyDiagram(exercise)
                    Text(words(exercise.description.ifBlank { exercise.trainingNote }))
                    Text((if(Style.pl)"Wymaga · " else "Requires · ")+exercise.prerequisiteDisplay(exercises))
                    Text(
                        if (isMastered) "Status: MASTERED"
                        else "Best recorded: ${saved?.bestValue ?: 0} ${exercise.targetUnit}"
                    )
                    if (exercise.requiresBothSides) Text(words("Train both sides evenly."))
                    if(exercise.requiresTechniqueReview && exercise.trainingNote.isNotBlank() && exercise.description.isNotBlank() && exercise.trainingNote.trim()!=exercise.description.trim()) Text(exercise.trainingNote)
                }
            },
            confirmButton = { TextButton(onClick = { selectedDetail = null }) { Text(words("Close")) } }
        )
    }
}

internal class SessionState : androidx.lifecycle.ViewModel() {
    var generated by mutableStateOf<GeneratedWorkout?>(null)
    val completedSets=mutableStateMapOf<String,Int>()
    var index by mutableIntStateOf(0)
    var startedAt by mutableLongStateOf(0L)
    var until by mutableLongStateOf(0L)
    var paused by mutableIntStateOf(0)
    var duration by mutableIntStateOf(0)
    fun left(now:Long=android.os.SystemClock.elapsedRealtime())=
        if(paused>0) paused else ((until-now+999)/1000).coerceAtLeast(0).toInt()
    fun rest(value:Int, now:Long=android.os.SystemClock.elapsedRealtime()) {
        paused=0
        duration=value
        until=now+value*1000L
    }
    fun togglePause(now:Long=android.os.SystemClock.elapsedRealtime()) {
        if(paused>0){
            until=now+paused*1000L
            paused=0
        } else paused=left(now)
    }
    fun extendRest(now:Long=android.os.SystemClock.elapsedRealtime()){
        if(left(now)==0) return rest(30,now)
        duration+=30
        if(paused>0) paused+=30 else until+=30_000L
    }
    fun reset(){generated=null;completedSets.clear();index=0;rest(0)}
}

@Composable
private fun WorkoutScreen(exercises:List<Exercise>,progress:Map<String,UserProgress>,dao:ProgressDao,
    progressionRepository:ProgressionRepository,session:SessionState) {
    val context=LocalContext.current
    val prefs=remember{context.getSharedPreferences("ui_prefs",0)}
    val scope=rememberCoroutineScope()
    val selectedTrees=remember{ mutableStateListOf(*skillTrees.toTypedArray()) }
    var minutes by remember { mutableIntStateOf(prefs.getInt("duration",20)) }
    val generated=session.generated
    val completedSets=session.completedSets
    var generationError by remember {mutableStateOf<String?>(null)}
    var stop by remember {mutableStateOf(false)}
    var saving by remember {mutableStateOf(false)}
    val history by dao.observeWorkoutSessions().collectAsState(initial=emptyList())
    var seconds by remember {mutableIntStateOf(session.left())}
    LaunchedEffect(session.until,session.paused){
        do { seconds=session.left();if(seconds>0 && session.paused==0) delay(200) } while(seconds>0 && session.paused==0)
    }

    val unlocked=remember(exercises,progress){
        SkillUnlockEngine.unlockedSkills(exercises.map{it.toSkillDefinition()},progress.mapValues{it.value.toSkillProgress()}).map{it.id}.toSet()
    }
    var gear by remember(exercises){mutableStateOf(prefs.getStringSet("gear",null)?.toSet()?:exercises.filter{it.autoWorkoutEligible && !matchesGear(it,emptySet())}.map{it.equipment}.toSet())}
    var goal by remember{mutableStateOf("")}
    var rest by remember{mutableIntStateOf(prefs.getInt("rest",75))}
    var summary by remember{mutableStateOf<String?>(null)}
    var replace by remember{mutableStateOf(false)}
    var favorite by remember(generated){mutableStateOf(false)}
    fun start(plan:GeneratedWorkout){
        if(plan.exercises.any{block->!block.skillId.startsWith("custom-") &&
            (block.skillId !in unlocked || exercises.none{it.id==block.skillId && matchesGear(it,gear)})}){
            generationError="Check equipment and unlocked skills";return
        }
        session.reset()
        session.generated=plan
        session.startedAt=System.currentTimeMillis()
        generationError=null
    }
    summary?.let{result->
        AlertDialog(onDismissRequest={summary=null},icon={Icon(Icons.Outlined.EmojiEvents,null,Modifier.size(58.dp),tint=Lilac)},
            title={Text(words("Workout saved"))},text={Label(result,size=18,heavy=true,center=true)},
            confirmButton={TextButton({summary=null}){Text(words("Close"))}})
    }
    fun buildPlan() {
        val selectedCategories = selectedTrees.mapNotNull { tree ->
            runCatching { SkillCategory.valueOf(tree.uppercase()) }.getOrNull()
        }.toSet()
        val candidates=exercises.filter{matchesGear(it,gear)}
        val targetIds=targets(goal,exercises,unlocked)
        val definitions=candidates.filter{goal.isEmpty() || it.id in targetIds}.map{it.toSkillDefinition()}
        val difficulty=if(goal.isNotBlank() || history.take(3).count{it.completedFully}>=2 ||
            definitions.none{it.id in unlocked && it.category in selectedCategories && it.autoWorkoutEligible && it.difficulty==SkillDifficulty.BEGINNER})
            SkillDifficulty.INTERMEDIATE else SkillDifficulty.BEGINNER
        val progressModels = progress.mapValues { (_, value) -> value.toSkillProgress() }
        val unlockedIds = SkillUnlockEngine.unlockedSkills(definitions, progressModels).map { it.id }.toSet()
        val result = runCatching {
            WorkoutGenerator.generate(
                request = WorkoutRequest(
                    durationMinutes = minutes.coerceIn(10, 60),
                    focus = if(goal.isBlank())selectedCategories else SkillCategory.entries.toSet(),
                    unlockedSkillIds = unlockedIds,
                    preferredDifficulty = difficulty
                ),
                catalogue = definitions,
                progress = progress.mapValues { (id, value) ->
                    SkillProgress(skillId = id, bestResult = value.bestValue, unlocked = id in unlockedIds)
                },
                id = UUID.randomUUID().toString()
            )
        }
        session.reset()
        result.getOrNull()?.let{plan->start(plan.copy(exercises=plan.exercises.map{it.copy(restSeconds=rest)}))}
        generationError=result.exceptionOrNull()?.message
        session.startedAt=System.currentTimeMillis()
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom=20.dp),
        verticalArrangement=Arrangement.spacedBy(13.dp)) {
        if(generated==null) {
            Pane {
                Image(painterResource(R.drawable.pushup),null,Modifier.fillMaxWidth().height(132.dp))
                DashTitle(Icons.Outlined.FitnessCenter,"Choose your focus")
                Choices(skillTrees,{it in selectedTrees}){if(it in selectedTrees)selectedTrees.remove(it) else selectedTrees.add(it)}
                DashTitle(Icons.Outlined.Timer,"Available time","$minutes min")
                Choices(listOf(10,15,20,30,45,60).map{"$it"},{it==minutes.toString()}){minutes=it.toInt()}
            }
            Action("Build my workout",Modifier.fillMaxWidth(),Icons.Outlined.PlayArrow,enabled=selectedTrees.isNotEmpty(),click=::buildPlan)
            Planner(prefs,history,exercises,unlocked,gear,{gear=it;prefs.edit().putStringSet("gear",it).apply()},
                goal,{goal=it},rest,{rest=it;prefs.edit().putInt("rest",it).apply()},::start)
            generationError?.let{Label(it,color=Ember)}
            Label("Uses unlocked beginner and intermediate skills only.",size=13,color=Mist)
            if(history.isNotEmpty()) Pane{
                DashTitle(Icons.Outlined.History,"Recent sessions")
                history.take(3).forEach{Label("${it.title}  ·  ${it.plannedDurationMinutes} min planned  ·  ${if(it.completedFully)"Complete" else "Partial"}",size=13)}
            }
        } else {
            val workout=generated
            val list=workout.exercises
            val index=session.index.coerceIn(list.indices)
            val item=list[index]
            val done=completedSets[item.skillId]?:0
            val count=list.count{(completedSets[it.skillId]?:0)>=it.sets}
            val allSetsDone=count==list.size
            val scroll=rememberScrollState()
            LaunchedEffect(index){scroll.animateScrollTo((scroll.maxValue*ratio(index,list.lastIndex)).toInt())}
            Row(Modifier.fillMaxWidth().horizontalScroll(scroll)) {
                list.forEachIndexed{i,x->
                    val active=i==index
                    val complete=(completedSets[x.skillId]?:0)>=x.sets
                    Column(Modifier.width(90.dp).clickable{session.index=i}.padding(vertical=4.dp),horizontalAlignment=Alignment.CenterHorizontally){
                        Box(Modifier.fillMaxWidth().height(22.dp),contentAlignment=Alignment.Center){
                            HorizontalDivider(color=if(i<=index)Lilac else Edge)
                            Box(Modifier.size(16.dp).clip(CircleShape).background(if(complete)Mint else if(active)Violet else Ink)
                                .border(2.dp,if(active)Lilac else Mist,CircleShape))
                        }
                        Label(x.skillName,size=11,heavy=active,color=if(active)Color.White else Mist,center=true,lines=2)
                    }
                }
            }
            Pane {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    Box(Modifier.weight(1.35f).height(160.dp).background(Brush.radialGradient(listOf(Color(0xff441276),Color.Transparent))),contentAlignment=Alignment.Center){
                        if(item.skillId=="push_004") Image(painterResource(R.drawable.pushup),null,Modifier.fillMaxWidth())
                        else if(item.skillId.startsWith("custom-"))Icon(Icons.Outlined.FitnessCenter,null,Modifier.size(68.dp),tint=Lilac)
                        else SkillPicture(item.skillId,Modifier.fillMaxWidth().height(145.dp))
                    }
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){
                        Label(item.skillName,size=19,heavy=true)
                        Label(if(done==item.sets)"Complete" else "Set ${done+1} of ${item.sets}",size=13,color=Mist)
                        Label(if("sec" in item.workLabel)"Hold" else "Reps",size=13,color=Mist)
                        Label(item.workLabel.substringAfter("· ").substringBefore(" "),size=28,color=Lilac,heavy=true)
                    }
                }
                Label(item.workLabel,size=13,color=Mist)
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Halo(if(seconds==0)1f else ratio(seconds,session.duration),Modifier.weight(1f).aspectRatio(1f)){
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Label(if(session.paused>0)"Paused" else if(seconds>0)"Rest" else "Ready",size=13)
                        Label("%02d:%02d".format(seconds/60,seconds%60),size=23,heavy=true)
                        if(seconds>0) IconButton(onClick={
                            session.togglePause()
                        },modifier=Modifier.size(38.dp)){
                            Icon(if(session.paused>0)Icons.Outlined.PlayArrow else Icons.Outlined.Pause,if(session.paused>0)"Resume" else "Pause")
                        }
                    }
                }
                Column(Modifier.weight(1.3f),verticalArrangement=Arrangement.spacedBy(9.dp)){
                    Action("Complete set",Modifier.fillMaxWidth(),Icons.Outlined.Check,enabled=seconds==0 && done<item.sets && !saving){
                        if(session.left()==0 && (completedSets[item.skillId]?:0)<item.sets){
                            completedSets[item.skillId]=done+1
                            val next=list.indexOfFirst{(completedSets[it.skillId]?:0)<it.sets}
                            if(next>=0){
                                session.rest(item.restSeconds)
                                seconds=session.left()
                                if(done+1==item.sets) session.index=next
                            }
                        }
                    }
                    Action("Skip rest",Modifier.fillMaxWidth(),Icons.Outlined.SkipNext,primary=false,enabled=seconds>0){session.rest(0);seconds=0}
                    TextButton({session.extendRest();seconds=session.left()},Modifier.align(Alignment.CenterHorizontally),
                        enabled=!saving && !allSetsDone){Text(words("+30s"))}
                }
            }
            Pane {
                DashTitle(Icons.Outlined.Layers,"Workout progress","$count / ${list.size}")
                Meter(ratio(completedSets.values.sum(),list.sumOf{it.sets}))
                Label("Warm-up ${workout.warmUpMinutes} min   ·   Cool-down ${workout.coolDownMinutes} min",size=12,color=Mist)
            }
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Action(if(favorite)"Saved" else "Favorite",Modifier.weight(1f),Icons.Outlined.FavoriteBorder,primary=false,enabled=!favorite){
                    val all=routines(prefs)
                    val plan=Routine("${workout.title} #${all.size+1}",list.map{it.block()})
                    prefs.edit().putString("plans",kotlinx.serialization.json.Json.encodeToString(kotlinx.serialization.builtins.ListSerializer(Routine.serializer()),all+plan)).apply()
                    favorite=true
                }
                Action("Replace",Modifier.weight(1f),Icons.Outlined.SwapHoriz,primary=false,enabled=done==0 && seconds==0){replace=true}
            }
            if(replace) AlertDialog(onDismissRequest={replace=false},title={Text(words("Replace"))},text={
                val choices=exercises.filter{ex->ex.id in unlocked && matchesGear(ex,gear) && list.none{it.skillId==ex.id}}
                if(choices.isEmpty())Label("No alternative")
                else LazyColumn(Modifier.heightIn(max=300.dp)){
                    items(choices){ex->TextButton({
                        val updated=list.toMutableList()
                        updated[index]=ex.asBlock(rest)
                        session.generated=workout.copy(exercises=updated,plannedDurationMinutes=5+updated.sumOf{it.estimatedMinutes})
                        replace=false
                    }){Text(ex.name)}}
                }
            },confirmButton={TextButton({replace=false}){Text(words("Cancel"))}})
            val anySets=list.any{(completedSets[it.skillId]?:0)>0}
            fun save(){
                if(saving)return
                val record=workout.record(completedSets,session.startedAt,System.currentTimeMillis()) ?: return
                val sets=completedSets.values.sum()
                saving=true
                scope.launch {
                    try {
                        progressionRepository.saveSession(record)
                        val elapsed=(record.completedAtEpochMillis-record.startedAtEpochMillis)/1000
                        summary=(if(record.completedFully)"VICTORY  ·  +20 XP" else words("Partial"))+
                            "\n"+setCountLabel(sets,Style.pl)+"  ·  "+timeLabel(elapsed)
                        session.reset()
                    } catch(cancelled:kotlinx.coroutines.CancellationException){
                        throw cancelled
                    } catch(_:Exception){
                        Toast.makeText(context,words("Save failed. Your sets are still here."),Toast.LENGTH_LONG).show()
                    } finally {saving=false}
                }
            }
            Action(if(allSetsDone)"Finish workout" else "Save partial workout",Modifier.fillMaxWidth(),Icons.Outlined.Check,
                primary=allSetsDone,enabled=!saving && anySets){save()}
            if(!anySets)Label("Complete a set to save this workout.",size=12,color=Mist)
            Action("Stop",Modifier.fillMaxWidth(),Icons.Outlined.Stop,primary=false,danger=true,enabled=!saving){stop=true}
            if(stop) AlertDialog(onDismissRequest={stop=false},title={Text(words("Discard session?"))},
                text={Text(words("Unsaved sets will be lost. To keep this session, return and save it."))},
                confirmButton={TextButton({session.reset();stop=false}){Text(words("Discard"),color=Ember)}},
                dismissButton={TextButton({stop=false}){Text(words("Keep training"))}})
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
    workoutHistory: List<WorkoutSessionEntity>,reviews:List<Review>
) {
    val today=LocalDate.now()
    var selectedPeriod by remember{mutableStateOf("Week")}
    val start=when(selectedPeriod){
        "Week"->today.minusDays(6)
        "Month"->today.minusDays(29)
        "Year"->today.withDayOfMonth(1).minusMonths(11)
        else -> LocalDate.ofEpochDay(0)
    }
    fun inRange(time:Long)=day(time) in start..today
    val periodWorkouts=workoutHistory.filter{inRange(it.completedAtEpochMillis)}
    val periodResults=resultHistory.filter{inRange(it.recordedAtEpochMillis)}
    val periodXp=xpEvents.filter{inRange(it.createdAtEpochMillis)}.sumOf{it.amount}
    val bars=activityBars(periodWorkouts,selectedPeriod,today)
    val days=periodWorkouts.map{day(it.completedAtEpochMillis)}.distinct().size
    val personalRecords=resultHistory.filter{it.wasPersonalRecord}.groupBy{it.exerciseId}.values.map{rows->rows.maxBy{it.resultValue}}
    var records by remember{mutableStateOf(false)}
    var paths by remember{mutableStateOf(false)}
    val mastered=exercises.count{isDone(progress[it.id])}
    val pct=ratio(mastered,exercises.size)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom=18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Choices(listOf("Week","Month","Year","All"),{it==selectedPeriod}){selectedPeriod=it}
        Pane{
            Label("Training time",size=13,color=Mist)
            Label(timeLabel(bars.sumOf{it.seconds}),size=27,heavy=true)
            if(selectedPeriod=="Week"){
                val prev=workoutHistory.filter{day(it.completedAtEpochMillis) in today.minusDays(13)..today.minusDays(7)}
                    .sumOf{(it.completedAtEpochMillis-it.startedAtEpochMillis).coerceAtLeast(0)/1000}
                if(prev>0){
                    val delta=(100.0*bars.sumOf{it.seconds}/prev).toInt()-100
                    Label("${if(delta>0)"+" else ""}$delta% vs. previous 7 days",size=12,color=if(delta>0)Mint else Mist)
                }
            }
            Bars(bars)
            if(periodWorkouts.isEmpty())Label("No saved workouts for this period.",size=12,color=Mist)
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
            listOf(Triple(Icons.Outlined.CalendarToday,"$days","Active days"),Triple(Icons.Outlined.Bolt,"+$periodXp","XP earned"),
                Triple(Icons.Outlined.Layers,"${periodWorkouts.size}","Workouts")).forEach{(icon,n,title)->
                Pane(Modifier.weight(1f),pad=9){
                    Row(verticalAlignment=Alignment.CenterVertically){ Icon(icon,null,Modifier.size(20.dp),tint=Lilac); Label(n,Modifier.padding(start=5.dp),16,heavy=true) }
                    Label(title,size=12,color=Mist)
                }
            }
        }
        Pane {
            DashTitle(Icons.Outlined.Layers,"Path progress","${Math.round(pct*100)}%"){paths=!paths}
            Label("$mastered / ${exercises.size} skills mastered",size=12,color=Mist)
            Meter(pct)
            if(paths) skillTrees.forEach{tree->
                val items=exercises.filter{it.tree==tree}
                val n=items.count{isDone(progress[it.id])}
                val score=ratio(n,items.size)
                Label("$tree   ·   $n / ${items.size}   ·   Rank ${rankFor((score*100).toInt())}",size=13)
                Meter(score,5)
            }
        }
        Pane {
            DashTitle(Icons.Outlined.EmojiEvents,"Personal records","${personalRecords.size}"){records=!records}
            if(personalRecords.isEmpty())Label("Verify a skill to see your first record.",size=13,color=Mist)
            val art=sheet()
            personalRecords.take(if(records)personalRecords.size else 3).chunked(3).forEach{chunk->
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    chunk.forEach{record->
                        val unit=exercises.find{it.id==record.exerciseId}?.targetUnit.orEmpty().replace('_',' ')
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(Ink).padding(7.dp),
                            horizontalAlignment=Alignment.CenterHorizontally){
                            SkillPicture(record.exerciseId,Modifier.size(46.dp),art)
                            Label(record.exerciseName,size=12,color=Mist,center=true)
                            Label("${record.resultValue} $unit",size=13,heavy=true,center=true)
                        }
                    }
                }
            }
        }
        Pane{
            DashTitle(Icons.Outlined.ShowChart,"Result trend","${periodResults.size} results")
            if(periodResults.isNotEmpty()){
                MiniProgressChart(periodResults.take(12).asReversed().map{if(it.targetValue<=0)0f else (it.resultValue.toFloat()/it.targetValue).coerceIn(0f,1.25f)})
                Label("Recent results relative to each skill’s target",size=12,color=Mist)
            }else Label("No results in this period.",size=12,color=Mist)
        }
        Pane{
            DashTitle(Icons.Outlined.History,"Training history","${periodWorkouts.count{it.completedFully}} completed")
            periodWorkouts.take(10).forEach{
                Label("${day(it.completedAtEpochMillis)}  ·  ${it.title}",size=13,heavy=true)
                Label("${timeLabel((it.completedAtEpochMillis-it.startedAtEpochMillis).coerceAtLeast(0)/1000)}  ·  ${if(it.completedFully)"Completed" else "Partial"}",size=12,color=Mist)
            }
        }
        Insights(workoutHistory,xpEvents,reviews,resultHistory,start,today)
        Rewards(xpEvents.filter{inRange(it.createdAtEpochMillis)},accountProgress?.totalXp?:0)
    }
}

@Composable
private fun Rewards(events:List<XpEventEntity>,total:Int) {
    Pane {
        DashTitle(Icons.Outlined.Bolt,"Latest rewards","$total total XP")
        if(events.isEmpty())Label("No XP events yet.",size=13,color=Mist)
        events.take(6).forEach {event->
            Row{ Label(event.reason,Modifier.weight(1f),13);Label("+${event.amount} XP",size=13,color=Lilac) }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ProfileScreen(exercises:List<Exercise>,progress:Map<String,UserProgress>,accountProgress:AccountProgressEntity?,
    achievementUnlocks:List<AchievementUnlockEntity>,xpEvents:List<XpEventEntity>,open:(String)->Unit) {
    val context=LocalContext.current
    val prefs=remember{context.getSharedPreferences("ui_prefs",0)}
    val unlocked=achievementUnlocks.map{it.achievementId}.toSet()
    val awards=AchievementCatalog.all
    val icons=listOf(Icons.Outlined.Flag,Icons.Outlined.CalendarToday,Icons.Outlined.Layers,Icons.Outlined.Stars,Icons.Outlined.EmojiEvents,Icons.Outlined.Bolt)
    var expanded by remember{mutableStateOf(false)}
    var preferences by remember{mutableStateOf(false)}
    var appearance by remember{mutableStateOf(false)}
    var duration by remember{mutableIntStateOf(prefs.getInt("duration",20))}
    var cloudOpen by remember { mutableStateOf(false) }
    val scope=rememberCoroutineScope()
    val scroll=rememberScrollState()
    val cloudAnchor=remember{androidx.compose.foundation.relocation.BringIntoViewRequester()}
    LaunchedEffect(cloudOpen){if(cloudOpen)cloudAnchor.bringIntoView()}
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(bottom=20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Identity(accountProgress,exercises,progress,xpEvents)

        Pane{
            DashTitle(Icons.Outlined.WorkspacePremium,"Achievements","${awards.count{it.id in unlocked}} / ${awards.size} unlocked"){expanded=!expanded}
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                awards.forEachIndexed{i,a->
                    val active=a.id in unlocked
                    Column(Modifier.width(58.dp).clickable{expanded=!expanded},horizontalAlignment=Alignment.CenterHorizontally) {
                        val tone=if(active)Lilac else Color(0xff9a8da9)
                        Box(Modifier.size(48.dp).clip(Medal).background(if(active)Color(0xff51227a) else Ink).border(1.5.dp,tone,Medal),
                            contentAlignment=Alignment.Center){
                            Icon(if(active)icons[i%icons.size] else Icons.Outlined.Lock,if(active)"Unlocked" else "Locked",tint=tone)
                        }
                        Label(if(a.id=="all_paths" && !active)"???" else a.title,Modifier.padding(top=4.dp),10,color=if(active)Color.White else Mist,center=true)
                    }
                }
            }
            if(expanded)awards.forEach{a->
                HorizontalDivider(color=Edge)
                Row{Label(if(a.id=="all_paths" && a.id !in unlocked)"???" else a.title,Modifier.weight(1f),14,heavy=true);Label("${if(a.id in unlocked)"Unlocked" else "Locked"}  ·  +${a.rewardXp} XP",size=12,color=Lilac)}
                Label(if(a.id=="all_paths" && a.id !in unlocked)"Hidden achievement" else
                    (if(a.rewardXp>=100)"Epic" else if(a.rewardXp>=50)"Rare" else "Common")+" · "+a.description,size=12,color=if(a.rewardXp>=50)Lilac else Mist)
            }
        }
        Preferences()
        Box(Modifier.bringIntoViewRequester(cloudAnchor)){CloudPanel(cloudOpen){cloudOpen=!cloudOpen}}
        Pane {
            DashTitle(Icons.Outlined.Settings,"Settings")
            HorizontalDivider(color=Edge)
            DashTitle(Icons.Outlined.Notifications,"Notifications","Android"){
                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,context.packageName))
            }
            DashTitle(Icons.Outlined.FitnessCenter,"Training preferences"){preferences=!preferences}
            if(preferences){
                Label("Default workout duration in minutes",size=12,color=Mist)
                Choices(listOf("10","15","20","30","45","60"),{it==duration.toString()}){
                    duration=it.toInt();prefs.edit().putInt("duration",duration).apply()
                }
            }
            DashTitle(Icons.Outlined.Palette,"App appearance",Style.theme){appearance=!appearance}
            if(appearance){
                var map by remember{mutableStateOf(prefs.getBoolean("map",true))}
                Label("Default Skills view",size=12,color=Mist)
                Choices(listOf("Map","List"),{(it=="Map")==map}){map=it=="Map";prefs.edit().putBoolean("map",map).apply()}
            }
            DashTitle(Icons.Outlined.Storage,"Data & backup"){cloudOpen=true;scope.launch{cloudAnchor.bringIntoView()}}
        }
        Paths(exercises,progress,open)
        Rewards(xpEvents,accountProgress?.totalXp?:0)
        Label("CalisthenicsPath  ·  ${accountProgress?.displayName?:"Athlete"}",size=12,color=Mist)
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
internal fun rankFor(score: Int): String = when (score) {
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
private fun AIFormScreen(exercises:List<Exercise>,id:String,pick:(String)->Unit,reviews:List<Review>,submit:(FormAnalysis,String,String)->Unit) {
    var mode by remember { mutableStateOf("Live") }
    var voice by androidx.compose.runtime.saveable.rememberSaveable{mutableStateOf(false)}
    key(id,mode){
        FormSession(exercises,id,pick,mode,{mode=it},voice,{voice=it},reviews.filter{it.skill==id},submit)
    }
}

@Composable
private fun FormSession(exercises:List<Exercise>,id:String,pick:(String)->Unit,mode:String,setMode:(String)->Unit,
    voice:Boolean,setVoice:(Boolean)->Unit,reviews:List<Review>,submit:(FormAnalysis,String,String)->Unit){
    val check=Checks.all.getValue(id)
    val current=exercises.find{it.id==id}
    var picking by remember{mutableStateOf(false)}

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var useFrontCamera by remember { mutableStateOf(true) }
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var analysis by remember { mutableStateOf<FormAnalysis?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var isAnalyzing by remember { mutableStateOf(false) }

    var clip by remember{mutableStateOf<android.net.Uri?>(null)}
    var frames by remember{mutableStateOf<List<com.example.calisthenicsprogress.form.PoseFrame>>(emptyList())}
    var starting by remember{mutableIntStateOf(0)}
    var lastGood by remember{mutableStateOf<FormAnalysis?>(null)}
    var lostAt by remember{mutableLongStateOf(0L)}
    var attempt by remember{mutableStateOf("")}
    var running by remember { mutableStateOf(false) }
    fun finish(){
        running=false
        val last=lastGood
        if(last!=null && attempt.isNotBlank()){
            submit(last,attempt,mode)
            attempt=""
            analysis=last
        }
    }
    LaunchedEffect(running){
        if(!running)return@LaunchedEffect
        lastGood=null
        lostAt=0L
        attempt=UUID.randomUUID().toString()
        starting=3
        while(starting>0){delay(1000);starting--}
    }
    val latestFinish by rememberUpdatedState(newValue={finish()})
    DisposableEffect(Unit){
        onDispose { if(running && lastGood!=null)latestFinish() }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraGranted = granted
        if(granted)starting=3
        running=granted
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
                clip=null
                val points=mutableListOf<com.example.calisthenicsprogress.form.PoseFrame>()
                val result = runCatching { VideoPoseAnalyzer.analyze(context, uri,check,points) }
                result.getOrNull()?.takeIf{it.isUsable}?.let {
                    frames=points;clip=uri
                    submit(it,UUID.randomUUID().toString(),mode)
                }
                analysis = result.getOrNull()
                message = result.exceptionOrNull()?.localizedMessage
                    ?: if (analysis?.isUsable == true) "Video analysis finished on this device." else "The selected video did not contain enough usable pose information."
                isAnalyzing = false
            }
        }
    }

    if(picking)FormPicker(exercises,check,{picking=false}){
        if(it!=id){analysis=null;message=null;running=false;pick(it)}
        picking=false
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom=18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Choices(listOf("Live","Recorded"),{it==mode}){
            if(!isAnalyzing && mode!=it){finish();setMode(it);analysis=null;message=null;running=false}
        }
        val live=mode=="Live"
        val active=live && cameraGranted && running
        Pane(Modifier.clickable(enabled=!isAnalyzing){finish();picking=true},pad=10){
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                SkillPicture(id,Modifier.size(50.dp))
                Column(Modifier.weight(1f)){
                    Label(current?.name?:"Choose skill",size=17,heavy=true)
                    Label("${check.tree}  ·  ${check.view} view  ·  ${Checks.all.size} skills",size=12,color=Lilac)
                }
                Icon(Icons.Outlined.ExpandMore,"Choose skill",tint=Lilac)
            }
        }
        if(current!=null) {
            Label("Target · ${current.targetValue} ${current.targetUnit.replace('_',' ')}",size=13,color=Lilac)
            if(current.requiresBothSides)Label("Left ${analysis?.left?:0}   ·   Right ${analysis?.right?:0}   ·   Both sides required",size=13)
        }
        if(live)Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Label("Voice cues",Modifier.weight(1f),14,heavy=true)
            Label(if(Style.pl)"Polski" else "English  ",size=12,color=Mist)
            Switch(voice,setVoice)
        }
        key(id,useFrontCamera){ SpeechCoach(analysis,active && voice && !picking) }
        val switchCamera={useFrontCamera=!useFrontCamera;analysis=null;message=null;lastGood=null;lostAt=0L}
        Pane(pad=0){
            Box(Modifier.fillMaxWidth().background(Ink),contentAlignment=Alignment.Center) {
                if(active && starting>0) Label("$starting",Modifier.padding(36.dp),46,Lilac,true)
                else if(active) {
                    key(useFrontCamera,id) {
                        LivePoseCamera(check,useFrontCamera,
                            onAnalysis={ result->
                                analysis=result;message=null
                                if(result.isUsable){
                                    lastGood=result;lostAt=0L
                                    if(current!=null && result.measured(current)>=current.targetValue){
                                        finish()
                                        message=if(Style.pl)"Osiągnięto cel" else "Target reached"
                                    }
                                }else if(lastGood!=null){
                                    val now=android.os.SystemClock.elapsedRealtime()
                                    if(lostAt==0L)lostAt=now
                                    if(now-lostAt>=4000){finish();message="Tracking stopped · check framing"}
                                }
                            },onFailure={running=false;analysis=null;message=it})
                    }
                    val usable=analysis?.isUsable==true
                    Label(if(usable)"●  Pose detected" else "●  Finding pose",Modifier.align(Alignment.TopStart).padding(10.dp)
                        .background(Color(0xdd0a0b11),RoundedCornerShape(8.dp)).padding(8.dp),12,if(usable)Mint else Lilac,true)
                    IconButton(onClick=switchCamera,modifier=Modifier.align(Alignment.TopEnd).padding(8.dp).background(Color(0xcc100919),CircleShape)){
                        Icon(Icons.Outlined.Cameraswitch,"Flip camera")
                    }
                } else Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    Box(Modifier.fillMaxWidth().height(138.dp).background(Brush.radialGradient(listOf(Color(0xff45166a),Ink))),contentAlignment=Alignment.Center){
                        if(id=="push_004")Image(painterResource(R.drawable.pushup),null,Modifier.fillMaxWidth().height(130.dp))
                        else SkillPicture(id,Modifier.fillMaxWidth().height(132.dp))
                    }
                    Label(if(live)"${check.view} view · Keep your entire body in frame." else "${check.view} view · First 60 seconds analyzed on this device.",size=14,color=Mist)
                    Action(if(!live)if(isAnalyzing)"Analyzing…" else "Choose video" else if(cameraGranted)"Start camera" else "Allow camera",
                        Modifier.fillMaxWidth(),if(live)Icons.Outlined.Videocam else Icons.Outlined.VideoLibrary,enabled=!isAnalyzing){
                        if(!live)videoPicker.launch("video/*")
                        else{running=cameraGranted;starting=3;message=null;analysis=null;if(!cameraGranted)permissionLauncher.launch(Manifest.permission.CAMERA)}
                    }
                    if(isAnalyzing)LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal=14.dp).padding(bottom=12.dp),verticalAlignment=Alignment.CenterVertically){
                Label(analysis?.phase?.ifBlank{"Waiting"}?:"Ready",Modifier.weight(1f),15,heavy=true)
                Label(if(check.hold)"Best  " else "Reps  ",size=14,color=Mist)
                Label(analysis?.let{if(check.hold)"${it.holdMs/1000}s" else it.repetitionCount.toString()}?:"—",size=24,color=Lilac,heavy=true)
            }
        }
        if(active) Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Action("Switch camera",Modifier.weight(1.35f),Icons.Outlined.Cameraswitch,primary=false,click=switchCamera)
            Action("Stop",Modifier.weight(1f),Icons.Outlined.Stop,primary=false,danger=true){finish();message="Session ended"}
        }
        message?.let{Label(it,size=13,color=Mist)}
        clip?.let{ Replay(it,frames) }
        if(!active && reviews.isNotEmpty()) ReviewHistory(reviews)
        Pane(pad=11){
            DashTitle(Icons.Outlined.Visibility,"What is checked",if(check.hold)"Hold" else "Movement")
            Label(check.cue,size=13,color=Mist)
        }
        analysis?.let {result->
            Label("${if(result.isUsable)"Pose confidence" else "Limited visibility"}   ·   ${(result.confidence*100).toInt()}%",size=13,color=if(result.isUsable)Mint else Lilac)
            result.feedback.chunked(2).forEach {pair->
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    pair.forEach{item->
                        Pane(Modifier.weight(1f),pad=10){
                            val good=item.severity==FeedbackSeverity.GOOD
                            Icon(if(good)Icons.Outlined.CheckCircle else Icons.Outlined.Info,null,tint=if(good)Mint else Lilac)
                            Label(item.title,size=14,heavy=true)
                            Label(item.detail,size=12,color=Mist)
                        }
                    }
                }
            }
            Label(result.disclaimer,size=12,color=Mist)
        }
        Label("Estimates only  ·  Video stays on this device",Modifier.fillMaxWidth(),12,Mist,center=true)
    }
}
