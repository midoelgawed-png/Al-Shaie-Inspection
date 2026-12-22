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
        ReportPreparerEntity::class,
        WorkshopManagerEntity::class,
        CompanyInfoEntity::class,
        MaintenanceCardEntity::class,
        VehicleEntity::class,
        InspectionReportEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun manufacturerDao(): ManufacturerDao
    abstract fun customerDao(): CustomerDao
    abstract fun vehicleTypeDao(): VehicleTypeDao
    abstract fun masterTechnicianDao(): MasterTechnicianDao
    abstract fun reportPreparerDao(): ReportPreparerDao
    abstract fun workshopManagerDao(): WorkshopManagerDao
    abstract fun companyInfoDao(): CompanyInfoDao
    abstract fun maintenanceCardDao(): MaintenanceCardDao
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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Add signature reference to existing technicians table (preserves all rows)
                db.execSQL("ALTER TABLE `technicians` ADD COLUMN `signaturePath` TEXT")

                // Create report preparers & workshop managers tables
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `report_preparers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nameAr` TEXT NOT NULL,
                        `nameEn` TEXT NOT NULL,
                        `jobTitleAr` TEXT NOT NULL DEFAULT '',
                        `jobTitleEn` TEXT NOT NULL DEFAULT '',
                        `signaturePath` TEXT,
                        `isActive` INTEGER NOT NULL DEFAULT 1,
                        `isDefault` INTEGER NOT NULL DEFAULT 0,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `workshop_managers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nameAr` TEXT NOT NULL,
                        `nameEn` TEXT NOT NULL,
                        `jobTitleAr` TEXT NOT NULL DEFAULT '',
                        `jobTitleEn` TEXT NOT NULL DEFAULT '',
                        `signaturePath` TEXT,
                        `isActive` INTEGER NOT NULL DEFAULT 1,
                        `isDefault` INTEGER NOT NULL DEFAULT 0,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )"""
                )

                // Create company_info table for customizable bilingual PDF letterhead & footer
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `company_info` (
                        `id` INTEGER NOT NULL,
                        `logoUrl` TEXT NOT NULL,
                        `localLogoPath` TEXT,
                        `nameEn` TEXT NOT NULL,
                        `descriptionEn` TEXT NOT NULL,
                        `crNumberEn` TEXT NOT NULL,
                        `vatNumberEn` TEXT NOT NULL,
                        `nameAr` TEXT NOT NULL,
                        `descriptionAr` TEXT NOT NULL,
                        `crNumberAr` TEXT NOT NULL,
                        `vatNumberAr` TEXT NOT NULL,
                        `addressAr` TEXT NOT NULL,
                        `phoneAr` TEXT NOT NULL,
                        `mobileAr` TEXT NOT NULL,
                        `emailAr` TEXT NOT NULL,
                        `socialHandleAr` TEXT NOT NULL,
                        `addressEn` TEXT NOT NULL,
                        `phoneEn` TEXT NOT NULL,
                        `mobileEn` TEXT NOT NULL,
                        `emailEn` TEXT NOT NULL,
                        `socialHandleEn` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )"""
                )

                // Create maintenance_cards table linked to inspection_reports
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `maintenance_cards` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `reportId` INTEGER NOT NULL,
                        `driverName` TEXT NOT NULL,
                        `driverMobile` TEXT NOT NULL,
                        `driverSignaturePath` TEXT,
                        `updatedAt` INTEGER NOT NULL
                    )"""
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_maintenance_cards_reportId` ON `maintenance_cards` (`reportId`)"
                )

                // Additive columns on inspection_reports for snapshots & completed work status
                db.execSQL("ALTER TABLE `inspection_reports` ADD COLUMN `repairWorkItemsJson` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `inspection_reports` ADD COLUMN `preparerId` INTEGER")
                db.execSQL("ALTER TABLE `inspection_reports` ADD COLUMN `preparedBySignaturePath` TEXT")
                db.execSQL("ALTER TABLE `inspection_reports` ADD COLUMN `managerId` INTEGER")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "al_shaie_inspections.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
