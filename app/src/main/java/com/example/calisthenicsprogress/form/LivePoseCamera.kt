package com.example.calisthenicsprogress.form

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

@Composable
internal fun LivePoseCamera(
    check: Check,
    useFrontCamera: Boolean,
    onAnalysis: (FormAnalysis) -> Unit,
    onFailure: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember(context) {
        PreviewView(context).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE; scaleType = PreviewView.ScaleType.FIT_CENTER }
    }
    val providerFuture = remember(context) { ProcessCameraProvider.getInstance(context) }
    val currentOnAnalysis by rememberUpdatedState(onAnalysis)
    val currentOnFailure by rememberUpdatedState(onFailure)

    var overlay by remember(useFrontCamera) { mutableStateOf<Pair<PoseFrame,Float>?>(null) }
    var warnings by remember { mutableStateOf(emptySet<Joint>()) }
    Box {
    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxWidth().height(220.dp)
    )

        val bones=listOf(
            listOf(Joint.LEFT_WRIST,Joint.LEFT_ELBOW,Joint.LEFT_SHOULDER,Joint.LEFT_HIP,Joint.LEFT_KNEE,Joint.LEFT_ANKLE),
            listOf(Joint.RIGHT_WRIST,Joint.RIGHT_ELBOW,Joint.RIGHT_SHOULDER,Joint.RIGHT_HIP,Joint.RIGHT_KNEE,Joint.RIGHT_ANKLE))
        Canvas(Modifier.matchParentSize()){
            val (frame,aspect)=overlay?:return@Canvas
            val h=minOf(size.height,size.width/aspect)
            val w=h*aspect
            fun position(p:PosePoint)=Offset((size.width-w)/2+w*(if(useFrontCamera)1f-p.x else p.x),(size.height-h)/2+h*p.y)
            for(side in bones){
            val points=side.map{joint->frame.points[joint]?.takeIf{it.confidence>=.60f}?.let(::position)}
            points.zipWithNext().forEach{(a,b)->if(a!=null && b!=null){
                drawLine(Color(0x885918a4),a,b,8.dp.toPx())
                drawLine(Color(0xffdc90ff),a,b,2.5.dp.toPx())
            }}
            points.forEachIndexed{ i, it -> if(it!=null){
                drawCircle(Color(0xff9f23fa),5.dp.toPx(),it)
                drawCircle(if(side[i] in warnings)Color(0xffff3048) else Color.White,4.dp.toPx(),it)
            }
            }
            }
        }
    }

    DisposableEffect(lifecycleOwner, previewView, useFrontCamera,check) {
        val active = AtomicBoolean(true)
        val lastPublished = AtomicLong(0L)
        val tracker = Motion(check)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val detector = PoseDetection.getClient(
            PoseDetectorOptions.Builder()
                .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
                .build()
        )
        var provider: ProcessCameraProvider? = null
        var analysisExecutor: ExecutorService? = null

        providerFuture.addListener({
            if (active.get()) {
                try {
                    val cameraProvider = providerFuture.get()
                    provider = cameraProvider
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysisExecutor = Executors.newSingleThreadExecutor()
                    analysis.setAnalyzer(analysisExecutor!!) { proxy ->
                        val mediaImage = proxy.image
                        if (mediaImage == null) {
                            proxy.close()
                        } else {
                            val width = proxy.width
                            val height = proxy.height
                            val rotation = proxy.imageInfo.rotationDegrees
                            val mappedWidth = if (rotation == 90 || rotation == 270) height else width
                            val mappedHeight = if (rotation == 90 || rotation == 270) width else height
                            val timestamp = proxy.imageInfo.timestamp / 1_000_000L
                            val y=proxy.planes[0].buffer.duplicate()
                            val dark=(0 until 96).sumOf{ y.get((it.toLong()*y.limit()/96).toInt()).toInt() and 255 } < 96*42
                            val input = InputImage.fromMediaImage(mediaImage, rotation)
                            detector.process(input)
                                .addOnSuccessListener(mainExecutor) { pose ->
                                    val now = System.currentTimeMillis()
                                    if (active.get() && now - lastPublished.get() >= 90L) {
                                        lastPublished.set(now)
                                        val frame = PoseFrameMapper.fromPose(pose, mappedWidth, mappedHeight, timestamp)
                                        val measured=tracker.update(if(dark)frame.copy(points=emptyMap()) else frame,mappedWidth.toFloat()/mappedHeight)
                                        val feedback=if(!dark)measured else measured.copy(feedback=listOf(
                                            FormFeedback("Low light","Increase lighting and check the camera angle.",FeedbackSeverity.CAUTION)))
                                        warnings=feedback.warnings
                                        overlay=frame to (mappedWidth.toFloat()/mappedHeight)
                                        currentOnAnalysis(feedback)
                                    }
                                }
                                .addOnFailureListener(mainExecutor) { error ->
                                    if(active.get()){overlay=null;currentOnFailure(error.localizedMessage ?: "Pose analysis failed.")}
                                }
                                .addOnCompleteListener { proxy.close() }
                        }
                    }
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        analysis
                    )
                } catch (error: Exception) {
                    if (active.get()) currentOnFailure(error.localizedMessage ?: "Unable to start the camera.")
                }
            }
        }, mainExecutor)

        onDispose {
            active.set(false)
            provider?.unbindAll()
            analysisExecutor?.shutdown()
            detector.close()
        }
    }
}

