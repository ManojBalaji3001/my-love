package com.mb.mylove.data

import com.mb.mylove.data.db.DayLogDao
import com.mb.mylove.data.db.DayLogEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/** Reads and updates what the user recorded about a single day. Every field is private to the phone. */
@Singleton
class DayRepository @Inject constructor(private val dao: DayLogDao) {
    fun observe(epochDay: Long): Flow<DayLogEntity?> = dao.observe(epochDay)

    fun observeAll(): Flow<List<DayLogEntity>> = dao.observeAll()

    suspend fun setMet(epochDay: Long, met: Boolean) = update(epochDay) { it.copy(met = met) }

    suspend fun setFeltLoved(epochDay: Long, feltLoved: Boolean) = update(epochDay) { it.copy(feltLoved = feltLoved) }

    suspend fun setMood(epochDay: Long, mood: String) = update(epochDay) { it.copy(mood = mood) }

    suspend fun setAnswer(epochDay: Long, answer: String) = update(epochDay) { it.copy(answer = answer.trim().ifEmpty { null }) }

    private suspend fun update(epochDay: Long, change: (DayLogEntity) -> DayLogEntity) {
        dao.upsert(change(dao.get(epochDay) ?: DayLogEntity(epochDay)))
    }
}
