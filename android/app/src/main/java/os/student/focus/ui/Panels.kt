package os.student.focus.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import os.student.focus.core.Calculator
import os.student.focus.core.NamedId
import os.student.focus.core.StudentRules
import os.student.focus.data.ShieldConfig
import os.student.focus.theme.BuiltInThemes
import os.student.focus.theme.ThemeSpec
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun TopBar(title: String, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        TextButton(onClick = onBack) { Text("Home") }
        Text(title, style = MaterialTheme.typography.titleMedium)
        trailing()
    }
}

@Composable
fun DrawerScreen(vm: MainViewModel) {
    val apps by vm.apps.collectAsState()
    val query by vm.query.collectAsState()
    val searches by vm.searches.collectAsState()
    val web by vm.webSearch.collectAsState()
    var category by remember { mutableStateOf("ALL") }
    val context = LocalContext.current
    val visible = apps.filter { !it.hidden }.filter { category == "ALL" || it.category == category || (category == "FAV" && it.favorite) }
        .filter { query.isBlank() || it.label.contains(query, true) || it.packageName.contains(query, true) }
        .sortedBy { it.label.lowercase() }
    val calc = Calculator.evaluate(query)
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        TopBar("Apps", { vm.go(Screen.Home) })
        OutlinedTextField(
            query,
            { vm.setQuery(it) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Search") },
            singleLine = true,
        )
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("ALL", "FAV", "PRODUCTIVITY", "SOCIAL", "GAME", "VIDEO", "OTHER").forEach { cat ->
                FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.take(4)) })
            }
        }
        if (calc != null) {
            Text("= ${formatNumber(calc)}", style = MaterialTheme.typography.headlineSmall)
        }
        if (web && query.isNotBlank() && calc == null) {
            TextButton(onClick = {
                vm.rememberSearch()
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://duckduckgo.com/?q=" + Uri.encode(query)))
                runCatching { context.startActivity(intent) }
            }) { Text("Web search") }
        }
        LazyColumn(Modifier.weight(1f)) {
            if (query.isBlank()) {
                items(vm.recentApps().take(6), key = { "r-" + it.packageName }) { app ->
                    AppRow(app.label, app.packageName, "Recent") { vm.launch(app.packageName) }
                }
            }
            items(visible, key = { it.packageName }) { app ->
                AppRow(app.label, app.packageName, app.category, onOpen = { vm.launch(app.packageName) }, onHold = {
                    vm.selected.value = app.packageName
                })
            }
            item {
                searches.take(6).forEach { Text(it.query, modifier = Modifier.clickable { vm.setQuery(it.query) }.padding(4.dp)) }
                if (searches.isNotEmpty()) TextButton(onClick = { vm.clearSearches() }) { Text("Clear search history") }
            }
        }
        val selected by vm.selected.collectAsState()
        selected?.let { pkg ->
            val app = apps.firstOrNull { it.packageName == pkg }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).padding(12.dp)) {
                Text(app?.label ?: pkg)
                Row {
                    TextButton(onClick = { vm.addToHome(pkg) }) { Text("Home") }
                    TextButton(onClick = { vm.pinDock(pkg) }) { Text("Dock") }
                    TextButton(onClick = { vm.toggleMeta(pkg, favorite = !(app?.favorite ?: false)) }) { Text("Fav") }
                    TextButton(onClick = { vm.toggleMeta(pkg, hidden = true) }) { Text("Hide") }
                }
                Row {
                    TextButton(onClick = {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }) { Text("Info") }
                    TextButton(onClick = {
                        context.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }) { Text("Uninstall") }
                    TextButton(onClick = { vm.selected.value = null }) { Text("Close") }
                }
            }
        }
    }
}

@Composable
private fun AppRow(label: String, pkg: String, meta: String, onHold: (() -> Unit)? = null, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onOpen() }.padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row {
            AppGlyph(pkg, 40, "rounded", false)
            Column(Modifier.padding(start = 10.dp)) {
                Text(label)
                Text(meta, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
        }
        if (onHold != null) TextButton(onClick = onHold) { Text("Edit") }
    }
}

