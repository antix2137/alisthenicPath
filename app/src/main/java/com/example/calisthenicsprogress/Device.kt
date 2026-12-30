package com.example.calisthenicsprogress

import android.app.*
import android.appwidget.*
import android.content.*
import android.widget.RemoteViews
import android.os.*
import android.content.pm.PackageManager
import android.media.*
import java.time.*
import androidx.core.content.ContextCompat

internal fun Context.prefs()=getSharedPreferences("ui_prefs",Context.MODE_PRIVATE)
private fun openApp(c:Context)=PendingIntent.getActivity(c,1,Intent(c,MainActivity::class.java)
    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

class PathWidget:AppWidgetProvider(){
    override fun onUpdate(c:Context,m:AppWidgetManager,ids:IntArray){refresh(c)}
    companion object{
        fun refresh(c:Context){
            val p=c.prefs()
            val v=RemoteViews(c.packageName,R.layout.widget)
            v.setTextViewText(R.id.stats,p.getString("widget","CalisthenicsPath"))
            v.setTextViewText(R.id.today,p.getString("day_${LocalDate.now()}",null)?.takeIf{it.isNotBlank()}?:"CalisthenicsPath")
            v.setOnClickPendingIntent(R.id.open,openApp(c))
            AppWidgetManager.getInstance(c).updateAppWidget(ComponentName(c,PathWidget::class.java),v)
        }
    }
}

class TrainingAlarm:BroadcastReceiver(){
    override fun onReceive(c:Context,intent:Intent){
        val prefs=c.prefs()
        if(intent.action==Intent.ACTION_BOOT_COMPLETED || intent.action==Intent.ACTION_TIME_CHANGED ||
            intent.action==Intent.ACTION_TIMEZONE_CHANGED){remind(c);return}
        val rest=intent.action=="rest"
        val pl=prefs.getString("lang","en")=="pl"
        if(rest){
            val until=prefs.getLong("restEnd",0L)
            if(until<=0 || SystemClock.elapsedRealtime() !in until..until+30000L)return
            prefs.edit().remove("restEnd").apply()
        }else{
            if(prefs.getInt("hour",-1)<0)return
            remind(c)
            if(prefs.getString("day_${LocalDate.now()}","")=="Rest")return
        }
        val sound=prefs.getBoolean("sound",true)
        val vibration=prefs.getBoolean("vibration",true)
        val title=if(rest){if(pl)"Koniec przerwy" else "Rest complete"} else if(pl)"Twój plan na dziś" else "Your training plan"
        val manager=c.getSystemService(NotificationManager::class.java)
        if(!manager.areNotificationsEnabled()|| (Build.VERSION.SDK_INT>=33 && ContextCompat.checkSelfPermission(c,
            android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)){
            if(rest){
                if(sound)RingtoneManager.getRingtone(c,RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))?.play()
                if(vibration)c.getSystemService(Vibrator::class.java).vibrate(VibrationEffect.createOneShot(260,100))
            }
            return
        }
        val channel="training-$sound-$vibration"
        manager.createNotificationChannel(NotificationChannel(channel,"Training",NotificationManager.IMPORTANCE_DEFAULT).apply {
            enableVibration(vibration)
            if(!sound)setSound(null,null)
        })
        manager.notify(if(rest)10 else 11,Notification.Builder(c,channel).setSmallIcon(R.drawable.ic_signal)
            .setContentTitle(title).setContentText("CalisthenicsPath").setAutoCancel(true).setContentIntent(openApp(c)).build())
    }
    companion object{
        private fun alarm(c:Context,action:String)=PendingIntent.getBroadcast(c,0,Intent(c,TrainingAlarm::class.java)
            .setAction(action),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        fun rest(c:Context,until:Long){
            val mgr=c.getSystemService(AlarmManager::class.java)
            val call=alarm(c,"rest")
            mgr.cancel(call)
            c.prefs().edit().putLong("restEnd",until).apply()
            if(until>0)mgr.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP,until,call)
        }
        fun remind(c:Context){
            val mgr=c.getSystemService(AlarmManager::class.java)
            val call=alarm(c,"training")
            mgr.cancel(call)
            val hour=c.prefs().getInt("hour",-1)
            if(hour !in 0..23)return
            val now=ZonedDateTime.now()
            val at=now.withHour(hour).withMinute(0).withSecond(0).withNano(0)
            mgr.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,(if(at>now)at else at.plusDays(1)).toInstant().toEpochMilli(),call)
        }
    }
}
