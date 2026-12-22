package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object ReportMapper {

    fun toDomain(entity: InspectionReportEntity): InspectionReport {
        val decodedRepairItems = decodeRepairWorkItems(entity.repairWorkItemsJson, entity.repairWorksJson)
        val legacyRepairStrings = decodeStringList(entity.repairWorksJson)
            .ifEmpty { decodedRepairItems.map { it.description }.filter { it.isNotBlank() } }
        return InspectionReport(
            id = entity.id,
            reportNumber = entity.reportNumber,
            vehicleId = entity.vehicleId,
            manufacturerId = entity.manufacturerId,
            vehicleMake = entity.vehicleMake,
            vehicleMakeAr = entity.vehicleMakeAr,
            vehicleMakeEn = entity.vehicleMakeEn,
            vehicleModel = entity.vehicleModel,
            vehicleYear = entity.vehicleYear,
            plateNumber = entity.plateNumber,
            vin = entity.vin,
            odometerReading = entity.odometerReading,
            customerId = entity.customerId,
            customerName = entity.customerName,
            customerNameAr = entity.customerNameAr,
            customerNameEn = entity.customerNameEn,
            vehicleTypeId = entity.vehicleTypeId,
            vehicleTypeName = entity.vehicleTypeName,
            vehicleTypeNameAr = entity.vehicleTypeNameAr,
            vehicleTypeNameEn = entity.vehicleTypeNameEn,
            dateOfRepair = entity.dateOfRepair,
            workOrderNumber = entity.workOrderNumber,
            quotationNumber = entity.quotationNumber,
            customerComplaint = entity.customerComplaint,
            initialSymptoms = entity.initialSymptoms,
            vehicleConditionOnArrival = entity.vehicleConditionOnArrival,
            faultCodes = decodeFaultCodes(entity.faultCodesJson),
            diagnosticProcedures = decodeProcedures(entity.diagnosticProceduresJson),
            actualTestResults = entity.actualTestResults,
            measurements = entity.measurements,
            confirmedRootCause = entity.confirmedRootCause,
            repairWorks = legacyRepairStrings,
            repairWorkItems = decodedRepairItems,
            partsReplaced = decodeParts(entity.partsReplacedJson),
            additionalTechnicalNotes = entity.additionalTechnicalNotes,
            finalInspectionResults = entity.finalInspectionResults,
            operationalTest = entity.operationalTest,
            roadTestResults = entity.roadTestResults,
            faultResolvedStatus = ResolvedStatus.fromCode(entity.faultResolvedStatus),
            technicalRecommendations = entity.technicalRecommendations,
            similarFaultRecommendations = entity.similarFaultRecommendations,
            technicians = decodeTechnicians(entity.techniciansJson),
            preparerId = entity.preparerId,
            preparedBy = entity.preparedBy,
            preparedBySignaturePath = entity.preparedBySignaturePath?.takeIf { it.isNotBlank() },
            managerId = entity.managerId,
            technicalSupervisor = entity.technicalSupervisor,
            signaturePath = entity.signaturePath,
            supervisorSignaturePath = entity.supervisorSignaturePath ?: entity.signaturePath,
            photos = decodePhotos(entity.photosJson),
            reportLanguage = AppLanguage.fromCode(entity.reportLanguage),
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt
        )
    }

    fun toEntity(report: InspectionReport): InspectionReportEntity {
        val cleanedWorkItems = if (report.repairWorkItems.isNotEmpty()) {
            report.repairWorkItems
                .map { it.copy(description = it.description.trim()) }
                .filter { it.description.isNotBlank() }
        } else {
            report.repairWorks.map { it.trim() }.filter { it.isNotBlank() }
                .map { RepairWorkItem(description = it, completed = true) }
        }
        val legacyWorksList = cleanedWorkItems.map { it.description }

        return InspectionReportEntity(
            id = report.id,
            reportNumber = report.reportNumber,
            vehicleId = report.vehicleId,
            manufacturerId = report.manufacturerId,
            vehicleMake = report.vehicleMake.trim(),
            vehicleMakeAr = report.vehicleMakeAr.trim(),
            vehicleMakeEn = report.vehicleMakeEn.trim(),
            vehicleModel = report.vehicleModel.trim(),
            vehicleYear = report.vehicleYear.trim(),
            plateNumber = report.plateNumber.trim(),
            vin = report.vin.trim().uppercase(),
            odometerReading = report.odometerReading.trim(),
            customerId = report.customerId,
            customerName = report.customerName.trim(),
            customerNameAr = report.customerNameAr.trim(),
            customerNameEn = report.customerNameEn.trim(),
            vehicleTypeId = report.vehicleTypeId,
            vehicleTypeName = report.vehicleTypeName.trim(),
            vehicleTypeNameAr = report.vehicleTypeNameAr.trim(),
            vehicleTypeNameEn = report.vehicleTypeNameEn.trim(),
            dateOfRepair = report.dateOfRepair.trim(),
            workOrderNumber = report.workOrderNumber.trim(),
            quotationNumber = report.quotationNumber.trim(),
            customerComplaint = report.customerComplaint.trim(),
            initialSymptoms = report.initialSymptoms.trim(),
            vehicleConditionOnArrival = report.vehicleConditionOnArrival.trim(),
            faultCodesJson = encodeFaultCodes(report.faultCodes.filter { it.code.isNotBlank() || it.description.isNotBlank() }),
            diagnosticProceduresJson = encodeProcedures(report.diagnosticProcedures.filter { it.step.isNotBlank() || it.result.isNotBlank() }),
            actualTestResults = report.actualTestResults.trim(),
            measurements = report.measurements.trim(),
            confirmedRootCause = report.confirmedRootCause.trim(),
            repairWorksJson = encodeStringList(legacyWorksList),
            repairWorkItemsJson = encodeRepairWorkItems(cleanedWorkItems),
            partsReplacedJson = encodeParts(report.partsReplaced.filter { it.name.isNotBlank() || it.partNumber.isNotBlank() }),
            additionalTechnicalNotes = report.additionalTechnicalNotes.trim(),
            finalInspectionResults = report.finalInspectionResults.trim(),
            operationalTest = report.operationalTest.trim(),
            roadTestResults = report.roadTestResults.trim(),
            faultResolvedStatus = report.faultResolvedStatus.code,
            technicalRecommendations = report.technicalRecommendations.trim(),
            similarFaultRecommendations = report.similarFaultRecommendations.trim(),
            techniciansJson = encodeTechnicians(
                report.technicians.filter {
                    it.name.isNotBlank() || it.nameAr.isNotBlank() || it.nameEn.isNotBlank() ||
                        it.specialization.isNotBlank() || it.jobTitleAr.isNotBlank() || it.jobTitleEn.isNotBlank()
                }
            ),
            preparerId = report.preparerId,
            preparedBy = report.preparedBy.trim(),
            preparedBySignaturePath = report.preparedBySignaturePath?.takeIf { it.isNotBlank() },
            managerId = report.managerId,
            technicalSupervisor = report.technicalSupervisor.trim(),
            signaturePath = report.signaturePath?.takeIf { it.isNotBlank() } ?: report.supervisorSignaturePath?.takeIf { it.isNotBlank() },
            supervisorSignaturePath = report.supervisorSignaturePath?.takeIf { it.isNotBlank() } ?: report.signaturePath?.takeIf { it.isNotBlank() },
            photosJson = encodePhotos(report.photos),
            reportLanguage = report.reportLanguage.code,
            createdAt = report.createdAt,
            updatedAt = report.updatedAt
        )
    }

    fun encodeRepairWorkItems(list: List<RepairWorkItem>): String {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("description", it.description)
                put("completed", it.completed)
            })
        }
        return arr.toString()
    }

    fun decodeRepairWorkItems(itemsJson: String, legacyListJson: String): List<RepairWorkItem> {
        if (itemsJson.isNotBlank()) {
            val parsed = runCatching {
                val arr = JSONArray(itemsJson)
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    RepairWorkItem(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        description = o.optString("description", ""),
                        completed = o.optBoolean("completed", true)
                    )
                }.filter { it.description.isNotBlank() }
            }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) return parsed
        }
        return decodeStringList(legacyListJson).map {
            RepairWorkItem(description = it, completed = true)
        }
    }

    fun encodeFaultCodes(list: List<FaultCodeItem>): String {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("code", it.code)
                put("description", it.description)
            })
        }
        return arr.toString()
    }

    fun decodeFaultCodes(json: String): List<FaultCodeItem> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            FaultCodeItem(
                id = o.optString("id", UUID.randomUUID().toString()),
                code = o.optString("code", ""),
                description = o.optString("description", "")
            )
        }
    }.getOrDefault(emptyList())

    fun encodeProcedures(list: List<DiagnosticProcedureItem>): String {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("step", it.step)
                put("result", it.result)
            })
        }
        return arr.toString()
    }

    fun decodeProcedures(json: String): List<DiagnosticProcedureItem> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            DiagnosticProcedureItem(
                id = o.optString("id", UUID.randomUUID().toString()),
                step = o.optString("step", ""),
                result = o.optString("result", "")
            )
        }
    }.getOrDefault(emptyList())

    fun encodeStringList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    fun decodeStringList(json: String): List<String> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i -> arr.optString(i, "") }.filter { it.isNotBlank() }
    }.getOrDefault(emptyList())

    fun encodeParts(list: List<PartItem>): String {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
                put("partNumber", it.partNumber)
                put("quantity", it.quantity)
            })
        }
        return arr.toString()
    }

    fun decodeParts(json: String): List<PartItem> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            PartItem(
                id = o.optString("id", UUID.randomUUID().toString()),
                name = o.optString("name", ""),
                partNumber = o.optString("partNumber", ""),
                quantity = o.optString("quantity", "1")
            )
        }
    }.getOrDefault(emptyList())

    fun encodeTechnicians(list: List<TechnicianItem>): String {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("masterTechnicianId", it.masterTechnicianId ?: JSONObject.NULL)
                put("name", it.name)
                put("nameAr", it.nameAr)
                put("nameEn", it.nameEn)
                put("specialization", it.specialization)
                put("jobTitleAr", it.jobTitleAr)
                put("jobTitleEn", it.jobTitleEn)
                put("signaturePath", it.signaturePath ?: JSONObject.NULL)
            })
        }
        return arr.toString()
    }

    fun decodeTechnicians(json: String): List<TechnicianItem> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val fallbackName = o.optString("name", "")
            val fallbackSpec = o.optString("specialization", "")
            TechnicianItem(
                id = o.optString("id", UUID.randomUUID().toString()),
                masterTechnicianId = if (o.isNull("masterTechnicianId")) null else o.optLong("masterTechnicianId"),
                name = fallbackName,
                nameAr = o.optString("nameAr", fallbackName),
                nameEn = o.optString("nameEn", ""),
                specialization = fallbackSpec,
                jobTitleAr = o.optString("jobTitleAr", fallbackSpec),
                jobTitleEn = o.optString("jobTitleEn", ""),
                signaturePath = if (o.isNull("signaturePath")) null else o.optString("signaturePath").takeIf { it.isNotBlank() }
            )
        }
    }.getOrDefault(emptyList())

    fun encodePhotos(list: List<PhotoAttachment>): String {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("filePath", it.filePath)
                put("caption", it.caption)
                put("category", it.category.code)
                put("addedAt", it.addedAt)
            })
        }
        return arr.toString()
    }

    fun decodePhotos(json: String): List<PhotoAttachment> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            PhotoAttachment(
                id = o.optString("id", UUID.randomUUID().toString()),
                filePath = o.optString("filePath", ""),
                caption = o.optString("caption", ""),
                category = PhotoCategory.fromCode(o.optString("category")),
                addedAt = o.optLong("addedAt", System.currentTimeMillis())
            )
        }
    }.getOrDefault(emptyList())
}