@Composable
fun FocusPanel(vm: MainViewModel) {
    val session by vm.session.collectAsState()
    val history by vm.history.collectAsState()
    val breakMin by vm.breakMin.collectAsState()
    var custom by remember { mutableStateOf("50") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        TopBar("Focus", { vm.go(Screen.Home) })
        if (session.active) {
            Text("${session.remainingMs / 60000} min ${ (session.remainingMs / 1000) % 60 } sec", style = MaterialTheme.typography.headlineMedium)
            Text(session.trust.name, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = { vm.stopFocus() }) { Text("End session") }
        } else {
            Text("Start a timed restriction. The end time is stored, so a reboot keeps the remaining time.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 25, 45).forEach { m -> Button(onClick = { vm.startFocus(m) }) { Text("${m}m") } }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(60, 90).forEach { m -> Button(onClick = { vm.startFocus(m) }) { Text("${m}m") } }
            }
            OutlinedTextField(custom, { custom = it.filter { ch -> ch.isDigit() } }, label = { Text("Custom minutes") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Button(onClick = { vm.startFocus(custom.toIntOrNull() ?: 25) }) { Text("Start custom") }
        }
        Text("Break after session: $breakMin min")
        Slider(breakMin.toFloat(), { vm.setBreak(it.toInt()) }, valueRange = 0f..20f)
        Text("History", style = MaterialTheme.typography.titleMedium)
        history.take(8).forEach {
            Text("${it.profileId} · ${it.endedReason} · ${it.durationMs / 60000}m")
        }
    }
}

@Composable
fun DashboardScreen(vm: MainViewModel) {
    val task by vm.currentTask.collectAsState()
    val tasks by vm.tasks.collectAsState()
    val notes by vm.notes.collectAsState()
    val goal by vm.goal.collectAsState()
    val exam by vm.exam.collectAsState()
    val minutes by vm.todayMinutes.collectAsState()
    val streak by vm.streak.collectAsState()
    val session by vm.session.collectAsState()
    var note by remember { mutableStateOf("") }
    var newTask by remember { mutableStateOf("") }
    val context = LocalContext.current
    val now = remember { java.time.ZonedDateTime.now() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TopBar("Study", { vm.go(Screen.Home) })
        Text(now.format(DateTimeFormatter.ofPattern("HH:mm")), style = MaterialTheme.typography.displaySmall)
        Text(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")))
        Text(task.ifBlank { "No current task" }, style = MaterialTheme.typography.titleLarge)
        val next = tasks.firstOrNull { !it.done }
        Text("Next: ${next?.title ?: "—"}")
        Text("Today $minutes / $goal min · streak $streak")
        Slider(goal.toFloat(), { vm.setGoal(it.toInt()) }, valueRange = 30f..360f)
        if (session.active) Text("Focus running")
        if (exam > 0L) {
            val days = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), Instant.ofEpochMilli(exam).atZone(ZoneId.systemDefault()).toLocalDate())
            Text("Exam in $days days")
        }
        OutlinedTextField(newTask, { newTask = it }, label = { Text("Add task") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.addTask(newTask); vm.setCurrentTask(newTask); newTask = "" }) { Text("Save task") }
        tasks.take(6).forEach { item ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(item.title)
                Switch(item.done, { vm.toggleTask(item.id, it); if (!it) vm.setCurrentTask(item.title) })
            }
        }
        OutlinedTextField(note, { note = it }, label = { Text("Quick note") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.addNote(note); note = "" }) { Text("Save note") }
        notes.take(5).forEach { Text(it.body, modifier = Modifier.clickable { vm.deleteNote(it.id) }) }
        Row {
            TextButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }) { Text("Calendar") }
            TextButton(onClick = { vm.go(Screen.Focus) }) { Text("Timer") }
            TextButton(onClick = { vm.setQuery("0"); vm.go(Screen.Drawer) }) { Text("Calculator") }
        }
    }
}

