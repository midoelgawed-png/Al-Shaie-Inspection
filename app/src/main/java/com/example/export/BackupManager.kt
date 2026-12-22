package com.example.export

import android.content.Context
import android.net.Uri
import com.example.data.AppLanguage
import com.example.data.AppPreferences
import com.example.data.CustomerEntity
import com.example.data.InspectionReportEntity
import com.example.data.InspectionRepository
import com.example.data.ManufacturerEntity
import com.example.data.MasterTechnicianEntity
import com.example.data.MediaStorageManager
import com.example.data.ReportMapper
import com.example.data.ThemeMode
import com.example.data.VehicleEntity
import com.example.data.VehicleTypeEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class RestoreResult {
    data class Success(val vehicleCount: Int, val reportCount: Int) : RestoreResult()
    data object InvalidFile : RestoreResult()
}

data class ParsedBackup(
    val manufacturers: List<ManufacturerEntity>?,
    val customers: List<CustomerEntity>?,
    val vehicleTypes: List<VehicleTypeEntity>?,
    val masterTechnicians: List<MasterTechnicianEntity>?,
    val vehicles: List<VehicleEntity>,
    val reports: List<InspectionReportEntity>,
    val photoPayloads: Map<String, Pair<String, String>>, // oldPath -> (ext, base64)
    val signaturePayloads: Map<String, String>, // oldPath -> base64 (supervisor + individual tech sigs)
    val language: AppLanguage,
    val themeMode: ThemeMode,
    val reminderDays: Int
)

