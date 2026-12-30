package com.example.calisthenicsprogress

import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import com.example.calisthenicsprogress.data.*
import com.example.calisthenicsprogress.form.*
import com.example.calisthenicsprogress.workouts.*
import java.time.*
import kotlinx.coroutines.*

import android.content.SharedPreferences
import java.util.UUID
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

@Serializable
internal data class Block(val id:String,val name:String,val tree:String,val sets:Int,val label:String,val rest:Int,val minutes:Int){
    fun item()=WorkoutExercise(id,name,SkillCategory.valueOf(tree),sets,label,rest,minutes)
}
internal fun WorkoutExercise.block()=Block(skillId,skillName,category.name,sets,workLabel,restSeconds,estimatedMinutes)
@Serializable
internal data class Routine(val name:String,val items:List<Block>) {
    fun start()=GeneratedWorkout(UUID.randomUUID().toString(),name,5+items.sumOf{it.minutes},3,2,items.map{it.item()})
}
internal fun routines(prefs:SharedPreferences)=runCatching{
    Json.decodeFromString<List<Routine>>(prefs.getString("plans",null)?:"[]")
}.getOrDefault(emptyList())

internal fun matchesGear(ex:Exercise,gear:Set<String>)=ex.equipment in gear || ex.equipment=="None" ||
    ex.equipment.endsWith("optional") || ex.equipment.startsWith("Clear ")
internal fun targets(goal:String,items:List<Exercise>,available:Set<String>):Set<String>{
    val found=mutableSetOf<String>()
    val visited=mutableSetOf<String>()
    fun visit(id:String){
        if(!visited.add(id))return
        if(id in available)found+=id
        else items.find{it.id==id}?.prerequisiteGroups()?.flatten()?.forEach(::visit)
    }
    visit(goal)
    return found
}

@Composable
internal fun TrainingCalendar(prefs:SharedPreferences,history:List<WorkoutSessionEntity>,plans:List<Routine>,start:(GeneratedWorkout)->Unit){
    var focus by remember{mutableStateOf(LocalDate.now())}
    var key by remember(focus){mutableStateOf(prefs.getString("day_$focus","").orEmpty())}
    val month=YearMonth.from(focus)
    val days=history.groupBy{day(it.completedAtEpochMillis)}
    val first=month.atDay(1)
    val offset=first.dayOfWeek.value-1
    Row(verticalAlignment=Alignment.CenterVertically){
        IconButton({focus=focus.minusMonths(1)}){Icon(Icons.Outlined.ChevronLeft,"Previous month")}
        Label(month.toString(),Modifier.weight(1f),17,heavy=true,center=true)
        IconButton({focus=focus.plusMonths(1)}){Icon(Icons.Outlined.ChevronRight,"Next month")}
    }
    Row {DayOfWeek.values().forEach{ Label(it.getDisplayName(TextStyle.SHORT,Locale.getDefault()),Modifier.weight(1f),11,Mist,center=true) }}
    repeat((month.lengthOfMonth()+offset+6)/7){week->
        Row{
            repeat(7){i->
                val date=first.plusDays((week*7+i-offset).toLong())
                val status=if(date==focus)key else prefs.getString("day_$date","").orEmpty()
                Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp).clip(CircleShape)
                    .background(when{
                        date==focus -> Violet
                        date in days -> Color(0xff195245)
                        status=="Rest" -> Color(0xff284566)
                        status.isNotBlank() -> Color(0xff532682)
                        else -> Ink
                    }).clickable{focus=date},contentAlignment=Alignment.Center){
                    Label(date.dayOfMonth.toString(),size=12,color=if(date.month==month.month)Color.White else Mist.copy(alpha=.45f))
                }
            }
        }
    }
    Label("$focus  ·  ${key.ifBlank{"—"}}",heavy=true)
    days[focus]?.forEach{Label(it.title,color=Mint)}
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
        (listOf("Clear","Rest","Workout")+plans.map{it.name}).forEach{option->
            FilterChip(option==key,{key=if(option=="Clear")"" else option;prefs.edit().putString("day_$focus",key).apply()},{Label(option,size=13)})
        }
    }
    plans.find{it.name==key}?.let{plan->Action("Start plan",Modifier.fillMaxWidth()){start(plan.start())}}
}

