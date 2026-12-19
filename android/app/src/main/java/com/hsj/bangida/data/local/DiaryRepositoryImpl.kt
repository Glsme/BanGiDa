package com.hsj.bangida.data.local

import com.hsj.bangida.domain.model.Category
import com.hsj.bangida.domain.model.DiaryEntry
import com.hsj.bangida.domain.repository.DiaryRepository
import com.hsj.bangida.domain.util.DateFormats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DiaryRepositoryImpl(private val dao: DiaryDao) : DiaryRepository {
    override fun observeByDay(dayMillis: Long): Flow<List<DiaryEntry>> =
        dao.observeRange(DateFormats.startOfDay(dayMillis), DateFormats.endOfDay(dayMillis))
            .map { list -> list.map { it.toDomain() } }

    override fun observeByCategory(category: Category): Flow<List<DiaryEntry>> =
        dao.observeByType(category.raw).map { list -> list.map { it.toDomain() } }

    override fun observeEventDays(): Flow<Set<Long>> =
        dao.observeDates().map { dates -> dates.mapTo(HashSet()) { DateFormats.startOfDay(it) } }

    override suspend fun fetchByCategory(category: Category): List<DiaryEntry> =
        dao.fetchByType(category.raw).map { it.toDomain() }

    override suspend fun findById(id: String): DiaryEntry? = dao.findById(id)?.toDomain()

    override suspend fun save(entry: DiaryEntry) = dao.insert(DiaryEntity.fromDomain(entry))

    override suspend fun update(entry: DiaryEntry) = dao.update(DiaryEntity.fromDomain(entry))

    override suspend fun delete(entry: DiaryEntry) = dao.delete(DiaryEntity.fromDomain(entry))

    override suspend fun replaceAll(entries: List<DiaryEntry>) = dao.replaceAll(entries.map(DiaryEntity::fromDomain))

    override suspend fun deleteAll() = dao.deleteAll()
}
