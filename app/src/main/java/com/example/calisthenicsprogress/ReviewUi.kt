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

import androidx.compose.ui.viewinterop.AndroidView
import android.widget.VideoView

@Composable
internal fun SkillSearch(items:List<Exercise>,progress:Map<String,UserProgress>,
    unlockedIds:(Exercise)->Boolean,dismiss:()->Unit,pick:(Exercise)->Unit){
    var query by remember{mutableStateOf("")}
    var state by remember{mutableStateOf("All")}
    var level by remember{mutableStateOf("All")}
    val available=remember(items,progress){items.filter(unlockedIds).map{it.id}.toSet()}
    val rows=items.filter{ex->
        val done=isDone(progress[ex.id])
        (ex.name.contains(query.trim(),true)||ex.tree.contains(query.trim(),true)) &&
        (level=="All"||ex.difficulty.equals(level,true)) &&
        when(state){
            "Available" -> !done && ex.id in available
            "Locked" -> !done && ex.id !in available
            "Mastered" -> done
            "AI" -> ex.id in Checks.all
            else -> true
        }
    }
    AlertDialog(onDismissRequest=dismiss,title={Text("Skills  ·  ${rows.size}")},text={
        Column {
            OutlinedTextField(query,{query=it},singleLine=true,label={Text(words("Search skills"))})
            listOf(listOf("All","Available","Locked","Mastered","AI"),listOf("All","Beginner","Intermediate","Advanced","Elite")).forEachIndexed{i,options->
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    options.forEach{v->FilterChip((if(i==0)state else level)==v,{if(i==0)state=v else level=v},{Label(v,size=12)})}
                }
            }
            LazyColumn(Modifier.heightIn(max=360.dp)){
                items(rows,key={it.id}){ex->
                    Row(Modifier.fillMaxWidth().clickable{pick(ex)}.padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
                        SkillPicture(ex.id,Modifier.size(44.dp))
                        Column(Modifier.weight(1f).padding(start=8.dp)){
                            Label(ex.name,heavy=true)
                            Label("${ex.tree} · ${ex.difficulty} · ${(ratio(progress[ex.id]?.bestValue?:0,ex.targetValue)*100).toInt()}%",size=11,color=Lilac)
                        }
                    }
                }
            }
        }
    },confirmButton={TextButton(dismiss){Text(words("Close"))}})
}

@Composable
internal fun ReviewHistory(rows:List<Review>){
    if(rows.isEmpty())return
    val current=rows.first()
    var expanded by remember{mutableStateOf(false)}
    Pane {
        DashTitle(Icons.Outlined.Timeline,"AI history","${rows.size}"){expanded=!expanded}
        Label("${current.valid} clean · ${current.rejected} rejected · ${current.held/1000}s",heavy=true)
        Label("Frames matching cues · ${current.score}%",color=Lilac)
        Meter(current.score/100f)
        rows.getOrNull(1)?.let{Label("Previous · ${it.score}%   Δ ${current.score-it.score} pp",size=12,color=Mist)}
        if(current.cue.isNotBlank())Label(current.cue,color=Ember)
        if(expanded){
            val common=rows.map{it.cue}.filter{it.isNotBlank()}.groupingBy{it}.eachCount().maxByOrNull{it.value}
            if(common!=null)Label("Most frequent · ${common.key} × ${common.value}")
            LazyColumn(Modifier.heightIn(max=260.dp)){
                items(rows,key={it.id}){r->Label("${day(r.time)} · ${r.mode} · ${r.score}% · ${r.valid} / ${r.rejected} · ${r.held/1000}s",size=12)}
            }
        }
    }
}

@Composable
internal fun Replay(uri:android.net.Uri,frames:List<PoseFrame>){
    val context=LocalContext.current
    val player=remember(uri){VideoView(context)}
    var aspect by remember{mutableFloatStateOf(1f)}
    var position by remember{mutableLongStateOf(0L)}
    var playing by remember{mutableStateOf(false)}
    DisposableEffect(player){
        player.setOnPreparedListener{mp->
            aspect=(mp.videoWidth.toFloat()/mp.videoHeight.coerceAtLeast(1)).coerceIn(.1f,10f)
            player.seekTo(1)
        }
        player.setOnCompletionListener{playing=false}
        player.setVideoURI(uri)
        onDispose{player.stopPlayback()}
    }
    LaunchedEffect(playing){
        if(playing)player.start() else player.pause()
        while(playing){
            position=player.currentPosition.toLong()
            if(position>60000L){playing=false;player.seekTo(0)}
            delay(45)
        }
    }
    Pane{
        Box(Modifier.fillMaxWidth().height(242.dp).background(Color.Black),contentAlignment=Alignment.Center){
            AndroidView({player},Modifier.aspectRatio(aspect))
            Canvas(Modifier.aspectRatio(aspect)){
                val frame=frames.minByOrNull{kotlin.math.abs(it.timestampMs-position)}?:return@Canvas
                if(kotlin.math.abs(frame.timestampMs-position)>220)return@Canvas
                for(start in 0..1){
                    (start..11 step 2).map{frame.points[Joint.entries[it]]}.zipWithNext().forEach{(a,b)->
                        if(a!=null && b!=null && minOf(a.confidence,b.confidence)>.6f)
                            drawLine(Color(0xffc087ff),Offset(a.x*size.width,a.y*size.height),Offset(b.x*size.width,b.y*size.height),3.dp.toPx())
                    }
                }
            }
        }
        Action(if(playing)"Pause" else "Replay with skeleton",Modifier.fillMaxWidth(),primary=false){playing=!playing}
    }
}
