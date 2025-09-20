package jp.hotdrop.hospim.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import jp.hotdrop.hospim.repository.local.HospimDatabase
import jp.hotdrop.hospim.repository.local.dao.DailyRecordDao
import jp.hotdrop.hospim.repository.local.dao.HospitalDao
import jp.hotdrop.hospim.repository.local.dao.MedicineDao

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideHospimDatabase(
        @ApplicationContext context: Context
    ): HospimDatabase = Room.databaseBuilder(
        context,
        HospimDatabase::class.java,
        DATABASE_NAME
    ).fallbackToDestructiveMigration(false)
        .build()

    @Provides
    @Singleton
    fun provideDailyRecordDao(database: HospimDatabase): DailyRecordDao = database.dailyRecordDao()

    @Provides
    @Singleton
    fun provideMedicineDao(database: HospimDatabase): MedicineDao = database.medicineDao()

    @Provides
    @Singleton
    fun provideHospitalDao(database: HospimDatabase): HospitalDao = database.hospitalDao()

    private const val DATABASE_NAME = "hospim.db"
}