@Composable
fun SettingsScreen(vm: MainViewModel, onPickWidget: () -> Unit, onHomeRole: () -> Unit) {
    val layout by vm.layout.collectAsState()
    val gestures by vm.gestures.collectAsState()
    val strict by vm.strict.collectAsState()
    val web by vm.webSearch.collectAsState()
    val health = remember { vm.health() }
    val context = LocalContext.current
    val wall = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.copyWallpaper(uri)?.let { vm.setWallpaper(it, layout.wallpaperBlur) }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TopBar("Settings", { vm.go(Screen.Home) })
        Button(onClick = onHomeRole) { Text("Set as home app") }
        Button(onClick = { vm.go(Screen.Themes) }) { Text("Themes") }
        Button(onClick = { vm.go(Screen.Blocking) }) { Text("Restrictions") }
        Button(onClick = { vm.go(Screen.Youtube) }) { Text("YouTube list") }
        Button(onClick = { vm.go(Screen.Shield) }) { Text("Focus shield") }
        Button(onClick = { vm.editMode.value = true; vm.go(Screen.Home) }) { Text("Edit home") }
        Button(onClick = { vm.addPage() }) { Text("Add home page") }
        Text("Labels")
        Switch(layout.showLabels, { vm.setLabels(it) })
        Text("Icon ${layout.iconSizeDp}dp")
        Slider(layout.iconSizeDp.toFloat(), { vm.setIconSize(it.toInt()) }, valueRange = 40f..72f)
        Text("Spacing ${layout.spacingDp}")
        Slider(layout.spacingDp.toFloat(), { vm.setSpacing(it.toInt()) }, valueRange = 4f..28f)
        Text("Grid ${layout.gridColumns} x ${layout.gridRows}")
        Row {
            Button(onClick = { vm.setGrid(layout.gridColumns - 1, layout.gridRows) }) { Text("-Col") }
            Button(onClick = { vm.setGrid(layout.gridColumns + 1, layout.gridRows) }) { Text("+Col") }
            Button(onClick = { vm.setGrid(layout.gridColumns, layout.gridRows - 1) }) { Text("-Row") }
            Button(onClick = { vm.setGrid(layout.gridColumns, layout.gridRows + 1) }) { Text("+Row") }
        }
        Text("Wallpaper blur ${layout.wallpaperBlur}")
        Slider(layout.wallpaperBlur.toFloat(), { vm.setWallpaper(layout.wallpaperPath, it.toInt()) }, valueRange = 0f..24f)
        Button(onClick = { wall.launch(arrayOf("image/*")) }) { Text("Choose wallpaper") }
        Button(onClick = onPickWidget) { Text("Place a system widget") }
        Button(onClick = { vm.setSystemWidget(layout.systemWidgetId, !layout.systemWidgetLarge) }) { Text(if (layout.systemWidgetLarge) "Widget size: large" else "Widget size: compact") }
        Text("Gestures")
        GesturePicker("Up", gestures.swipeUp) { vm.setGesture("up", it) }
        GesturePicker("Down", gestures.swipeDown) { vm.setGesture("down", it) }
        GesturePicker("Left", gestures.swipeLeft) { vm.setGesture("left", it) }
        GesturePicker("Right", gestures.swipeRight) { vm.setGesture("right", it) }
        GesturePicker("Double tap", gestures.doubleTap) { vm.setGesture("double", it) }
        GesturePicker("Long press", gestures.longPress) { vm.setGesture("long", it) }
        GesturePicker("Pinch", gestures.pinch) { vm.setGesture("pinch", it) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Web search row")
            Switch(web, { vm.setWeb(it) })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Strict settings during focus")
            Switch(strict, { vm.setStrict(it) })
        }
        Text("Strict settings can send you back from Settings during a session. Emergency dialer stays open. Turn this off if you get stuck, or uninstall from safe mode.")
        health.forEach { (name, ok) -> Text("$name: ${if (ok) "on" else "off"}") }
        TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) { Text("Accessibility settings") }
        TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text("Notification access") }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            TextButton(onClick = {
                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + context.packageName)))
            }) { Text("Overlay permission") }
        }
        TextButton(onClick = {
            context.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + context.packageName)))
        }) { Text("Battery optimization") }
        TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }) { Text("Usage access") }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            TextButton(onClick = { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)) }) { Text("Exact alarms") }
        }
        Text("Standard mode uses the accessibility service. It cannot stop force-stop, uninstall, or a determined trip through system UI on every phone. Managed mode is separate and only works if this app is device owner.")
    }
}

@Composable
private fun GesturePicker(label: String, current: String, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column {
        TextButton(onClick = { open = !open }) { Text("$label: $current") }
        if (open) {
            Row {
                listOf("drawer", "dashboard", "focus", "search", "edit", "overview", "next", "prev", "none").forEach { action ->
                    TextButton(onClick = { onPick(action); open = false }) { Text(action.take(4)) }
                }
            }
        }
    }
}

