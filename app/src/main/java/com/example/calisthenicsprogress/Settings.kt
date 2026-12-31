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
import androidx.room.withTransaction
import android.content.Context
import java.net.HttpURLConnection
import java.net.URL
import java.io.ByteArrayOutputStream

private fun readSave(c:Context,uri:android.net.Uri):CloudSave {
    val data=ByteArrayOutputStream()
    c.contentResolver.openInputStream(uri)!!.use{stream->
        val buffer=ByteArray(8192)
        while(true){
            val n=stream.read(buffer)
            if(n<0)break
            require(n>0 && data.size()+n<=900000)
            data.write(buffer,0,n)
        }
    }
    val raw=CloudSave.unpack(data.toByteArray())
    val catalogue=SkillCatalogueLoader.load(c).associateBy{it.id}
    require(raw.skills.all{row->
        val ex=catalogue[row.exerciseId]?:return@all false
        row.bestValue in 0..100000 && (row.mastered==(row.masteryStage=="MASTERED")) &&
            (!row.mastered || row.bestValue>=ex.targetValue)
    })
    require(raw.sessions.all{it.id.length<=100 && it.title.length<=150 && it.completedAtEpochMillis>=it.startedAtEpochMillis && it.plannedDurationMinutes in 1..1440})
    require(raw.results.all{it.exerciseId in catalogue && it.resultValue in 1..100000 && it.targetValue==catalogue[it.exerciseId]?.targetValue})
    require(raw.events.all{it.amount in 1..100 && it.eventKey.length<=150 && it.reason.length<=220})
    require(raw.badges.all{badge->AchievementCatalog.all.any{it.id==badge.achievementId}})
    // Files are portable and under the owner's control. Treat imported results as legacy
    // unless the local database already has the original signed-in history.
    val cleaned=raw.copy(results=raw.results.map{r->if(r.id.startsWith("ai06-"))r.copy(id="import-"+r.id) else r})
    return cleaned.merge(cleaned)
}

