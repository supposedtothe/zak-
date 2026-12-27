package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class ZakRepository(private val context: Context, private val dao: ZakDao) {
    val projects: Flow<List<ProjectEntity>> = dao.observeProjects()
    val allDocuments: Flow<List<DocumentItemEntity>> = dao.observeAllDocuments()

    val docsDir: File
        get() = File(context.filesDir, "zak_docs").apply { if (!exists()) mkdirs() }

    val exportsDir: File
        get() = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }

    val cameraDir: File
        get() = File(context.cacheDir, "camera").apply { if (!exists()) mkdirs() }

    fun observeMembers(projectId: Long): Flow<List<FamilyMemberEntity>> = dao.observeMembers(projectId)
    fun observeDocuments(projectId: Long): Flow<List<DocumentItemEntity>> = dao.observeDocuments(projectId)

    suspend fun getProjectById(id: Long): ProjectEntity? = dao.getProjectById(id)
    suspend fun getMembers(projectId: Long): List<FamilyMemberEntity> = dao.getMembers(projectId)
    suspend fun getDocuments(projectId: Long): List<DocumentItemEntity> = dao.getDocuments(projectId)

    suspend fun createProject(
        title: String,
        type: ProjectType,
        paperSize: PaperSize = PaperSize.A4,
        orientation: PageOrientation = PageOrientation.PORTRAIT,
        marginMm: Float = 10f,
        gapMm: Float = 6f,
        dpi: Int = 300,
        thumbnailPath: String? = null,
    ): Long {
        val now = System.currentTimeMillis()
        return dao.insertProject(
            ProjectEntity(
                title = title,
                projectType = type.name,
                paperSize = paperSize.name,
                orientation = orientation.name,
                marginMm = marginMm,
                gapMm = gapMm,
                dpi = dpi,
                thumbnailPath = thumbnailPath,
                createdAt = now,
                updatedAt = now,
            )
        )
    }

    suspend fun updateProject(project: ProjectEntity) {
        dao.updateProject(project.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun renameProject(id: Long, newTitle: String) {
        dao.renameProject(id, newTitle.trim())
    }

    suspend fun deleteProject(id: Long) = withContext(Dispatchers.IO) {
        val docs = dao.getDocuments(id)
        dao.deleteProjectById(id)
        docs.forEach { doc ->
            deleteFileQuietly(doc.processedPath)
            if (doc.originalPath != doc.processedPath) {
                deleteFileQuietly(doc.originalPath)
            }
        }
    }

    suspend fun addMember(projectId: Long, name: String, relation: String, sortOrder: Int): Long {
        return dao.insertMember(
            FamilyMemberEntity(
                projectId = projectId,
                fullName = name.trim(),
                relation = relation.trim(),
                sortOrder = sortOrder,
            )
        )
    }

    suspend fun updateMember(member: FamilyMemberEntity) = dao.updateMember(member)

    suspend fun deleteMember(member: FamilyMemberEntity) = withContext(Dispatchers.IO) {
        dao.deleteDocumentsByMember(member.id)
        dao.deleteMember(member)
    }

    suspend fun addDocument(item: DocumentItemEntity): Long {
        val id = dao.insertDocument(item)
        dao.getProjectById(item.projectId)?.let { project ->
            dao.updateProject(
                project.copy(
                    thumbnailPath = item.processedPath,
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
        return id
    }

    suspend fun updateDocument(item: DocumentItemEntity) {
        dao.updateDocument(item.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteDocument(item: DocumentItemEntity) = withContext(Dispatchers.IO) {
        dao.deleteDocumentById(item.id)
        deleteFileQuietly(item.processedPath)
        if (item.originalPath != item.processedPath) {
            deleteFileQuietly(item.originalPath)
        }
    }

    suspend fun clearTempCache(): Long = withContext(Dispatchers.IO) {
        var freed = 0L
        listOf(exportsDir, cameraDir).forEach { dir ->
            dir.listFiles()?.forEach { f ->
                freed += f.length()
                f.delete()
            }
        }
        freed
    }

    suspend fun getStorageUsageBytes(): Pair<Long, Long> = withContext(Dispatchers.IO) {
        val docsBytes = docsDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val cacheBytes = (exportsDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }) +
            (cameraDir.walkTopDown().filter { it.isFile }.sumOf { it.length() })
        docsBytes to cacheBytes
    }

    suspend fun wipeAllLocalData() = withContext(Dispatchers.IO) {
        dao.deleteAllProjects()
        docsDir.listFiles()?.forEach { it.deleteRecursively() }
        exportsDir.listFiles()?.forEach { it.deleteRecursively() }
        cameraDir.listFiles()?.forEach { it.deleteRecursively() }
    }

    private fun deleteFileQuietly(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val file = File(path)
            if (file.exists() && file.absolutePath.startsWith(context.filesDir.absolutePath)) {
                file.delete()
            }
        } catch (_: Exception) {
        }
    }
}
