package os.student.focus.theme

import kotlinx.serialization.json.Json
import os.student.focus.data.CustomThemeEntity
import os.student.focus.data.FocusDatabase
import java.util.UUID

class ThemeRepository(private val db: FocusDatabase) {
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }
    val custom = db.themes().all()

    fun builtIns() = BuiltInThemes.all

    suspend fun resolve(id: String): ThemeSpec {
        BuiltInThemes.byId(id)?.let { return it }
        val row = db.themes().get(id) ?: return BuiltInThemes.all.first()
        return runCatching { json.decodeFromString<ThemeSpec>(row.json) }.getOrElse { BuiltInThemes.all.first() }
    }

    suspend fun save(spec: ThemeSpec): ThemeSpec {
        val stored = if (spec.builtIn) spec.copy(id = "custom-${UUID.randomUUID()}", builtIn = false, name = spec.name + " copy") else spec
        db.themes().upsert(
            CustomThemeEntity(
                id = stored.id,
                name = stored.name,
                json = json.encodeToString(ThemeSpec.serializer(), stored),
                updatedWallMs = System.currentTimeMillis(),
            ),
        )
        return stored
    }

    suspend fun delete(id: String) {
        if (BuiltInThemes.byId(id) != null) return
        db.themes().delete(id)
    }

    fun export(spec: ThemeSpec): String = json.encodeToString(ThemeSpec.serializer(), spec)

    fun import(text: String): Result<ThemeSpec> = runCatching {
        val spec = json.decodeFromString<ThemeSpec>(text)
        require(spec.name.isNotBlank())
        require(spec.radiusDp in 0..40)
        require(spec.gridColumns in 3..6)
        require(spec.gridRows in 4..7)
        require(spec.iconShape in setOf("rounded", "circle", "squircle", "square"))
        spec.copy(builtIn = false, id = spec.id.ifBlank { "custom-${UUID.randomUUID()}" })
    }
}