class BackupManager(
    private val context: Context,
    private val repository: InspectionRepository,
    private val mediaStorage: MediaStorageManager,
    private val prefs: AppPreferences
) {
    suspend fun createBackupFile(): File = withContext(Dispatchers.IO) {
        val manufacturers = repository.getAllManufacturers()
        val customers = repository.getAllCustomers()
        val vehicleTypes = repository.getAllVehicleTypes()
        val masterTechnicians = repository.getAllMasterTechnicians()
        val vehicles = repository.getAllVehicles()
        val reports = repository.getAllReportEntities()

        val root = JSONObject().apply {
            put("app", "AlShaieInspectionReports")
            put("schemaVersion", 2)
            put("createdAt", System.currentTimeMillis())
            put("settings", JSONObject().apply {
                put("language", prefs.language.value.code)
                put("themeMode", prefs.themeMode.value.code)
                put("reminderIntervalDays", prefs.reminderIntervalDays.value)
            })
            put("manufacturers", JSONArray().apply {
                manufacturers.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("nameAr", m.nameAr)
                        put("nameEn", m.nameEn)
                        put("isActive", m.isActive)
                        put("isDefault", m.isDefault)
                        put("createdAt", m.createdAt)
                        put("updatedAt", m.updatedAt)
                    })
                }
            })
            put("customers", JSONArray().apply {
                customers.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("nameAr", c.nameAr)
                        put("nameEn", c.nameEn)
                        put("isActive", c.isActive)
                        put("isDefault", c.isDefault)
                        put("createdAt", c.createdAt)
                        put("updatedAt", c.updatedAt)
                    })
                }
            })
            put("vehicleTypes", JSONArray().apply {
                vehicleTypes.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("nameAr", t.nameAr)
                        put("nameEn", t.nameEn)
                        put("isActive", t.isActive)
                        put("isDefault", t.isDefault)
                        put("createdAt", t.createdAt)
                        put("updatedAt", t.updatedAt)
                    })
                }
            })
            put("technicians", JSONArray().apply {
                masterTechnicians.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("nameAr", t.nameAr)
                        put("nameEn", t.nameEn)
                        put("jobTitleAr", t.jobTitleAr)
                        put("jobTitleEn", t.jobTitleEn)
                        put("isActive", t.isActive)
                        put("isDefault", t.isDefault)
                        put("createdAt", t.createdAt)
                        put("updatedAt", t.updatedAt)
                    })
                }
            })
            put("vehicles", JSONArray().apply {
                vehicles.forEach { v ->
                    put(JSONObject().apply {
                        put("id", v.id)
                        put("manufacturerId", v.manufacturerId ?: JSONObject.NULL)
                        put("make", v.make)
                        put("makeAr", v.makeAr)
                        put("makeEn", v.makeEn)
                        put("model", v.model)
                        put("year", v.year)
                        put("plateNumber", v.plateNumber)
                        put("vin", v.vin)
                        put("odometerReading", v.odometerReading)
                        put("customerId", v.customerId ?: JSONObject.NULL)
                        put("customerName", v.customerName)
                        put("customerNameAr", v.customerNameAr)
                        put("customerNameEn", v.customerNameEn)
                        put("vehicleTypeId", v.vehicleTypeId ?: JSONObject.NULL)
                        put("vehicleTypeName", v.vehicleTypeName)
                        put("vehicleTypeNameAr", v.vehicleTypeNameAr)
                        put("vehicleTypeNameEn", v.vehicleTypeNameEn)
                        put("additionalNotes", v.additionalNotes)
                        put("createdAt", v.createdAt)
                        put("updatedAt", v.updatedAt)
                    })
                }
            })
            put("reports", JSONArray().apply {
                reports.forEach { r ->
                    val mediaPhotos = JSONObject()
                    ReportMapper.decodePhotos(r.photosJson).forEach { photo ->
                        val b64 = mediaStorage.readFileAsBase64(photo.filePath)
                        if (b64 != null) {
                            val ext = File(photo.filePath).extension.ifBlank { "jpg" }
                            mediaPhotos.put(photo.filePath, JSONObject().apply {
                                put("ext", ext)
                                put("data", b64)
                            })
                        }
                    }

                    val mediaSignatures = JSONObject()
                    // Supervisor signature
                    val supSig = r.supervisorSignaturePath ?: r.signaturePath
                    val supSigB64 = mediaStorage.readFileAsBase64(supSig)
                    if (!supSig.isNullOrBlank() && supSigB64 != null) {
                        mediaSignatures.put(supSig, supSigB64)
                    }
                    // Individual technician signatures
                    ReportMapper.decodeTechnicians(r.techniciansJson).forEach { tech ->
                        val tp = tech.signaturePath
                        val tb64 = mediaStorage.readFileAsBase64(tp)
                        if (!tp.isNullOrBlank() && tb64 != null) {
                            mediaSignatures.put(tp, tb64)
                        }
                    }

                    put(JSONObject().apply {
                        put("id", r.id)
                        put("reportNumber", r.reportNumber)
                        put("vehicleId", r.vehicleId ?: JSONObject.NULL)
                        put("manufacturerId", r.manufacturerId ?: JSONObject.NULL)
                        put("vehicleMake", r.vehicleMake)
                        put("vehicleMakeAr", r.vehicleMakeAr)
                        put("vehicleMakeEn", r.vehicleMakeEn)
                        put("vehicleModel", r.vehicleModel)
                        put("vehicleYear", r.vehicleYear)
                        put("plateNumber", r.plateNumber)
                        put("vin", r.vin)
                        put("odometerReading", r.odometerReading)
                        put("customerId", r.customerId ?: JSONObject.NULL)
                        put("customerName", r.customerName)
                        put("customerNameAr", r.customerNameAr)
                        put("customerNameEn", r.customerNameEn)
                        put("vehicleTypeId", r.vehicleTypeId ?: JSONObject.NULL)
                        put("vehicleTypeName", r.vehicleTypeName)
                        put("vehicleTypeNameAr", r.vehicleTypeNameAr)
                        put("vehicleTypeNameEn", r.vehicleTypeNameEn)
                        put("dateOfRepair", r.dateOfRepair)
                        put("workOrderNumber", r.workOrderNumber)
                        put("quotationNumber", r.quotationNumber)
                        put("customerComplaint", r.customerComplaint)
                        put("initialSymptoms", r.initialSymptoms)
                        put("vehicleConditionOnArrival", r.vehicleConditionOnArrival)
                        put("faultCodesJson", r.faultCodesJson)
                        put("diagnosticProceduresJson", r.diagnosticProceduresJson)
                        put("actualTestResults", r.actualTestResults)
                        put("measurements", r.measurements)
                        put("confirmedRootCause", r.confirmedRootCause)
                        put("repairWorksJson", r.repairWorksJson)
                        put("partsReplacedJson", r.partsReplacedJson)
                        put("additionalTechnicalNotes", r.additionalTechnicalNotes)
                        put("finalInspectionResults", r.finalInspectionResults)
                        put("operationalTest", r.operationalTest)
                        put("roadTestResults", r.roadTestResults)
                        put("faultResolvedStatus", r.faultResolvedStatus)
                        put("technicalRecommendations", r.technicalRecommendations)
                        put("similarFaultRecommendations", r.similarFaultRecommendations)
                        put("techniciansJson", r.techniciansJson)
                        put("preparedBy", r.preparedBy)
                        put("technicalSupervisor", r.technicalSupervisor)
                        put("signaturePath", r.signaturePath ?: JSONObject.NULL)
                        put("supervisorSignaturePath", r.supervisorSignaturePath ?: JSONObject.NULL)
                        put("signatureBase64", supSigB64 ?: JSONObject.NULL)
                        put("mediaSignatures", mediaSignatures)
                        put("photosJson", r.photosJson)
                        put("mediaPhotos", mediaPhotos)
                        put("reportLanguage", r.reportLanguage)
                        put("createdAt", r.createdAt)
                        put("updatedAt", r.updatedAt)
                    })
                }
            })
        }

        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val outFile = File(mediaStorage.exportsDir, "AlShaie_Backup_${stamp}.json")
        outFile.writeText(root.toString(), Charsets.UTF_8)
        prefs.setLastBackupTime(System.currentTimeMillis())
        outFile
    }

    suspend fun parseAndValidateBackup(uri: Uri): ParsedBackup? = withContext(Dispatchers.IO) {
        runCatching {
            val content = context.contentResolver.openInputStream(uri)?.use {
                it.bufferedReader(Charsets.UTF_8).readText()
            } ?: return@withContext null

            val root = JSONObject(content)
            if (root.optString("app") != "AlShaieInspectionReports") return@withContext null
            if (!root.has("vehicles") || !root.has("reports")) return@withContext null

            val settingsObj = root.optJSONObject("settings")
            val language = AppLanguage.fromCode(settingsObj?.optString("language"))
            val themeMode = ThemeMode.fromCode(settingsObj?.optString("themeMode"))
            val reminderDays = settingsObj?.optInt("reminderIntervalDays", 7) ?: 7

            val manufacturers = if (root.has("manufacturers")) {
                val arr = root.getJSONArray("manufacturers")
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    ManufacturerEntity(
                        id = o.optLong("id", 0L),
                        nameAr = o.optString("nameAr", ""),
                        nameEn = o.optString("nameEn", ""),
                        isActive = o.optBoolean("isActive", true),
                        isDefault = o.optBoolean("isDefault", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                }
            } else null

            val customers = if (root.has("customers")) {
                val arr = root.getJSONArray("customers")
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    CustomerEntity(
                        id = o.optLong("id", 0L),
                        nameAr = o.optString("nameAr", ""),
                        nameEn = o.optString("nameEn", ""),
                        isActive = o.optBoolean("isActive", true),
                        isDefault = o.optBoolean("isDefault", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                }
            } else null

            val vehicleTypes = if (root.has("vehicleTypes")) {
                val arr = root.getJSONArray("vehicleTypes")
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    VehicleTypeEntity(
                        id = o.optLong("id", 0L),
                        nameAr = o.optString("nameAr", ""),
                        nameEn = o.optString("nameEn", ""),
                        isActive = o.optBoolean("isActive", true),
                        isDefault = o.optBoolean("isDefault", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                }
            } else null

            val masterTechnicians = if (root.has("technicians")) {
                val arr = root.getJSONArray("technicians")
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    MasterTechnicianEntity(
                        id = o.optLong("id", 0L),
                        nameAr = o.optString("nameAr", ""),
                        nameEn = o.optString("nameEn", ""),
                        jobTitleAr = o.optString("jobTitleAr", ""),
                        jobTitleEn = o.optString("jobTitleEn", ""),
                        isActive = o.optBoolean("isActive", true),
                        isDefault = o.optBoolean("isDefault", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                }
            } else null

            val vArr = root.getJSONArray("vehicles")
            val vehicles = List(vArr.length()) { i ->
                val o = vArr.getJSONObject(i)
                VehicleEntity(
                    id = o.optLong("id", 0L),
                    manufacturerId = if (o.isNull("manufacturerId")) null else o.optLong("manufacturerId"),
                    make = o.optString("make", ""),
                    makeAr = o.optString("makeAr", o.optString("make", "")),
                    makeEn = o.optString("makeEn", ""),
                    model = o.optString("model", ""),
                    year = o.optString("year", ""),
                    plateNumber = o.optString("plateNumber", ""),
                    vin = o.optString("vin", ""),
                    odometerReading = o.optString("odometerReading", ""),
                    customerId = if (o.isNull("customerId")) null else o.optLong("customerId"),
                    customerName = o.optString("customerName", ""),
                    customerNameAr = o.optString("customerNameAr", o.optString("customerName", "")),
                    customerNameEn = o.optString("customerNameEn", ""),
                    vehicleTypeId = if (o.isNull("vehicleTypeId")) null else o.optLong("vehicleTypeId"),
                    vehicleTypeName = o.optString("vehicleTypeName", ""),
                    vehicleTypeNameAr = o.optString("vehicleTypeNameAr", o.optString("vehicleTypeName", "")),
                    vehicleTypeNameEn = o.optString("vehicleTypeNameEn", ""),
                    additionalNotes = o.optString("additionalNotes", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            }

            val photoPayloads = mutableMapOf<String, Pair<String, String>>()
            val signaturePayloads = mutableMapOf<String, String>()

            val rArr = root.getJSONArray("reports")
            val reports = List(rArr.length()) { i ->
                val o = rArr.getJSONObject(i)
                val mediaPhotos = o.optJSONObject("mediaPhotos")
                if (mediaPhotos != null) {
                    val keys = mediaPhotos.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val po = mediaPhotos.optJSONObject(key)
                        val ext = po?.optString("ext", "jpg") ?: "jpg"
                        val data = po?.optString("data", "") ?: ""
                        if (data.isNotBlank()) photoPayloads[key] = ext to data
                    }
                }
                val mediaSignatures = o.optJSONObject("mediaSignatures")
                if (mediaSignatures != null) {
                    val keys = mediaSignatures.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val b64 = mediaSignatures.optString(key, "")
                        if (b64.isNotBlank()) signaturePayloads[key] = b64
                    }
                }
                val oldSigPath = if (o.isNull("signaturePath")) null else o.optString("signaturePath")
                val oldSupSigPath = if (o.isNull("supervisorSignaturePath")) oldSigPath else o.optString("supervisorSignaturePath")
                val legacySigB64 = if (o.isNull("signatureBase64")) null else o.optString("signatureBase64")
                if (!oldSigPath.isNullOrBlank() && !legacySigB64.isNullOrBlank()) {
                    signaturePayloads.putIfAbsent(oldSigPath, legacySigB64)
                }
                if (!oldSupSigPath.isNullOrBlank() && !legacySigB64.isNullOrBlank()) {
                    signaturePayloads.putIfAbsent(oldSupSigPath, legacySigB64)
                }

                InspectionReportEntity(
                    id = o.optLong("id", 0L),
                    reportNumber = o.optString("reportNumber", ""),
                    vehicleId = if (o.isNull("vehicleId")) null else o.optLong("vehicleId"),
                    manufacturerId = if (o.isNull("manufacturerId")) null else o.optLong("manufacturerId"),
                    vehicleMake = o.optString("vehicleMake", ""),
                    vehicleMakeAr = o.optString("vehicleMakeAr", o.optString("vehicleMake", "")),
                    vehicleMakeEn = o.optString("vehicleMakeEn", ""),
                    vehicleModel = o.optString("vehicleModel", ""),
                    vehicleYear = o.optString("vehicleYear", ""),
                    plateNumber = o.optString("plateNumber", ""),
                    vin = o.optString("vin", ""),
                    odometerReading = o.optString("odometerReading", ""),
                    customerId = if (o.isNull("customerId")) null else o.optLong("customerId"),
                    customerName = o.optString("customerName", ""),
                    customerNameAr = o.optString("customerNameAr", o.optString("customerName", "")),
                    customerNameEn = o.optString("customerNameEn", ""),
                    vehicleTypeId = if (o.isNull("vehicleTypeId")) null else o.optLong("vehicleTypeId"),
                    vehicleTypeName = o.optString("vehicleTypeName", ""),
                    vehicleTypeNameAr = o.optString("vehicleTypeNameAr", o.optString("vehicleTypeName", "")),
                    vehicleTypeNameEn = o.optString("vehicleTypeNameEn", ""),
                    dateOfRepair = o.optString("dateOfRepair", ""),
                    workOrderNumber = o.optString("workOrderNumber", ""),
                    quotationNumber = o.optString("quotationNumber", ""),
                    customerComplaint = o.optString("customerComplaint", ""),
                    initialSymptoms = o.optString("initialSymptoms", ""),
                    vehicleConditionOnArrival = o.optString("vehicleConditionOnArrival", ""),
                    faultCodesJson = o.optString("faultCodesJson", "[]"),
                    diagnosticProceduresJson = o.optString("diagnosticProceduresJson", "[]"),
                    actualTestResults = o.optString("actualTestResults", ""),
                    measurements = o.optString("measurements", ""),
                    confirmedRootCause = o.optString("confirmedRootCause", ""),
                    repairWorksJson = o.optString("repairWorksJson", "[]"),
                    partsReplacedJson = o.optString("partsReplacedJson", "[]"),
                    additionalTechnicalNotes = o.optString("additionalTechnicalNotes", ""),
                    finalInspectionResults = o.optString("finalInspectionResults", ""),
                    operationalTest = o.optString("operationalTest", ""),
                    roadTestResults = o.optString("roadTestResults", ""),
                    faultResolvedStatus = o.optString("faultResolvedStatus", "YES"),
                    technicalRecommendations = o.optString("technicalRecommendations", ""),
                    similarFaultRecommendations = o.optString("similarFaultRecommendations", ""),
                    techniciansJson = o.optString("techniciansJson", "[]"),
                    preparedBy = o.optString("preparedBy", ""),
                    technicalSupervisor = o.optString("technicalSupervisor", ""),
                    signaturePath = oldSigPath,
                    supervisorSignaturePath = oldSupSigPath,
                    photosJson = o.optString("photosJson", "[]"),
                    reportLanguage = o.optString("reportLanguage", AppLanguage.ARABIC.code),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            }

            ParsedBackup(
                manufacturers = manufacturers,
                customers = customers,
                vehicleTypes = vehicleTypes,
                masterTechnicians = masterTechnicians,
                vehicles = vehicles,
                reports = reports,
                photoPayloads = photoPayloads,
                signaturePayloads = signaturePayloads,
                language = language,
                themeMode = themeMode,
                reminderDays = reminderDays
            )
        }.getOrNull()
    }

    suspend fun applyRestore(backup: ParsedBackup): RestoreResult = withContext(Dispatchers.IO) {
        val newlyCreatedPaths = mutableListOf<String>()
        runCatching {
            val restoredSigMap = mutableMapOf<String, String>()
            backup.signaturePayloads.forEach { (oldPath, b64) ->
                val newPath = mediaStorage.saveBase64File(b64, isSignature = true, ext = "png")
                if (newPath != null) {
                    newlyCreatedPaths.add(newPath)
                    restoredSigMap[oldPath] = newPath
                }
            }

            val updatedReports = backup.reports.map { r ->
                val restoredPhotos = ReportMapper.decodePhotos(r.photosJson).mapNotNull { photo ->
                    val payload = backup.photoPayloads[photo.filePath] ?: return@mapNotNull null
                    val newPath = mediaStorage.saveBase64File(payload.second, isSignature = false, ext = payload.first)
                    if (newPath != null) {
                        newlyCreatedPaths.add(newPath)
                        photo.copy(filePath = newPath)
                    } else {
                        null
                    }
                }
                val restoredTechs = ReportMapper.decodeTechnicians(r.techniciansJson).map { tech ->
                    tech.copy(signaturePath = tech.signaturePath?.let { restoredSigMap[it] })
                }
                val newSupSig = (r.supervisorSignaturePath ?: r.signaturePath)?.let { restoredSigMap[it] }
                r.copy(
                    photosJson = ReportMapper.encodePhotos(restoredPhotos),
                    techniciansJson = ReportMapper.encodeTechnicians(restoredTechs),
                    signaturePath = newSupSig,
                    supervisorSignaturePath = newSupSig
                )
            }

            repository.replaceAllData(
                manufacturers = backup.manufacturers,
                customers = backup.customers,
                vehicleTypes = backup.vehicleTypes,
                masterTechnicians = backup.masterTechnicians,
                vehicles = backup.vehicles,
                reports = updatedReports
            )

            // Only remove previous media after the database replacement succeeded
            val activeMediaPaths = newlyCreatedPaths.toSet()
            mediaStorage.deleteAllExcept(activeMediaPaths)

            prefs.setLanguage(backup.language, markSelected = true)
            prefs.setThemeMode(backup.themeMode)
            prefs.setReminderIntervalDays(backup.reminderDays)
            prefs.setLastBackupTime(System.currentTimeMillis())

            RestoreResult.Success(backup.vehicles.size, updatedReports.size)
        }.getOrElse {
            newlyCreatedPaths.forEach { mediaStorage.deleteFile(it) }
            RestoreResult.InvalidFile
        }
    }
}
