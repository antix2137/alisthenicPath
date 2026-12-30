package com.example.calisthenicsprogress

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.example.calisthenicsprogress.data.*
import com.example.calisthenicsprogress.workouts.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val Ink get()=if(Style.black)Color.Black else Color(0xff08060e)
internal val Lilac get()=if(Style.theme=="Violet") Color(0xffda9bff) else lerp(Violet,Color.White,.34f)
internal val Violet get()= Style.tint
internal val Mist = Color(0xffc7bed8)
internal val Mint = Color(0xff66efae)
internal val Edge = Color(0xff514364)
internal val Ember = Color(0xffff8297)
internal val Neon get()= if(Style.theme!="Violet") Brush.linearGradient(listOf(lerp(Violet,Color.Black,.48f),lerp(Violet,Color.Black,.26f))) else Brush.linearGradient(listOf(Color(0xff8a30f2),Color(0xffbb39ff),Color(0xff750be0)))
private val Tile get()= if(Style.black)Brush.linearGradient(listOf(Color.Black,Color.Black)) else Brush.linearGradient(listOf(Color(0xff21182f),Color(0xff100c19),Color(0xff130f1f)))
internal val palette get()= darkColorScheme(
    background=Ink, surface=Color(0xff100c19), onBackground=Color.White, onSurface=Color.White,
    surfaceVariant=Color(0xff21192f), onSurfaceVariant=Mist, primary=Lilac,
    primaryContainer=Color(0xff54118d), onPrimaryContainer=Color.White, secondary=Lilac,
    tertiary=Mint, outline=Edge, error=Ember, surfaceContainerHighest=Color(0xff1a1428)
)

@Composable
internal fun Pane(modifier: Modifier=Modifier, pad:Int=13, body:@Composable ColumnScope.()->Unit) {
    val shape=RoundedCornerShape(14.dp)
    Column(modifier.fillMaxWidth().clip(shape).background(Tile).border(1.dp,Edge,shape).padding(pad.dp),
        verticalArrangement=Arrangement.spacedBy(9.dp),content=body)
}

@Composable
internal fun Label(value:String, modifier:Modifier=Modifier, size:Int=14, color:Color=Color.White,
                   heavy:Boolean=false, center:Boolean=false, lines:Int=Int.MAX_VALUE) {
    Text(words(value),modifier,color=color,fontSize=size.sp,lineHeight=(size+4).sp,
        fontWeight=if(heavy) FontWeight.Bold else FontWeight.Medium,
        textAlign=if(center) TextAlign.Center else TextAlign.Start, maxLines=lines,overflow=TextOverflow.Ellipsis)
}

@Composable
internal fun Action(label:String,modifier:Modifier=Modifier, icon:ImageVector?=null,primary:Boolean=true,
                    danger:Boolean=false, enabled:Boolean=true, click:()->Unit) {
    val shape=RoundedCornerShape(10.dp)
    val color=if(danger) Ember else Color.White
    Row(modifier.defaultMinSize(minHeight=48.dp).alpha(if(enabled)1f else .45f)
        .then(if(primary && enabled) Modifier.shadow(10.dp,shape,ambientColor=Violet,spotColor=Violet) else Modifier)
        .clip(shape).background(if(primary) Neon else Tile)
        .border(1.dp,if(danger) Ember else if(primary) Lilac else Edge,shape)
        .clickable(enabled=enabled,role=Role.Button,onClick=click).padding(horizontal=8.dp,vertical=8.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp,Alignment.CenterHorizontally)) {
        if(icon!=null) Icon(icon,null,Modifier.size(20.dp),tint=color)
        Label(label,Modifier.weight(1f,false),if(primary)16 else 14,color,true,true)
    }
}

