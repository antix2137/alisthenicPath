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

import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.*

private data class Point(val x:Float,val y:Float,val z:Float){
    operator fun plus(b:Point)=Point(x+b.x,y+b.y,z+b.z)
    operator fun minus(b:Point)=Point(x-b.x,y-b.y,z-b.z)
    operator fun times(t:Float)=Point(x*t,y*t,z*t)
    fun yaw(a:Float)=Point(x*cos(a)+z*sin(a),y,z*cos(a)-x*sin(a))
}
private data class Limb(val start:Point,val end:Point,val r:Float,val group:String)
private fun muscles(ex:Exercise):Set<String> = when(ex.tree){
    "Push" -> when{
        "Pike" in ex.name || "Handstand" in ex.name -> setOf("Shoulders","Triceps","Core")
        "Planche" in ex.name -> setOf("Shoulders","Core","Chest")
        else -> setOf("Chest","Triceps","Shoulders")
    }
    "Pull" -> if("Lever" in ex.name)setOf("Back","Shoulders","Core") else setOf("Back","Biceps","Forearms")
    "Core" -> if("Hang" in ex.name || "Flag" in ex.name)setOf("Core","Forearms","Back") else setOf("Core","Hip flexors")
    else->when{
        "Calf" in ex.name -> setOf("Calves")
        "Bridge" in ex.name || "Nordic" in ex.name->setOf("Glutes","Hamstrings")
        else -> setOf("Quads","Glutes","Calves")
    }
}

/** Front and rear muscle volumes rendered in depth order with orthographic projection. */
private val body=buildList{
    fun bone(a:Point,b:Point,r:Float,g:String="") {add(Limb(a,b,r,g))}
    bone(Point(0f,-87f,0f),Point(0f,-73f,0f),10f)
    bone(Point(0f,-69f,0f),Point(0f,-56f,0f),6f)
    bone(Point(0f,-48f,0f),Point(0f,-16f,0f),13f)
    for(sign in listOf(-1f,1f)){
        fun p(x:Int,y:Int,z:Int=0)=Point(x*sign,y.toFloat(),z.toFloat())
        bone(p(13,-52),p(8,-5),8f)
        bone(p(6,-54,8),p(13,-50,8),8f,"Chest")
        bone(p(15,-54,-8),p(7,-29,-7),8f,"Back")
        for(i in 0..3)bone(p(5,-40+i*8,10),p(5,-39+i*8,10),4.3f,"Core")
        bone(p(8,-4,7),p(11,7,6),5f,"Hip flexors")
        bone(p(19,-55),p(22,-49),7.3f,"Shoulders")
        bone(p(23,-43,3),p(27,-29,3),5.4f,"Biceps")
        bone(p(23,-44,-4),p(27,-27,-4),5f,"Triceps")
        bone(p(28,-23),p(35,-2),4.7f,"Forearms")
        bone(p(36,2),p(37,9),3.7f)
        bone(p(9,-5,-6),p(9,4,-6),9f,"Glutes")
        bone(p(10,9,3),p(12,37,3),8.6f,"Quads")
        bone(p(10,8,-5),p(12,35,-5),7.1f,"Hamstrings")
        bone(p(12,39),p(12,81),4.6f)
        bone(p(13,49,-4),p(13,63,-4),6.3f,"Calves")
        bone(p(12,83,-1),p(13,84,11),5f)
    }
}

@Composable
internal fun BodyDiagram(ex:Exercise){
    var open by remember{mutableStateOf(false)}
    var yaw by remember { mutableFloatStateOf(if(ex.tree=="Pull")3.14f else 0f) }
    val groups=remember(ex){muscles(ex)}
    DashTitle(Icons.Outlined.AccessibilityNew,"Muscles · 3D"){open=!open}
    if(!open)return
    val lit=Violet
    Canvas(Modifier.fillMaxWidth().height(246.dp).background(Ink,RoundedCornerShape(14.dp)).pointerInput(Unit){
        detectDragGestures{change,d->change.consume();yaw+=d.x/size.width*6.28f}
    }){
        val scale=size.height/210f
        fun xy(v:Point)=center+Offset(v.x,v.y)*scale
        for(l in body.sortedBy{(it.start+it.end).yaw(yaw).z}){
            val a=l.start.yaw(yaw)
            val b=l.end.yaw(yaw)
            val tone=if(l.group in groups)lit else Color(0xff535266)
            val r=l.r*scale
            val radius=(xy(a)-xy(b)).getDistance()*.55f+r
            drawLine(Brush.radialGradient(listOf(lerp(tone,Color.White,.36f),tone,lerp(tone,Ink,.7f)),
                xy(a*.56f+b*.44f)-Offset(r*.28f,r*.18f),radius),xy(a),xy(b),2*r,StrokeCap.Round)
        }
    }
    Label(if(Style.pl)"Przeciągnij, by obrócić" else "Drag to rotate",color=Mist,size=12)
    Label(groups.joinToString(" · "),color=Lilac)
    val profile=Checks.all[ex.id]
    if(profile!=null && profile.move in setOf(Move.PRESS,Move.NEGATIVE,Move.SQUAT,Move.PULL,Move.LOWER,Move.PLANK,Move.HANG,Move.SIT)){
        Label(if(Style.pl)"Schemat ruchu grupy ćwiczeń" else "Movement family · schematic",size=12,color=Mist)
        MotionSketch(profile)
    }
}

