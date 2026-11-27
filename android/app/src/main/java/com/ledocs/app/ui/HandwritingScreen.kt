package com.ledocs.app.ui

import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.digitalink.recognition.*
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.ledocs.app.R
import com.ledocs.app.ui.LucideIcons
import com.ledocs.app.ui.glass.GlassCircle
import com.ledocs.app.ui.glass.GlassIcon
import com.ledocs.app.ui.glass.GlassPill
import com.ledocs.app.ui.theme.Candy
import com.ledocs.app.ui.theme.ClearType
import com.ledocs.app.ui.theme.clear

private data class StrokeLine(val points: List<Offset>)
private val Languages = listOf("en-US", "id", "de", "fr", "es", "pt", "it", "ja", "ko", "zh-Hani")

@Composable
fun HandwritingScreen(vm: AppViewModel) {
    BackHandler { vm.toolScreen = null }
    var mode by remember { mutableIntStateOf(0) }
    val tabs = listOf(R.string.hw_mode_draw, R.string.hw_mode_photo)
    ToolScaffold(stringResource(R.string.tool_handwriting), { vm.toolScreen = null }, null, false, {}) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tabs.forEachIndexed { i, label ->
                    GlassPill(onClick = { mode = i }, height = 40.dp, tint = if (mode == i) Candy.Sky else Color.Unspecified) {
                        Text(stringResource(label), color = if (mode == i) Color.White else clear.ink)
                    }
                }
            }
            if (mode == 0) HandwritingDraw(vm) else HandwritingPhoto(vm)
        }
    }
}

@Composable
private fun HandwritingDraw(vm: AppViewModel) {
    val context = LocalContext.current
    var language by remember { mutableStateOf("en-US") }
    var lines by remember { mutableStateOf<List<StrokeLine>>(emptyList()) }
    var current by remember { mutableStateOf<StrokeLine?>(null) }
    var result by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var modelReady by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun modelFor(tag: String): DigitalInkRecognitionModel? = runCatching {
        val id = DigitalInkRecognitionModelIdentifier.fromLanguageTag(tag) ?: return null
        DigitalInkRecognitionModel.builder(id).build()
    }.getOrNull()

    fun checkModel() {
        val m = modelFor(language)
        if (m == null) { modelReady = false; return }
        RemoteModelManager.getInstance().isModelDownloaded(m)
            .addOnSuccessListener { modelReady = it == true }
            .addOnFailureListener { modelReady = false }
    }
    LaunchedEffect(language) { checkModel() }

    fun downloadModel() {
        val m = modelFor(language) ?: return
        busy = true; message = context.getString(R.string.hw_downloading)
        RemoteModelManager.getInstance().download(m, DownloadConditions.Builder().build())
            .addOnSuccessListener { modelReady = true; busy = false; message = null }
            .addOnFailureListener { busy = false; message = it.message ?: context.getString(R.string.hw_model_missing) }
    }

    fun recognize() {
        val all = lines + listOfNotNull(current)
        if (all.isEmpty()) { message = context.getString(R.string.hw_no_text); return }
        val m = modelFor(language)
        if (m == null || !modelReady) { message = context.getString(R.string.hw_model_missing); return }
        busy = true
        val inkBuilder = Ink.builder()
        for (line in all) {
            val sb = Ink.Stroke.builder()
            for (p in line.points) sb.addPoint(Ink.Point.create(p.x, p.y, System.currentTimeMillis()))
            inkBuilder.addStroke(sb.build())
        }
        val recognizer = DigitalInkRecognition.getClient(DigitalInkRecognizerOptions.builder(m).build())
        recognizer.recognize(inkBuilder.build())
            .addOnSuccessListener { r ->
                result = r.candidates.firstOrNull()?.text.orEmpty()
                busy = false; recognizer.close()
            }
            .addOnFailureListener { e: Exception ->
                message = e.message ?: context.getString(R.string.hw_no_text)
                busy = false; recognizer.close()
            }
    }

    ToolScaffold(stringResource(R.string.tool_handwriting), { vm.toolScreen = null }, stringResource(R.string.hw_recognize), !busy && lines.isNotEmpty(), { recognize() }) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.hw_language), style = ClearType.Eyebrow, color = clear.inkSoft, modifier = Modifier.padding(vertical = 8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Languages.forEach { lang ->
                    GlassPill(onClick = { language = lang }, height = 40.dp, tint = if (language == lang) Candy.Sky else Color.Unspecified) {
                        Text(lang, style = ClearType.Caption, color = if (language == lang) Color.White else clear.ink)
                    }
                }
            }
            if (!modelReady) {
                Spacer(Modifier.height(8.dp))
                GlassPill(onClick = { downloadModel() }, height = 42.dp, tint = Candy.Tangerine) { Text(stringResource(R.string.hw_download_model), color = Color.White) }
            }
            message?.let { Text(it, color = Candy.Tomato, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(16.dp)).background(Color.White)) {
                Canvas(Modifier.fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { o -> current = StrokeLine(listOf(o)) },
                            onDragEnd = { current?.let { lines = lines + it }; current = null },
                            onDragCancel = { current = null },
                        ) { change, _ ->
                            change.consume()
                            current = current?.let { it.copy(points = it.points + change.position) }
                        }
                    }
                ) {
                    for (line in lines + listOfNotNull(current)) {
                        if (line.points.size < 2) continue
                        val path = Path().apply {
                            moveTo(line.points.first().x, line.points.first().y)
                            for (p in line.points.drop(1)) lineTo(p.x, p.y)
                        }
                        drawPath(path, Color(0xFF101014), style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
                Text(stringResource(R.string.hw_draw_here), color = Color(0x22000000), fontSize = 28.sp, modifier = Modifier.align(Alignment.Center))
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassCircle(onClick = { lines = emptyList(); current = null; result = "" }, size = 44.dp, label = stringResource(R.string.hw_clear)) {
                    GlassIcon(LucideIcons.Eraser, null, Modifier.size(20.dp))
                }
                GlassPill(onClick = { recognize() }, height = 44.dp, tint = Candy.Sky) { Text(stringResource(R.string.hw_recognize), color = Color.White) }
            }
            if (result.isNotBlank()) {
                HwResult(vm, result)
            }
        }
    }
}

