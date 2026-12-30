package com.example.calisthenicsprogress

import android.graphics.BitmapFactory
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.example.calisthenicsprogress.data.Exercise
import com.example.calisthenicsprogress.data.UserProgress
import com.example.calisthenicsprogress.workouts.prerequisiteGroups
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Ten columns of 192 px sprites, indexed by permanent catalogue ID.
internal fun pictureOrigin(id: String): IntOffset? {
    val index=(id.substringAfterLast('_').toIntOrNull() ?: return null)-1
    val (base,count)=when(id.substringBefore('_')){
        "push" -> 0 to 33
        "pull" -> 33 to 33
        "core" -> 66 to 30
        "legs" -> 96 to 29
        else -> return null
    }
    if(index !in 0 until count)return null
    val i=base+index
    return IntOffset(i%10*192,i/10*192)
}

private object Artwork {
    // Ignore the translucent halo when measuring the figure. Preserve its proportions in wide slots.
    val rects=mutableMapOf<IntOffset,IntRect>()
    private fun measure(bitmap:android.graphics.Bitmap){
        val pixels=IntArray(192*192)
        repeat(125){i->
            val o=IntOffset(i%10*192,i/10*192)
            bitmap.getPixels(pixels,0,192,o.x,o.y,192,192)
            var l=192;var r=0;var t=192;var b=0
            for(n in pixels.indices){
                if((pixels[n] ushr 24)<120)continue
                l=minOf(l,n%192);r=maxOf(r,n%192);t=minOf(t,n/192);b=maxOf(b,n/192)
            }
            if(r>l && b>t)rects[o]=IntRect(o.x+maxOf(0,l-3),o.y+maxOf(0,t-3),
                o.x+minOf(192,r+4),o.y+minOf(192,b+4))
        }
    }
    @Volatile private var image:ImageBitmap?=null
    @Synchronized fun get(assets:android.content.res.AssetManager):ImageBitmap {
        return image ?: assets.open("skill_icons.webp").use {
            requireNotNull(BitmapFactory.decodeStream(it)).also{bitmap->measure(bitmap)}.asImageBitmap().also { bitmap -> image=bitmap }
        }
    }
}

@Composable
internal fun sheet(): ImageBitmap? {
    val assets=LocalContext.current.assets
    return produceState<ImageBitmap?>(null,assets){
        value=withContext(Dispatchers.IO){Artwork.get(assets)}
    }.value
}

@Composable
internal fun SkillPicture(id:String,modifier:Modifier,image:ImageBitmap?=sheet()){
    val origin=pictureOrigin(id)?:return
    Canvas(modifier){
        if(image==null)return@Canvas
        val rect=Artwork.rects[origin]?:return@Canvas
        val scale=minOf(size.width/rect.width,size.height/rect.height)
        val w=(rect.width*scale).toInt()
        val h=(rect.height*scale).toInt()
        drawImage(image,srcOffset=IntOffset(rect.left,rect.top),srcSize=IntSize(rect.width,rect.height),
            dstOffset=IntOffset((size.width.toInt()-w)/2,(size.height.toInt()-h)/2),
            dstSize=IntSize(w,h),filterQuality=FilterQuality.Medium)
    }
}

internal data class MapSlot(val column: Float, val row: Int)

internal fun skillLayout(parents: Map<String,List<String>>): Map<String,MapSlot> {
    val depth = mutableMapOf<String,Int>()
    fun level(id: String, path: Set<String>): Int {
        depth[id]?.let { return it }
        if (id in path) return 0
        val row = parents[id].orEmpty().filter { it in parents }
            .maxOfOrNull { level(it, path + id) + 1 } ?: 0
        depth[id] = row
        return row
    }
    val rows = parents.keys.groupBy { level(it, emptySet()) }
    val positions = mutableMapOf<String,MapSlot>()
    for ((row, ids) in rows.toSortedMap()) {
        val sorted = ids.sortedBy { id ->
            val previous = parents[id].orEmpty().mapNotNull { positions[it]?.column }
            if (previous.isEmpty()) 0f else previous.average().toFloat()
        }
        sorted.forEachIndexed { index, id ->
            positions[id] = MapSlot(index - (ids.size - 1) / 2f, row)
        }
    }
    return positions
}