@Composable
fun ThemeScreen(vm: MainViewModel) {
    val current by vm.theme.collectAsState()
    val custom by vm.customThemes.collectAsState()
    var draft by remember(current.id) { mutableStateOf(current) }
    val context = LocalContext.current
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.readText(uri)?.let { vm.importTheme(it) }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(vm.exportTheme()) }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TopBar("Themes", { vm.go(Screen.Home) })
        BuiltInThemes.all.forEach { spec ->
            Text(
                spec.name,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(androidx.compose.ui.graphics.Color(spec.background)).clickable { vm.applyTheme(spec.id) }.padding(14.dp),
                color = androidx.compose.ui.graphics.Color(spec.primaryText),
            )
        }
        custom.forEach { row ->
            Row {
                Text(row.name, modifier = Modifier.weight(1f).clickable { vm.applyTheme(row.id) })
                TextButton(onClick = { vm.deleteTheme(row.id) }) { Text("Delete") }
            }
        }
        Text("Editor", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(draft.name, { draft = draft.copy(name = it, builtIn = false) }, label = { Text("Name") })
        HexField("Background", draft.background) { draft = draft.copy(background = it) }
        HexField("Surface", draft.surface) { draft = draft.copy(surface = it) }
        HexField("Accent", draft.accent) { draft = draft.copy(accent = it) }
        HexField("Text", draft.primaryText) { draft = draft.copy(primaryText = it) }
        HexField("Secondary text", draft.secondaryText) { draft = draft.copy(secondaryText = it) }
        HexField("Dock", draft.dock) { draft = draft.copy(dock = it) }
        HexField("Folder", draft.folder) { draft = draft.copy(folder = it) }
        HexField("Card", draft.card) { draft = draft.copy(card = it) }
        PreviewCard(draft)
        Text("Radius ${draft.radiusDp}")
        Slider(draft.radiusDp.toFloat(), { draft = draft.copy(radiusDp = it.toInt()) }, valueRange = 0f..32f)
        Text("Icon ${draft.iconSizeDp}")
        Slider(draft.iconSizeDp.toFloat(), { draft = draft.copy(iconSizeDp = it.toInt()) }, valueRange = 40f..72f)
        Row {
            listOf("rounded", "circle", "squircle", "square").forEach { shape ->
                FilterChip(draft.iconShape == shape, { draft = draft.copy(iconShape = shape) }, label = { Text(shape.take(3)) })
            }
        }
        Text("Animation ${draft.animationScale}")
        Slider(draft.animationScale, { draft = draft.copy(animationScale = it) }, valueRange = 0f..1.5f)
        Row {
            Button(onClick = { vm.saveCustom(draft.copy(id = if (draft.builtIn) "" else draft.id, builtIn = false)) }) { Text("Save") }
            Button(onClick = { vm.duplicateTheme(current) }) { Text("Duplicate") }
            Button(onClick = { draft = BuiltInThemes.byId("matte-graphite") ?: draft }) { Text("Reset") }
        }
        Row {
            TextButton(onClick = { importer.launch(arrayOf("application/json", "text/*")) }) { Text("Import") }
            TextButton(onClick = { exporter.launch("theme-${current.id}.json") }) { Text("Export") }
        }
    }
}

@Composable
private fun HexField(label: String, color: Int, onChange: (Int) -> Unit) {
    var text by remember(color) { mutableStateOf("#%08X".format(color)) }
    OutlinedTextField(text, {
        text = it
        parseHex(it)?.let(onChange)
    }, label = { Text(label) }, singleLine = true)
}

@Composable
private fun PreviewCard(spec: ThemeSpec) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(spec.radiusDp.dp)).background(androidx.compose.ui.graphics.Color(spec.background)).padding(16.dp)) {
        Text(spec.name, color = androidx.compose.ui.graphics.Color(spec.primaryText))
        Box(Modifier.fillMaxWidth().height(36.dp).clip(RoundedCornerShape(spec.radiusDp.dp)).background(androidx.compose.ui.graphics.Color(spec.card)))
        Text("Secondary", color = androidx.compose.ui.graphics.Color(spec.secondaryText))
    }
}

private fun parseHex(raw: String): Int? {
    val t = raw.trim().removePrefix("#")
    val v = t.toLongOrNull(16) ?: return null
    return if (t.length <= 6) (0xFF000000L or v).toInt() else v.toInt()
}

