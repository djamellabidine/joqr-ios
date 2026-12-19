// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.data.repository

import com.joqr.app.data.local.DesignDao
import com.joqr.app.data.local.DesignEntity
import com.joqr.app.data.local.JsonConverters
import com.joqr.app.data.qr.ExportManager
import com.joqr.app.data.qr.LogoImageLoader
import com.joqr.app.data.qr.QrRenderEngine
import com.joqr.app.domain.model.Design
import com.joqr.app.domain.model.QrRenderRequest
import com.joqr.app.domain.repository.DesignRepository
import com.joqr.app.domain.usecase.BuildQrPayloadUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DesignRepositoryImpl @Inject constructor(
    private val dao: DesignDao,
    private val json: JsonConverters,
    private val exportManager: ExportManager,
    private val logoImageLoader: LogoImageLoader,
    private val renderEngine: QrRenderEngine,
    private val buildPayload: BuildQrPayloadUseCase
) : DesignRepository {
    override fun observeDesigns(): Flow<List<Design>> = dao.observeAll().map { list -> list.map { it.toDomain() } }
    override fun observeFavorites(): Flow<List<Design>> = dao.observeFavorites().map { list -> list.map { it.toDomain() } }

    override suspend fun getDesign(id: Long): Design? = dao.findById(id)?.toDomain()

    override suspend fun saveDesign(design: Design): Long {
        val now = System.currentTimeMillis()
        val entity = DesignEntity(
            id = design.id,
            name = design.name,
            contentType = design.content.type.name,
            contentJson = json.contentToJson(design.content),
            styleJson = json.styleToJson(design.style),
            thumbnailPath = design.thumbnailPath,
            isFavorite = design.isFavorite,
            createdAt = if (design.createdAt == 0L) now else design.createdAt,
            updatedAt = now
        )
        val id = if (entity.id == 0L) dao.insert(entity) else { dao.update(entity); entity.id }
        generateThumbnail(id, design)
        return id
    }

    override suspend fun deleteDesign(design: Design) {
        exportManager.deleteThumbnail(design.thumbnailPath)
        dao.deleteById(design.id)
    }

    override suspend fun deleteAllDesigns() {
        dao.listThumbnailPaths().forEach { exportManager.deleteThumbnail(it) }
        dao.deleteAll()
    }

    override suspend fun setFavorite(id: Long, favorite: Boolean) {
        dao.findById(id)?.copy(isFavorite = favorite, updatedAt = System.currentTimeMillis())?.let { dao.update(it) }
    }

    override suspend fun duplicateDesign(id: Long): Long? {
        val original = getDesign(id) ?: return null
        return saveDesign(original.copy(id = 0L, name = "${original.name} copy", isFavorite = false))
    }

    private suspend fun generateThumbnail(id: Long, design: Design) {
        val logo = logoImageLoader.load(design.style.logo)
        val request = QrRenderRequest(buildPayload(design.content), design.style)
        val bitmap = renderEngine.render(request, 320, logo)
        try {
            val path = exportManager.saveThumbnail(bitmap, id)
            dao.findById(id)?.copy(thumbnailPath = path)?.let { dao.update(it) }
        } finally {
            bitmap.recycle()
        }
    }

    private fun DesignEntity.toDomain() = Design(
        id = id,
        name = name,
        content = json.jsonToContent(contentJson),
        style = json.jsonToStyle(styleJson),
        thumbnailPath = thumbnailPath,
        isFavorite = isFavorite,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