// 2-link inverse kinematics keep the limb lengths constant and hands or feet planted.
private fun hinge(a:Offset,b:Offset,length:Float,side:Float):Offset{
    val d=b-a
    val dist=d.getDistance().coerceAtLeast(.001f)
    return (a+b)*.5f+Offset(-d.y,d.x)*(side*sqrt(max(0f,length*length-dist*dist*.25f))/dist)
}
@Composable
private fun MotionSketch(profile:Check){
    val animated=Style.motion && !profile.hold
    val phase=if(animated)rememberInfiniteTransition(label="movement")
        .animateFloat(0f,1f,infiniteRepeatable(tween(1440,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="cycle")
        else remember(profile){mutableFloatStateOf(if(profile.move==Move.SIT)1f else 0f)}
    Canvas(Modifier.fillMaxWidth().height(152.dp)){
        val v=phase.value
        val unit=min(size.width/200,size.height/150)
        fun at(p:Offset)=center+(p-Offset(100f,75f))*unit
        val accent=Lilac
        fun line(a:Offset,b:Offset,w:Float=6f,tone:Color=accent)=drawLine(tone,at(a),at(b),w*unit,StrokeCap.Round)
        val hip:Offset
        val shoulder:Offset
        val ankle:Offset
        val hand:Offset
        val knee:Offset
        val elbow:Offset
        when(profile.move){
            Move.PULL,Move.LOWER,Move.HANG->{
                hand=Offset(104f,12f)
                shoulder=Offset(98f,49f-24*v)
                hip=shoulder+Offset(0f,38f)
                ankle=hip+Offset(-8f,50f)
                knee=hinge(hip,ankle,26f,-1f)
                elbow=hinge(shoulder,hand,19f,-1f)
                line(Offset(60f,11f),Offset(140f,11f),3f,Mist)
            }
            Move.SQUAT,Move.SIT->{
                ankle=Offset(100f,133f)
                hip=Offset(98f-22*v,72f+31*v)
                shoulder=hip+Offset(2f+16*v,-40f+4*v)
                knee=hinge(hip,ankle,31f,-1f)
                hand=shoulder+Offset(35f,1f)
                elbow=hinge(shoulder,hand,18f,1f)
            }
            else->{
                val wall=profile.id=="push_001"
                val incline=profile.id=="push_002"
                ankle=if(wall)Offset(68f,130f) else Offset(40f,120f)
                val tilt=when{
                    wall->1.1f-.21f*v
                    incline->.78f-.22f*v
                    profile.id=="push_008"->-.04f-.17f*v
                    else->.39f-.24f*v
                }
                shoulder=ankle+Offset(cos(tilt),-sin(tilt))*104f
                hip=ankle+(shoulder-ankle)*.57f
                knee=ankle+(hip-ankle)*.48f
                hand=when{
                    wall->Offset(155f,44f)
                    incline->Offset(116f,86f)
                    profile.id=="push_008"->Offset(144f,164f)
                    else->Offset(140f,120f)
                }
                elbow=hinge(shoulder,hand,21f,1f)
            }
        }
        val lift=if(profile.id=="push_008")Offset(0f,36f) else Offset.Zero
        line(ankle-lift,knee-lift);line(knee-lift,hip-lift,9f)
        line(hip-lift,shoulder-lift,13f,Color(0xff9a52ea))
        line(shoulder-lift,elbow-lift);line(elbow-lift,hand-lift)
        drawCircle(Color.White,8*unit,at(shoulder-lift+(shoulder-hip)*.29f))
        listOf(elbow,knee,hand,ankle).forEach{drawCircle(Mint,3*unit,at(it-lift))}
    }
}
