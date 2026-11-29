package com.mb.mylove.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {
    @Query("SELECT * FROM people ORDER BY type, createdAt")
    fun observeAll(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people WHERE id = :id")
    fun observe(id: Long): Flow<PersonEntity?>

    @Query("SELECT * FROM people WHERE id = :id")
    suspend fun get(id: Long): PersonEntity?

    @Query("SELECT * FROM people WHERE type = 'PARTNER' LIMIT 1")
    fun observePartner(): Flow<PersonEntity?>

    @Query("SELECT * FROM people WHERE type = 'PARTNER' LIMIT 1")
    suspend fun getPartner(): PersonEntity?

    @Insert
    suspend fun insert(person: PersonEntity): Long

    @Update
    suspend fun update(person: PersonEntity)

    @Delete
    suspend fun delete(person: PersonEntity)
}

@Dao
interface DateDao {
    @Query("SELECT * FROM dates ORDER BY epochDay")
    fun observeAll(): Flow<List<DateEntity>>

    @Query("SELECT * FROM dates")
    suspend fun getAll(): List<DateEntity>

    @Query("SELECT * FROM dates WHERE personId = :personId ORDER BY epochDay")
    fun observeForPerson(personId: Long): Flow<List<DateEntity>>

    @Query("SELECT * FROM dates WHERE personId = :personId AND type = 'TOGETHER_SINCE' LIMIT 1")
    fun observeTogetherSince(personId: Long): Flow<DateEntity?>

    @Insert
    suspend fun insert(date: DateEntity): Long

    @Delete
    suspend fun delete(date: DateEntity)

    @Query("DELETE FROM dates WHERE personId = :personId")
    suspend fun deleteForPerson(personId: Long)
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries WHERE personId = :personId ORDER BY epochDay DESC")
    fun observeForPerson(personId: Long): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE personId = :personId AND epochDay = :epochDay")
    suspend fun get(personId: Long, epochDay: Long): JournalEntryEntity?

    @Query("SELECT epochDay FROM journal_entries")
    fun observeAllDays(): Flow<List<Long>>

    @Query("SELECT COUNT(*) FROM journal_entries WHERE epochDay = :epochDay")
    fun observeCountOn(epochDay: Long): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: JournalEntryEntity): Long

    @Delete
    suspend fun delete(entry: JournalEntryEntity)

    @Query("SELECT * FROM journal_entries WHERE personId = :personId")
    suspend fun getForPerson(personId: Long): List<JournalEntryEntity>

    @Query("DELETE FROM journal_entries WHERE personId = :personId")
    suspend fun deleteForPerson(personId: Long)
}

@Dao
interface DayLogDao {
    @Query("SELECT * FROM day_logs WHERE epochDay = :epochDay")
    fun observe(epochDay: Long): Flow<DayLogEntity?>

    @Query("SELECT * FROM day_logs WHERE epochDay = :epochDay")
    suspend fun get(epochDay: Long): DayLogEntity?

    @Query("SELECT * FROM day_logs")
    fun observeAll(): Flow<List<DayLogEntity>>

    @Upsert
    suspend fun upsert(log: DayLogEntity)
}
