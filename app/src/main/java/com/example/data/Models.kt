package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AppLanguage(val code: String) {
    ARABIC("ar"),
    ENGLISH("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ARABIC
    }
}

enum class ThemeMode(val code: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromCode(code: String?): ThemeMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: LIGHT
    }
}

enum class ResolvedStatus(val code: String) {
    YES("YES"),
    NO("NO"),
    PARTIALLY("PARTIALLY");

    companion object {
        fun fromCode(code: String?): ResolvedStatus =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: YES
    }
}

enum class PhotoCategory(val code: String) {
    DAMAGED("DAMAGED"),
    SCANNER("SCANNER"),
    GENERAL("GENERAL");

    companion object {
        fun fromCode(code: String?): PhotoCategory =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: GENERAL
    }
}

fun localizedPair(ar: String, en: String, language: AppLanguage): String {
    return if (language == AppLanguage.ARABIC) {
        ar.ifBlank { en }
    } else {
        en.ifBlank { ar }
    }
}

// ==========================================
// Master Data Entities (Bilingual + Active)
// ==========================================

@Entity(tableName = "manufacturers")
data class ManufacturerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val nameAr: String,
    val nameEn: String,
    val isActive: Boolean = true,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun displayName(language: AppLanguage): String = localizedPair(nameAr, nameEn, language)
}

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val nameAr: String,
    val nameEn: String,
    val isActive: Boolean = true,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun displayName(language: AppLanguage): String = localizedPair(nameAr, nameEn, language)
}

@Entity(tableName = "vehicle_types")
data class VehicleTypeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val nameAr: String,
    val nameEn: String,
    val isActive: Boolean = true,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun displayName(language: AppLanguage): String = localizedPair(nameAr, nameEn, language)
}

@Entity(tableName = "technicians")
data class MasterTechnicianEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val nameAr: String,
    val nameEn: String,
    val jobTitleAr: String,
    val jobTitleEn: String,
    val isActive: Boolean = true,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun displayName(language: AppLanguage): String = localizedPair(nameAr, nameEn, language)
    fun displayJobTitle(language: AppLanguage): String = localizedPair(jobTitleAr, jobTitleEn, language)
}

// ==========================================
// Report Repeatable Item Models
// ==========================================

data class FaultCodeItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val code: String = "",
    val description: String = ""
)

data class DiagnosticProcedureItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val step: String = "",
    val result: String = ""
)

data class PartItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String = "",
    val partNumber: String = "",
    val quantity: String = "1"
)

data class TechnicianItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val masterTechnicianId: Long? = null,
    val name: String = "",
    val nameAr: String = "",
    val nameEn: String = "",
    val specialization: String = "",
    val jobTitleAr: String = "",
    val jobTitleEn: String = "",
    val signaturePath: String? = null
) {
    fun displayName(language: AppLanguage): String {
        val localized = localizedPair(nameAr, nameEn, language)
        return localized.ifBlank { name }
    }

    fun displayJobTitle(language: AppLanguage): String {
        val localized = localizedPair(jobTitleAr, jobTitleEn, language)
        return localized.ifBlank { specialization }
    }
}

data class PhotoAttachment(
    val id: String = java.util.UUID.randomUUID().toString(),
    val filePath: String = "",
    val caption: String = "",
    val category: PhotoCategory = PhotoCategory.DAMAGED,
    val addedAt: Long = System.currentTimeMillis()
)

// ==========================================
// Vehicle & Inspection Report Entities
// ==========================================

@Entity(tableName = "vehicles")
data class VehicleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val manufacturerId: Long? = null,
    val make: String,
    val makeAr: String = "",
    val makeEn: String = "",
    val model: String,
    val year: String,
    val plateNumber: String,
    val vin: String,
    val odometerReading: String = "",
    val customerId: Long? = null,
    val customerName: String = "",
    val customerNameAr: String = "",
    val customerNameEn: String = "",
    val vehicleTypeId: Long? = null,
    val vehicleTypeName: String = "",
    val vehicleTypeNameAr: String = "",
    val vehicleTypeNameEn: String = "",
    val additionalNotes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun displayMake(language: AppLanguage): String = localizedPair(makeAr, makeEn, language).ifBlank { make }
    fun displayCustomer(language: AppLanguage): String = localizedPair(customerNameAr, customerNameEn, language).ifBlank { customerName }
    fun displayVehicleType(language: AppLanguage): String = localizedPair(vehicleTypeNameAr, vehicleTypeNameEn, language).ifBlank { vehicleTypeName }
}