// Wrap only the initial chain, leaving the dependency graph and unlock rules intact.
internal fun displayLayout(slots:Map<String, MapSlot>):Map<String, MapSlot>{
    val prefix=slots.values.groupingBy{it.row}.eachCount().toSortedMap().entries.takeWhile{it.value==1}.size
    if(prefix<3)return slots
    val rows=(prefix+2)/3
    return slots.mapValues{(_,slot)->
        if(slot.row>=prefix) slot.copy(row=slot.row-prefix+rows)
        else {
            val r=slot.row/3
            val n=minOf(prefix-r*3,3)
            val direction=if(r%2==0)1 else -1
            MapSlot(direction*(slot.row%3-(n-1)/2f),r)
        }
    }
}

@Composable
internal fun SkillMap(
    items: List<Exercise>, progress: Map<String,UserProgress>, available: Set<String>,
    modifier: Modifier, goal:String?, open: (Exercise) -> Unit
) {
    val parents = remember(items) { items.associate { it.id to it.prerequisiteGroups().flatten().distinct() } }
    val layout = remember(parents) { displayLayout(skillLayout(parents)) }
    val detours = remember(layout, parents) {
        val lanes = mutableMapOf<Pair<String,String>,Float>()
        for ((child, links) in parents) for (id in links) {
            val a = layout[id] ?: continue
            val b = layout.getValue(child)
            if (b.row <= a.row + 1) continue
            val side = if (a.column + b.column < 0f) -1 else 1
            val edge = layout.values.filter { it.row > a.row && it.row < b.row }
                .maxOfOrNull { kotlin.math.abs(it.column) } ?: 0f
            lanes[id to child] = side * (edge * 124 + 64 + (lanes.size % 4) * 5)
        }
        lanes
    }
    val pathIds=remember(parents,goal){
        val seen=mutableSetOf<String>()
        fun visit(id:String){
            if(seen.add(id)) parents[id].orEmpty().forEach{visit(it)}
        }
        if(goal!=null)visit(goal)
        seen
    }
    val pulse=remember{Animatable(0f)}
    LaunchedEffect(goal,available,Style.motion){
        pulse.snapTo(0f)
        if(Style.motion) pulse.animateTo(1f, tween(1700,easing=LinearEasing))
    }
    var overview by remember{mutableStateOf(false)}
    val gold=Color(0xffffd181)
    val image = sheet()
    val density = LocalDensity.current.density
    val violet = Color(0xFFCF98FF)
    val green = Color(0xFF69E6BA)
    fun mastered(id: String) = progress[id]?.let { it.mastered || it.masteryStage == "MASTERED" } == true
    BoxWithConstraints(modifier.fillMaxWidth().clipToBounds().background(Brush.radialGradient(listOf(Color(0xff260d40),Ink)))) {
        val w = constraints.maxWidth.toFloat()
        val h = (constraints.maxHeight-48*density).coerceAtLeast(1f)
        val initialZoom=(w/(density*386f)).coerceIn(.77f,1.08f)
        var zoom by remember(w,h) { mutableFloatStateOf(initialZoom) }
        var offset by remember(w,h) { mutableStateOf(Offset.Zero) }
        val span = layout.values.maxOfOrNull { kotlin.math.abs(it.column) } ?: 0f
        val last = layout.values.maxOfOrNull { it.row } ?: 0
        fun move(center: Offset, pan: Offset, factor: Float) {
            val scale = (zoom * factor).coerceIn(.45f, 1.65f)
            val point = center - Offset(w/2,0f)
            val next = point + pan - (point - offset) * (scale / zoom)
            val xLimit = ((span * 124 + 86) * density * scale - w/2).coerceAtLeast(0f)
            val yLimit = ((last * 156 + 150) * density * scale + 8*density - h).coerceAtLeast(0f)
            offset = Offset(next.x.coerceIn(-xLimit,xLimit), next.y.coerceIn(-yLimit,0f))
            zoom = scale
        }
        fun focusOn(slot:MapSlot?){
            zoom=initialZoom
            offset=Offset.Zero
            if(slot!=null) move(Offset.Zero,Offset(-slot.column*124*density*zoom,h/2-(slot.row*156+62)*density*zoom),1f)
        }
        LaunchedEffect(goal,layout,w,h){focusOn(goal?.let{layout[it]})}
        val step = density * zoom
        fun center(slot: MapSlot) = offset + Offset(w/2 + slot.column * 124 * step, (slot.row * 156 + 62) * step)
        Box(Modifier.fillMaxSize().padding(bottom=48.dp).clipToBounds().pointerInput(layout,w,h) {
            detectTransformGestures { centroid, pan, scale, _ -> move(centroid,pan,scale) }
        }) {
            Canvas(Modifier.fillMaxSize()) {
                repeat(65){ i ->
                    val x=((i*43.74f*step+offset.x*.12f)%w+w)%w
                    val y=((i*i*11.11f*step+offset.y*.13f)%h+h)%h
                    drawCircle(Lilac.copy(alpha=.08f+(i%6)*.03f),step*(.45f+i%4*.18f),Offset(x,y))
                }
                for ((child, links) in parents) {
                    val target=layout.getValue(child)
                    for (id in links) {
                        val parent = layout[id] ?: continue
                        val horizontal=parent.row==target.row
                        val direction=if(target.column>parent.column)1 else -1
                        val start=center(parent)+if(horizontal)Offset(direction*54*step,7*step) else Offset(0f,68*step)
                        val end=center(target)+if(horizontal)Offset(-direction*54*step,7*step) else Offset(0f,-54*step)
                        if(maxOf(start.y,end.y)<-42*step || minOf(start.y,end.y)>h+42*step)continue
                        val mid = (start.y+end.y)/2
                        val line = Path().apply {
                            moveTo(start.x,start.y)
                            val lane = detours[id to child]
                            if (horizontal) lineTo(end.x,end.y) else if (lane == null) {
                                cubicTo(start.x,mid,end.x,mid,end.x,end.y)
                            } else {
                                val x = w/2 + offset.x + lane*step
                                val top = start.y + 24*step
                                val bottom = end.y - 20*step
                                cubicTo(start.x,top,x,top,x,top+14*step)
                                lineTo(x,bottom-14*step)
                                cubicTo(x,bottom,end.x,bottom,end.x,end.y)
                            }
                        }
                        val tone = if(child in pathIds && id in pathIds) gold else if (mastered(id) || id in available) Color(0xfff1b3ff) else Color(0xffc48afb)
                        drawPath(line,Violet.copy(alpha=.08f),style=Stroke(16*step))
                        drawPath(line,tone.copy(alpha=.23f),style=Stroke(7*step))
                        drawPath(line,tone,style=Stroke(2f*step))
                        if(Style.motion && (child in pathIds || id in available)){
                            drawPath(line,Color.White.copy(alpha=.83f),style=Stroke(2.4f*step,
                                pathEffect=PathEffect.dashPathEffect(floatArrayOf(6*step,34*step),-40*step*pulse.value)))
                        }
                        if(horizontal){
                            val m=(start+end)/2f
                            for(sign in listOf(1,-1))drawLine(tone,m+Offset(-direction*3*step,sign*4*step),m+Offset(direction*2*step,0f),2*step)
                        }else drawCircle(tone,3*step,end)
                    }
                }
            }
            for (item in items) {
                val pos = center(layout.getValue(item.id))
                if (pos.y < -100*step || pos.y > h+60*step || pos.x !in -64*step..w+64*step) continue
                val done = mastered(item.id)
                val unlocked = item.id in available
                val tone = when {
                    done -> green
                    unlocked -> violet
                    else -> Color(0xFF9588AC)
                }
                val status = when {
                    item.id==goal && !done -> "Goal"
                    done -> "Mastered"
                    unlocked -> "Available"
                    else -> "Locked"
                }
                val outline=if(item.id in pathIds)gold else if(done||unlocked)Color(0xffcd6bff) else Color(0xffad81d4)
                Box(Modifier.offset {IntOffset((pos.x-54*step).toInt(),(pos.y-54*step).toInt())}
                    .requiredSize((108*zoom).dp,(122*zoom).dp)
                    .shadow(if(unlocked||done)12.dp else 2.dp,Medal,ambientColor=Violet,spotColor=Violet)
                    .clip(Medal).background(Brush.verticalGradient(listOf(if(unlocked||done)Color(0xff4a176d) else Color(0xff231333),Ink)))
                    .border((if(done||unlocked)1.9f else 1f).dp,outline,Medal)
                    .clickable{open(item)},contentAlignment=Alignment.Center) {
                    Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(1.dp)){
                        SkillPicture(item.id,Modifier.size((83*zoom).dp,(47*zoom).dp),image)
                        Text(item.name,modifier=Modifier.width((96*zoom).dp),color=Color.White,fontSize=(12f*zoom).sp,
                            lineHeight=(12*zoom).sp,textAlign=TextAlign.Center,maxLines=2,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(2.dp)){
                            Icon(when{done->Icons.Outlined.CheckCircle;unlocked->Icons.Outlined.RadioButtonUnchecked;else->Icons.Outlined.Lock},null,
                                Modifier.size((10*zoom).dp),tint=tone)
                            Text(words(status),color=tone,fontSize=(10.5f*zoom).sp,lineHeight=(12*zoom).sp)
                        }
                    }
                }
            }
        }
        if(overview && layout.isNotEmpty()){
            Canvas(Modifier.align(Alignment.TopEnd).padding(top=5.dp).size(96.dp,210.dp)
                .background(Ink.copy(alpha=.85f),RoundedCornerShape(8.dp))
                .pointerInput(layout){
                    detectTapGestures{pt->
                        overview=false
                        focusOn(layout.values.minByOrNull {slot->
                            val x=(.5f+.40f*slot.column/span.coerceAtLeast(1f))*size.width
                            val y=(.06f+.88f*slot.row/last.coerceAtLeast(1))*size.height
                            (pt-Offset(x,y)).getDistanceSquared()
                        })
                    }
                }){
                fun mini(slot:MapSlot)=Offset((.5f+.40f*slot.column/span.coerceAtLeast(1f))*size.width,
                    (.06f+.88f*slot.row/last.coerceAtLeast(1))*size.height)
                parents.forEach{(id,links)->links.forEach{link->
                    layout[link]?.let{drawLine(Edge,mini(it),mini(layout.getValue(id)),density)}
                }}
                layout.forEach{(id,slot)->
                    val point=center(slot)
                    drawCircle(when{goal==id->gold;mastered(id)->green;id in available->violet;else->Mist},
                        density*if(goal==id)2.4f else 1.2f,mini(slot))
                    if(point.x in 0f..w && point.y in 0f..h)drawCircle(Color.White,density*2.7f,mini(slot),style=Stroke(density*.55f))
                }
            }
        }
        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(end=174.dp).height(48.dp),verticalAlignment=Alignment.CenterVertically){
            if(goal!=null){
                TextButton(onClick={items.find{it.id==goal}?.let(open)}){
                    Icon(Icons.Outlined.Flag,null,tint=gold,modifier=Modifier.size(16.dp))
                    Label(items.find{it.id==goal}?.name?:"Goal",Modifier.padding(start=5.dp),12,gold,lines=1)
                }
            }else Label("Tap a skill to set a goal",Modifier.padding(start=6.dp),12,Mist)
        }
        Row(Modifier.align(Alignment.BottomEnd).padding(bottom=4.dp).background(Color(0xfa1b1227),RoundedCornerShape(10.dp))
            .border(1.dp,Edge,RoundedCornerShape(10.dp))) {
            IconButton({overview=!overview},Modifier.size(42.dp)){Icon(Icons.Outlined.Map,"Minimap",tint=if(overview)gold else Lilac)}
            IconButton({move(Offset(w/2,h/2),Offset.Zero,1.22f)},Modifier.size(42.dp)){Icon(Icons.Outlined.Add,"Zoom in")}
            IconButton({move(Offset(w/2,h/2),Offset.Zero,.82f)},Modifier.size(42.dp)){Icon(Icons.Outlined.Remove,"Zoom out")}
            IconButton({focusOn(goal?.let{layout[it]})},Modifier.size(42.dp)){Icon(Icons.Outlined.CenterFocusStrong,"Reset view")}
        }
    }
}

internal val Medal=androidx.compose.foundation.shape.GenericShape {s,_->
    val w=s.width
    val h=s.height
    moveTo(w*.50f,0f)
    lineTo(w*.95f,h*.14f)
    quadraticBezierTo(w,h*.16f,w,h*.21f)
    lineTo(w,h*.79f)
    quadraticBezierTo(w,h*.84f,w*.95f,h*.86f)
    lineTo(w*.50f,h)
    lineTo(w*.05f,h*.86f)
    quadraticBezierTo(0f,h*.84f,0f,h*.79f)
    lineTo(0f,h*.21f)
    quadraticBezierTo(0f,h*.16f,w*.05f,h*.14f)
    close()
}
