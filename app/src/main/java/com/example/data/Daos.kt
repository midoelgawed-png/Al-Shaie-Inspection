package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ManufacturerDao {
    @Query("SELECT * FROM manufacturers ORDER BY isActive DESC, id ASC")
    fun observeAll(): Flow<List<ManufacturerEntity>>

    @Query("SELECT * FROM manufacturers ORDER BY id ASC")
    suspend fun getAll(): List<ManufacturerEntity>

    @Query("SELECT COUNT(*) FROM manufacturers")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ManufacturerEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<ManufacturerEntity>)

    @Update
    suspend fun update(item: ManufacturerEntity)

    @Delete
    suspend fun delete(item: ManufacturerEntity)

    @Query("DELETE FROM manufacturers")
    suspend fun deleteAll()
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY isActive DESC, id ASC")
    fun observeAll(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY id ASC")
    suspend fun getAll(): List<CustomerEntity>

    @Query("SELECT COUNT(*) FROM customers")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CustomerEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<CustomerEntity>)

    @Update
    suspend fun update(item: CustomerEntity)

    @Delete
    suspend fun delete(item: CustomerEntity)

    @Query("DELETE FROM customers")
    suspend fun deleteAll()
}

@Dao
interface VehicleTypeDao {
    @Query("SELECT * FROM vehicle_types ORDER BY isActive DESC, id ASC")
    fun observeAll(): Flow<List<VehicleTypeEntity>>

    @Query("SELECT * FROM vehicle_types ORDER BY id ASC")
    suspend fun getAll(): List<VehicleTypeEntity>

    @Query("SELECT COUNT(*) FROM vehicle_types")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: VehicleTypeEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<VehicleTypeEntity>)

    @Update
    suspend fun update(item: VehicleTypeEntity)

    @Delete
    suspend fun delete(item: VehicleTypeEntity)

    @Query("DELETE FROM vehicle_types")
    suspend fun deleteAll()
}

@Dao
interface MasterTechnicianDao {
    @Query("SELECT * FROM technicians ORDER BY isActive DESC, id ASC")
    fun observeAll(): Flow<List<MasterTechnicianEntity>>

    @Query("SELECT * FROM technicians ORDER BY id ASC")
    suspend fun getAll(): List<MasterTechnicianEntity>

    @Query("SELECT COUNT(*) FROM technicians")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: MasterTechnicianEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<MasterTechnicianEntity>)

    @Update
    suspend fun update(item: MasterTechnicianEntity)

    @Delete
    suspend fun delete(item: MasterTechnicianEntity)

    @Query("DELETE FROM technicians")
    suspend fun deleteAll()
}

@Dao
interface ReportPreparerDao {
    @Query("SELECT * FROM report_preparers ORDER BY isActive DESC, id ASC")
    fun observeAll(): Flow<List<ReportPreparerEntity>>

    @Query("SELECT * FROM report_preparers ORDER BY id ASC")
    suspend fun getAll(): List<ReportPreparerEntity>

    @Query("SELECT COUNT(*) FROM report_preparers")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ReportPreparerEntity): Long

    @Update
    suspend fun update(item: ReportPreparerEntity)

    @Delete
    suspend fun delete(item: ReportPreparerEntity)

    @Query("DELETE FROM report_preparers")
    suspend fun deleteAll()
}

@Dao
interface WorkshopManagerDao {
    @Query("SELECT * FROM workshop_managers ORDER BY isActive DESC, id ASC")
    fun observeAll(): Flow<List<WorkshopManagerEntity>>

    @Query("SELECT * FROM workshop_managers ORDER BY id ASC")
    suspend fun getAll(): List<WorkshopManagerEntity>

    @Query("SELECT COUNT(*) FROM workshop_managers")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WorkshopManagerEntity): Long

    @Update
    suspend fun update(item: WorkshopManagerEntity)

    @Delete
    suspend fun delete(item: WorkshopManagerEntity)

    @Query("DELETE FROM workshop_managers")
    suspend fun deleteAll()
}

@Dao
interface CompanyInfoDao {
    @Query("SELECT * FROM company_info WHERE id = 1 LIMIT 1")
    fun observe(): Flow<CompanyInfoEntity?>

