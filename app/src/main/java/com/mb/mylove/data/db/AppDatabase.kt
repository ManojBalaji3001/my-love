package com.mb.mylove.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [PersonEntity::class, DateEntity::class, JournalEntryEntity::class, DayLogEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao
    abstract fun dateDao(): DateDao
    abstract fun journalDao(): JournalDao
    abstract fun dayLogDao(): DayLogDao
}
