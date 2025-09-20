package jp.hotdrop.hospim.repository.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import jp.hotdrop.hospim.repository.local.converter.DailyRecordTypeConverters
import jp.hotdrop.hospim.repository.local.dao.DailyRecordDao
import jp.hotdrop.hospim.repository.local.dao.HospitalDao
import jp.hotdrop.hospim.repository.local.dao.MedicineDao
import jp.hotdrop.hospim.repository.local.entities.DailyRecordEntity
import jp.hotdrop.hospim.repository.local.entities.HospitalEntity
import jp.hotdrop.hospim.repository.local.entities.MedicineEntity

@Database(
    entities = [
        DailyRecordEntity::class,
        MedicineEntity::class,
        HospitalEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(DailyRecordTypeConverters::class)
abstract class HospimDatabase : RoomDatabase() {
    abstract fun dailyRecordDao(): DailyRecordDao

    abstract fun medicineDao(): MedicineDao

    abstract fun hospitalDao(): HospitalDao
}
