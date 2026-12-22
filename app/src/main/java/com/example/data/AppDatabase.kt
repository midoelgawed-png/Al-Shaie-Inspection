package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ManufacturerEntity::class,
        CustomerEntity::class,
        VehicleTypeEntity::class,
        MasterTechnicianEntity::class,
        VehicleEntity::class,
        InspectionReportEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun manufacturerDao(): ManufacturerDao
    abstract fun customerDao(): CustomerDao
    abstract fun vehicleTypeDao(): VehicleTypeDao
    abstract fun masterTechnicianDao(): MasterTechnicianDao
    abstract fun vehicleDao(): VehicleDao
    abstract fun reportDao(): InspectionReportDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `manufacturers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nameAr` TEXT NOT NULL,
                        `nameEn` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL DEFAULT 1,
                        `isDefault` INTEGER NOT NULL DEFAULT 0,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `customers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nameAr` TEXT NOT NULL,
                        `nameEn` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL DEFAULT 1,
                        `isDefault` INTEGER NOT NULL DEFAULT 0,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `vehicle_types` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nameAr` TEXT NOT NULL,
                        `nameEn` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL DEFAULT 1,
                        `isDefault` INTEGER NOT NULL DEFAULT 0,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `technicians` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nameAr` TEXT NOT NULL,
                        `nameEn` TEXT NOT NULL,
                        `jobTitleAr` TEXT NOT NULL,
                        `jobTitleEn` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL DEFAULT 1,
                        `isDefault` INTEGER NOT NULL DEFAULT 0,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )"""
                )

                // Additive columns on vehicles (preserving all existing rows!)
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `manufacturerId` INTEGER")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `makeAr` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `makeEn` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `odometerReading` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `customerId` INTEGER")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `customerName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `customerNameAr` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `customerNameEn` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `vehicleTypeId` INTEGER")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `vehicleTypeName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `vehicleTypeNameAr` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `vehicles` ADD COLUMN `vehicleTypeNameEn` TEXT NOT NULL DEFAULT ''")

                // Additive columns on inspection_reports (preserving all existing rows!)
                db.execSQL("ALTER TABLE `inspection_reports` ADD COLUMN `manufacturerId` INTEGER")
                db.execSQL("ALTER TABLE `inspection_reports` ADD COLUMN `vehicleMakeAr` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `inspection_reports` ADD COLUMN `vehicleMakeEn` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `inspection_reports` ADD COLUMN `customerId` INTEGER")
                db.execSQL("ALTER TABLE `inspection_reports` ADD COLUMN `customerName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `inspection_reports` ADD COLUMN `customerNameAr` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `inspection_reports` ADD COLUMN `customerNameEn` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `inspection_reports` ADD COLUMN `vehicleTypeId` INTEGER")
                db.execSQL("ALTER TABLE `inspection_reports` ADD COLUMN `vehicleTypeName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `inspection_reports` ADD COLUMN `vehicleTypeNameAr` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `inspection_reports` ADD COLUMN `vehicleTypeNameEn` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `inspection_reports` ADD COLUMN `supervisorSignaturePath` TEXT")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "al_shaie_inspections.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
