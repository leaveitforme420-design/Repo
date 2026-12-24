package com.example.data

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
import com.example.model.StarterData
import com.example.model.Workspace
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val payloadJson: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Dao
interface WorkspaceDao {
    @Query("SELECT * FROM workspaces ORDER BY updatedAtMs ASC")
    fun observeAll(): Flow<List<WorkspaceEntity>>

    @Query("SELECT COUNT(*) FROM workspaces")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WorkspaceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<WorkspaceEntity>)

    @Query("DELETE FROM workspaces WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(entities = [WorkspaceEntity::class], version = 1, exportSchema = false)
abstract class StudioDatabase : RoomDatabase() {
    abstract fun workspaceDao(): WorkspaceDao

    companion object {
        @Volatile
        private var INSTANCE: StudioDatabase? = null

        fun getInstance(context: Context): StudioDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudioDatabase::class.java,
                    "crosspost_studio_offline.db"
                ).build().also { INSTANCE = it }
            }
    }
}

class StudioRepository(private val dao: WorkspaceDao) {
    val workspacesFlow: Flow<List<Workspace>> = dao.observeAll().map { entities ->
        entities.mapNotNull { StudioUtils.jsonToWorkspace(it.payloadJson) }
    }

    suspend fun seedIfEmpty() {
        if (dao.count() == 0) {
            val baseTime = System.currentTimeMillis()
            val entities = StarterData.initialWorkspaces.mapIndexed { idx, ws ->
                WorkspaceEntity(
                    id = ws.id,
                    name = ws.name,
                    payloadJson = StudioUtils.workspaceToJson(ws),
                    updatedAtMs = baseTime + idx
                )
            }
            dao.upsertAll(entities)
        }
    }

    suspend fun saveWorkspace(workspace: Workspace) {
        dao.upsert(
            WorkspaceEntity(
                id = workspace.id,
                name = workspace.name,
                payloadJson = StudioUtils.workspaceToJson(workspace),
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteWorkspace(id: String) {
        dao.deleteById(id)
    }
}