@Entity(tableName = "inspection_reports")
data class InspectionReportEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val reportNumber: String,
    val vehicleId: Long? = null,
    // Section 1: Vehicle Details + Master Data Links/Snapshots
    val manufacturerId: Long? = null,
    val vehicleMake: String = "",
    val vehicleMakeAr: String = "",
    val vehicleMakeEn: String = "",
    val vehicleModel: String = "",
    val vehicleYear: String = "",
    val plateNumber: String = "",
    val vin: String = "",
    val odometerReading: String = "",
    val customerId: Long? = null,
    val customerName: String = "",
    val customerNameAr: String = "",
    val customerNameEn: String = "",
    val vehicleTypeId: Long? = null,
    val vehicleTypeName: String = "",
    val vehicleTypeNameAr: String = "",
    val vehicleTypeNameEn: String = "",
    val dateOfRepair: String = "",
    val workOrderNumber: String = "",
    val quotationNumber: String = "",
    // Section 2: Customer Complaint
    val customerComplaint: String = "",
    val initialSymptoms: String = "",
    val vehicleConditionOnArrival: String = "",
    // Section 3: Inspection & Diagnostics
    val faultCodesJson: String = "[]",
    val diagnosticProceduresJson: String = "[]",
    val actualTestResults: String = "",
    val measurements: String = "",
    val confirmedRootCause: String = "",
    // Section 4: Repair Work
    val repairWorksJson: String = "[]",
    val partsReplacedJson: String = "[]",
    val additionalTechnicalNotes: String = "",
    // Section 5: Final Inspection
    val finalInspectionResults: String = "",
    val operationalTest: String = "",
    val roadTestResults: String = "",
    val faultResolvedStatus: String = ResolvedStatus.YES.code,
    // Section 6: Technical Recommendations
    val technicalRecommendations: String = "",
    val similarFaultRecommendations: String = "",
    // Section 7: Technicians & Sign-off
    val techniciansJson: String = "[]",
    val preparedBy: String = "",
    val technicalSupervisor: String = "",
    val signaturePath: String? = null,
    val supervisorSignaturePath: String? = null,
    // Attachments
    val photosJson: String = "[]",
    // Meta
    val reportLanguage: String = AppLanguage.ARABIC.code,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class InspectionReport(
    val id: Long = 0L,
    val reportNumber: String = "",
    val vehicleId: Long? = null,
    val manufacturerId: Long? = null,
    val vehicleMake: String = "",
    val vehicleMakeAr: String = "",
    val vehicleMakeEn: String = "",
    val vehicleModel: String = "",
    val vehicleYear: String = "",
    val plateNumber: String = "",
    val vin: String = "",
    val odometerReading: String = "",
    val customerId: Long? = null,
    val customerName: String = "",
    val customerNameAr: String = "",
    val customerNameEn: String = "",
    val vehicleTypeId: Long? = null,
    val vehicleTypeName: String = "",
    val vehicleTypeNameAr: String = "",
    val vehicleTypeNameEn: String = "",
    val dateOfRepair: String = "",
    val workOrderNumber: String = "",
    val quotationNumber: String = "",
    val customerComplaint: String = "",
    val initialSymptoms: String = "",
    val vehicleConditionOnArrival: String = "",
    val faultCodes: List<FaultCodeItem> = emptyList(),
    val diagnosticProcedures: List<DiagnosticProcedureItem> = emptyList(),
    val actualTestResults: String = "",
    val measurements: String = "",
    val confirmedRootCause: String = "",
    val repairWorks: List<String> = emptyList(),
    val partsReplaced: List<PartItem> = emptyList(),
    val additionalTechnicalNotes: String = "",
    val finalInspectionResults: String = "",
    val operationalTest: String = "",
    val roadTestResults: String = "",
    val faultResolvedStatus: ResolvedStatus = ResolvedStatus.YES,
    val technicalRecommendations: String = "",
    val similarFaultRecommendations: String = "",
    val technicians: List<TechnicianItem> = emptyList(),
    val preparedBy: String = "",
    val technicalSupervisor: String = "",
    val signaturePath: String? = null,
    val supervisorSignaturePath: String? = null,
    val photos: List<PhotoAttachment> = emptyList(),
    val reportLanguage: AppLanguage = AppLanguage.ARABIC,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun displayMake(language: AppLanguage): String = localizedPair(vehicleMakeAr, vehicleMakeEn, language).ifBlank { vehicleMake }
    fun displayCustomer(language: AppLanguage): String = localizedPair(customerNameAr, customerNameEn, language).ifBlank { customerName }
    fun displayVehicleType(language: AppLanguage): String = localizedPair(vehicleTypeNameAr, vehicleTypeNameEn, language).ifBlank { vehicleTypeName }
    fun effectiveSupervisorSignature(): String? = supervisorSignaturePath?.takeIf { it.isNotBlank() } ?: signaturePath?.takeIf { it.isNotBlank() }
}