@Composable
fun BlockingScreen(vm: MainViewModel) {
    val rules by vm.rules.collectAsState()
    val apps by vm.apps.collectAsState()
    val events by vm.blockEvents.collectAsState()
    val context = LocalContext.current
    var pkg by remember { mutableStateOf("") }
    var release by remember { mutableStateOf("") }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.readText(uri)?.let { vm.applyRules(it) }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(vm.exportRules()) }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        TopBar("Restrictions", { vm.go(Screen.Home) })
        Text("Blocked packages")
        rules.blockedPackages.forEach { name ->
            Text(name, modifier = Modifier.clickable {
                vm.mutateRules { it.copy(blockedPackages = it.blockedPackages - name) }
            })
        }
        OutlinedTextField(pkg, { pkg = it }, label = { Text("Package to block") })
        Button(onClick = {
            if (pkg.isNotBlank()) vm.mutateRules { it.copy(blockedPackages = (it.blockedPackages + pkg.trim()).distinct()) }
            pkg = ""
        }) { Text("Block") }
        Text("Categories active in focus or a schedule")
        listOf("SOCIAL", "GAME", "VIDEO", "AUDIO", "ENTERTAINMENT").forEach { cat ->
            val on = cat in (rules.focusProfiles.firstOrNull()?.blockedCategories ?: rules.blockedCategories)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(cat)
                Switch(on, { checked ->
                    vm.mutateRules { current ->
                        val profiles = current.focusProfiles.ifEmpty { listOf(os.student.focus.core.FocusProfile("study")) }
                        val first = profiles.first()
                        val cats = if (checked) (first.blockedCategories + cat).distinct() else first.blockedCategories - cat
                        current.copy(focusProfiles = listOf(first.copy(blockedCategories = cats)) + profiles.drop(1))
                    }
                })
            }
        }
        Text("Allow during focus")
        apps.filter { it.favorite }.take(8).forEach { app ->
            val allowed = app.packageName in rules.allowedPackages
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(app.label)
                Switch(allowed, { checked ->
                    vm.mutateRules { current ->
                        current.copy(allowedPackages = if (checked) (current.allowedPackages + app.packageName).distinct() else current.allowedPackages - app.packageName)
                    }
                })
            }
        }
        Text("Recent blocks")
        events.take(8).forEach { Text("${it.packageName} · ${it.reason}") }
        Row {
            TextButton(onClick = { importer.launch(arrayOf("application/json", "text/*")) }) { Text("Import rules") }
            TextButton(onClick = { exporter.launch("student-rules.json") }) { Text("Export rules") }
        }
        val owner = os.student.focus.blocking.ManagedMode.isDeviceOwner(context)
        Text(if (owner) "This install is device owner." else "Not device owner. Lock task is unavailable.")
        if (owner) {
            Button(onClick = {
                os.student.focus.blocking.ManagedMode.apply(context, true, rules.allowedPackages)
                val activity = context as? android.app.Activity
                runCatching { activity?.startLockTask() }
            }) { Text("Start managed lock") }
            Button(onClick = {
                (context as? android.app.Activity)?.stopLockTask()
                os.student.focus.blocking.ManagedMode.apply(context, false, emptyList())
            }) { Text("Stop managed lock") }
            OutlinedTextField(release, { release = it }, label = { Text("Type RELEASE") })
            Button(onClick = {
                if (release == "RELEASE") os.student.focus.blocking.ManagedMode.release(context)
            }) { Text("Release device owner") }
        } else {
            Text("Provision only on a wiped device with: adb shell dpm set-device-owner os.student.focus/.blocking.StudentDeviceAdminReceiver")
        }
    }
}