@Composable
internal fun Choices(options:List<String>, active:(String)->Boolean, choose:(String)->Unit) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        options.forEach { name ->
            val selected=active(name)
            val shape=RoundedCornerShape(9.dp)
            Box(Modifier.weight(1f).heightIn(min=48.dp).clickable(role=Role.Tab){choose(name)}.padding(vertical=4.dp)
                .clip(shape).background(if(selected) Neon else Tile)
                .border(1.dp,if(selected)Lilac else Edge,shape).padding(vertical=9.dp,horizontal=2.dp),contentAlignment=Alignment.Center) {
                Label(name,size=13,color=if(selected)Color.White else Mist,heavy=selected,center=true)
            }
        }
    }
}

@Composable
internal fun Meter(fraction:Float, height:Int=8) {
    val animated by androidx.compose.animation.core.animateFloatAsState(fraction,label="Progress")
    Box(Modifier.fillMaxWidth().height(height.dp).clip(CircleShape).background(Color(0xff362c47))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(animated.coerceIn(0f,1f)).clip(CircleShape)
            .background(Brush.horizontalGradient(listOf(Color(0xff7921ec),Color(0xffca4aff),Color(0xffefaaff)))))
    }
}

@Composable
internal fun Halo(fraction:Float, modifier:Modifier, content:@Composable BoxScope.()->Unit) {
    Box(modifier.background(Brush.radialGradient(listOf(Color(0xff0a0712),Color(0x50582583),Color.Transparent))),
        contentAlignment=Alignment.Center) {
        Canvas(Modifier.matchParentSize().padding(6.dp)) {
            val width=size.minDimension*.082f
            val sweep=360f*fraction.coerceIn(0f,1f)
            drawArc(Color(0xff42256a),0f,360f,false,style=Stroke(width))
            drawArc(Violet.copy(alpha=.20f),-90f,sweep,false,style=Stroke(width*1.65f,cap=StrokeCap.Round))
            drawArc(Brush.sweepGradient(listOf(Lilac,Color(0xff7722fa),Violet,Color(0xffefaaff),Lilac)),
                -90f,sweep,false,style=Stroke(width,cap=StrokeCap.Round))
        }
        content()
    }
}

@Composable
internal fun DashTitle(icon:ImageVector,name:String,detail:String="",click:(()->Unit)?=null) {
    Row(Modifier.fillMaxWidth().then(if(click!=null) Modifier.clickable(onClick=click).heightIn(min=42.dp) else Modifier),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
        Icon(icon,null,Modifier.size(21.dp),tint=Lilac)
        Label(name,Modifier.weight(1f),16,heavy=true)
        if(detail.isNotEmpty()) Label(detail,size=12,color=Mist)
        if(click!=null) Icon(Icons.Outlined.ChevronRight,null,Modifier.size(17.dp),tint=Mist)
    }
}

