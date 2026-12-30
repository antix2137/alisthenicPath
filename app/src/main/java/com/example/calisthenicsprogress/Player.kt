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

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Context
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import java.io.File
import kotlin.math.*

internal object Style {
    var theme by mutableStateOf("Violet")
    var black by mutableStateOf(false)
    var motion by mutableStateOf(true)
    var pl by mutableStateOf(false)
    fun load(c:Context){
        val prefs=c.prefs()
        pl=prefs.getString("lang","en")=="pl"
        motion=prefs.getBoolean("motion",true)
        theme=prefs.getString("theme","Violet")?:"Violet"
        black=prefs.getBoolean("black",false)
    }
    val tint get()=when(theme){
        "Ocean"->Color(0xff47ceed)
        "Rose"->Color(0xffff6da2)
        "Season"->when(LocalDate.now().monthValue){
            in 3..5 -> Color(0xff7ee8af)
            in 6..8 -> Color(0xffffb145)
            in 9..11 -> Color(0xffff7e4c)
            else -> Color(0xff9dc7ff)
        }
        else->Color(0xffab46ff)
    }
}

internal val ranks=listOf("F","E","D","C","B","A","S","X")
private val colors=listOf(0xff9d91b9,0xff85c9f8,0xff62e1b4,0xff7e98ff,0xffcc89ff,0xffff729a,0xfff6b451,0xffffed8c)
private val titles=listOf("Explorer","Challenger","Specialist","Vanguard","Elite","Champion","Legend","Ascendant")
@Composable
internal fun Emblem(index:Int,modifier:Modifier){
    val color=Color(colors[index])
    Box(modifier,contentAlignment=Alignment.Center){
        Canvas(Modifier.matchParentSize()){
            val radius=size.minDimension*.45f
            val n=5+index
            val outline=Path()
            for(i in 0..n){
                val rad=i*2*PI/n-PI/2
                val x=center.x+radius*cos(rad).toFloat()
                val y=center.y+radius*sin(rad).toFloat()
                if(i==0)outline.moveTo(x,y) else outline.lineTo(x,y)
            }
            outline.close()
            drawPath(outline,Brush.radialGradient(listOf(color.copy(alpha=.45f),Ink)))
            drawPath(outline,color,style=Stroke(1.6.dp.toPx()))
            if(index>=4)drawCircle(color.copy(alpha=.6f),radius*.78f,style=Stroke(1.dp.toPx()))
        }
        Label(ranks[index],color=color,size=17,heavy=true)
    }
}
@Composable
internal fun Identity(account:AccountProgressEntity?,exercises:List<Exercise>,progress:Map<String,UserProgress>,events:List<XpEventEntity>){
    val c=LocalContext.current
    val p=c.prefs()
    val scope=rememberCoroutineScope()
    val completed=progress.values.count{isDone(it)}
    val rank=ranks.indexOf(rankFor((100*ratio(completed,125)).toInt()))
    var editing by remember{mutableStateOf(false)}
    var name by remember(account?.displayName){mutableStateOf(account?.displayName?:"Athlete")}
    var title by remember(rank){mutableIntStateOf(p.getInt("title",0).coerceIn(0,rank))}
    var frame by remember(rank){mutableIntStateOf(p.getInt("frame",0).coerceIn(0,rank))}
    val file=File(c.filesDir,"avatar.webp")
    var version by remember{mutableLongStateOf(file.lastModified())}
    val avatar=produceState<ImageBitmap?>(null,version){
        value=withContext(Dispatchers.IO){if(file.exists())android.graphics.BitmapFactory.decodeFile(file.path)?.asImageBitmap() else null}
    }
    val pick=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()){uri->
        if(uri!=null)scope.launch{
            val ok=withContext(Dispatchers.IO){runCatching{
                val bounds=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true}
                c.contentResolver.openInputStream(uri)!!.use{android.graphics.BitmapFactory.decodeStream(it,null,bounds)}
                require(bounds.outWidth>0 && bounds.outHeight>0)
                bounds.inJustDecodeBounds=false
                bounds.inSampleSize=Integer.highestOneBit((maxOf(bounds.outWidth,bounds.outHeight)/320).coerceAtLeast(1))
                val bitmap=c.contentResolver.openInputStream(uri)!!.use{android.graphics.BitmapFactory.decodeStream(it,null,bounds)}!!
                file.outputStream().use{check(bitmap.compress(android.graphics.Bitmap.CompressFormat.WEBP,90,it))}
            }.isSuccess}
            if(ok)version++ else android.widget.Toast.makeText(c,"Image unavailable",0).show()
        }
    }
    Pane {
        Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(colors[rank]).copy(alpha=.19f),Color.Transparent)),RoundedCornerShape(18.dp))
            .padding(8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
            Box(Modifier.size(62.dp).clip(CircleShape).border(3.dp,Color(colors[frame]),CircleShape).clickable{pick.launch("image/*")},contentAlignment=Alignment.Center){
                avatar.value?.let{Image(it,"Avatar",Modifier.fillMaxSize(),contentScale=ContentScale.Crop)}
                    ?:Image(painterResource(R.drawable.full_planche),"Avatar",Modifier.fillMaxSize())
            }
            Column(Modifier.weight(1f).clickable{editing=!editing}){
                Label(account?.displayName?:"Athlete",size=18,heavy=true)
                Label(titles[title],color=Color(colors[rank]),size=13)
            }
            Emblem(rank,Modifier.size(52.dp))
        }
        val level=ProgressionRules.levelState(account?.totalXp?:0)
        Label("Level ${level.level}   ·   ${level.totalXp} XP",size=13,color=Lilac)
        Meter(level.progress)
        DashTitle(Icons.Outlined.Edit,"Edit profile","Rank ${ranks[rank]}"){editing=!editing}
        if(editing){
            OutlinedTextField(name,{name=it.take(24)},singleLine=true,label={Text(words("Name"))})
            Action("Save",Modifier.fillMaxWidth(),enabled=name.isNotBlank()){
                scope.launch{AppDatabase.get(c).progressDao().rename(name.trim());editing=false}
            }
            Label("Titles & frames",color=Lilac)
            ranks.forEachIndexed{i,letter->
                Row(verticalAlignment=Alignment.CenterVertically){
                    Emblem(i,Modifier.size(44.dp))
                    TextButton({title=i;p.edit().putInt("title",i).apply()},Modifier.weight(1f),enabled=i<=rank){
                        Text(if(i>rank)"Locked · $letter" else titles[i]+if(i==title)" ✓" else "")
                    }
                    TextButton({frame=i;p.edit().putInt("frame",i).apply()},enabled=i<=rank){Text(if(i==frame)"Frame ✓" else "Frame")}
                }
            }
            Label("Rank history",heavy=true)
            var previous="F"
            Label("F · ${day(account?.createdAtEpochMillis?:System.currentTimeMillis())}",color=Mist)
            events.filter{it.eventKey.startsWith("skill:") && it.eventKey.endsWith(":mastered")}.sortedBy{it.createdAtEpochMillis}.forEachIndexed{i,event->
                val letter=rankFor(((i+1)*100/125).coerceAtMost(100))
                if(previous!=letter)Label("$letter · ${day(event.createdAtEpochMillis)}",color=Lilac)
                previous=letter
            }
            exercises.groupBy{it.tree}.forEach{(tree,rows)->
                val n=rows.count{isDone(progress[it.id])}
                Row(verticalAlignment=Alignment.CenterVertically){
                    Emblem(ranks.indexOf(rankFor(100*n/rows.size)),Modifier.size(44.dp))
                    Label("$tree · Lv ${n+1}",Modifier.weight(1f).padding(start=8.dp))
                    Label("$n / ${rows.size}",color=Mist)
                }
            }
        }
    }
}

