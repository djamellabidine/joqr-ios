// Copyright © 2026 Djamel Labidine. All rights reserved.

package com.joqr.app.data.repository

import com.joqr.app.data.local.ScanDao
import com.joqr.app.data.local.ScanEntity
import com.joqr.app.domain.model.ScanRecord
import com.joqr.app.domain.repository.ScanRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScanRepositoryImpl @Inject constructor(private val dao: ScanDao) : ScanRepository {
    override fun observeHistory(): Flow<List<ScanRecord>> = dao.observeAll().map { list ->
        list.map { ScanRecord(it.id, it.value, it.format, it.timestamp) }
    }

    override suspend fun add(record: ScanRecord) {
        dao.insert(ScanEntity(value = record.value, format = record.format, timestamp = record.timestamp))
    }

    override suspend fun delete(id: Long) = dao.deleteById(id)

    override suspend fun clear() = dao.clear()
}
