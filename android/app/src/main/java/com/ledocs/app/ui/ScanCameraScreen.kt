package com.ledocs.app.ui

import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.activity.compose.BackHandler
import androidx.core.content.ContextCompat
import com.ledocs.app.R
import com.ledocs.app.ui.glass.GlassCircle
import com.ledocs.app.ui.glass.GlassIcon
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

@Composable
fun ScanCameraScreen(vm: AppViewModel) {
    BackHandler { vm.closeScanCamera() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val pages = vm.scanPages
    var capture by remember { mutableStateOf<ImageCapture?>(null) }
    var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var busy by remember { mutableStateOf(false) }
    var flash by remember { mutableStateOf(false) }
    var autoCapture by remember { mutableStateOf(vm.scanAutoCapture) }
    val lastAutoMs = remember { AtomicLong(0L) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) { onDispose { runCatching { provider?.unbindAll() }; executor.shutdown() } }

    fun takePhoto() {
        val ic = capture ?: return
        if (busy) return
        busy = true; flash = true
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(dir, "scan-${System.nanoTime()}.jpg")
        val opts = ImageCapture.OutputFileOptions.Builder(file).build()
        ic.takePicture(opts, executor, object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                ContextCompat.getMainExecutor(context).execute { flash = false; busy = false; vm.onScanCameraPhoto(file, true) }
            }
            override fun onError(exc: ImageCaptureException) {
                ContextCompat.getMainExecutor(context).execute { flash = false; busy = false; file.delete(); vm.onScanCameraPhoto(file, false) }
            }
        })
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = { previewView ->
                val providerFuture = ProcessCameraProvider.getInstance(context)
                providerFuture.addListener({
                    val p = runCatching { providerFuture.get() }.getOrNull() ?: return@addListener
                    provider = p
                    val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
                    val ic = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
                    val analysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build().also { ia ->
                        var lastMean = -1.0
                        var stableFrames = 0
                        ia.setAnalyzer(executor) { image ->
                            try {
                                if (!autoCapture || busy) { stableFrames = 0; lastMean = -1.0; return@setAnalyzer }
                                val plane = image.planes.firstOrNull() ?: return@setAnalyzer
                                val buf = plane.buffer.duplicate()
                                val step = 16
                                var sum = 0L; var n = 0
                                val w = image.width; val h = image.height; val rowStride = plane.rowStride; val pixStride = plane.pixelStride
                                var y = 0; while (y < h) {
                                    var x = 0; while (x < w) {
                                        val idx = y * rowStride + x * pixStride
                                        if (idx >= 0 && idx < buf.capacity()) { sum += (buf.get(idx).toInt() and 0xff); n++ }
                                        x += step
                                    }; y += step
                                }
                                val mean = if (n > 0) sum.toDouble() / n else 0.0
                                val delta = if (lastMean >= 0) abs(mean - lastMean) else 999.0
                                lastMean = mean
                                if (delta < 2.5 && mean in 40.0..220.0) stableFrames++ else stableFrames = 0
                                val now = System.currentTimeMillis()
                                if (stableFrames >= 8 && now - lastAutoMs.get() > 2200) {
                                    lastAutoMs.set(now)
                                    stableFrames = 0
                                    ContextCompat.getMainExecutor(context).execute { if (autoCapture && !busy) takePhoto() }
                                }
                            } finally { image.close() }
                        }
                    }
                    capture = ic
                    runCatching {
                        p.unbindAll()
                        p.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, ic, analysis)
                    }
                }, ContextCompat.getMainExecutor(context))
            }
        )

        AnimatedVisibility(pages.isNotEmpty(), modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp), enter = fadeIn(), exit = fadeOut()) {
            Column(Modifier.clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = 0.45f)).padding(8.dp)) {
                Text("${pages.size}", color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.widthIn(max = 220.dp)) {
                    itemsIndexed(pages.takeLast(5), key = { _, p -> p.file.path }) { _, p ->
                        Image(p.thumb, null, modifier = Modifier.size(44.dp, 58.dp).clip(RoundedCornerShape(8.dp)).border(1.dp, Color.White.copy(0.4f), RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                    }
                }
            }
        }

        Row(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassCircle(onClick = { autoCapture = !autoCapture; vm.updateScanAutoCapture(autoCapture) }, size = 44.dp, label = stringResource(R.string.tools_auto_capture)) {
                GlassIcon(if (autoCapture) LucideIcons.Sparkles else LucideIcons.Pause, null, Modifier.size(22.dp), tint = if (autoCapture) Color(0xFF7CFCB5) else Color.White)
            }
            GlassCircle(onClick = { vm.closeScanCamera() }, size = 44.dp, label = stringResource(R.string.common_cancel)) {
                GlassIcon(LucideIcons.X, null, Modifier.size(22.dp), tint = Color.White)
            }
        }

        Text(
            if (autoCapture) stringResource(R.string.tools_auto_capture_on) else stringResource(R.string.tools_auto_capture_off),
            color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 118.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(0.35f)).padding(horizontal = 10.dp, vertical = 4.dp)
        )

        Row(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 28.dp, start = 24.dp, end = 24.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically
        ) {
            GlassCircle(onClick = { vm.pickScanPhotos() }, size = 52.dp, label = stringResource(R.string.tools_import_photos)) {
                GlassIcon(LucideIcons.Images, null, Modifier.size(24.dp), tint = Color.White)
            }
            Box(
                Modifier.size(78.dp).clip(CircleShape).background(if (busy) Color.Gray else Color.White).border(4.dp, Color.White.copy(0.5f), CircleShape)
                    .clickable(enabled = !busy) { takePhoto() },
                contentAlignment = Alignment.Center
            ) { Box(Modifier.size(62.dp).clip(CircleShape).background(if (busy) Color.DarkGray else Color.White)) }

            GlassCircle(onClick = { vm.closeScanCamera() }, size = 52.dp, label = stringResource(R.string.common_done)) {
                GlassIcon(LucideIcons.Check, null, Modifier.size(24.dp), tint = Color.White)
            }
        }

        AnimatedVisibility(flash, Modifier.fillMaxSize(), enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.35f)))
        }
    }
}