internal fun streak(active:Set<LocalDate>,rest:Set<LocalDate>,today:LocalDate):Int{
    var date=if(today in active)today else today.minusDays(1)
    var count=0
    while(date in active || date in rest){
        if(date in active)count++
        date=date.minusDays(1)
    }
    return count
}
@Composable
internal fun Mission(history:List<WorkoutSessionEntity>,open:()->Unit){
    val p=LocalContext.current.prefs()
    val today=LocalDate.now()
    val days=history.filter{it.completedFully||it.completedSkillIds.isNotBlank()}.map{day(it.completedAtEpochMillis)}.toSet()
    val rest=p.all.filter{it.key.startsWith("day_") && it.value=="Rest"}.mapNotNull{runCatching{LocalDate.parse(it.key.drop(4))}.getOrNull()}.toSet()
    val week=days.count{it in today.with(DayOfWeek.MONDAY)..today}
    Pane{
        DashTitle(Icons.Outlined.LocalFireDepartment,"Daily mission","⚡ ${streak(days,rest,today)}"){open()}
        Label(when(today){
            in rest -> "Recovery day · streak protected"
            in days -> "Mission complete ✓"
            else -> p.getString("day_$today",null)?.takeIf{it.isNotBlank()}?:"Save a session or schedule recovery"
        },heavy=true)
        Label("Weekly challenge · $week / 3",size=12,color=Mist)
        Meter(week/3f)
    }
}

@Composable
internal fun RewardBanner(xp:Int,level:Int,earned:Set<String>,available:Set<String>){
    var old by remember{mutableStateOf<List<Any>?>(null)}
    var message by remember{mutableStateOf("")}
    LaunchedEffect(xp,level,earned,available){
        val prev=old
        old=listOf(xp,level,earned,available)
        if(prev!=null){
            val lines=buildList{
                if(xp>prev[0] as Int)add("+${xp-(prev[0] as Int)} XP")
                if(level>prev[1] as Int)add("Level $level")
                if(earned.any{it !in (prev[2] as Set<*>)})add("Achievement unlocked")
                if(available.any{it !in (prev[3] as Set<*>)})add("Skill unlocked")
            }
            if(lines.isNotEmpty()) message=(listOf(message)+lines).filter{it.isNotBlank()}.distinct().joinToString("  ·  ")
        }
    }
    LaunchedEffect(message){if(message.isNotEmpty()){delay(3200);message=""}}
    androidx.compose.animation.AnimatedVisibility(message.isNotEmpty(),
        enter=if(Style.motion)androidx.compose.animation.scaleIn()+androidx.compose.animation.fadeIn() else androidx.compose.animation.EnterTransition.None,
        exit=if(Style.motion)androidx.compose.animation.fadeOut() else androidx.compose.animation.ExitTransition.None){
        Label(message,Modifier.fillMaxWidth().background(Neon,RoundedCornerShape(10.dp)).padding(10.dp),heavy=true,center=true)
    }
}
