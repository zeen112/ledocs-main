package com.ledocs.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledocs.app.R
import com.ledocs.app.ui.glass.GlassPill
import com.ledocs.app.ui.glass.GlassTextField
import com.ledocs.app.ui.theme.Candy
import com.ledocs.app.ui.theme.ClearType
import com.ledocs.app.ui.theme.clear

@Composable
fun TemplatesScreen(vm: AppViewModel) {
    BackHandler { vm.toolScreen = null }
    val templates = remember { vm.templates.load() }
    var selected by remember { mutableStateOf<com.ledocs.app.engine.DocTemplate?>(null) }
    var values by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    if (selected != null) {
        val t = selected!!
        ToolScaffold(t.name, { selected = null }, stringResource(R.string.template_create), true, {
            vm.createFromTemplate(t.id, values)
            selected = null
        }) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Text(stringResource(R.string.template_fill_fields), style = ClearType.Body, color = clear.inkSoft, modifier = Modifier.padding(vertical = 8.dp))
                t.fields.forEach { field ->
                    GlassTextField(values[field].orEmpty(), { values = values + (field to it) }, field, modifier = Modifier.padding(vertical = 6.dp))
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        return
    }

    val categories = templates.groupBy { it.category }
    ToolScaffold(stringResource(R.string.tool_templates), { vm.toolScreen = null }, null, false, {}) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.tool_templates_about), style = ClearType.Body, color = clear.inkSoft, modifier = Modifier.padding(vertical = 8.dp))
            categories.forEach { (cat, items) ->
                Text(cat, style = ClearType.Eyebrow, color = Candy.Sky, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
                items.forEach { t ->
                    GlassPill(onClick = { selected = t; values = t.fields.associateWith { "" } }, height = 52.dp, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), tint = Color.Unspecified) {
                        Column(Modifier.fillMaxWidth()) {
                            Text(t.name, style = ClearType.BodyStrong, color = clear.ink)
                            Text(t.fields.take(3).joinToString(" · "), style = ClearType.Caption, color = clear.inkSoft, maxLines = 1)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun BatchRenameScreen(vm: AppViewModel) {
    BackHandler { vm.toolScreen = null }
    var pattern by remember { mutableStateOf("yyyy-MM-dd_{name}") }
    val rows = remember(vm.localFiles, vm.recentList) { runCatching { (vm.localRows() + vm.recentRows()).distinctBy { it.key } }.getOrDefault(emptyList()) }
    var selected by remember(rows) { mutableStateOf(rows.take(20).map { it.key }.toSet()) }
    val fmtHelp = "Token: {name}, {date}, {ext}, {index}"
    ToolScaffold(stringResource(R.string.tool_batch_rename), { vm.toolScreen = null }, stringResource(R.string.batch_rename_action), selected.isNotEmpty(), {
        vm.batchRenamePattern(rows.filter { it.key in selected }, pattern)
        vm.toolScreen = null
    }) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.batch_rename_desc), style = ClearType.Body, color = clear.inkSoft, modifier = Modifier.padding(vertical = 8.dp))
            GlassTextField(pattern, { pattern = it }, "yyyy-MM-dd_{name}", modifier = Modifier.padding(vertical = 6.dp))
            Text(fmtHelp, style = ClearType.Caption, color = clear.inkSoft, modifier = Modifier.padding(bottom = 8.dp))
            rows.take(80).forEach { r ->
                val on = r.key in selected
                GlassPill(onClick = { selected = if (on) selected - r.key else selected + r.key }, height = 46.dp, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), tint = if (on) Candy.Sky else Color.Unspecified) {
                    Text(r.name, style = ClearType.Body, color = if (on) Color.White else clear.ink, maxLines = 1)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun RedactScreen(vm: AppViewModel, doc: OpenDocument) {
    BackHandler { vm.toolScreen = null }
    var method by remember { mutableIntStateOf(0) }
    var text by remember { mutableStateOf("") }
    var marked by remember { mutableIntStateOf(0) }
    val methods = listOf(R.string.redact_whole_page, R.string.redact_find, R.string.redact_pattern_email,
        R.string.redact_pattern_phone, R.string.redact_pattern_card, R.string.redact_pattern_date)
    ToolScaffold(stringResource(R.string.tool_redact), { vm.toolScreen = null }, stringResource(R.string.redact_apply), marked > 0, { vm.redactApply(doc) }) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.redact_warning), style = ClearType.Body, color = Candy.Tomato, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
            Text(stringResource(R.string.redact_choose), style = ClearType.Eyebrow, color = clear.inkSoft, modifier = Modifier.padding(vertical = 8.dp))
            methods.forEachIndexed { i, label ->
                GlassPill(onClick = { method = i }, height = 46.dp, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), tint = if (method == i) Candy.Sky else Color.Unspecified) {
                    Text(stringResource(label), style = ClearType.Body, color = if (method == i) Color.White else clear.ink)
                }
            }
            if (method == 1) {
                GlassTextField(text, { text = it }, stringResource(R.string.redact_find_hint), modifier = Modifier.padding(top = 12.dp))
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassPill(onClick = { vm.redactMark(doc, method, text) { marked = it } }, height = 44.dp, tint = Candy.Tangerine) {
                    Text(stringResource(R.string.redact_mark), color = Color.White)
                }
                GlassPill(onClick = { vm.redactClear(doc) { marked = 0 } }, height = 44.dp) { Text(stringResource(R.string.redact_clear)) }
            }
            if (marked > 0) Text(stringResource(R.string.redact_marked, marked), style = ClearType.Body, color = clear.ink, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