@Composable
internal fun Backup(){
    val c=LocalContext.current
    val db=AppDatabase.get(c)
    val scope=rememberCoroutineScope()
    var status by remember{mutableStateOf("")}
    var candidate by remember{mutableStateOf<CloudSave?>(null)}
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")){uri->
        if(uri!=null)scope.launch{
            status=withContext(Dispatchers.IO){runCatching{
                val bytes=db.withTransaction{db.progressDao().snapshot()}.pack()
                c.contentResolver.openOutputStream(uri,"wt")!!.use{it.write(bytes)}
                "Backup saved"
            }.getOrElse{"Export failed"}}
        }
    }
    val restore=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)scope.launch{
            candidate=withContext(Dispatchers.IO){runCatching{readSave(c,uri)}.getOrNull()}
            status=if(candidate==null)"Invalid backup" else ""
        }
    }
    Pane {
        Label("Training backup",heavy=true)
        Label("Skills, history, XP and achievements. Keep the file private. Imported records count as legacy.",size=12,color=Mist)
        Row(horizontalArrangement=Arrangement.spacedBy(7.dp)){
            Action("Export",Modifier.weight(1f),primary=false){export.launch("Path-${LocalDate.now()}.cp")}
            Action("Import",Modifier.weight(1f),primary=false){restore.launch(arrayOf("*/*"))}
        }
        if(status.isNotBlank())Label(status)
    }
    candidate?.let{data->
        AlertDialog(onDismissRequest={candidate=null},title={Text("Merge backup?")},
            text={Text("${data.skills.size} skills · ${data.sessions.size} workouts · ${data.totalXp()} XP. Only use your own file. Changes will sync if connected.")},
            confirmButton={TextButton({candidate=null;scope.launch{
                status=runCatching{db.restore(data);CloudAccount.get(c).queue();"Merged"}.getOrElse{"Import failed"}
            }}){Text("Merge")}},dismissButton={TextButton({candidate=null}){Text("Cancel")}})
    }
}
@Composable
internal fun Preferences(){
    val c=LocalContext.current
    val p=c.prefs()
    var expanded by remember{mutableStateOf(false)}
    var notes by remember{mutableStateOf(false)}
    var status by remember{mutableStateOf("")}
    val scope=rememberCoroutineScope()
    var hour by remember{mutableIntStateOf(p.getInt("hour",-1))}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->
        if(!granted)status="Notifications disabled in Android"
    }
    Pane {
        DashTitle(Icons.Outlined.Tune,"Personalization"){expanded=!expanded}
        if(expanded){
            Choices(listOf("English","Polski"),{Style.pl==(it=="Polski")}){
                Style.pl=it=="Polski";p.edit().putString("lang",if(Style.pl)"pl" else "en").apply()
            }
            Choices(listOf("Violet","Ocean","Rose","Season"),{it==Style.theme}){
                Style.theme=it;p.edit().putString("theme",it).apply()
            }
            for((key,name) in listOf("black" to "AMOLED","motion" to "Animations","sound" to "Sound","vibration" to "Vibration")){
                var checked by remember(key){mutableStateOf(p.getBoolean(key,key!="black"))}
                Row(verticalAlignment=Alignment.CenterVertically){
                    Label(name,Modifier.weight(1f))
                    Switch(checked,{value->
                        checked=value;p.edit().putBoolean(key,value).apply()
                        if(key=="black")Style.black=value
                        if(key=="motion")Style.motion=value
                    })
                }
            }
            Label("Daily reminder",heavy=true)
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)){
                (-1..23).forEach{i-> FilterChip(hour==i,{
                    hour=i;p.edit().putInt("hour",i).apply()
                    if(i>=0 && android.os.Build.VERSION.SDK_INT>=33)permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    TrainingAlarm.remind(c)
                },{Label(if(i<0)"Off" else "%02d:00".format(i))})}
            }
        }
        DashTitle(Icons.Outlined.NewReleases,"Changelog","0.6.2"){notes=!notes}
        if(notes)Label(if(Style.pl)"0.6.2 · Zapis po pierwszej serii, poprawiona pauza i czas na każdą stronę.\n\n0.6.1 · Płynniejsze przesuwanie i powiększanie mapy umiejętności.\n\n0.6.0 · Weryfikacja 50 ćwiczeń, historia AI, misje, własne plany, kalendarz i kopie zapasowe. Zachowujemy postępy z 0.4." else "0.6.2 · Save from the first set, keep rest paused when extending it, and show hold times per side.\n\n0.6.1 · Faster panning and zooming on the skill map.\n\n0.6.0 · 50 AI checks, form history, missions, workout plans, calendar and backups. Progress from 0.4 is retained.")
        DashTitle(Icons.Outlined.SystemUpdate,"Check for updates"){
            status="…"
            scope.launch{
                status=withContext(Dispatchers.IO){
                    runCatching{
                        val u=URL("https://api.github.com/repos/antix2137/alisthenicPath/releases/latest").openConnection() as HttpURLConnection
                        u.connectTimeout=6000;u.readTimeout=6000
                        try{
                            if(u.responseCode==404)"No published release" else {
                                val tag=org.json.JSONObject(u.inputStream.bufferedReader().use{it.readText()}).getString("tag_name")
                                val match=Regex("""^v?(\d+)\.(\d+)(?:\.(\d+))?""").find(tag)?:error("tag")
                                val code=match.groupValues.drop(1).map{it.toIntOrNull()?:0}
                                if(code[0]>0 || code[1]>6 || (code[1]==6 && code[2]>2))"Update · $tag" else "Up to date"
                            }
                        }finally{u.disconnect()}
                    }.getOrElse{"Could not check for updates"}
                }
            }
        }
        if(status.isNotBlank())Label(status,color=Lilac)
        if(status.startsWith("Update"))TextButton({c.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(
            "https://github.com/antix2137/alisthenicPath/releases/latest")))}){Text("GitHub")}
    }
    Backup()
}

@Composable
internal fun Welcome(){
    val p=LocalContext.current.prefs()
    var open by remember{mutableStateOf(!p.getBoolean("introduced",false))}
    fun done(){p.edit().putBoolean("introduced",true).apply();open=false}
    if(open)AlertDialog(onDismissRequest=::done,title={Text("CalisthenicsPath")},text={
        Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)){
            Image(androidx.compose.ui.res.painterResource(R.drawable.full_planche),null,Modifier.fillMaxWidth().height(135.dp))
            Choices(listOf("English","Polski"),{Style.pl==(it=="Polski")}){
                Style.pl=it=="Polski";p.edit().putString("lang",if(Style.pl)"pl" else "en").apply()
            }
            Label(if(Style.pl)"1   Wybierz cel na mapie umiejętności.\n\n2   Trenuj we własnym tempie. Zaplanuj odpoczynek w kalendarzu.\n\n3   Użyj AI na żywo lub wybierz film. Licznik jest szacunkowy. Przerwij, jeśli czujesz ból." else
                "1   Choose a goal on the skill map.\n\n2   Train at your pace. Plan recovery in the calendar.\n\n3   Verify live or pick a video. AI estimates may be wrong. Stop if anything hurts.")
        }
    },confirmButton={TextButton(::done){Text(if(Style.pl)"Zaczynamy" else "Get started")}})
}
