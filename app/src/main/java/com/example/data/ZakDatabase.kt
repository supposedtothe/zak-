package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val projectType: String = ProjectType.DOCUMENT.name,
    val paperSize: String = PaperSize.A4.name,
    val orientation: String = PageOrientation.PORTRAIT.name,
    val customWidthMm: Float = 210f,
    val customHeightMm: Float = 297f,
    val marginMm: Float = 10f,
    val gapMm: Float = 6f,
    val dpi: Int = 300,
    val exportFormat: String = ExportFormat.PDF.name,
    val exportQuality: Int = 92,
    val copies: Int = 1,
    val thumbnailPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "family_members",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("projectId")],
)
data class FamilyMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val fullName: String,
    val relation: String = "فرد",
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "document_items",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("projectId"), Index("memberId")],
)
data class DocumentItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val memberId: Long? = null,
    val docType: String = DocType.NATIONAL_ID.name,
    val customLabel: String = "",
    val side: String = DocumentSide.SINGLE.name,
    val originalPath: String,
    val processedPath: String,
    val widthMm: Float = 85.6f,
    val heightMm: Float = 54.0f,
    val copies: Int = 1,
    val pageIndex: Int = 0,
    val xMm: Float = 10f,
    val yMm: Float = 10f,
    val rotationDeg: Int = 0,
    val sortOrder: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Dao
interface ZakDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: Long): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity): Long

    @Update
    suspend fun updateProject(project: ProjectEntity)

    @Query("UPDATE projects SET title = :title, updatedAt = :now WHERE id = :id")
    suspend fun renameProject(id: Long, title: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectById(id: Long)

    @Query("DELETE FROM projects")
    suspend fun deleteAllProjects()

    @Query("SELECT * FROM family_members WHERE projectId = :projectId ORDER BY sortOrder ASC, id ASC")
    fun observeMembers(projectId: Long): Flow<List<FamilyMemberEntity>>

    @Query("SELECT * FROM family_members WHERE projectId = :projectId ORDER BY sortOrder ASC, id ASC")
    suspend fun getMembers(projectId: Long): List<FamilyMemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: FamilyMemberEntity): Long

    @Update
    suspend fun updateMember(member: FamilyMemberEntity)

    @Delete
    suspend fun deleteMember(member: FamilyMemberEntity)

    @Query("SELECT * FROM document_items WHERE projectId = :projectId ORDER BY sortOrder ASC, id ASC")
    fun observeDocuments(projectId: Long): Flow<List<DocumentItemEntity>>

    @Query("SELECT * FROM document_items ORDER BY updatedAt DESC")
    fun observeAllDocuments(): Flow<List<DocumentItemEntity>>

    @Query("SELECT * FROM document_items WHERE projectId = :projectId ORDER BY sortOrder ASC, id ASC")
    suspend fun getDocuments(projectId: Long): List<DocumentItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(item: DocumentItemEntity): Long

    @Update
    suspend fun updateDocument(item: DocumentItemEntity)

    @Query("DELETE FROM document_items WHERE id = :id")
    suspend fun deleteDocumentById(id: Long)

    @Query("DELETE FROM document_items WHERE memberId = :memberId")
    suspend fun deleteDocumentsByMember(memberId: Long)
}

@Database(
    entities = [ProjectEntity::class, FamilyMemberEntity::class, DocumentItemEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ZakDatabase : RoomDatabase() {
    abstract fun zakDao(): ZakDao

    companion object {
        @Volatile
        private var INSTANCE: ZakDatabase? = null

        fun getInstance(context: Context): ZakDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ZakDatabase::class.java,
                    "zak_doc_pro_local.db",
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
