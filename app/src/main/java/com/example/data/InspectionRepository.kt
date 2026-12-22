package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.Locale

sealed class DuplicateCheckResult {
    data object Unique : DuplicateCheckResult()
    data class DuplicatePlate(val existing: VehicleEntity) : DuplicateCheckResult()
    data class DuplicateVin(val existing: VehicleEntity) : DuplicateCheckResult()
}

class InspectionRepository(
    private val manufacturerDao: ManufacturerDao,
    private val customerDao: CustomerDao,
    private val vehicleTypeDao: VehicleTypeDao,
    private val masterTechnicianDao: MasterTechnicianDao,
    private val vehicleDao: VehicleDao,
    private val reportDao: InspectionReportDao,
    private val mediaStorage: MediaStorageManager
) {
    // Master Data Flows
    val manufacturers: Flow<List<ManufacturerEntity>> = manufacturerDao.observeAll()
    val customers: Flow<List<CustomerEntity>> = customerDao.observeAll()
    val vehicleTypes: Flow<List<VehicleTypeEntity>> = vehicleTypeDao.observeAll()
    val masterTechnicians: Flow<List<MasterTechnicianEntity>> = masterTechnicianDao.observeAll()

    // Core Data Flows
    val vehicles: Flow<List<VehicleEntity>> = vehicleDao.observeAll()
    val reports: Flow<List<InspectionReport>> = reportDao.observeAll()
        .map { list -> list.map(ReportMapper::toDomain) }

    fun observeReportsForVehicle(vehicleId: Long): Flow<List<InspectionReport>> =
        reportDao.observeByVehicleId(vehicleId).map { list -> list.map(ReportMapper::toDomain) }

    // One-time non-destructive seeding of default lists
    suspend fun ensureDefaultMasterDataSeeded(prefs: AppPreferences) {
        if (prefs.isMasterDataSeeded()) return
        if (manufacturerDao.count() == 0) {
            manufacturerDao.insertAll(MasterDataDefaults.defaultManufacturers())
        }
        if (customerDao.count() == 0) {
            customerDao.insertAll(MasterDataDefaults.defaultCustomers())
        }
        if (vehicleTypeDao.count() == 0) {
            vehicleTypeDao.insertAll(MasterDataDefaults.defaultVehicleTypes())
        }
        if (masterTechnicianDao.count() == 0) {
            masterTechnicianDao.insertAll(MasterDataDefaults.defaultTechnicians())
        }
        prefs.markMasterDataSeeded()
    }

    // Snapshot getters for Backup
    suspend fun getAllManufacturers(): List<ManufacturerEntity> = manufacturerDao.getAll()
    suspend fun getAllCustomers(): List<CustomerEntity> = customerDao.getAll()
    suspend fun getAllVehicleTypes(): List<VehicleTypeEntity> = vehicleTypeDao.getAll()
    suspend fun getAllMasterTechnicians(): List<MasterTechnicianEntity> = masterTechnicianDao.getAll()
    suspend fun getAllVehicles(): List<VehicleEntity> = vehicleDao.getAll()
    suspend fun getAllReportEntities(): List<InspectionReportEntity> = reportDao.getAll()

    // Manufacturer CRUD + safe deletion check
    suspend fun saveManufacturer(item: ManufacturerEntity): Long {
        val now = System.currentTimeMillis()
        val normalized = item.copy(
            nameAr = item.nameAr.trim(),
            nameEn = item.nameEn.trim(),
            updatedAt = now
        )
        return if (normalized.id == 0L) manufacturerDao.insert(normalized.copy(createdAt = now))
        else { manufacturerDao.update(normalized); normalized.id }
    }

    suspend fun canDeleteManufacturer(id: Long): Boolean {
        return vehicleDao.countByManufacturer(id) == 0 && reportDao.countByManufacturer(id) == 0
    }

    suspend fun deleteManufacturer(item: ManufacturerEntity) = manufacturerDao.delete(item)

    // Customer CRUD + safe deletion check
    suspend fun saveCustomer(item: CustomerEntity): Long {
        val now = System.currentTimeMillis()
        val normalized = item.copy(
            nameAr = item.nameAr.trim(),
            nameEn = item.nameEn.trim(),
            updatedAt = now
        )
        return if (normalized.id == 0L) customerDao.insert(normalized.copy(createdAt = now))
        else { customerDao.update(normalized); normalized.id }
    }

    suspend fun canDeleteCustomer(id: Long): Boolean {
        return vehicleDao.countByCustomer(id) == 0 && reportDao.countByCustomer(id) == 0
    }

    suspend fun deleteCustomer(item: CustomerEntity) = customerDao.delete(item)

    // Vehicle Type CRUD + safe deletion check
    suspend fun saveVehicleType(item: VehicleTypeEntity): Long {
        val now = System.currentTimeMillis()
        val normalized = item.copy(
            nameAr = item.nameAr.trim(),
            nameEn = item.nameEn.trim(),
            updatedAt = now
        )
        return if (normalized.id == 0L) vehicleTypeDao.insert(normalized.copy(createdAt = now))
        else { vehicleTypeDao.update(normalized); normalized.id }
    }

    suspend fun canDeleteVehicleType(id: Long): Boolean {
        return vehicleDao.countByVehicleType(id) == 0 && reportDao.countByVehicleType(id) == 0
    }

    suspend fun deleteVehicleType(item: VehicleTypeEntity) = vehicleTypeDao.delete(item)

    // Master Technician CRUD + safe deletion check
    suspend fun saveMasterTechnician(item: MasterTechnicianEntity): Long {
        val now = System.currentTimeMillis()
        val normalized = item.copy(
            nameAr = item.nameAr.trim(),
            nameEn = item.nameEn.trim(),
            jobTitleAr = item.jobTitleAr.trim(),
            jobTitleEn = item.jobTitleEn.trim(),
            updatedAt = now
        )
        return if (normalized.id == 0L) masterTechnicianDao.insert(normalized.copy(createdAt = now))
        else { masterTechnicianDao.update(normalized); normalized.id }
    }

    suspend fun canDeleteMasterTechnician(id: Long): Boolean {
        val allReports = reportDao.getAll()
        return allReports.none { report ->
            ReportMapper.decodeTechnicians(report.techniciansJson).any { it.masterTechnicianId == id }
        }
    }

    suspend fun deleteMasterTechnician(item: MasterTechnicianEntity) = masterTechnicianDao.delete(item)

    // Vehicles
    suspend fun checkVehicleDuplicate(
        plateNumber: String,
        vin: String,
        excludeId: Long = 0L
    ): DuplicateCheckResult {
        val cleanPlate = plateNumber.trim()
        if (cleanPlate.isNotEmpty()) {
            val byPlate = vehicleDao.findByPlate(cleanPlate)
            if (byPlate != null && byPlate.id != excludeId) {
                return DuplicateCheckResult.DuplicatePlate(byPlate)
            }
        }
        val cleanVin = vin.trim()
        if (cleanVin.isNotEmpty()) {
            val byVin = vehicleDao.findByVin(cleanVin)
            if (byVin != null && byVin.id != excludeId) {
                return DuplicateCheckResult.DuplicateVin(byVin)
            }
        }
        return DuplicateCheckResult.Unique
    }

    suspend fun saveVehicle(vehicle: VehicleEntity): Long {
        val now = System.currentTimeMillis()
        val normalized = vehicle.copy(
            make = vehicle.make.trim(),
            makeAr = vehicle.makeAr.trim(),
            makeEn = vehicle.makeEn.trim(),
            model = vehicle.model.trim(),
            year = vehicle.year.trim(),
            plateNumber = vehicle.plateNumber.trim(),
            vin = vehicle.vin.trim().uppercase(Locale.US),
            odometerReading = vehicle.odometerReading.trim(),
            customerName = vehicle.customerName.trim(),
            customerNameAr = vehicle.customerNameAr.trim(),
            customerNameEn = vehicle.customerNameEn.trim(),
            vehicleTypeName = vehicle.vehicleTypeName.trim(),
            vehicleTypeNameAr = vehicle.vehicleTypeNameAr.trim(),
            vehicleTypeNameEn = vehicle.vehicleTypeNameEn.trim(),
            additionalNotes = vehicle.additionalNotes.trim(),
            updatedAt = now
        )
        return if (normalized.id == 0L) {
            vehicleDao.insert(normalized.copy(createdAt = now))
        } else {
            vehicleDao.update(normalized)
            normalized.id
        }
    }

    suspend fun deleteVehicle(vehicle: VehicleEntity) {
        vehicleDao.delete(vehicle)
    }

    // Reports
    suspend fun generateNextReportNumber(): String {
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val existing = reportDao.getAll()
        val prefix = "ASC-$year-"
        val maxSeq = existing.mapNotNull { report ->
            if (report.reportNumber.startsWith(prefix)) {
                report.reportNumber.removePrefix(prefix).toIntOrNull()
            } else null
        }.maxOrNull() ?: existing.size
        val next = maxSeq + 1
        return String.format(Locale.US, "ASC-%d-%04d", year, next)
    }

    suspend fun saveReport(report: InspectionReport): Long {
        val now = System.currentTimeMillis()
        val number = report.reportNumber.ifBlank { generateNextReportNumber() }
        val toSave = report.copy(
            reportNumber = number,
            createdAt = if (report.id == 0L) now else report.createdAt,
            updatedAt = now
        )
        val entity = ReportMapper.toEntity(toSave)
        return if (entity.id == 0L) {
            reportDao.insert(entity)
        } else {
            reportDao.update(entity)
            entity.id
        }
    }

    suspend fun duplicateReport(source: InspectionReport): Long {
        val newNumber = generateNextReportNumber()
        val copiedPhotos = source.photos.mapNotNull { photo ->
            val copiedPath = mediaStorage.copyFile(photo.filePath, isSignature = false)
            copiedPath?.let { photo.copy(id = java.util.UUID.randomUUID().toString(), filePath = it, addedAt = System.currentTimeMillis()) }
        }
        val copiedTechs = source.technicians.map { tech ->
            val copiedSig = tech.signaturePath?.let { mediaStorage.copyFile(it, isSignature = true) }
            tech.copy(id = java.util.UUID.randomUUID().toString(), signaturePath = copiedSig)
        }
        val copiedSupSig = source.effectiveSupervisorSignature()?.let { mediaStorage.copyFile(it, isSignature = true) }
        val now = System.currentTimeMillis()
        val copy = source.copy(
            id = 0L,
            reportNumber = newNumber,
            photos = copiedPhotos,
            technicians = copiedTechs,
            signaturePath = copiedSupSig,
            supervisorSignaturePath = copiedSupSig,
            createdAt = now,
            updatedAt = now
        )
        return reportDao.insert(ReportMapper.toEntity(copy))
    }

    suspend fun deleteReport(report: InspectionReport) {
        report.photos.forEach { mediaStorage.deleteFile(it.filePath) }
        report.technicians.forEach { t -> t.signaturePath?.let { mediaStorage.deleteFile(it) } }
        report.signaturePath?.let { mediaStorage.deleteFile(it) }
        report.supervisorSignaturePath?.let { mediaStorage.deleteFile(it) }
        reportDao.delete(ReportMapper.toEntity(report))
    }

    suspend fun replaceAllData(
        manufacturers: List<ManufacturerEntity>?,
        customers: List<CustomerEntity>?,
        vehicleTypes: List<VehicleTypeEntity>?,
        masterTechnicians: List<MasterTechnicianEntity>?,
        vehicles: List<VehicleEntity>,
        reports: List<InspectionReportEntity>
    ) {
        reportDao.deleteAll()
        vehicleDao.deleteAll()
        if (manufacturers != null) {
            manufacturerDao.deleteAll()
            manufacturers.forEach { manufacturerDao.insert(it) }
        }
        if (customers != null) {
            customerDao.deleteAll()
            customers.forEach { customerDao.insert(it) }
        }
        if (vehicleTypes != null) {
            vehicleTypeDao.deleteAll()
            vehicleTypes.forEach { vehicleTypeDao.insert(it) }
        }
        if (masterTechnicians != null) {
            masterTechnicianDao.deleteAll()
            masterTechnicians.forEach { masterTechnicianDao.insert(it) }
        }
        vehicles.forEach { vehicleDao.insert(it) }
        reports.forEach { reportDao.insert(it) }
    }
}
