package com.example.calisthenicsprogress.form

import kotlin.math.*

/** User-selected exercises. Camera cues are projected motion estimates, not move identification. */
internal enum class Move {
    PRESS, PIKE, NEGATIVE, TAP, HANG, SCAPULA, ROW, LOWER, PULL, L_HANG,
    PLANK, DEAD_BUG, HOLLOW, BIRD, LEG_RAISE, CRUNCH, CLIMBER, V_TUCK, KNEE_UP, LEG_UP, TUCK,
    SQUAT, LUNGE, BRIDGE, CALF, SIT, STEP, JUMP, SINGLE
}

internal data class Check(val id:String,val move:Move,val cue:String,val front:Boolean=false){
    val hold get()=move in setOf(Move.HANG,Move.L_HANG,Move.PLANK,Move.HOLLOW,Move.V_TUCK,Move.TUCK,Move.SIT)
    val view get()=if(front || id=="core_002")"Front" else "Side"
    val tree get()=id.substringBefore('_').replaceFirstChar{it.uppercase()}
}
internal object Checks {
    val all=buildList<Check> {
        fun addTo(group:String,n:Int,m:Move,c:String,front:Boolean=false){
            add(Check(group+"_"+n.toString().padStart(3,'0'),m,c,front))
        }
        fun push(n:Int,c:String,m:Move=Move.PRESS,f:Boolean=false)=addTo("push",n,m,c,f)
        push(1,"Wall angle, elbow bend and trunk line")
        push(2,"Inclined torso and arm extension")
        push(3,"Shoulder to knee alignment and elbow bend")
        push(4,"Body line and elbow range")
        push(5,"Wide wrist spacing and elbow motion",f=true)
        push(6,"Narrow wrist spacing and elbow motion",f=true)
        push(7,"Wrist proximity and elbow bend • finger contact is not visible",f=true)
        push(8,"Raised feet relative to shoulders and elbow range")
        push(9,"Hip fold and elbow range",Move.PIKE)
        push(10,"Wrist approach to opposite shoulder and return • taps counted",Move.TAP,true)
        push(11,"Lowering time and elbow bend • descents counted",Move.NEGATIVE)
        fun pull(n:Int,c:String,m:Move=Move.PULL,f:Boolean=true)=addTo("pull",n,m,c,f)
        pull(1,"Overhead reach and straight elbows • activation cannot be verified",Move.HANG)
        pull(2,"Overhead wrist position and elbow extension",Move.HANG)
        pull(3,"Shoulder travel relative to wrists with extended arms",Move.SCAPULA)
        pull(4,"Trunk alignment and elbow motion",Move.ROW,false)
        pull(5,"Time from bent to extended arms • descents counted",Move.LOWER)
        pull(6,"Elbow range and shoulder height • grip direction is not measured")
        pull(7,"Overhead reach and elbow range")
        pull(8,"Close wrist spacing and elbow range")
        pull(9,"Wide wrist spacing and elbow range")
        pull(10,"Shoulder height and elbow range • grip direction is not measured")
        pull(11,"Leg extension and hip fold while hanging",Move.L_HANG,false)
        pull(12,"Elbow range relative to the overhead grip • total across sides",Move.PULL,false)
        fun core(n:Int,m:Move,c:String)=addTo("core",n,m,c)
        core(1,Move.PLANK,"Shoulder, hip and ankle alignment")
        core(2,Move.PLANK,"Line of the supporting side • face the camera")
        core(3,Move.DEAD_BUG,"Bent knee to extended leg and opposite arm reach")
        core(4,Move.HOLLOW,"Raised straight legs and trunk angle")
        core(5,Move.PLANK,"Hip alignment and supporting arm extension")
        core(6,Move.BIRD,"Opposite arm and leg extension from kneeling")
        core(7,Move.LEG_RAISE,"Hip flexion and knee extension")
        core(8,Move.CRUNCH,"Bent knees approaching the torso and returning")
        core(9,Move.CLIMBER,"Alternating knee drive with supported arms")
        core(10,Move.V_TUCK,"Knee tuck and elevated torso")
        core(11,Move.KNEE_UP,"Knee height and overhead reach")
        core(12,Move.LEG_UP,"Hip flexion with extended legs while hanging")
        core(14,Move.TUCK,"Bent knees and straight supporting arms")
        fun legs(n:Int,m:Move,c:String)=addTo("legs",n,m,c)
        legs(1,Move.SQUAT,"Knee bend and torso angle")
        legs(2,Move.LUNGE,"Split stance and knee travel • step direction is not measured")
        legs(3,Move.LUNGE,"Step separation and knee bend • total across legs")
        legs(4,Move.BRIDGE,"Hip lift and shoulder to knee line")
        legs(5,Move.CALF,"Heel elevation relative to the toes • show feet clearly")
        legs(6,Move.SIT,"Knee angle and upright torso • wall contact is not measured")
        legs(7,Move.LUNGE,"Staggered stance and knee range")
        legs(8,Move.LUNGE,"Rear foot elevation and knee bend")
        legs(9,Move.STEP,"Bent to straight support leg • show the entire step")
        legs(10,Move.BRIDGE,"Hip extension with one raised leg")
        legs(11,Move.JUMP,"Squat and extension cycles • flight is not measured")
        legs(12,Move.SINGLE,"Single-leg bend with rear foot raised")
        legs(13,Move.SINGLE,"Supporting knee and forward leg reach")
        legs(19,Move.CALF,"Heel elevation on the lower foot • film the supporting side")
    }.associateBy{it.id}
}