internal val routes = listOf("Home","Skills","Progress","AI Form","Profile")
private val navIcons=listOf(Icons.Outlined.Home,Icons.Outlined.School,Icons.Outlined.BarChart,Icons.Outlined.CenterFocusStrong,Icons.Outlined.Person)
@Composable
internal fun Dock(selected:String,go:(String)->Unit) {
    Column(Modifier.background(Color(0xff0e0a16)).navigationBarsPadding()) {
        HorizontalDivider(color=Edge)
        Row(Modifier.fillMaxWidth()) {
            routes.forEachIndexed { index,route ->
                val on=selected==route || (selected=="Workout" && index==0)
                val tint=if(on) Lilac else Mist
                Column(Modifier.weight(1f).clickable(role=Role.Tab){go(route)}
                    .then(if(on) Modifier.background(Brush.radialGradient(listOf(Color(0x686b19af),Color.Transparent))) else Modifier)
                    .padding(vertical=9.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                    Icon(navIcons[index],null,Modifier.size(24.dp),tint=tint)
                    Label(if(index==2)"Stats" else route,size=11,color=tint,heavy=on,center=true)
                }
            }
        }
    }
}

@Composable
internal fun Top(route:String,go:(String)->Unit) {
    var info by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min=54.dp),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        if(route=="Workout") IconButton({go("Home")},Modifier.size(44.dp)) {Icon(Icons.Outlined.ArrowBack,"Back")}
        else Icon(when(route) {
            "Home" -> Icons.Outlined.Gesture
            "Skills" -> Icons.Outlined.FitnessCenter
            else -> navIcons[routes.indexOf(route)]
        },null, Modifier.size(27.dp),tint=Lilac)
        Label(when(route){"Home"->"CalisthenicsPath";"Progress"->"Stats";else->route},Modifier.weight(1f),22,heavy=true)
        if(route=="Home") IconButton({go("Progress")}) {Icon(Icons.Outlined.CalendarToday,"Activity",Modifier.size(21.dp))}
        if(route=="AI Form") IconButton({info=true}) {Icon(Icons.Outlined.Info,"Analysis and privacy")}
    }
    if(info) AlertDialog(onDismissRequest={info=false},title={Text(words("AI Form"))},
        text={Text(words("Choose a skill and follow its camera view. Only qualifying measurements on unlocked skills count. Estimates can be wrong. The camera cannot confirm equipment contact or muscle activation. Video stays on this device. Pose tracking can miss movement in low light or when joints are hidden. Feedback is an estimate. Stop if anything hurts."))},
        confirmButton={TextButton({info=false}){Text(words("Close"))}})
}

@Composable
internal fun LevelHero(account:AccountProgressEntity?,profile:Boolean=false) {
    val state=ProgressionRules.levelState(account?.totalXp?:0)
    val left=state.xpToNextLevel-state.xpIntoLevel
    Pane(pad=0) {
        Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xff571a85),Color(0xff210f36),Ink)))
            .padding(end=12.dp),verticalAlignment=Alignment.CenterVertically) {
            if(profile) Box(Modifier.padding(12.dp).size(62.dp).clip(CircleShape).background(Neon).border(2.dp,Lilac,CircleShape)) {
                Image(painterResource(R.drawable.hero),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            } else {
                Image(painterResource(R.drawable.hero),null,Modifier.weight(.88f).height(134.dp).align(Alignment.Bottom),
                    contentScale=ContentScale.Crop,alignment=Alignment.TopCenter)
                Halo(state.progress,Modifier.padding(horizontal=6.dp).widthIn(max=96.dp).weight(.82f).aspectRatio(1f)){
                    Column(horizontalAlignment=Alignment.CenterHorizontally){
                        Label("Level",size=11,color=Mist)
                        Label(state.level.toString(),size=25,heavy=true)
                    }
                }
            }
            Column(Modifier.weight(if(profile)1f else 1.22f).padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
                if(profile) Label("Level ${state.level}",size=20,heavy=true)
                Label("${state.totalXp} / ${state.totalXp+left} XP",size=13,heavy=true)
                Meter(state.progress,9)
                Label("Next: Level ${state.level+1}  ·  +$left XP",size=11,color=Mist)
            }
            if(profile) Halo(state.progress,Modifier.padding(start=8.dp).size(66.dp)){
                Label("${(state.progress*100).toInt()}%",size=13,heavy=true)
            }
        }
    }
}

