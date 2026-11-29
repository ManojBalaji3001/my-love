package com.mb.mylove.di

import android.content.Context
import androidx.room.Room
import com.mb.mylove.data.db.AppDatabase
import com.mb.mylove.services.Analytics
import com.mb.mylove.services.FirebaseAnalyticsSink
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "mylove.db").build()

    @Provides fun personDao(db: AppDatabase) = db.personDao()
    @Provides fun dateDao(db: AppDatabase) = db.dateDao()
    @Provides fun journalDao(db: AppDatabase) = db.journalDao()
    @Provides fun dayLogDao(db: AppDatabase) = db.dayLogDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ServiceModule {
    @Binds
    @Singleton
    abstract fun analytics(impl: FirebaseAnalyticsSink): Analytics
}