private fun PosePoint.dist(b:PosePoint)=hypot(x-b.x,y-b.y)
private fun angle(a:PosePoint,b:PosePoint,c:PosePoint):Float{
    val den=a.dist(b)*b.dist(c)
    if(den<.0001f)return Float.NaN
    return acos((((a.x-b.x)*(c.x-b.x)+(a.y-b.y)*(c.y-b.y))/den).coerceIn(-1f,1f))*180f/PI.toFloat()
}
private class Side(val s:PosePoint,val e:PosePoint,val w:PosePoint,val h:PosePoint,val k:PosePoint,val a:PosePoint,val left:Boolean){
    val unit=s.dist(h)
    val confidence=minOf(s.confidence,e.confidence,w.confidence,h.confidence,k.confidence,a.confidence)
    val elbow=angle(s,e,w)
    val hip=angle(s,h,k)
    val knee=angle(h,k,a)
    val line=angle(s,h,a)
    val tilt=abs(s.y-h.y)/unit
    val overhead=w.y<s.y-.18f*unit
    val support=w.y>s.y+.24f*unit
    val valid=listOf(s,e,w,h,k,a).all{it.x.isFinite() && it.y.isFinite()} && confidence>=.6f && unit>.065f && listOf(elbow,hip,knee,line).all{it.isFinite()}
}

