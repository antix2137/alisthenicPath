package com.example.calisthenicsprogress.form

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
fun LivePoseCamera(
    useFrontCamera: Boolean,
    onAnalysis: (FormAnalysis) -> Unit,
    onFailure: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember(context) {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }
    val providerFuture = remember(context) { ProcessCameraProvider.getInstance(context) }
    val currentOnAnalysis by rememberUpdatedState(onAnalysis)
    val currentOnFailure by rememberUpdatedState(onFailure)

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxWidth().height(220.dp)
    )

    DisposableEffect(lifecycleOwner, previewView, useFrontCamera) {
        val active = AtomicBoolean(true)
        val lastPublished = AtomicLong(0L)
        val repCounter = PushUpRepCounter()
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
                            val input = InputImage.fromMediaImage(mediaImage, rotation)
                            detector.process(input)
                                .addOnSuccessListener(mainExecutor) { pose ->
                                    val now = System.currentTimeMillis()
                                    if (active.get() && now - lastPublished.get() >= 250L) {
                                        lastPublished.set(now)
                                        val frame = PoseFrameMapper.fromPose(pose, mappedWidth, mappedHeight, timestamp)
                                        val feedback = PoseFormEvaluator.evaluatePushUp(frame)
                                        currentOnAnalysis(feedback.copy(repetitionCount = repCounter.update(frame)))
                                    }
                                }
                                .addOnFailureListener(mainExecutor) { error ->
                                    if (active.get()) currentOnFailure(error.localizedMessage ?: "Pose analysis failed.")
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