@Composable
internal fun PlanEditor(options:List<WorkoutExercise>,rest:Int,commit:(Routine)->Unit,close:()->Unit){
    val chosen=remember{mutableStateListOf<Block>()}
    var title by remember{mutableStateOf("")}
    var own by remember{mutableStateOf("")}
    var reps by remember{mutableStateOf("5")}
    var sets by remember{mutableIntStateOf(2)}
    var unit by remember{mutableStateOf("Reps")}
    var group by remember{mutableStateOf("Push")}
    AlertDialog(onDismissRequest=close,title={Text(words("Create plan"))},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(7.dp)){
            OutlinedTextField(title,{title=it.take(30)},label={Text(words("Plan name"))},singleLine=true)
            Label("Sets",color=Mist)
            Choices(listOf("1","2","3","4"),{it=="$sets"}){sets=it.toInt()}
            Label("Selected · ${chosen.size} / 10",color=Lilac)
            chosen.toList().forEach{b->TextButton({chosen.remove(b)}){Text("−  ${b.name} × ${b.sets}")}}
            HorizontalDivider()
            Label("Custom exercise",heavy=true)
            OutlinedTextField(own,{own=it.take(35)},label={Text(words("Name"))},singleLine=true)
            Choices(listOf("Push","Pull","Core","Legs"),{it==group}){group=it}
            Choices(listOf("Reps","Seconds"),{it==unit}){unit=it}
            OutlinedTextField(reps,{reps=it.filter(Char::isDigit).take(3)},label={Text(unit)},singleLine=true)
            Action("Add exercise",Modifier.fillMaxWidth(),enabled=own.isNotBlank() && chosen.size<10 && (reps.toIntOrNull()?:0) in 1..120){
                chosen+=Block("custom-"+UUID.randomUUID(),own,group.uppercase(),sets,"$sets sets · $reps ${unit.lowercase()}",rest,sets*2)
                own=""
            }
            Label("Unlocked skills",heavy=true)
            options.forEach{item->
                TextButton({chosen+=item.block().copy(sets=sets,label=item.workLabel.replaceFirst("2 sets","$sets sets"),minutes=sets*2)},
                    enabled=chosen.size<10 && chosen.none{it.id==item.skillId}){Text("+  ${item.skillName}")}
            }
        }
    },confirmButton={TextButton({commit(Routine(title.trim(),chosen.toList()))},enabled=chosen.isNotEmpty() && title.isNotBlank()){Text(words("Save"))}},
      dismissButton={TextButton(close){Text(words("Cancel"))}})
}

@Composable
internal fun Planner(prefs:SharedPreferences,history:List<WorkoutSessionEntity>,all:List<Exercise>,available:Set<String>,
    gear:Set<String>,setGear:(Set<String>)->Unit,goal:String,choose:(String)->Unit,rest:Int,setRest:(Int)->Unit,start:(GeneratedWorkout)->Unit){
    var panel by remember{mutableStateOf("")}
    var plans by remember{mutableStateOf(routines(prefs))}
    var editing by remember{mutableStateOf(false)}
    fun save(list:List<Routine>){plans=list;prefs.edit().putString("plans",Json.encodeToString(list)).apply()}
    val options=all.filter{it.id in available && matchesGear(it,gear)}.map{it.asBlock(rest)}
    if(editing)PlanEditor(options,rest,{plan->
        val name=generateSequence(plan.name){it+" +"}.first{candidate->plans.none{it.name==candidate} && candidate !in listOf("Rest","Clear","Workout")}
        save(plans+plan.copy(name=name));editing=false
    }){editing=false}
    Pane{
        DashTitle(Icons.Outlined.Flag,"Target skill",all.find{it.id==goal}?.name?:"Auto"){panel=if(panel=="goal")"" else "goal"}
        if(panel=="goal"){
            var filter by remember{mutableStateOf("")}
            OutlinedTextField(filter,{filter=it},label={Text(words("Search skills"))})
            TextButton({choose("");panel=""}){Text(words("Auto"))}
            LazyColumn(Modifier.heightIn(max=200.dp)){
                items(all.filter{it.name.contains(filter,true)}){ex->TextButton({choose(ex.id);panel=""}){Text(ex.name)}}
            }
        }
        DashTitle(Icons.Outlined.FitnessCenter,"Equipment","${gear.size}"){panel=if(panel=="gear")"" else "gear"}
        if(panel=="gear"){
            all.filter{it.autoWorkoutEligible && !matchesGear(it,emptySet())}.map{it.equipment}.distinct().forEach{g->
                FilterChip(g in gear,{setGear(if(g in gear)gear-g else gear+g)},{Label(g,size=12)})
            }
        }
        DashTitle(Icons.Outlined.Timer,"Rest timer","${rest}s"){panel=if(panel=="timer")"" else "timer"}
        if(panel=="timer")Choices(listOf("30","45","60","75","90","120"),{it=="$rest"}){setRest(it.toInt())}
        DashTitle(Icons.Outlined.FavoriteBorder,"My plans","${plans.size}"){panel=if(panel=="plans")"" else "plans"}
        if(panel=="plans"){
            Action("Create plan",Modifier.fillMaxWidth(),Icons.Outlined.Add){editing=true}
            plans.forEach{plan->
                Row(verticalAlignment=Alignment.CenterVertically){
                    Label(plan.name,Modifier.weight(1f),heavy=true)
                    IconButton({start(plan.start())}){Icon(Icons.Outlined.PlayArrow,"Start plan")}
                    IconButton({save(plans-plan)}){Icon(Icons.Outlined.Delete,"Remove favorite")}
                }
                Label(plan.items.joinToString(" · "){it.name},size=12,color=Mist)
            }
        }
        DashTitle(Icons.Outlined.CalendarToday,"Calendar",prefs.getString("day_${LocalDate.now()}","").orEmpty()){panel=if(panel=="calendar")"" else "calendar"}
        if(panel=="calendar")TrainingCalendar(prefs,history,plans,start)
    }
}
internal fun Exercise.asBlock(rest:Int)=WorkoutExercise(id,name,SkillCategory.valueOf(tree.uppercase()),2,
    WorkoutGenerator.starterWorkLabel(targetUnit),rest,WorkoutGenerator.estimateExerciseMinutes(toSkillDefinition()))
