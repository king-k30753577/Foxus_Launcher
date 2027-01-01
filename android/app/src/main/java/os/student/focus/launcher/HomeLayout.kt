package os.student.focus.launcher

import kotlinx.serialization.Serializable

@Serializable
data class HomeCell(
    val type: String = "empty",
    val packageName: String? = null,
    val label: String? = null,
    val folderId: String? = null,
    val folderName: String? = null,
    val packages: List<String> = emptyList(),
    val widgetKind: String? = null,
    val appWidgetId: Int? = null,
    val spanX: Int = 1,
    val spanY: Int = 1,
)

@Serializable
data class HomePage(val cells: List<HomeCell>)

@Serializable
data class HomeLayout(
    val gridColumns: Int = 4,
    val gridRows: Int = 5,
    val pages: List<HomePage> = listOf(HomePage(List(20) { HomeCell() })),
    val dock: List<String> = emptyList(),
    val showLabels: Boolean = true,
    val iconSizeDp: Int = 52,
    val spacingDp: Int = 12,
    val wallpaperPath: String? = null,
    val wallpaperBlur: Int = 0,
    val systemWidgetId: Int? = null,
    val systemWidgetLarge: Boolean = false,
    val showWidgetRow: Boolean = true,
)

object HomeLayouts {
    fun blank(columns: Int, rows: Int, pages: Int = 2): HomeLayout {
        val count = columns.coerceIn(3, 6) * rows.coerceIn(4, 7)
        return HomeLayout(
            gridColumns = columns.coerceIn(3, 6),
            gridRows = rows.coerceIn(4, 7),
            pages = List(pages.coerceIn(1, 6)) { HomePage(List(count) { HomeCell() }) },
        )
    }

    fun reflow(layout: HomeLayout, columns: Int, rows: Int): HomeLayout {
        val cols = columns.coerceIn(3, 6)
        val rws = rows.coerceIn(4, 7)
        val capacity = cols * rws
        val items = layout.pages.flatMap { it.cells }.filter { it.type != "empty" && it.type != "span" }
        if (items.isEmpty()) return layout.copy(gridColumns = cols, gridRows = rws, pages = listOf(HomePage(List(capacity) { HomeCell() })))
        val pages = items.chunked(capacity).map { chunk ->
            HomePage(chunk + List(capacity - chunk.size) { HomeCell() })
        }
        return layout.copy(gridColumns = cols, gridRows = rws, pages = pages)
    }
}
