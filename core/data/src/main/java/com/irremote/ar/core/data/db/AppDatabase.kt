package com.irremote.ar.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Database(
    entities = [DeviceEntity::class, CustomCodeEntity::class, ImportedCodeEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun deviceDao(): DeviceDao
    abstract fun customCodeDao(): CustomCodeDao
    abstract fun importedCodeDao(): ImportedCodeDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "ir-remote.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideDeviceDao(database: AppDatabase): DeviceDao = database.deviceDao()

    @Provides
    fun provideCustomCodeDao(database: AppDatabase): CustomCodeDao = database.customCodeDao()

    @Provides
    fun provideImportedCodeDao(database: AppDatabase): ImportedCodeDao = database.importedCodeDao()
}
