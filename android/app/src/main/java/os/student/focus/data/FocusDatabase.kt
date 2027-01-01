package os.student.focus.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import os.student.focus.service.LocalLog

@Entity
data class SessionHistoryEntity(
    @PrimaryKey val id: String,
    val startedWallMs: Long,
    val endsWallMs: Long,
    val durationMs: Long,
    val profileId: String,
    val completed: Boolean,
    val endedReason: String,
)

@Entity
data class BlockEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val atWallMs: Long,
    val reason: String,
)

@Entity
data class StudyTaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String,
    val dueWallMs: Long?,
    val done: Boolean,
    val sort: Int,
)

@Entity
data class NoteEntity(
    @PrimaryKey val id: String,
    val body: String,
    val updatedWallMs: Long,
)

@Entity
data class CustomThemeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val json: String,
    val updatedWallMs: Long,
)

@Entity
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val atWallMs: Long,
)

@Entity
data class AppMetaEntity(
    @PrimaryKey val packageName: String,
    val labelOverride: String?,
    val hidden: Boolean,
    val favorite: Boolean,
    val orderIndex: Int,
    val categoryOverride: String?,
)

@Dao
interface SessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SessionHistoryEntity)

    @Query("SELECT * FROM SessionHistoryEntity ORDER BY startedWallMs DESC LIMIT :limit")
    fun recent(limit: Int = 50): Flow<List<SessionHistoryEntity>>

    @Query("SELECT * FROM SessionHistoryEntity WHERE completed = 1 ORDER BY startedWallMs DESC")
    suspend fun completed(): List<SessionHistoryEntity>
}

@Dao
interface BlockEventDao {
    @Insert
    suspend fun insert(entity: BlockEventEntity)

    @Query("SELECT * FROM BlockEventEntity ORDER BY atWallMs DESC LIMIT 100")
    fun recent(): Flow<List<BlockEventEntity>>

    @Query("SELECT COUNT(*) FROM BlockEventEntity WHERE atWallMs >= :since")
    fun countSince(since: Long): Flow<Int>
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM StudyTaskEntity ORDER BY done ASC, sort ASC, dueWallMs ASC")
    fun all(): Flow<List<StudyTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StudyTaskEntity)

    @Query("DELETE FROM StudyTaskEntity WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM NoteEntity ORDER BY updatedWallMs DESC")
    fun all(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: NoteEntity)

    @Query("DELETE FROM NoteEntity WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface ThemeDao {
    @Query("SELECT * FROM CustomThemeEntity ORDER BY updatedWallMs DESC")
    fun all(): Flow<List<CustomThemeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomThemeEntity)

    @Query("DELETE FROM CustomThemeEntity WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM CustomThemeEntity WHERE id = :id")
    suspend fun get(id: String): CustomThemeEntity?
}

@Dao
interface SearchDao {
    @Query("SELECT * FROM SearchHistoryEntity ORDER BY atWallMs DESC LIMIT 12")
    fun recent(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SearchHistoryEntity)

    @Query("DELETE FROM SearchHistoryEntity")
    suspend fun clear()
}

@Dao
interface AppMetaDao {
    @Query("SELECT * FROM AppMetaEntity")
    fun all(): Flow<List<AppMetaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AppMetaEntity)

    @Query("SELECT * FROM AppMetaEntity WHERE packageName = :packageName")
    suspend fun get(packageName: String): AppMetaEntity?
}

@Database(
    entities = [
        SessionHistoryEntity::class,
        BlockEventEntity::class,
        StudyTaskEntity::class,
        NoteEntity::class,
        CustomThemeEntity::class,
        SearchHistoryEntity::class,
        AppMetaEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class FocusDatabase : RoomDatabase() {
    abstract fun sessions(): SessionDao
    abstract fun blocks(): BlockEventDao
    abstract fun tasks(): TaskDao
    abstract fun notes(): NoteDao
    abstract fun themes(): ThemeDao
    abstract fun searches(): SearchDao
    abstract fun appMeta(): AppMetaDao

    companion object {
        @Volatile private var instance: FocusDatabase? = null

        fun get(context: Context): FocusDatabase {
            instance?.let { return it }
            synchronized(this) {
                instance?.let { return it }
                val app = context.applicationContext
                val built = try {
                    build(app)
                } catch (t: Throwable) {
                    LocalLog.e(app, "db", "open failed; resetting", t)
                    app.deleteDatabase("focus.db")
                    build(app)
                }
                instance = built
                return built
            }
        }

        private fun build(context: Context) = Room.databaseBuilder(
            context,
            FocusDatabase::class.java,
            "focus.db",
        ).fallbackToDestructiveMigration(dropAllTables = true).build()
    }
}
