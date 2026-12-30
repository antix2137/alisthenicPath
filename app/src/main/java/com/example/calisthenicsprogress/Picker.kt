package com.example.calisthenicsprogress

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.calisthenicsprogress.data.Exercise
import com.example.calisthenicsprogress.form.*
import java.util.Locale

@Composable
internal fun FormPicker(exercises:List<Exercise>,selected:Check,onClose:()->Unit,pick:(String)->Unit){
    var tree by remember{mutableStateOf(selected.tree)}
    var query by remember{mutableStateOf("")}
    val choices=Checks.all
    val art=sheet()
    Dialog(onDismissRequest=onClose,properties=DialogProperties(usePlatformDefaultWidth=false)){
        Surface(Modifier.fillMaxWidth(.95f).fillMaxHeight(.88f).widthIn(max=540.dp),
            color=Ink,shape=RoundedCornerShape(22.dp),border=BorderStroke(1.dp,Edge)){
            Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
                Row(verticalAlignment=Alignment.CenterVertically){
                    Label("Choose skill",Modifier.weight(1f),21,heavy=true)
                    Label("${choices.size} skills",size=13,color=Lilac)
                    IconButton(onClose){Icon(Icons.Outlined.Close,"Close")}
                }
                OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,
                    placeholder={Text(words("Search all skills"))},leadingIcon={Icon(Icons.Outlined.Search,null)})
                Choices(listOf("Push","Pull","Core","Legs"),{query.isBlank() && it==tree}){tree=it;query=""}
                val options=exercises.filter{it.id in choices && (if(query.isBlank())it.tree==tree else it.name.contains(query.trim(),true))}
                if(options.isEmpty())Label("No matches. Try a different exercise.",color=Mist)
                key(tree,query){
                    LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(7.dp)){
                        items(options,key={it.id}){ex->
                            val info=choices.getValue(ex.id)
                            val active=ex.id==selected.id
                            Surface(onClick={pick(ex.id)},shape=RoundedCornerShape(13.dp),
                                border=BorderStroke(1.dp,if(active)Lilac else Edge),
                                color=if(active)Color(0xff35144f) else Color(0xff161020)){
                                Row(Modifier.fillMaxWidth().padding(8.dp),verticalAlignment=Alignment.CenterVertically,
                                    horizontalArrangement=Arrangement.spacedBy(10.dp)){
                                    SkillPicture(ex.id,Modifier.size(58.dp),art)
                                    Column(Modifier.weight(1f)){
                                        Label(ex.name,size=15,heavy=true)
                                        Label("${info.view} view   ·   ${if(info.hold)"Hold" else "Reps"}",size=12,color=Mist)
                                    }
                                    Icon(if(active)Icons.Outlined.CheckCircle else Icons.Outlined.ChevronRight,null,tint=Lilac)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SpeechCoach(result:FormAnalysis?,enabled:Boolean){
    if(!enabled)return
    val context=LocalContext.current.applicationContext
    var voice by remember{mutableStateOf<TextToSpeech?>(null)}
    var status by remember{mutableStateOf<Int?>(null)}
    DisposableEffect(context){
        val tts=TextToSpeech(context){status=it}
        voice=tts
        onDispose{tts.stop();tts.shutdown()}
    }
    var ready by remember{mutableStateOf(false)}
    LaunchedEffect(status,Style.pl){
        ready=status==TextToSpeech.SUCCESS && (voice?.setLanguage(if(Style.pl)Locale.forLanguageTag("pl-PL") else Locale.US)?:-1)>=0
    }
    if(status!=null && !ready)Label(if(Style.pl)"Brak polskiego głosu w telefonie." else "English speech unavailable on this device.",size=12,color=Ember)
    val tip=result?.feedback?.firstOrNull{it.severity!=FeedbackSeverity.GOOD}?.detail
    val count=result?.repetitionCount?:0
    val interval=(result?.holdMs?:0)/5000
    var last by remember{mutableLongStateOf(-9000L)}
    LaunchedEffect(ready,tip,count,interval){
        if(!ready)return@LaunchedEffect
        val say=when{
            tip!=null->{
                kotlinx.coroutines.delay(1200)
                val now=android.os.SystemClock.elapsedRealtime()
                if(now-last<8000)return@LaunchedEffect
                last=now;words(tip)
            }
            count>0->count.toString()
            interval>0->if(Style.pl)"${interval*5} sekund" else "${interval*5} seconds"
            else->return@LaunchedEffect
        }
        voice?.speak(say,TextToSpeech.QUEUE_FLUSH,null,"form")
    }
}