internal class Motion(private val check:Check){
    private var reps=0
    private var rejected=0
    private var fault=false
    private var loadLeft=true
    private val counts=IntArray(2)
    private val holds=LongArray(2)
    private var accumulated=0L
    private var holdSide=-1
    private var samples=0
    private val issues=mutableMapOf<String,Int>()
    private var best=0L
    private var since=-1L
    private var last=-1L
    private var ready=false
    private var bent=false
    private var start=-1L
    private var lastRep=-1000L
    private var preferred:Boolean?=null
    private var base:Float?=null
    private var tempo:Long?=null
    private fun reset(){since=-1;fault=false;ready=false;bent=false;start=-1;preferred=null;base=null;tempo=null}
    fun update(frame:PoseFrame,aspect:Float):FormAnalysis{
        val t=frame.timestampMs
        val elapsed=t-last
        if(last>=0 && (t<=last || t-last>850))reset()
        last=t
        val p=frame.points.filterValues{it.x in 0f..1f && it.y in 0f..1f && it.confidence in 0f..1f}.mapValues{(_,v)->v.copy(x=v.x*aspect)}
        fun lost(reason:String):FormAnalysis{
            reset()
            return FormAnalysis(check.id,listOf(FormFeedback("Adjust framing",reason,FeedbackSeverity.CAUTION)),0f,false,
                repetitionCount=reps,holdMs=best,phase="Waiting")
        }
        fun side(left:Boolean):Side?{
            val list=if(left)listOf(Joint.LEFT_SHOULDER,Joint.LEFT_ELBOW,Joint.LEFT_WRIST,Joint.LEFT_HIP,Joint.LEFT_KNEE,Joint.LEFT_ANKLE)
                else listOf(Joint.RIGHT_SHOULDER,Joint.RIGHT_ELBOW,Joint.RIGHT_WRIST,Joint.RIGHT_HIP,Joint.RIGHT_KNEE,Joint.RIGHT_ANKLE)
            val a=list.map{p[it]?:return null}
            return Side(a[0],a[1],a[2],a[3],a[4],a[5],left).takeIf{it.valid}
        }
        if(!aspect.isFinite() || aspect<=0f)return lost("Invalid image dimensions.")
        val sides=listOfNotNull(side(true),side(false))
        val m=check.move
        val id=check.id
        val both=id in setOf("push_005","push_006","push_007","pull_008","pull_009","legs_008","legs_010","legs_012","legs_013","legs_019") ||
            m in setOf(Move.LUNGE,Move.TAP,Move.BIRD,Move.DEAD_BUG,Move.CLIMBER)
        if(sides.isEmpty() || (both && sides.size<2))return lost(if(both)"Keep both sides visible, including wrists and ankles." else "Keep shoulder, elbow, wrist, hip, knee and ankle in frame.")
        val dynamicSide=m in setOf(Move.LUNGE,Move.SINGLE,Move.STEP,Move.CALF,Move.BRIDGE)
        val s=sides.find{!dynamicSide && it.left==preferred} ?: when(m){
            Move.CALF,Move.SINGLE,Move.BRIDGE -> sides.maxBy{it.a.y}
            Move.STEP,Move.LUNGE -> sides.minBy{it.knee}
            else -> sides.maxBy{it.confidence}
        }
        if(!dynamicSide && preferred!=null && preferred!=s.left)reset()
        preferred=s.left
        val other=sides.find{it!=s}
        val u=s.unit
        val gap=if(other!=null)s.w.dist(other.w)/s.s.dist(other.s).coerceAtLeast(.12f*u) else 1f
        val width=when(id){
            "push_005","pull_009" -> gap>1.16f
            "push_006","pull_008" -> gap<1f
            "push_007" -> gap<.56f
            else -> true
        }
        val bend=s.elbow
        var home=false
        var load=false
        var ok=true
        var detail=""
        var metric=""
        var shape=true
        fun range(value:Float,high:Float,low:Float,name:String){
            home=value>=high;load=value<=low;metric="$name  ${value.roundToInt()}°"
        }
        fun align(test:Boolean,tip:String){ok=test;detail=tip}
        when(m){
            Move.PRESS,Move.PIKE,Move.NEGATIVE->{
                shape=(s.support || id=="push_001" || check.front) && when(id){
                    "push_001"->s.tilt>.62f && abs(s.s.y-s.w.y)<.65f*u && s.a.y>s.h.y
                    "push_002"->s.s.y<s.h.y-.06f*u
                    "push_008"->s.a.y<s.s.y
                    "push_005","push_006","push_007"->true
                    else->s.tilt<.87f
                }
                range(bend,151f,111f,"Elbow")
                when{
                    check.front->align(width,"Check wrist spacing for this variation.")
                    m==Move.PIKE->align(s.hip<126 && s.h.y<s.s.y,"Check the hip fold in the pike.")
                    id=="push_003"->align(s.hip>150,"Check the shoulder to knee line.")
                    else->align(s.line>151,"Check the shoulder to ankle line.")
                }
            }
            Move.TAP->{
                val b=other!!
                val d=minOf(s.w.dist(b.s),b.w.dist(s.s))/u
                shape=s.support||b.support
                home=d>.78f;load=d<.44f
                metric="Shoulder reach"
                align(abs(s.s.y-b.s.y)<.30f*u,"Check shoulder tilt.")
            }
            Move.HANG,Move.SCAPULA,Move.PULL,Move.LOWER,Move.ROW->{
                shape=if(m==Move.ROW)s.w.y<s.s.y+.12f*u && s.tilt<.93f else s.tilt>.54f && s.h.y>s.s.y && s.w.y<s.s.y+.32f*u
                range(bend,149f,102f,"Elbow")
                when(m){
                    Move.HANG->align(s.overhead && bend>148,"Check overhead reach and arm extension.")
                    Move.SCAPULA->{
                        val d=(s.s.y-s.w.y)/u
                        base=maxOf(base?:d,d)
                        val travel=base!!-d
                        home=travel<.045f;load=travel>.105f
                        metric="Shoulder travel"
                        shape=shape && s.overhead
                        align(bend>146,"Elbows appear bent during shoulder travel.")
                    }
                    Move.ROW->align(s.line>148,"Check the shoulder to ankle line.")
                    else->align(width && (load || s.overhead),"Check grip spacing and overhead reach.")
                }
            }
            Move.PLANK->{
                shape=s.tilt<.68f && s.support
                metric="Body line  ${s.line.roundToInt()}°"
                align(s.line>150 && (id!="core_005" || bend>143),"Check hip alignment and supporting arm.")
            }
            Move.L_HANG,Move.LEG_UP,Move.KNEE_UP,Move.LEG_RAISE,Move.CRUNCH->{
                val hanging=m in setOf(Move.L_HANG,Move.LEG_UP,Move.KNEE_UP)
                shape=if(hanging)s.overhead && s.tilt>.55f else s.tilt<.65f
                range(s.hip,if(m==Move.CRUNCH)88f else 143f,if(m==Move.CRUNCH)62f else 108f,"Hip")
                if(m==Move.KNEE_UP || m==Move.CRUNCH)align(!load || s.knee<132,"Check the knee tuck.")
                else align(s.knee>143 && (m!=Move.L_HANG || s.hip in 62f..114f),"Check leg extension and hip angle.")
            }
            Move.HOLLOW->{
                shape=s.tilt<.74f && !s.support
                metric="Hip  ${s.hip.roundToInt()}°"
                align(s.knee>142 && s.a.y<s.h.y && s.hip in 105f..172f,"Check leg elevation and extension.")
            }
            Move.BIRD,Move.DEAD_BUG,Move.CLIMBER->{
                val b=other!!
                shape=s.tilt<.80f && (m==Move.DEAD_BUG || s.support || b.support)
                val active=if(m==Move.CLIMBER)sides.minBy{it.hip} else sides.maxBy{it.hip}
                val arm=if(active==s)b else s
                if(m==Move.CLIMBER){
                    range(active.hip,125f,91f,"Hip")
                    align(maxOf(b.elbow,bend)>140,"Check supporting arm extension.")
                }else{
                    home=maxOf(s.hip,b.hip)<124f;load=active.hip>148f
                    metric="Leg reach  ${active.hip.roundToInt()}°"
                    align(!load || (active.knee>140 && angle(arm.w,arm.s,arm.h)>125),"Check opposite arm and leg reach.")
                }
            }
            Move.V_TUCK,Move.TUCK->{
                shape=s.s.y<s.h.y && (m==Move.V_TUCK || s.support)
                metric="Hip  ${s.hip.roundToInt()}°"
                align(s.hip<104 && s.knee<122 && (m==Move.V_TUCK || bend>141),"Check the knee tuck and torso position.")
            }
            Move.BRIDGE->{
                shape=s.tilt<.79f && s.knee<152f
                home=s.hip<141; load=s.hip>159
                metric="Hip  ${s.hip.roundToInt()}°"
                align(s.knee in 55f..141f && (id!="legs_010" || other!!.a.y<s.a.y-.21f*u),"Check supporting knee and hip position.")
            }
            Move.CALF->{
                val heel=p[if(s.left)Joint.LEFT_HEEL else Joint.RIGHT_HEEL]
                val toe=p[if(s.left)Joint.LEFT_TOE else Joint.RIGHT_TOE]
                if(heel==null || toe==null || minOf(heel.confidence,toe.confidence)<.65f)return lost("Keep the full foot visible.")
                shape=s.tilt>.68f && s.a.y>s.h.y && heel.dist(toe)>.12f*u
                val rise=(toe.y-heel.y)/heel.dist(toe).coerceAtLeast(.01f)
                home=rise<.20f;load=rise>.40f
                metric="Heel rise"
                align(s.knee>142 && (id!="legs_019" || other!!.a.y<s.a.y-.10f*u),"Check support leg and heel lift.")
            }
            else->{
                shape=s.s.y<s.h.y && s.a.y>s.h.y && s.tilt>.38f
                range(s.knee,151f,116f,"Knee")
                when(m){
                    Move.SIT->align(s.knee in 72f..114f && s.tilt>.85f,"Check seated knee angle and upright torso.")
                    Move.LUNGE->align(!load || (abs(s.a.x-other!!.a.x)>.48f*u && (id!="legs_008" || abs(s.a.y-other!!.a.y)>.23f*u)),"Check stance and rear foot position.")
                    Move.SINGLE->align(!load || (other!!.a.y<s.a.y-.10f*u && (id!="legs_013" || other!!.knee>135)),"Check the free leg position.")
                    Move.STEP->{home=s.knee<124;load=s.knee>154;align(s.tilt>.66f,"Check torso tilt on the step.")}
                    else->align(s.tilt>.59f,"Check torso tilt in the squat.")
                }
            }
        }
        if(!shape)return lost("Check the selected exercise and camera angle. ${check.view} view recommended.")
        if(m==Move.LOWER){val swap=home;home=load;load=swap}
        val descent=m==Move.NEGATIVE || m==Move.LOWER
        samples++
        if(!ok) issues[detail]=(issues[detail]?:0)+1
        val activeLeft=when {
            m==Move.DEAD_BUG || m==Move.BIRD -> sides.maxBy{it.hip}.left
            m==Move.LUNGE || m==Move.STEP -> sides.minBy{it.knee}.left
            m==Move.SINGLE || m==Move.BRIDGE || m==Move.CALF -> sides.maxBy{it.a.y}.left
            id=="core_002" -> sides.maxBy{it.s.y}.left
            id=="pull_012" && other!=null -> (s.s.dist(s.w)<other.s.dist(other.w)) == s.left
            else -> s.left
        }
        fun complete(clean:Boolean){
            if(clean){
                counts[if(loadLeft)0 else 1]++
                reps++
            }else rejected++
            lastRep=t
        }
        if(check.hold){
            val sideIndex=if(activeLeft)0 else 1
            if(ok){
                if(since<0 || (id=="core_002" && sideIndex!=holdSide))since=t
                else accumulated+=elapsed
                holdSide=sideIndex
                holds[sideIndex]=maxOf(holds[sideIndex],t-since)
                best=maxOf(best,t-since)
            }else since=-1
        }else if(home){
            if(bent && t-start>=250 && t-lastRep>350)complete(!fault && ok)
            bent=false;ready=true;start=t;fault=!ok
            if(m==Move.STEP)loadLeft=activeLeft
        }else if(ready){
            if(!ok)fault=true
            if(load && t-start>=130 && t-lastRep>260){
                if(!bent && m!=Move.STEP)loadLeft=activeLeft
                if(descent){
                    tempo=t-start
                    complete(!fault && tempo!!>=500)
                    ready=false
                }else bent=true
            }
        }
        val phase=when{
            check.hold->if(since>=0)"Holding · ${(t-since)/1000}s" else "Set position"
            descent && tempo!=null->"Last descent · ${tempo!!/100/10f}s"
            bent->"Return"
            ready->"Tracking"
            else->"Find start"
        }
        val tips=listOf(FormFeedback(metric,if(ok)"Visible cues match this phase." else detail,if(ok)FeedbackSeverity.GOOD else FeedbackSeverity.TIP))
        return FormAnalysis(id,tips,if(both)sides.minOf{it.confidence} else s.confidence,true,repetitionCount=reps,holdMs=best,phase=phase,
            rejected=rejected, left=if(check.hold)(holds[0]/1000).toInt() else counts[0],
            right=if(check.hold)(holds[1]/1000).toInt() else counts[1], totalHoldMs=accumulated,
            quality=100-issues.values.sum()*100/samples,
            commonIssue=issues.maxByOrNull{it.value}?.key.orEmpty(),
            warnings=when {
                ok -> emptySet()
                "wrist" in detail || "grip" in detail -> setOf(Joint.LEFT_WRIST,Joint.RIGHT_WRIST)
                "knee" in detail || "leg" in detail -> setOf(Joint.LEFT_KNEE,Joint.RIGHT_KNEE)
                "shoulder tilt" in detail -> setOf(Joint.LEFT_SHOULDER,Joint.RIGHT_SHOULDER)
                "arm" in detail || "elbow" in detail.lowercase() -> setOf(Joint.LEFT_ELBOW,Joint.RIGHT_ELBOW)
                else -> setOf(Joint.LEFT_HIP,Joint.RIGHT_HIP)
            })
    }
}