@Composable
fun YoutubeScreen(vm: MainViewModel) {
    val rules by vm.rules.collectAsState()
    val always by vm.filterAlways.collectAsState()
    var channel by remember { mutableStateOf("") }
    var video by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        TopBar("YouTube", { vm.go(Screen.Home) })
        Text("Default is deny. A matching channel, video, or playlist id is allowed. Titles never unlock a video. Shorts stay covered.")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Filter even outside focus")
            Switch(always, { vm.setFilterAlways(it) })
        }
        rules.youtube.channels.forEach { item ->
            Text("${item.label} ${item.id}", modifier = Modifier.clickable {
                vm.mutateRules { r -> r.copy(youtube = r.youtube.copy(channels = r.youtube.channels.filterNot { it.id == item.id })) }
            })
        }
        OutlinedTextField(label, { label = it }, label = { Text("Label") })
        OutlinedTextField(channel, { channel = it }, label = { Text("Channel id") })
        Button(onClick = {
            if (channel.isNotBlank()) vm.mutateRules { r -> r.copy(youtube = r.youtube.copy(channels = r.youtube.channels + NamedId(channel.trim(), label.ifBlank { channel.trim() }))) }
            channel = ""
        }) { Text("Add channel") }
        OutlinedTextField(video, { video = it }, label = { Text("Video id") })
        Button(onClick = {
            if (video.isNotBlank()) vm.mutateRules { r -> r.copy(youtube = r.youtube.copy(videos = r.youtube.videos + NamedId(video.trim(), label.ifBlank { "Video" }))) }
            video = ""
        }) { Text("Add video") }
    }
}

@Composable
fun ShieldScreen(vm: MainViewModel) {
    val shield by vm.shield.collectAsState()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.copyShield(uri)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        TopBar("Shield", { vm.go(Screen.Home) })
        Text("Covers unapproved YouTube surfaces from the accessibility service. If the player bounds cannot be found, a large center cover is used and the miss is logged. This is not a guarantee for every YouTube layout.")
        listOf("MATTE", "STUDY", "SHIELD", "MONO", "NOTE", "GEOMETRIC", "EDUCATIONAL", "CUSTOM").forEach { style ->
            FilterChip(shield.style == style, { vm.setShield(shield.copy(style = style)) }, label = { Text(style) })
        }
        Text("Opacity ${shield.opacity}")
        Slider(shield.opacity, { vm.setShield(shield.copy(opacity = it)) }, valueRange = 0.4f..1f)
        if (shield.opacity < 0.99f) Text("Below full opacity, restricted frames can show through.")
        Text("Scale ${shield.scale}")
        Slider(shield.scale, { vm.setShield(shield.copy(scale = it)) }, valueRange = 0.7f..1.3f)
        Text("Offset X ${shield.offsetX}")
        Slider(shield.offsetX.toFloat(), { vm.setShield(shield.copy(offsetX = it.toInt())) }, valueRange = -200f..200f)
        Text("Offset Y ${shield.offsetY}")
        Slider(shield.offsetY.toFloat(), { vm.setShield(shield.copy(offsetY = it.toInt())) }, valueRange = -200f..200f)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Rounded")
            Switch(shield.rounded, { vm.setShield(shield.copy(rounded = it)) })
        }
        Row {
            Button(onClick = { vm.setShield(shield.copy(coverage = "VIDEO")) }) { Text("Video area") }
            Button(onClick = { vm.setShield(shield.copy(coverage = "FULL")) }) { Text("Wide cover") }
        }
        Button(onClick = { picker.launch(arrayOf("image/*")) }) { Text("Custom image") }
        Box(Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(if (shield.rounded) 24.dp else 0.dp)).background(MaterialTheme.colorScheme.surface))
    }
}

private fun formatNumber(value: Double): String = if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()

@Composable
fun FolderDialog(vm: MainViewModel) {
    val message by vm.message.collectAsState()
    val raw = message ?: return
    if (!raw.startsWith("folder:")) return
    val parts = raw.split(":")
    if (parts.size < 5) return
    val page = parts[1].toIntOrNull() ?: return
    val index = parts[2].toIntOrNull() ?: return
    val name = parts[3]
    val packages = parts.getOrNull(4).orEmpty().split(",").filter { it.isNotBlank() }
    var rename by remember(raw) { mutableStateOf(name) }
    Column(Modifier.fillMaxWidth().padding(16.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface).padding(12.dp)) {
        OutlinedTextField(rename, { rename = it }, label = { Text("Folder") })
        Button(onClick = { vm.renameFolder(page, index, rename) }) { Text("Rename") }
        packages.forEach { pkg ->
            Text(pkg, modifier = Modifier.clickable { vm.launch(pkg) }.padding(6.dp))
        }
        TextButton(onClick = { vm.removeCell(page, index); vm.message.value = null }) { Text("Remove folder") }
        TextButton(onClick = { vm.message.value = null }) { Text("Close") }
    }
}
