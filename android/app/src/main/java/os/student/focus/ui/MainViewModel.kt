package os.student.focus.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import os.student.focus.FocusApp
import os.student.focus.data.AppMetaEntity
import os.student.focus.data.NoteEntity
import os.student.focus.data.SearchHistoryEntity
import os.student.focus.data.ShieldConfig
import os.student.focus.data.StudyTaskEntity
import os.student.focus.launcher.HomeCell
import os.student.focus.launcher.HomeLayout
import os.student.focus.launcher.HomeLayouts
import os.student.focus.launcher.HomePage
import os.student.focus.launcher.LaunchableApp
import os.student.focus.service.BadgeStore
import os.student.focus.service.PermissionsHealth
import os.student.focus.theme.BuiltInThemes
import os.student.focus.theme.ThemeSpec
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

enum class Screen { Home, Drawer, Dashboard, Focus, Settings, Themes, Blocking, Youtube, Shield }

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val graph = (app as FocusApp).graph
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = true }

    val screen = MutableStateFlow(Screen.Home)
    val editMode = MutableStateFlow(false)
    val overview = MutableStateFlow(false)
    val query = MutableStateFlow("")
    val selected = MutableStateFlow<String?>(null)
    val theme = MutableStateFlow(BuiltInThemes.all.first())
    val layout = MutableStateFlow(HomeLayouts.blank(4, 5))
    val message = MutableStateFlow<String?>(null)
    private val _page = MutableSharedFlow<Int>(extraBufferCapacity = 2)
    val pageNudges = _page.asSharedFlow()

    val apps = graph.launcher.apps
    val session = graph.sessions.status
    val rules = graph.blocks.rules
    val gestures = graph.settings.gestures.stateIn(viewModelScope, SharingStarted.Eagerly, os.student.focus.data.GestureMap())
    val shield = graph.settings.shield.stateIn(viewModelScope, SharingStarted.Eagerly, ShieldConfig())
    val webSearch = graph.settings.webSearch.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val goal = graph.settings.dailyGoalMin.stateIn(viewModelScope, SharingStarted.Eagerly, 120)
    val exam = graph.settings.examWallMs.stateIn(viewModelScope, SharingStarted.Eagerly, 0L)
    val breakMin = graph.settings.breakMin.stateIn(viewModelScope, SharingStarted.Eagerly, 5)
    val currentTask = graph.settings.currentTask.stateIn(viewModelScope, SharingStarted.Eagerly, "")
    val strict = graph.settings.strictSettings.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val filterAlways = graph.settings.filterYoutubeAlways.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val tasks = graph.db.tasks().all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val notes = graph.db.notes().all().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val history = graph.db.sessions().recent().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val searches = graph.db.searches().recent().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val blockEvents = graph.db.blocks().recent().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val customThemes = graph.themes.custom.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val badges: StateFlow<Map<String, Int>> = BadgeStore.counts
    val todayMinutes = MutableStateFlow(0)
    val streak = MutableStateFlow(0)

    private var layoutReady = false
    private var seededDock = false

    init {
        viewModelScope.launch {
            graph.settings.themeId.collect { theme.value = graph.themes.resolve(it) }
        }
        viewModelScope.launch {
            graph.settings.layoutJson.collect { raw ->
                layout.value = if (raw.isBlank()) {
                    HomeLayouts.blank(theme.value.gridColumns, theme.value.gridRows)
                } else {
                    runCatching { json.decodeFromString<HomeLayout>(raw) }.getOrElse { HomeLayouts.blank(4, 5) }
                }
                layoutReady = true
            }
        }
        viewModelScope.launch {
            graph.settings.strictSettings.collect { graph.blocks.strictSettings = it }
        }
        viewModelScope.launch {
            apps.collect { list ->
                if (layoutReady && !seededDock && layout.value.dock.isEmpty() && list.isNotEmpty()) {
                    seededDock = true
                    updateLayout { it.copy(dock = list.take(4).map { app -> app.packageName }) }
                }
            }
        }
        viewModelScope.launch { refreshStats() }
    }

    fun go(screen: Screen) {
        this.screen.value = screen
        if (screen != Screen.Home) editMode.value = false
    }

    fun perform(action: String) {
        when (action) {
            "drawer" -> go(Screen.Drawer)
            "dashboard" -> go(Screen.Dashboard)
            "focus" -> go(Screen.Focus)
            "search" -> { query.value = ""; go(Screen.Drawer) }
            "edit" -> editMode.value = !editMode.value
            "overview" -> overview.value = !overview.value
            "next" -> _page.tryEmit(1)
            "prev" -> _page.tryEmit(-1)
            "none" -> Unit
        }
    }

    fun setQuery(value: String) { query.value = value }

    fun launch(pkg: String) {
        if (editMode.value) {
            selected.value = pkg
            return
        }
        val decision = graph.blocks.evaluate(pkg, apps.value.firstOrNull { it.packageName == pkg }?.category)
        if (decision.block) {
            message.value = "Restricted (${decision.reason})"
            return
        }
        if (!graph.launcher.launch(pkg)) message.value = "Could not open $pkg"
        else go(Screen.Home)
    }

    fun rememberSearch() {
        val q = query.value.trim()
        if (q.isBlank()) return
        viewModelScope.launch { graph.db.searches().upsert(SearchHistoryEntity(q, System.currentTimeMillis())) }
    }

    fun clearSearches() { viewModelScope.launch { graph.db.searches().clear() } }

    fun updateLayout(transform: (HomeLayout) -> HomeLayout) {
        val next = transform(layout.value)
        layout.value = next
        viewModelScope.launch { graph.settings.setLayout(json.encodeToString(HomeLayout.serializer(), next)) }
    }

    fun drop(page: Int, from: Int, to: Int) {
        if (from == to) return
        updateLayout { layout ->
            val pages = layout.pages.toMutableList()
            val pageItem = pages.getOrNull(page) ?: return@updateLayout layout
            val cells = pageItem.cells.toMutableList()
            if (from !in cells.indices || to !in cells.indices) return@updateLayout layout
            val a = cells[from]
            val b = cells[to]
            when {
                a.type == "app" && b.type == "app" && a.packageName != null && a.packageName != b.packageName -> {
                    cells[to] = HomeCell(
                        type = "folder",
                        folderId = UUID.randomUUID().toString(),
                        folderName = "Folder",
                        packages = listOf(b.packageName!!, a.packageName),
                    )
                    cells[from] = HomeCell()
                }
                a.type == "app" && b.type == "folder" && a.packageName != null -> {
                    cells[to] = b.copy(packages = (b.packages + a.packageName).distinct())
                    cells[from] = HomeCell()
                }
                b.type == "empty" -> {
                    cells[to] = a
                    cells[from] = HomeCell()
                }
                else -> {
                    cells[from] = b
                    cells[to] = a
                }
            }
            pages[page] = HomePage(cells)
            layout.copy(pages = pages)
        }
    }

    fun addToHome(pkg: String) {
        updateLayout { layout ->
            val pages = layout.pages.map { it.cells.toMutableList() }.toMutableList()
            for (cells in pages) {
                val idx = cells.indexOfFirst { it.type == "empty" }
                if (idx >= 0) {
                    cells[idx] = HomeCell(type = "app", packageName = pkg)
                    return@updateLayout layout.copy(pages = pages.map { HomePage(it) })
                }
            }
            val extra = MutableList(layout.gridColumns * layout.gridRows) { HomeCell() }
            extra[0] = HomeCell(type = "app", packageName = pkg)
            layout.copy(pages = layout.pages + HomePage(extra))
        }
    }

    fun pinDock(pkg: String) {
        updateLayout { layout ->
            if (pkg in layout.dock || layout.dock.size >= 6) layout
            else layout.copy(dock = layout.dock + pkg)
        }
    }

    fun unpinDock(pkg: String) = updateLayout { it.copy(dock = it.dock.filterNot { p -> p == pkg }) }

    fun renameFolder(page: Int, index: Int, name: String) {
        updateLayout { layout ->
            val pages = layout.pages.toMutableList()
            val cells = pages[page].cells.toMutableList()
            cells[index] = cells[index].copy(folderName = name.trim().ifBlank { "Folder" })
            pages[page] = HomePage(cells)
            layout.copy(pages = pages)
        }
    }

    fun removeCell(page: Int, index: Int) {
        updateLayout { layout ->
            val pages = layout.pages.toMutableList()
            val cells = pages[page].cells.toMutableList()
            cells[index] = HomeCell()
            pages[page] = HomePage(cells)
            layout.copy(pages = pages)
        }
    }

    fun addPage() = updateLayout {
        if (it.pages.size >= 6) it
        else it.copy(pages = it.pages + HomePage(List(it.gridColumns * it.gridRows) { HomeCell() }))
    }

    fun setGrid(columns: Int, rows: Int) = updateLayout { HomeLayouts.reflow(it, columns, rows) }

    fun setLabels(show: Boolean) = updateLayout { it.copy(showLabels = show) }
    fun setIconSize(size: Int) = updateLayout { it.copy(iconSizeDp = size.coerceIn(40, 72)) }
    fun setSpacing(space: Int) = updateLayout { it.copy(spacingDp = space.coerceIn(4, 28)) }
    fun setWallpaper(path: String?, blur: Int) = updateLayout { it.copy(wallpaperPath = path, wallpaperBlur = blur.coerceIn(0, 24)) }
    fun setSystemWidget(id: Int?, large: Boolean) = updateLayout { it.copy(systemWidgetId = id, systemWidgetLarge = large) }

    fun toggleMeta(pkg: String, hidden: Boolean? = null, favorite: Boolean? = null, label: String? = null, category: String? = null) {
        viewModelScope.launch {
            graph.launcher.update(pkg) { current ->
                current.copy(
                    hidden = hidden ?: current.hidden,
                    favorite = favorite ?: current.favorite,
                    labelOverride = label ?: current.labelOverride,
                    categoryOverride = category ?: current.categoryOverride,
                )
            }
        }
    }

    fun reorderApps(packages: List<String>) {
        viewModelScope.launch {
            packages.forEachIndexed { index, pkg ->
                graph.launcher.update(pkg) { it.copy(orderIndex = index) }
            }
        }
    }

    fun applyTheme(id: String) {
        viewModelScope.launch {
            graph.settings.setTheme(id)
            val spec = graph.themes.resolve(id)
            theme.value = spec
            updateLayout { HomeLayouts.reflow(it, spec.gridColumns, spec.gridRows).copy(iconSizeDp = spec.iconSizeDp, spacingDp = spec.spacingDp) }
        }
    }

    fun saveCustom(spec: ThemeSpec) {
        viewModelScope.launch {
            val stored = graph.themes.save(spec.copy(builtIn = false, id = spec.id.ifBlank { "custom-${UUID.randomUUID()}" }))
            graph.settings.setTheme(stored.id)
        }
    }

    fun duplicateTheme(spec: ThemeSpec) {
        viewModelScope.launch {
            val stored = graph.themes.save(spec.copy(builtIn = true))
            graph.settings.setTheme(stored.id)
        }
    }

    fun deleteTheme(id: String) {
        viewModelScope.launch {
            graph.themes.delete(id)
            if (theme.value.id == id) graph.settings.setTheme("matte-graphite")
        }
    }

    fun importTheme(text: String) {
        val parsed = graph.themes.import(text)
        parsed.onSuccess { saveCustom(it.copy(id = "custom-${UUID.randomUUID()}")) }
        parsed.onFailure { message.value = it.message }
    }

    fun exportTheme(): String = graph.themes.export(theme.value)

    fun startFocus(minutes: Int) {
        viewModelScope.launch {
            val profile = rules.value.focusProfiles.firstOrNull()?.id ?: "study"
            graph.sessions.start(minutes * 60_000L, profile)
            os.student.focus.service.FocusSessionService.start(getApplication())
            refreshStats()
            go(Screen.Home)
        }
    }

    fun stopFocus() {
        viewModelScope.launch {
            graph.sessions.complete("stopped")
            os.student.focus.service.FocusSessionService.stop(getApplication())
            refreshStats()
        }
    }

    fun applyRules(text: String) {
        val result = graph.blocks.applyJson(text)
        message.value = if (result.ok) "Rules saved" else "Rules rejected: ${result.error}"
    }

    fun exportRules() = graph.blocks.exportJson()

    fun mutateRules(transform: (os.student.focus.core.StudentRules) -> os.student.focus.core.StudentRules) {
        graph.blocks.update(transform(rules.value))
    }

    fun setGesture(which: String, action: String) { viewModelScope.launch { graph.settings.setGesture(which, action) } }
    fun setGoal(min: Int) { viewModelScope.launch { graph.settings.setGoal(min) } }
    fun setExam(ms: Long) { viewModelScope.launch { graph.settings.setExam(ms) } }
    fun setBreak(min: Int) { viewModelScope.launch { graph.settings.setBreak(min) } }
    fun setCurrentTask(title: String) { viewModelScope.launch { graph.settings.setCurrentTask(title) } }
    fun setStrict(v: Boolean) { viewModelScope.launch { graph.settings.setStrictSettings(v) } }
    fun setFilterAlways(v: Boolean) { viewModelScope.launch { graph.settings.setFilterYoutubeAlways(v) } }
    fun setWeb(v: Boolean) { viewModelScope.launch { graph.settings.setWebSearch(v) } }
    fun setShield(config: ShieldConfig) { viewModelScope.launch { graph.settings.setShield(config) } }

    fun addTask(title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            graph.db.tasks().upsert(StudyTaskEntity(UUID.randomUUID().toString(), title.trim(), "", null, false, tasks.value.size))
            if (currentTask.value.isBlank()) graph.settings.setCurrentTask(title.trim())
        }
    }

    fun toggleTask(id: String, done: Boolean) {
        viewModelScope.launch {
            val task = tasks.value.firstOrNull { it.id == id } ?: return@launch
            graph.db.tasks().upsert(task.copy(done = done))
        }
    }

    fun addNote(body: String) {
        if (body.isBlank()) return
        viewModelScope.launch {
            graph.db.notes().upsert(NoteEntity(UUID.randomUUID().toString(), body.trim(), System.currentTimeMillis()))
        }
    }

    fun deleteNote(id: String) { viewModelScope.launch { graph.db.notes().delete(id) } }

    fun recentApps(): List<LaunchableApp> {
        val order = graph.launcher.recentPackages()
        if (order.isEmpty()) return emptyList()
        val byPkg = apps.value.associateBy { it.packageName }
        return order.mapNotNull { byPkg[it] }
    }

    fun health(): Map<String, Boolean> {
        val ctx = getApplication<Application>()
        return mapOf(
            "Accessibility" to PermissionsHealth.accessibilityEnabled(ctx),
            "Overlay" to PermissionsHealth.canOverlay(ctx),
            "Battery unrestricted" to PermissionsHealth.ignoringBattery(ctx),
            "Usage access" to PermissionsHealth.usageGranted(ctx),
            "Device owner" to os.student.focus.blocking.ManagedMode.isDeviceOwner(ctx),
        )
    }

    suspend fun refreshStats() {
        val done = graph.db.sessions().completed()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now()
        todayMinutes.value = done.filter {
            Instant.ofEpochMilli(it.startedWallMs).atZone(zone).toLocalDate() == today
        }.sumOf { ((it.endsWallMs - it.startedWallMs) / 60000L).toInt() }
        val days = done.map { Instant.ofEpochMilli(it.startedWallMs).atZone(zone).toLocalDate() }.toSet()
        var cursor = if (today in days) today else today.minusDays(1)
        var count = 0
        while (cursor in days) {
            count++
            cursor = cursor.minusDays(1)
        }
        streak.value = count
    }

    fun copyWallpaper(uri: Uri): String? = runCatching {
        val dir = java.io.File(getApplication<Application>().filesDir, "wall").apply { mkdirs() }
        val dest = java.io.File(dir, "wall.jpg")
        getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { input.copyTo(it) }
        }
        dest.absolutePath
    }.getOrNull()

    fun copyShield(uri: Uri) {
        runCatching {
            val dest = java.io.File(getApplication<Application>().filesDir, "shield.png")
            getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { input.copyTo(it) }
            }
            setShield(shield.value.copy(style = "CUSTOM"))
        }
    }

    fun readText(uri: Uri): String? = runCatching {
        getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
    }.getOrNull()

    fun appMetaSeed(pkg: String) = AppMetaEntity(pkg, null, false, false, Int.MAX_VALUE, null)
}
