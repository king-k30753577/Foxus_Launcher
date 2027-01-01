package os.student.focus.ui

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import os.student.focus.launcher.HomeCell
import os.student.focus.launcher.LaunchableApp
import kotlin.math.abs

@Composable
fun HomeScreen(vm: MainViewModel, host: AppWidgetHost?) {
    val layout by vm.layout.collectAsState()
    val apps by vm.apps.collectAsState()
    val edit by vm.editMode.collectAsState()
    val overview by vm.overview.collectAsState()
    val gestures by vm.gestures.collectAsState()
    val badges by vm.badges.collectAsState()
    val spec = LocalThemeSpec.current
    val byPkg = remember(apps) { apps.associateBy { it.packageName } }
    val pager = rememberPagerState(pageCount = { layout.pages.size.coerceAtLeast(1) })
    LaunchedEffect(vm) {
        vm.pageNudges.collect { delta ->
            val next = (pager.currentPage + delta).coerceIn(0, pager.pageCount - 1)
            pager.animateScrollToPage(next)
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(gestures) {
                detectTapGestures(
                    onDoubleTap = { vm.perform(gestures.doubleTap) },
                    onLongPress = { vm.perform(gestures.longPress) },
                )
            }
            .pointerInput(gestures) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var totalY = 0f
                    var maxPointers = 1
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.count { it.pressed }
                        if (pressed == 0) break
                        if (pressed > maxPointers) maxPointers = pressed
                        totalY += event.changes.first().positionChange().y
                    }
                    when {
                        maxPointers >= 2 -> vm.perform(gestures.pinch)
                        totalY < -160f -> vm.perform(gestures.swipeUp)
                        totalY > 160f -> vm.perform(gestures.swipeDown)
                    }
                }
            },
    ) {
        layout.wallpaperPath?.let { path ->
            val bmp = remember(path) { runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull() }
            if (bmp != null) {
                Image(
                    bmp,
                    null,
                    Modifier.fillMaxSize().then(if (layout.wallpaperBlur > 0) Modifier.blur(layout.wallpaperBlur.dp) else Modifier),
                    contentScale = ContentScale.Crop,
                    alpha = 0.55f,
                )
            }
        }
        Column(Modifier.fillMaxSize().padding(horizontal = spec.spacingDp.dp, vertical = 8.dp)) {
            if (layout.showWidgetRow) {
                WidgetRow(vm, host)
            }
            if (overview) {
                PageOverview(layout.pages.size, pager.currentPage) { vm.overview.value = false; }
            }
            HorizontalPager(
                state = pager,
                modifier = Modifier.weight(1f),
                userScrollEnabled = !edit,
            ) { page ->
                val cells = layout.pages.getOrNull(page)?.cells.orEmpty()
                IconGrid(
                    cells = cells,
                    columns = layout.gridColumns,
                    edit = edit,
                    showLabels = layout.showLabels,
                    iconSize = layout.iconSizeDp,
                    spacing = layout.spacingDp,
                    shape = spec.iconShape,
                    mono = spec.monochromeIcons,
                    apps = byPkg,
                    badges = badges,
                    onOpen = { cell, index -> openCell(vm, cell, page, index) },
                    onDrop = { from, to -> vm.drop(page, from, to) },
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                repeat(layout.pages.size) { index ->
                    Box(
                        Modifier
                            .padding(3.dp)
                            .size(if (pager.currentPage == index) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (pager.currentPage == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Dock(layout.dock, byPkg, spec.iconShape, spec.monochromeIcons, layout.iconSizeDp, badges) { vm.launch(it) }
        }
    }
}

private fun openCell(vm: MainViewModel, cell: HomeCell, page: Int, index: Int) {
    when (cell.type) {
        "app" -> cell.packageName?.let { vm.launch(it) }
        "folder" -> vm.message.value = "folder:${page}:${index}:${cell.folderName}:${cell.packages.joinToString(",")}"
        "widget" -> vm.go(Screen.Dashboard)
    }
}

@Composable
private fun IconGrid(
    cells: List<HomeCell>,
    columns: Int,
    edit: Boolean,
    showLabels: Boolean,
    iconSize: Int,
    spacing: Int,
    shape: String,
    mono: Boolean,
    apps: Map<String, LaunchableApp>,
    badges: Map<String, Int>,
    onOpen: (HomeCell, Int) -> Unit,
    onDrop: (Int, Int) -> Unit,
) {
    var dragFrom by remember { mutableIntStateOf(-1) }
    val rows = (cells.size + columns - 1) / columns
    Column(verticalArrangement = Arrangement.spacedBy(spacing.dp)) {
        for (row in 0 until rows) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.dp)) {
                for (col in 0 until columns) {
                    val index = row * columns + col
                    val cell = cells.getOrNull(index) ?: HomeCell()
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        CellIcon(cell, edit, showLabels, iconSize, shape, mono, apps, badges, index == dragFrom) {
                            if (edit && dragFrom >= 0 && dragFrom != index) {
                                onDrop(dragFrom, index)
                                dragFrom = -1
                            } else if (edit && cell.type != "empty") {
                                dragFrom = index
                            } else {
                                onOpen(cell, index)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CellIcon(
    cell: HomeCell,
    edit: Boolean,
    showLabels: Boolean,
    iconSize: Int,
    shape: String,
    mono: Boolean,
    apps: Map<String, LaunchableApp>,
    badges: Map<String, Int>,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val label = when (cell.type) {
        "app" -> apps[cell.packageName]?.label ?: cell.packageName.orEmpty()
        "folder" -> cell.folderName ?: "Folder"
        "widget" -> cell.widgetKind ?: "Widget"
        else -> ""
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick).padding(2.dp)) {
        Box {
            when (cell.type) {
                "app" -> AppGlyph(cell.packageName.orEmpty(), iconSize, shape, mono)
                "folder" -> FolderGlyph(cell.packages, iconSize, shape, apps)
                "widget" -> Box(
                    Modifier.size(iconSize.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) { Text(cell.widgetKind?.take(1)?.uppercase() ?: "W") }
                else -> Box(Modifier.size(iconSize.dp))
            }
            val count = cell.packageName?.let { badges[it] } ?: 0
            if (count > 0) {
                Box(Modifier.align(Alignment.TopEnd).size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
            }
            if (selected) {
                Box(Modifier.matchParentSize().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)))
            }
        }
        if (showLabels && label.isNotBlank()) {
            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
        }
        if (edit && cell.type != "empty") {
            Text("move", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun AppGlyph(pkg: String, size: Int, shape: String, mono: Boolean) {
    val context = LocalContext.current
    val bmp = remember(pkg) {
        runCatching { context.packageManager.getApplicationIcon(pkg).toBitmap(128, 128).asImageBitmap() }.getOrNull()
    }
    val clip = when (shape) {
        "circle" -> CircleShape
        "square" -> RoundedCornerShape(4.dp)
        "squircle" -> RoundedCornerShape(28.dp)
        else -> RoundedCornerShape(16.dp)
    }
    val filter = if (mono) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null
    if (bmp != null) {
        Image(bmp, null, Modifier.size(size.dp).clip(clip), colorFilter = filter)
    } else {
        Box(Modifier.size(size.dp).clip(clip).background(MaterialTheme.colorScheme.surfaceVariant))
    }
}

@Composable
private fun FolderGlyph(packages: List<String>, size: Int, shape: String, apps: Map<String, LaunchableApp>) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(6.dp),
    ) {
        Column {
            Row {
                packages.take(2).forEach { AppGlyph(it, size / 3, shape, false) }
            }
            Row {
                packages.drop(2).take(2).forEach { AppGlyph(it, size / 3, shape, false) }
            }
        }
    }
}

@Composable
private fun Dock(
    packages: List<String>,
    apps: Map<String, LaunchableApp>,
    shape: String,
    mono: Boolean,
    size: Int,
    badges: Map<String, Int>,
    onClick: (String) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        packages.filter { it.isNotBlank() }.take(6).forEach { pkg ->
            Box(Modifier.clickable { onClick(pkg) }) {
                AppGlyph(pkg, (size * 0.82f).toInt(), shape, mono)
                if ((badges[pkg] ?: 0) > 0) {
                    Box(Modifier.align(Alignment.TopEnd).size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                }
            }
        }
        if (packages.isEmpty()) {
            Text("Pin apps from the drawer", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun WidgetRow(vm: MainViewModel, host: AppWidgetHost?) {
    val session by vm.session.collectAsState()
    val layout by vm.layout.collectAsState()
    val task by vm.currentTask.collectAsState()
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        InfoTile("Focus", if (session.active) "${session.remainingMs / 60000}m" else "Off", Modifier.weight(1f))
        InfoTile("Task", task.ifBlank { "None" }, Modifier.weight(1f))
    }
    val id = layout.systemWidgetId
    if (host != null && id != null) {
        val context = LocalContext.current
        AndroidView(
            factory = { ctx ->
                val info = AppWidgetManager.getInstance(context).getAppWidgetInfo(id)
                if (info != null) host.createView(ctx, id, info) else android.view.View(ctx)
            },
            modifier = Modifier.fillMaxWidth().height(if (layout.systemWidgetLarge) 180.dp else 96.dp),
        )
    }
}

@Composable
private fun InfoTile(label: String, value: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surface).padding(12.dp),
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        Text(value, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PageOverview(count: Int, current: Int, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { index ->
            Box(
                Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (index == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onClose() },
                contentAlignment = Alignment.Center,
            ) { Text("${index + 1}") }
        }
    }
}

@Composable
fun rememberDrag(): Float {
    var x by remember { mutableFloatStateOf(0f) }
    return x
}
