package com.goflowstudio.core.data.project

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val idea: String,
    @ColumnInfo(name = "profile_id") val profileId: String?,
    val format: String,
    @ColumnInfo(name = "duration_seconds") val durationSeconds: Int,
    val language: String,
    val state: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

/** A reference image copied into a project's folder. */
@Entity(tableName = "project_references", indices = [Index("project_id")])
data class ReferenceEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "project_id") val projectId: String,
    @ColumnInfo(name = "file_name") val fileName: String,
    @ColumnInfo(name = "mime_type") val mimeType: String,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    @ColumnInfo(name = "added_at") val addedAt: Long,
)

data class ProjectRow(
    @Embedded val project: ProjectEntity,
    @ColumnInfo(name = "reference_count") val referenceCount: Int,
)

@Dao
interface ProjectDao {
    @Query("SELECT p.*, (SELECT COUNT(*) FROM project_references r WHERE r.project_id = p.id) AS reference_count FROM projects p ORDER BY p.updated_at DESC")
    fun observeAll(): Flow<List<ProjectRow>>

    @Query("SELECT p.*, (SELECT COUNT(*) FROM project_references r WHERE r.project_id = p.id) AS reference_count FROM projects p WHERE p.id = :id")
    fun observe(id: String): Flow<ProjectRow?>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun get(id: String): ProjectEntity?

    @Insert
    suspend fun insert(project: ProjectEntity)

    @Update
    suspend fun update(project: ProjectEntity): Int

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectRow(id: String): Int

    @Query("DELETE FROM project_references WHERE project_id = :projectId")
    suspend fun deleteReferencesOf(projectId: String)

    @Transaction
    suspend fun deleteProject(id: String): Int {
        deleteReferencesOf(id)
        return deleteProjectRow(id)
    }

    @Insert
    suspend fun insertReference(reference: ReferenceEntity)

    @Query("SELECT * FROM project_references WHERE project_id = :projectId ORDER BY added_at, id")
    fun observeReferences(projectId: String): Flow<List<ReferenceEntity>>

    @Query("SELECT * FROM project_references WHERE project_id = :projectId ORDER BY added_at, id")
    suspend fun references(projectId: String): List<ReferenceEntity>

    @Query("SELECT * FROM project_references WHERE id = :id")
    suspend fun reference(id: String): ReferenceEntity?

    @Query("DELETE FROM project_references WHERE id = :id")
    suspend fun deleteReference(id: String): Int
}

@Database(entities = [ProjectEntity::class, ReferenceEntity::class], version = 1, exportSchema = true)
abstract class GoFlowDatabase : RoomDatabase() {
    abstract fun projects(): ProjectDao

    companion object {
        fun create(context: Context): GoFlowDatabase =
            Room.databaseBuilder(context.applicationContext, GoFlowDatabase::class.java, "goflow.db").build()

        /** For tests. */
        fun inMemory(context: Context): GoFlowDatabase =
            Room.inMemoryDatabaseBuilder(context.applicationContext, GoFlowDatabase::class.java).build()
    }
}