internal fun isDone(p:UserProgress?)=p?.mastered==true || p?.masteryStage=="MASTERED"
internal fun ratio(n:Int,d:Int)=if(d<=0)0f else (n.toFloat()/d).coerceIn(0f,1f)
internal fun day(t:Long):LocalDate=Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalDate()
internal fun timeLabel(seconds:Long):String = when {
    seconds>=3600 -> "${seconds/3600} h ${seconds%3600/60} min"
    seconds>=60 -> "${seconds/60} min"
    else -> "$seconds s"
}
internal data class ActivityBar(val name:String,val seconds:Long)
internal fun activityBars(sessions:List<WorkoutSessionEntity>,period:String,today:LocalDate):List<ActivityBar>{
    val start=when(period){
        "Week"->today.minusDays(6)
        "Month"->today.minusDays(29)
        "Year"->today.withDayOfMonth(1).minusMonths(11)
        else -> sessions.minOfOrNull{day(it.completedAtEpochMillis)}?.withDayOfYear(1)?:today.withDayOfYear(1)
    }
    val step=if(period=="All")((today.year-start.year)/7+1).coerceAtLeast(1) else 1
    val slots=when(period){"Week"->7;"Month"->6;"Year"->12;else->((today.year-start.year)/step+1).coerceIn(1,7)}
    val points=List(slots+1){i->when(period){
        "Week"->start.plusDays(i.toLong())
        "Month"->start.plusDays(i*5L)
        "Year"->start.plusMonths(i.toLong())
        else ->start.plusYears(i.toLong()*step)
    }}
    val fmt=DateTimeFormatter.ofPattern(when(period){"Week"->"EEE";"Month"->"d MMM";"Year"->"MMMMM";else->"yyyy"},Locale.ENGLISH)
    val sums=LongArray(slots)
    for (s in sessions){
        val date=day(s.completedAtEpochMillis)
        val index=points.indexOfLast{!it.isAfter(date)}
        if(index in sums.indices && !date.isAfter(today))
            sums[index]+=(s.completedAtEpochMillis-s.startedAtEpochMillis).coerceAtLeast(0)/1000
    }
    return List(slots){ActivityBar(fmt.format(points[it]),sums[it])}
}

@Composable
internal fun Bars(bars:List<ActivityBar>) {
    val peak=bars.maxOfOrNull{it.seconds}?:0L
    val unit=if(peak in 1..119)1L else 60L
    val scale=if(peak==0L)15L else ((peak+4*unit-1)/(4*unit)).coerceAtLeast(1)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
        Column(Modifier.height(110.dp),verticalArrangement=Arrangement.SpaceBetween){
            for(i in 4 downTo 0) Label("${i*scale}${if(unit==1L)"s" else "m"}",size=10,color=Mist)
        }
        Box(Modifier.weight(1f)){
            Column(Modifier.fillMaxWidth().height(110.dp).padding(vertical=6.dp),verticalArrangement=Arrangement.SpaceBetween){
                repeat(5){HorizontalDivider(color=Edge.copy(alpha=.53f))}
            }
            Row(Modifier.fillMaxWidth().padding(top=6.dp)) {
                bars.forEach { entry ->
                    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                        Box(Modifier.height(98.dp).fillMaxWidth(),contentAlignment=Alignment.BottomCenter){
                            val pct=entry.seconds.toFloat()/(scale*4*unit)
                            if(entry.seconds>0)Box(Modifier.fillMaxWidth(.56f).fillMaxHeight(pct.coerceIn(.025f,1f))
                                .clip(RoundedCornerShape(topStart=4.dp,topEnd=4.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xffd26aff),Color(0xff8421ee),Color(0xff491089)))))
                        }
                        Label(entry.name,Modifier.padding(top=6.dp),10,Mist,center=true)
                    }
                }
            }
        }
    }
}

@Composable
internal fun Paths(exercises:List<Exercise>,progress:Map<String,UserProgress>,open:(String)->Unit){
    val sheet=sheet()
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp)){
        listOf("Push","Pull","Core","Legs").forEachIndexed{i,tree->
            val items=exercises.filter{it.tree==tree}
            val done=items.count{isDone(progress[it.id])}
            Pane(Modifier.weight(1f).clickable{open(tree)},pad=7){
                SkillPicture(listOf("push_004","pull_007","core_004","legs_001")[i],Modifier.size(62.dp).align(Alignment.CenterHorizontally),sheet)
                Label(tree,Modifier.fillMaxWidth(),14,heavy=true,center=true)
                Label("Lv ${done+1} · $done/${items.size}",Modifier.fillMaxWidth(),12,Mist,center=true)
                Meter(ratio(done,items.size),6)
            }
        }
    }
}

