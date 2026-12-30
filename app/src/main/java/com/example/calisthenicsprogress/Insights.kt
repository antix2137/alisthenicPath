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

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import androidx.core.content.FileProvider
import java.io.File

private fun shareCard(c:Context,headline:String,lines:List<String>){
    val file=File(c.cacheDir,"cards/results.png")
    file.parentFile?.mkdirs()
    val b=Bitmap.createBitmap(1080,1080,Bitmap.Config.ARGB_8888)
    val canvas=android.graphics.Canvas(b)
    val p=Paint(Paint.ANTI_ALIAS_FLAG)
    p.shader=android.graphics.RadialGradient(780f,260f,960f,0xff54118d.toInt(),0xff08060e.toInt(),android.graphics.Shader.TileMode.CLAMP)
    canvas.drawPaint(p)
    p.shader=null
    p.isFakeBoldText=true
    p.color=0xffd392ff.toInt()
    p.textSize=38f
    canvas.drawText("CALISTHENICS  /  PATH",72f,115f,p)
    p.color=android.graphics.Color.WHITE
    p.textSize=92f
    canvas.drawText(headline,72f,325f,p)
    lines.forEachIndexed{i,line->
        p.textSize=54f
        p.color=if(i==0)0xff67efb4.toInt() else android.graphics.Color.WHITE
        canvas.drawText(line,72f,490f+i*122,p)
    }
    file.outputStream().use{b.compress(Bitmap.CompressFormat.PNG,100,it)}
    b.recycle()
    val uri=FileProvider.getUriForFile(c,c.packageName+".cards",file)
    c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/png")
        .putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),"Share"))
}

@Composable
internal fun Insights(sessions:List<WorkoutSessionEntity>,events:List<XpEventEntity>,reviews:List<Review>,
    results:List<ExerciseResultEntity>,start:LocalDate,today:LocalDate){
    val context=LocalContext.current
    val weeks=remember(sessions){sessions.groupingBy{day(it.completedAtEpochMillis)}.eachCount()}
    val tracked=reviews.filter{day(it.time) in start..today}
    val current=YearMonth.from(today)
    var month by remember{mutableStateOf(current)}
    var skill by remember(results){mutableStateOf(results.firstOrNull()?.exerciseId)}
    var expanded by remember{mutableStateOf(false)}
    Pane {
        DashTitle(Icons.Outlined.GridView,"Activity","16 weeks")
        val end=today.with(DayOfWeek.SUNDAY)
        for(i in 0..6){
            Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                for(j in 0..15){
                    val date=end.minusDays((111-i-j*7).toLong())
                    val n=weeks[date]?:0
                    Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(3.dp)).background(when{
                        date>today-> Color.Transparent
                        n==0 -> Edge.copy(alpha=.46f)
                        else -> lerp(Violet,Mint,(n-1).coerceIn(0,3)/3f)
                    }))
                }
            }
        }
        Label("AI Form · ${tracked.size}",heavy=true)
        Label("${tracked.sumOf{it.valid}} clean · ${tracked.sumOf{it.rejected}} rejected · ${tracked.sumOf{it.held}/1000}s",color=Mint)
        val week=today.with(DayOfWeek.MONDAY)
        fun count(a:LocalDate,b:LocalDate)=sessions.count{day(it.completedAtEpochMillis) in a..b}
        Label("Week · ${count(week,today)} vs ${count(week.minusWeeks(1),today.minusWeeks(1))}",size=13)
        Row(verticalAlignment=Alignment.CenterVertically){
            IconButton({month=month.minusMonths(1)}){Icon(Icons.Outlined.ChevronLeft,"Previous month")}
            Label(month.toString(),Modifier.weight(1f),18,heavy=true,center=true)
            IconButton({month=month.plusMonths(1)},enabled=month<current){Icon(Icons.Outlined.ChevronRight,"Next month")}
        }
        val on=month.atDay(1)
        val prev=month.minusMonths(1)
        val n=count(on,month.atEndOfMonth())
        val xp=events.filter{YearMonth.from(day(it.createdAtEpochMillis))==month}.sumOf{it.amount}
        val monthReviews=reviews.filter{YearMonth.from(day(it.time))==month}
        val lines=listOf("+$xp XP","$n workouts","${monthReviews.sumOf{it.valid}} reps","${monthReviews.sumOf{it.held}/1000} s")
        Label("$n workouts vs ${count(prev.atDay(1),prev.atEndOfMonth())} · +$xp XP")
        Action("Share results",Modifier.fillMaxWidth(),Icons.Outlined.Share,primary=false){shareCard(context,month.toString(),lines)}
    }
    if(results.isNotEmpty())Pane{
        val entries=results.filter{it.exerciseId==skill}
        DashTitle(Icons.Outlined.ShowChart,"Exercise history","${entries.size}"){expanded=!expanded}
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            results.distinctBy{it.exerciseId}.forEach{r->
                FilterChip(skill==r.exerciseId,{skill=r.exerciseId},{Text(r.exerciseName)})
            }
        }
        val values=entries.take(30).asReversed().map{it.resultValue.toFloat()}
        val high=values.maxOrNull()?.coerceAtLeast(1f)?:1f
        val accent=Lilac
        Canvas(Modifier.fillMaxWidth().height(104.dp)){
            val step=size.width/values.size.coerceAtLeast(1)
            values.forEachIndexed{i,x->
                val pos=Offset((i+.5f)*step,size.height-5-(size.height-10)*x/high)
                drawLine(accent.copy(alpha=.24f),pos,Offset(pos.x,size.height),step*.45f)
                drawCircle(accent,3.dp.toPx(),pos)
            }
        }
        Label(values.joinToString(" · "){it.toInt().toString()},size=12,color=Mist)
        if(expanded)LazyColumn(Modifier.heightIn(max=300.dp)){
            items(entries,key={it.id}){r->Label("${day(r.recordedAtEpochMillis)} · ${r.resultValue} / ${r.targetValue}  "+if(r.wasPersonalRecord)"★ PR" else "",size=13)}
        }
        ReviewHistory(reviews.filter{it.skill==skill})
    }
}