@Composable
private fun HwResult(vm: AppViewModel, result: String) {
    val context = LocalContext.current
    Spacer(Modifier.height(16.dp))
    Text(stringResource(R.string.hw_result), style = ClearType.Headline, color = clear.ink)
    Text(result, style = ClearType.Body, color = clear.ink, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).background(clear.frost).padding(14.dp))
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassPill(onClick = {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(android.content.ClipData.newPlainText("LeDocs", result))
            vm.tell(context.getString(R.string.msg_copied))
        }, height = 40.dp) { Text(stringResource(R.string.hw_copy)) }
        GlassPill(onClick = {
            vm.notes.create(com.ledocs.app.notes.NoteKind.Text, title = context.getString(R.string.tool_handwriting), body = result)
            vm.tell(context.getString(R.string.msg_saved_note, context.getString(R.string.tool_handwriting)))
        }, height = 40.dp) { Text(stringResource(R.string.hw_save_note)) }
    }
}

@Composable
private fun HandwritingPhoto(vm: AppViewModel) {
    val context = LocalContext.current
    var result by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true; message = null; result = ""
        runCatching {
            val image = InputImage.fromFilePath(context, uri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { t ->
                    result = t.text.trim()
                    if (result.isBlank()) message = context.getString(R.string.hw_no_text)
                    busy = false; recognizer.close()
                }
                .addOnFailureListener { e ->
                    message = e.message ?: context.getString(R.string.hw_no_text)
                    busy = false; recognizer.close()
                }
        }.onFailure { e -> busy = false; message = e.message }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Text(stringResource(R.string.hw_photo_hint), style = ClearType.Body, color = clear.inkSoft, modifier = Modifier.padding(vertical = 8.dp))
        GlassPill(onClick = { pick.launch("image/*") }, height = 48.dp, tint = Candy.Sky) { Text(stringResource(R.string.hw_pick_photo), color = Color.White) }
        if (busy) Text(stringResource(R.string.msg_busy_recognizing), color = clear.inkSoft, modifier = Modifier.padding(top = 12.dp))
        message?.let { Text(it, color = Candy.Tomato, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
        if (result.isNotBlank()) HwResult(vm, result)
        Spacer(Modifier.height(24.dp))
    }
}