    @Query("SELECT * FROM company_info WHERE id = 1 LIMIT 1")
    suspend fun get(): CompanyInfoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(info: CompanyInfoEntity)
}

@Dao
interface MaintenanceCardDao {
    @Query("SELECT * FROM maintenance_cards ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MaintenanceCardEntity>>

    @Query("SELECT * FROM maintenance_cards ORDER BY updatedAt DESC")
    suspend fun getAll(): List<MaintenanceCardEntity>

    @Query("SELECT * FROM maintenance_cards WHERE reportId = :reportId LIMIT 1")
    fun observeByReportId(reportId: Long): Flow<MaintenanceCardEntity?>

    @Query("SELECT * FROM maintenance_cards WHERE reportId = :reportId LIMIT 1")
    suspend fun getByReportId(reportId: Long): MaintenanceCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(card: MaintenanceCardEntity): Long

    @Query("DELETE FROM maintenance_cards WHERE reportId = :reportId")
    suspend fun deleteByReportId(reportId: Long)

    @Query("DELETE FROM maintenance_cards")
    suspend fun deleteAll()
}

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles ORDER BY updatedAt DESC")
    suspend fun getAll(): List<VehicleEntity>

    @Query("SELECT * FROM vehicles WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): VehicleEntity?

    @Query("SELECT * FROM vehicles WHERE UPPER(TRIM(plateNumber)) = UPPER(TRIM(:plate)) LIMIT 1")
    suspend fun findByPlate(plate: String): VehicleEntity?

    @Query("SELECT * FROM vehicles WHERE TRIM(vin) != '' AND UPPER(TRIM(vin)) = UPPER(TRIM(:vin)) LIMIT 1")
    suspend fun findByVin(vin: String): VehicleEntity?

    @Query("SELECT COUNT(*) FROM vehicles WHERE manufacturerId = :manufacturerId")
    suspend fun countByManufacturer(manufacturerId: Long): Int

    @Query("SELECT COUNT(*) FROM vehicles WHERE customerId = :customerId")
    suspend fun countByCustomer(customerId: Long): Int

    @Query("SELECT COUNT(*) FROM vehicles WHERE vehicleTypeId = :typeId")
    suspend fun countByVehicleType(typeId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(vehicle: VehicleEntity): Long

    @Update
    suspend fun update(vehicle: VehicleEntity)

    @Delete
    suspend fun delete(vehicle: VehicleEntity)

    @Query("DELETE FROM vehicles")
    suspend fun deleteAll()
}

@Dao
interface InspectionReportDao {
    @Query("SELECT * FROM inspection_reports ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<InspectionReportEntity>>

    @Query("SELECT * FROM inspection_reports ORDER BY createdAt DESC")
    suspend fun getAll(): List<InspectionReportEntity>

    @Query("SELECT * FROM inspection_reports WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): InspectionReportEntity?

    @Query("SELECT * FROM inspection_reports WHERE vehicleId = :vehicleId ORDER BY createdAt DESC")
    fun observeByVehicleId(vehicleId: Long): Flow<List<InspectionReportEntity>>

    @Query("SELECT COUNT(*) FROM inspection_reports WHERE manufacturerId = :manufacturerId")
    suspend fun countByManufacturer(manufacturerId: Long): Int

    @Query("SELECT COUNT(*) FROM inspection_reports WHERE customerId = :customerId")
    suspend fun countByCustomer(customerId: Long): Int

    @Query("SELECT COUNT(*) FROM inspection_reports WHERE vehicleTypeId = :typeId")
    suspend fun countByVehicleType(typeId: Long): Int

    @Query("SELECT COUNT(*) FROM inspection_reports WHERE preparerId = :preparerId")
    suspend fun countByPreparer(preparerId: Long): Int

    @Query("SELECT COUNT(*) FROM inspection_reports WHERE managerId = :managerId")
    suspend fun countByManager(managerId: Long): Int

    @Query("SELECT COUNT(*) FROM inspection_reports")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(report: InspectionReportEntity): Long

    @Update
    suspend fun update(report: InspectionReportEntity)

    @Delete
    suspend fun delete(report: InspectionReportEntity)

    @Query("DELETE FROM inspection_reports")
    suspend fun deleteAll()
}
