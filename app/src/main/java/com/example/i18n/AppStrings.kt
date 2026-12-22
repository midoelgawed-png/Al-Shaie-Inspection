package com.example.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.AppLanguage
import com.example.data.PhotoCategory
import com.example.data.ResolvedStatus

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { ArabicStrings }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ARABIC }

interface AppStrings {
    val language: AppLanguage
    val isRtl: Boolean

    // Brand
    val appTitle: String
    val appSubtitle: String
    val companyName: String
    val companyFullBanner: String

    // Language Selection
    val chooseLanguageTitle: String
    val chooseLanguageSubtitle: String
    val arabicLabel: String
    val englishLabel: String
    val offlineBadge: String
    val continueBtn: String

    // Navigation
    val navDashboard: String
    val navReports: String
    val navVehicles: String
    val navSettings: String

    // Dashboard
    val dashboardGreeting: String
    val totalReports: String
    val totalTrucks: String
    val reportsToday: String
    val recentlyUpdated: String
    val newReportBtn: String
    val reportsHistoryBtn: String
    val vehicleRegistryBtn: String
    val settingsBackupBtn: String
    val recentReportsTitle: String
    val viewAll: String
    val noReportsYetTitle: String
    val noReportsYetDesc: String
    val backupReminderTitle: String
    val backupReminderBody: String
    val backupNow: String
    val localStorageReady: String

    // Common Actions
    val save: String
    val cancel: String
    val edit: String
    val delete: String
    val duplicate: String
    val close: String
    val back: String
    val confirm: String
    val search: String
    val add: String
    val clear: String
    val next: String
    val previous: String
    val optional: String
    val required: String
    val done: String
    val yes: String
    val no: String
    val partially: String

    // Report Sections
    val newReportTitle: String
    val editReportTitle: String
    val section1Title: String
    val section2Title: String
    val section3Title: String
    val section4Title: String
    val section5Title: String
    val section6Title: String
    val section7Title: String
    val sectionPhotosTitle: String

    // Report Header & Section 1 Fields
    val reportNumberLabel: String
    val selectRegisteredTruck: String
    val noRegisteredTrucks: String
    val clearVehicleSelection: String
    val vehicleMake: String
    val vehicleModel: String
    val manufacturingYear: String
    val plateNumber: String
    val vinNumber: String
    val odometerReading: String
    val dateOfRepair: String
    val workOrderNumber: String
    val quotationNumber: String
    val kmUnit: String

    // Section 2 Fields
    val customerComplaint: String
    val initialSymptoms: String
    val vehicleConditionOnArrival: String

    // Section 3 Fields
    val faultCodesTitle: String
    val addFaultCode: String
    val faultCodeLabel: String
    val faultDescLabel: String
    val diagnosticProceduresTitle: String
    val addProcedure: String
    val procedureStepLabel: String
    val procedureResultLabel: String
    val actualTestResults: String
    val measurements: String
    val confirmedRootCause: String

    // Section 4 Fields
    val repairWorkTitle: String
    val addRepairWork: String
    val repairWorkItemHint: String
    val partsReplacedTitle: String
    val addPart: String
    val partNameLabel: String
    val partNumberLabel: String
    val quantityLabel: String
    val additionalTechnicalNotes: String

    // Section 5 Fields
    val finalInspectionResults: String
    val operationalTest: String
    val roadTestResults: String
    val faultResolvedQuestion: String

    // Section 6 Fields
    val technicalRecommendations: String
    val similarFaultRecommendations: String

    // Section 7 Fields
    val techniciansTitle: String
    val addTechnician: String
    val technicianNameLabel: String
    val technicianSpecLabel: String
    val preparedByLabel: String
    val technicalSupervisorLabel: String
    val signatureLabel: String
    val signHereHint: String
    val drawSignatureBtn: String
    val replaceSignatureBtn: String
    val clearSignature: String
    val saveSignature: String
    val signatureSaved: String

    // Photos & Attachments
    val takePhotoBtn: String
    val chooseFromGalleryBtn: String
    val photoCaptionLabel: String
    val photoCategoryLabel: String
    val photoCatDamaged: String
    val photoCatScanner: String
    val photoCatGeneral: String
    val replacePhoto: String
    val deletePhoto: String
    val noPhotosAttached: String
    val cameraPermissionDenied: String
    val includePhotosInPdf: String
    val photoPreviewTitle: String

    // Reports History
    val reportsHistoryTitle: String
    val searchReportsHint: String
    val filterAllMakes: String
    val filterByDate: String
    val clearDateFilter: String
    val exportSelectedExcel: String
    val exportAllExcel: String
    val faultSummaryLabel: String
    val leadTechLabel: String
    val deleteReportConfirmTitle: String
    val deleteReportConfirmMsg: String
    val reportSavedMsg: String
    val reportDeletedMsg: String
    val reportDuplicatedMsg: String
    val validationMissingPlateOrMake: String
    val noMatchingReports: String

    // Vehicle Registry
    val vehiclesTitle: String
    val addTruckBtn: String
    val editTruckTitle: String
    val newTruckTitle: String
    val additionalNotes: String
    val searchVehiclesHint: String
    val deleteTruckConfirmTitle: String
    val deleteTruckConfirmMsg: String
    val duplicatePlateError: String
    val duplicateVinError: String
    val truckSavedMsg: String
    val truckDeletedMsg: String
    val validationTruckFields: String
    val truckReportsTitle: String
    val noTrucksFound: String
    val createReportForTruck: String
    val reportsCountSuffix: String

    // Report Detail & Export / Share
    val reportDetailsTitle: String
    val exportPdfBtn: String
    val exportExcelBtn: String
    val shareBtn: String
    val exportShareSheetTitle: String
    val shareWhatsApp: String
    val shareEmail: String
    val shareBluetooth: String
    val shareOtherApps: String
    val saveToDevice: String
    val exportingMsg: String
    val exportSuccessMsg: String
    val exportFailedMsg: String
    val fileSavedMsg: String
    val appNotInstalledMsg: String
    val issuedDateLabel: String
    val reportLanguageLabel: String

    // Settings & Backup
    val settingsTitle: String
    val languageSection: String
    val appearanceSection: String
    val themeLight: String
    val themeDark: String
    val themeSystem: String
    val backupSection: String
    val exportBackupBtn: String
    val importBackupBtn: String
    val lastBackupLabel: String
    val neverBackedUp: String
    val reminderIntervalLabel: String
    val reminderEveryDays: (Int) -> String
    val reminderOff: String
    val backupScopeInfo: String
    val backupCreatedMsg: String
    val backupFailedMsg: String
    val restoreConfirmTitle: String
    val restoreConfirmMsg: String
    val restoreSuccessMsg: String
    val restoreInvalidMsg: String
    val aboutSection: String
    val offlineStorageNote: String
    val versionLabel: String

    // Master Data Management
    val masterDataTitle: String
    val masterDataSubtitle: String
    val manufacturersTitle: String
    val customersTitle: String
    val vehicleTypesTitle: String
    val techniciansMasterTitle: String
    val customerLabel: String
    val vehicleTypeLabel: String
    val jobTitleLabel: String
    val nameArLabel: String
    val nameEnLabel: String
    val jobTitleArLabel: String
    val jobTitleEnLabel: String
    val activeLabel: String
    val inactiveLabel: String
    val activateAction: String
    val deactivateAction: String
    val addEntryBtn: String
    val editEntryTitle: String
    val newEntryTitle: String
    val cannotDeleteLinkedMsg: String
    val cannotDeleteTechLinkedMsg: String
    val entrySavedMsg: String
    val entryDeletedMsg: String
    val entryNameRequiredMsg: String
    val deleteEntryConfirmTitle: String
    val deleteEntryConfirmMsg: String
    val selectOptionPlaceholder: String
    val selectTechniciansBtn: String
    val participatingTechniciansTitle: String
    val supervisorSignatureLabel: String
    val technicianSignatureLabel: String
    val signedBadge: String
    val unsignedBadge: String
    val filterAllCustomers: String
    val entriesCountSuffix: String
    val manageMasterDataHint: String
    val noEntriesFound: String
    val validationSelectMasterFields: String
    val backupScopeInfoV2: String
    val defaultBadge: String
    val addCustomTechnicianBtn: String

    // Personnel Signatures & New Master Categories
    val reportPreparersTitle: String
    val workshopManagersTitle: String
    val savedSignatureBadge: String
    val noSavedSignatureHint: String
    val addSignatureBtn: String
    val updateSignatureBtn: String
    val clearSignatureBtn: String
    val preparerSignatureLabel: String
    val managerSignatureLabel: String
    val selectPreparerPlaceholder: String
    val selectManagerPlaceholder: String
    val cannotDeletePersonnelLinkedMsg: String
    val repairCompletedLabel: String
    val repairPendingLabel: String
    val autoSignatureAppliedHint: String

    // Company Information (PDF Header & Footer)
    val companyInfoTitle: String
    val companyInfoSubtitle: String
    val upperHeaderSectionTitle: String
    val lowerFooterSectionTitle: String
    val leftEnglishSectionTitle: String
    val rightArabicSectionTitle: String
    val logoUrlLabel: String
    val downloadLogoBtn: String
    val pickLogoFromDeviceBtn: String
    val removeLogoBtn: String
    val logoSavedMsg: String
    val logoDownloadFailedMsg: String
    val logoPreviewLabel: String
    val noLogoSelected: String
    val companyNameEnLabel: String
    val companyDescEnLabel: String
    val companyNameArLabel: String
    val companyDescArLabel: String
    val crNumberLabel: String
    val vatNumberLabel: String
    val addressLabel: String
    val telephoneLabel: String
    val mobileLabel: String
    val emailLabel: String
    val socialMediaLabel: String
    val companyInfoSavedMsg: String
    val resetDefaultsBtn: String
    val downloadingMsg: String

    // PDF Preview & Print
    val pdfPreviewTitle: String
    val savePdfBtn: String
    val sharePdfBtn: String
    val printPdfBtn: String
    val returnToEditBtn: String
    val pageLabel: String
    val ofLabel: String
    val printFailedMsg: String
    val previewLoadingMsg: String

    // Maintenance Card
    val maintenanceCardTitle: String
    val maintenanceCardBtn: String
    val completedWorkOnlyTitle: String
    val noCompletedWorkMsg: String
    val driverSectionTitle: String
    val driverFullNameLabel: String
    val driverMobileLabel: String
    val driverSignatureLabel: String
    val saveDriverInfoBtn: String
    val driverInfoSavedMsg: String
    val driverFieldsRequiredMsg: String
    val previewMaintenanceCardBtn: String
    val acknowledgmentTitle: String
    val acknowledgmentTextAr: String
    val acknowledgmentTextEn: String
    val maintenanceDateLabel: String
    val backupScopeInfoV3: String

    fun resolvedLabel(status: ResolvedStatus): String = when (status) {
        ResolvedStatus.YES -> yes
        ResolvedStatus.NO -> no
        ResolvedStatus.PARTIALLY -> partially
    }

    fun photoCategoryLabelFor(category: PhotoCategory): String = when (category) {
        PhotoCategory.DAMAGED -> photoCatDamaged
        PhotoCategory.SCANNER -> photoCatScanner
        PhotoCategory.GENERAL -> photoCatGeneral
    }
}

fun stringsFor(language: AppLanguage): AppStrings =
    if (language == AppLanguage.ARABIC) ArabicStrings else EnglishStrings

object ArabicStrings : AppStrings {
    override val language = AppLanguage.ARABIC
    override val isRtl = true

    override val appTitle = "تقارير الفحص الفني"
    override val appSubtitle = "شاحنات شركة الشائع"
    override val companyName = "شركة الشائع"
    override val companyFullBanner = "تقارير الفحص الفني – شاحنات شركة الشائع"

    override val chooseLanguageTitle = "اختر لغة التطبيق"
    override val chooseLanguageSubtitle = "يمكنك تغيير اللغة لاحقاً من الإعدادات في أي وقت"
    override val arabicLabel = "العربية"
    override val englishLabel = "English"
    override val offlineBadge = "يعمل بالكامل بدون إنترنت • حفظ محلي آمن"
    override val continueBtn = "متابعة"

    override val navDashboard = "الرئيسية"
    override val navReports = "التقارير"
    override val navVehicles = "الشاحنات"
    override val navSettings = "الإعدادات"

    override val dashboardGreeting = "لوحة تحكم الورشة"
    override val totalReports = "إجمالي التقارير"
    override val totalTrucks = "الشاحنات المسجلة"
    override val reportsToday = "تقارير اليوم"
    override val recentlyUpdated = "مُحدثة مؤخراً"
    override val newReportBtn = "إنشاء تقرير جديد"
    override val reportsHistoryBtn = "سجل التقارير"
    override val vehicleRegistryBtn = "سجل الشاحنات"
    override val settingsBackupBtn = "الإعدادات والنسخ الاحتياطي"
    override val recentReportsTitle = "أحدث التقارير"
    override val viewAll = "عرض الكل"
    override val noReportsYetTitle = "لا توجد تقارير مسجلة بعد"
    override val noReportsYetDesc = "اضغط على «إنشاء تقرير جديد» لبدء توثيق أول عملية فحص وإصلاح."
    override val backupReminderTitle = "تذكير بالنسخ الاحتياطي"
    override val backupReminderBody = "جميع التقارير والصور محفوظة محلياً على هذا الهاتف. يُنصح بحفظ نسخة احتياطية."
    override val backupNow = "نسخ الآن"
    override val localStorageReady = "تخزين محلي نشط"

    override val save = "حفظ"
    override val cancel = "إلغاء"
    override val edit = "تعديل"
    override val delete = "حذف"
    override val duplicate = "نسخ"
    override val close = "إغلاق"
    override val back = "رجوع"
    override val confirm = "تأكيد"
    override val search = "بحث"
    override val add = "إضافة"
    override val clear = "مسح"
    override val next = "التالي"
    override val previous = "السابق"
    override val optional = "اختياري"
    override val required = "مطلوب"
    override val done = "تم"
    override val yes = "نعم"
    override val no = "لا"
    override val partially = "جزئياً"

    override val newReportTitle = "تقرير فحص فني جديد"
    override val editReportTitle = "تعديل التقرير الفني"
    override val section1Title = "١. بيانات المركبة"
    override val section2Title = "٢. شكوى العميل والأعراض الأولية"
    override val section3Title = "٣. الفحص والتشخيص"
    override val section4Title = "٤. أعمال الإصلاح والصيانة"
    override val section5Title = "٥. الفحص النهائي"
    override val section6Title = "٦. التوصيات الفنية"
    override val section7Title = "٧. الفنيون المشاركون والتوقيع"
    override val sectionPhotosTitle = "٨. الصور والمرفقات"

    override val reportNumberLabel = "رقم التقرير"
    override val selectRegisteredTruck = "اختيار شاحنة مسجلة مسبقاً"
    override val noRegisteredTrucks = "لا توجد شاحنات مسجلة في السجل بعد"
    override val clearVehicleSelection = "إلغاء الربط"
    override val vehicleMake = "الشركة المصنعة"
    override val vehicleModel = "الطراز"
    override val manufacturingYear = "سنة الصنع"
    override val plateNumber = "رقم اللوحة"
    override val vinNumber = "رقم الهيكل (VIN)"
    override val odometerReading = "قراءة عداد الكيلومترات"
    override val dateOfRepair = "تاريخ الإصلاح"
    override val workOrderNumber = "رقم أمر العمل"
    override val quotationNumber = "رقم عرض السعر (إن وجد)"
    override val kmUnit = "كم"

    override val customerComplaint = "شكوى العميل"
    override val initialSymptoms = "الأعراض الأولية"
    override val vehicleConditionOnArrival = "حالة المركبة عند وصولها"

    override val faultCodesTitle = "أكواد الأعطال (DTC)"
    override val addFaultCode = "إضافة كود عطل"
    override val faultCodeLabel = "كود العطل"
    override val faultDescLabel = "وصف العطل"
    override val diagnosticProceduresTitle = "إجراءات الفحص والتشخيص"
    override val addProcedure = "إضافة إجراء فحص"
    override val procedureStepLabel = "إجراء الفحص"
    override val procedureResultLabel = "النتيجة"
    override val actualTestResults = "نتائج الاختبارات الفعلية"
    override val measurements = "القياسات الفنية"
    override val confirmedRootCause = "السبب الجذري المؤكد للعطل"

    override val repairWorkTitle = "أعمال الإصلاح المنفذة"
    override val addRepairWork = "إضافة عمل إصلاح"
    override val repairWorkItemHint = "وصف عملية الإصلاح المنفذة"
    override val partsReplacedTitle = "قطع الغيار المستبدلة"
    override val addPart = "إضافة قطعة غيار"
    override val partNameLabel = "اسم القطعة"
    override val partNumberLabel = "رقم القطعة"
    override val quantityLabel = "الكمية"
    override val additionalTechnicalNotes = "ملاحظات فنية إضافية"

    override val finalInspectionResults = "نتائج الفحص النهائي"
    override val operationalTest = "اختبار التشغيل"
    override val roadTestResults = "نتائج اختبار الطريق"
    override val faultResolvedQuestion = "هل تم حل العطل؟"

    override val technicalRecommendations = "التوصيات الفنية"
    override val similarFaultRecommendations = "توصيات تشخيص الأعطال المشابهة مستقبلاً"

    override val techniciansTitle = "الفنيون المشاركون"
    override val addTechnician = "إضافة فني"
    override val technicianNameLabel = "اسم الفني"
    override val technicianSpecLabel = "تخصص الفني"
    override val preparedByLabel = "أعد التقرير"
    override val technicalSupervisorLabel = "المشرف الفني"
    override val signatureLabel = "التوقيع"
    override val signHereHint = "ارسم التوقيع داخل الإطار"
    override val drawSignatureBtn = "إضافة توقيع"
    override val replaceSignatureBtn = "تحديث التوقيع"
    override val clearSignature = "مسح التوقيع"
    override val saveSignature = "اعتماد التوقيع"
    override val signatureSaved = "تم حفظ التوقيع"

    override val takePhotoBtn = "التقاط بالكاميرا"
    override val chooseFromGalleryBtn = "اختيار من المعرض"
    override val photoCaptionLabel = "وصف الصورة"
    override val photoCategoryLabel = "تصنيف الصورة"
    override val photoCatDamaged = "جزء تالف"
    override val photoCatScanner = "جهاز الفحص / أكواد"
    override val photoCatGeneral = "عام"
    override val replacePhoto = "استبدال"
    override val deletePhoto = "حذف الصورة"
    override val noPhotosAttached = "لم تتم إضافة صور بعد"
    override val cameraPermissionDenied = "يلزم منح صلاحية الكاميرا لالتقاط الصور مباشرة"
    override val includePhotosInPdf = "تضمين الصور المرفقة في ملف PDF"
    override val photoPreviewTitle = "معاينة الصورة"

    override val reportsHistoryTitle = "سجل التقارير الفنية"
    override val searchReportsHint = "بحث برقم اللوحة أو رقم التقرير..."
    override val filterAllMakes = "الكل"
    override val filterByDate = "تصفية بالتاريخ"
    override val clearDateFilter = "إلغاء التاريخ"
    override val exportSelectedExcel = "تصدير المحدد Excel"
    override val exportAllExcel = "تصدير الكل Excel"
    override val faultSummaryLabel = "ملخص العطل"
    override val leadTechLabel = "الفني المسؤول"
    override val deleteReportConfirmTitle = "حذف التقرير؟"
    override val deleteReportConfirmMsg = "سيتم حذف هذا التقرير مع جميع الصور والتوقيعات المرتبطة به نهائياً من الجهاز."
    override val reportSavedMsg = "تم حفظ التقرير بنجاح"
    override val reportDeletedMsg = "تم حذف التقرير"
    override val reportDuplicatedMsg = "تم إنشاء نسخة من التقرير بنجاح"
    override val validationMissingPlateOrMake = "يرجى إدخال الشركة المصنعة ورقم اللوحة على الأقل"
    override val noMatchingReports = "لا توجد تقارير مطابقة للبحث"

    override val vehiclesTitle = "سجل الشاحنات"
    override val addTruckBtn = "إضافة شاحنة"
    override val editTruckTitle = "تعديل بيانات الشاحنة"
    override val newTruckTitle = "تسجيل شاحنة جديدة"
    override val additionalNotes = "معلومات إضافية"
    override val searchVehiclesHint = "بحث برقم اللوحة أو رقم الهيكل VIN..."
    override val deleteTruckConfirmTitle = "حذف الشاحنة؟"
    override val deleteTruckConfirmMsg = "هل أنت متأكد من حذف هذه الشاحنة من السجل؟ ستبقى التقارير السابقة محفوظة."
    override val duplicatePlateError = "تنبيه: رقم اللوحة مسجل مسبقاً لشاحنة أخرى"
    override val duplicateVinError = "تنبيه: رقم الهيكل (VIN) مسجل مسبقاً لشاحنة أخرى"
    override val truckSavedMsg = "تم حفظ بيانات الشاحنة بنجاح"
    override val truckDeletedMsg = "تم حذف الشاحنة من السجل"
    override val validationTruckFields = "يرجى إدخال الشركة المصنعة والطراز ورقم اللوحة"
    override val truckReportsTitle = "التقارير السابقة للشاحنة"
    override val noTrucksFound = "لا توجد شاحنات مسجلة"
    override val createReportForTruck = "تقرير جديد لهذه الشاحنة"
    override val reportsCountSuffix = "تقرير"

    override val reportDetailsTitle = "تفاصيل التقرير الفني"
    override val exportPdfBtn = "تصدير PDF"
    override val exportExcelBtn = "تصدير Excel"
    override val shareBtn = "مشاركة"
    override val exportShareSheetTitle = "مشاركة وحفظ التقرير"
    override val shareWhatsApp = "مشاركة عبر WhatsApp"
    override val shareEmail = "مشاركة عبر البريد الإلكتروني"
    override val shareBluetooth = "مشاركة عبر Bluetooth"
    override val shareOtherApps = "مشاركة عبر تطبيقات أخرى"
    override val saveToDevice = "حفظ على الجهاز"
    override val exportingMsg = "جارٍ إنشاء الملف..."
    override val exportSuccessMsg = "تم إنشاء الملف بنجاح"
    override val exportFailedMsg = "تعذر إنشاء الملف، يرجى المحاولة مرة أخرى"
    override val fileSavedMsg = "تم حفظ الملف على الجهاز بنجاح"
    override val appNotInstalledMsg = "التطبيق المطلوب غير مثبت، تم فتح قائمة المشاركة العامة"
    override val issuedDateLabel = "تاريخ الإصدار"
    override val reportLanguageLabel = "لغة التقرير"

    override val settingsTitle = "الإعدادات والنسخ الاحتياطي"
    override val languageSection = "لغة التطبيق"
    override val appearanceSection = "المظهر"
    override val themeLight = "فاتح"
    override val themeDark = "ليلي"
    override val themeSystem = "النظام"
    override val backupSection = "النسخ الاحتياطي واستعادة البيانات"
    override val exportBackupBtn = "تصدير نسخة احتياطية كاملة"
    override val importBackupBtn = "استعادة نسخة احتياطية"
    override val lastBackupLabel = "تاريخ آخر نسخة احتياطية"
    override val neverBackedUp = "لم يتم إنشاء نسخة احتياطية بعد"
    override val reminderIntervalLabel = "تذكير النسخ الاحتياطي"
    override val reminderEveryDays: (Int) -> String = { d -> "كل $d أيام" }
    override val reminderOff = "إيقاف"
    override val backupScopeInfo = "تشمل النسخة الاحتياطية: جميع الشاحنات، التقارير، الصور، التوقيعات، والإعدادات واللغة."
    override val backupCreatedMsg = "تم إنشاء النسخة الاحتياطية وحفظها بنجاح"
    override val backupFailedMsg = "تعذر إنشاء النسخة الاحتياطية"
    override val restoreConfirmTitle = "تحذير: استبدال البيانات الحالية"
    override val restoreConfirmMsg = "ستؤدي استعادة النسخة الاحتياطية إلى استبدال جميع التقارير والشاحنات الحالية بالبيانات الموجودة في الملف. هل تريد المتابعة؟"
    override val restoreSuccessMsg = "تمت استعادة النسخة الاحتياطية بنجاح"
    override val restoreInvalidMsg = "ملف النسخة الاحتياطية غير صالح أو تالف"
    override val aboutSection = "حول التطبيق"
    override val offlineStorageNote = "جميع البيانات محفوظة محلياً داخل الهاتف وتعمل بدون إنترنت أو تسجيل دخول."
    override val versionLabel = "الإصدار 1.2"

    // Master Data Management (Arabic)
    override val masterDataTitle = "إدارة البيانات الأساسية"
    override val masterDataSubtitle = "الشركات المصنعة، العملاء، الفنيون، معدو التقارير، مدراء الورشة، وبيانات الشركة"
    override val manufacturersTitle = "الشركات المصنعة"
    override val customersTitle = "العملاء"
    override val vehicleTypesTitle = "أنواع الشاحنات"
    override val techniciansMasterTitle = "الفنيون وتواقيعهم"
    override val customerLabel = "العميل"
    override val vehicleTypeLabel = "نوع الشاحنة"
    override val jobTitleLabel = "المسمى الوظيفي"
    override val nameArLabel = "الاسم بالعربية"
    override val nameEnLabel = "الاسم بالإنجليزية"
    override val jobTitleArLabel = "المسمى الوظيفي بالعربية"
    override val jobTitleEnLabel = "المسمى الوظيفي بالإنجليزية"
    override val activeLabel = "نشط"
    override val inactiveLabel = "موقوف"
    override val activateAction = "تفعيل"
    override val deactivateAction = "إيقاف"
    override val addEntryBtn = "إضافة عنصر جديد"
    override val editEntryTitle = "تعديل البيانات"
    override val newEntryTitle = "إضافة جديد"
    override val cannotDeleteLinkedMsg = "لا يمكن حذف هذا العنصر لأنه مرتبط بشاحنات أو تقارير مسجلة. يرجى إيقافه بدلاً من الحذف أو إعادة ربط الشاحنات أولاً."
    override val cannotDeleteTechLinkedMsg = "لا يمكن حذف هذا الفني لأنه مرتبط بتقارير فحص سابقة. يرجى إيقافه بدلاً من الحذف للحفاظ على السجل."
    override val entrySavedMsg = "تم حفظ البيانات بنجاح"
    override val entryDeletedMsg = "تم حذف العنصر بنجاح"
    override val entryNameRequiredMsg = "يرجى إدخال الاسم بالعربية أو الإنجليزية على الأقل"
    override val deleteEntryConfirmTitle = "تأكيد الحذف"
    override val deleteEntryConfirmMsg = "هل أنت متأكد من حذف هذا العنصر نهائياً من القائمة؟"
    override val selectOptionPlaceholder = "اختر من القائمة"
    override val selectTechniciansBtn = "اختيار الفنيين المشاركين"
    override val participatingTechniciansTitle = "الفنيون المشاركون والتوقيع"
    override val supervisorSignatureLabel = "توقيع مدير الورشة / المشرف"
    override val technicianSignatureLabel = "توقيع الفني"
    override val signedBadge = "موقّع"
    override val unsignedBadge = "بدون توقيع"
    override val filterAllCustomers = "كل العملاء"
    override val entriesCountSuffix = "عنصر"
    override val manageMasterDataHint = "يمكنك إضافة أو تعديل أو إيقاف العناصر وحفظ التواقيع دون فقدان السجلات السابقة"
    override val noEntriesFound = "لا توجد عناصر مطابقة"
    override val validationSelectMasterFields = "يرجى اختيار الشركة المصنعة والعميل ونوع الشاحنة وإدخال الطراز ورقم اللوحة"
    override val backupScopeInfoV2 = "تشمل النسخة الاحتياطية: جميع القوائم الأساسية، الشاحنات، التقارير، الصور، التواقيع، بيانات الشركة، كروت الصيانة، والإعدادات واللغة."
    override val defaultBadge = "أساسي"
    override val addCustomTechnicianBtn = "إضافة فني يدوياً"

    // Personnel Signatures & New Master Categories
    override val reportPreparersTitle = "معدو التقارير"
    override val workshopManagersTitle = "مدراء الورشة"
    override val savedSignatureBadge = "توقيع محفوظ"
    override val noSavedSignatureHint = "لا يوجد توقيع محفوظ بعد"
    override val addSignatureBtn = "إضافة توقيع"
    override val updateSignatureBtn = "تحديث التوقيع"
    override val clearSignatureBtn = "مسح التوقيع"
    override val preparerSignatureLabel = "توقيع معد التقرير"
    override val managerSignatureLabel = "توقيع مدير الورشة"
    override val selectPreparerPlaceholder = "اختر معد التقرير"
    override val selectManagerPlaceholder = "اختر مدير الورشة"
    override val cannotDeletePersonnelLinkedMsg = "لا يمكن حذف هذا الشخص لأنه مرتبط بتقارير سابقة. يرجى إيقافه بدلاً من الحذف للحفاظ على السجل."
    override val repairCompletedLabel = "مكتمل"
    override val repairPendingLabel = "معلق / مرفوض"
    override val autoSignatureAppliedHint = "تم إدراج التوقيع المحفوظ تلقائياً"

    // Company Information
    override val companyInfoTitle = "بيانات الشركة"
    override val companyInfoSubtitle = "ترويسة وتذييل ملفات PDF ثنائية اللغة والشعار"
    override val upperHeaderSectionTitle = "الترويسة العلوية – معلومات الشركة"
    override val lowerFooterSectionTitle = "التذييل السفلي – معلومات التواصل"
    override val leftEnglishSectionTitle = "الجهة اليسرى – الإنجليزية (ثابتة)"
    override val rightArabicSectionTitle = "الجهة اليمنى – العربية (ثابتة)"
    override val logoUrlLabel = "رابط شعار الشركة (URL)"
    override val downloadLogoBtn = "تحميل الشعار وحفظه"
    override val pickLogoFromDeviceBtn = "اختيار شعار من الجهاز"
    override val removeLogoBtn = "إزالة الشعار"
    override val logoSavedMsg = "تم حفظ شعار الشركة محلياً بنجاح"
    override val logoDownloadFailedMsg = "تعذر تحميل الشعار من الرابط. تأكد من الاتصال أو اختر صورة من الجهاز."
    override val logoPreviewLabel = "معاينة الشعار"
    override val noLogoSelected = "لم يتم حفظ شعار بعد"
    override val companyNameEnLabel = "اسم الشركة بالإنجليزية"
    override val companyDescEnLabel = "وصف الشركة بالإنجليزية"
    override val companyNameArLabel = "اسم الشركة بالعربية"
    override val companyDescArLabel = "وصف الشركة بالعربية"
    override val crNumberLabel = "رقم السجل التجاري"
    override val vatNumberLabel = "الرقم الضريبي"
    override val addressLabel = "العنوان"
    override val telephoneLabel = "الهاتف"
    override val mobileLabel = "الجوال"
    override val emailLabel = "البريد الإلكتروني"
    override val socialMediaLabel = "حسابات التواصل الاجتماعي"
    override val companyInfoSavedMsg = "تم حفظ بيانات الشركة بنجاح"
    override val resetDefaultsBtn = "استعادة الافتراضي"
    override val downloadingMsg = "جارٍ التحميل..."

    // PDF Preview & Print
    override val pdfPreviewTitle = "معاينة ملف PDF"
    override val savePdfBtn = "حفظ PDF"
    override val sharePdfBtn = "مشاركة PDF"
    override val printPdfBtn = "طباعة PDF"
    override val returnToEditBtn = "العودة للتعديل"
    override val pageLabel = "صفحة"
    override val ofLabel = "من"
    override val printFailedMsg = "تعذر فتح خدمة الطباعة"
    override val previewLoadingMsg = "جارٍ تجهيز معاينة الصفحات..."

    // Maintenance Card
    override val maintenanceCardTitle = "كارت الصيانة"
    override val maintenanceCardBtn = "كارت الصيانة"
    override val completedWorkOnlyTitle = "أعمال الصيانة المكتملة فقط"
    override val noCompletedWorkMsg = "لا توجد أعمال صيانة محددة كمكتملة في هذا التقرير."
    override val driverSectionTitle = "بيانات السائق والتوقيع"
    override val driverFullNameLabel = "اسم السائق الكامل"
    override val driverMobileLabel = "رقم جوال السائق"
    override val driverSignatureLabel = "توقيع السائق"
    override val saveDriverInfoBtn = "حفظ بيانات وتوقيع السائق"
    override val driverInfoSavedMsg = "تم حفظ بيانات وتوقيع السائق بنجاح"
    override val driverFieldsRequiredMsg = "يرجى إدخال اسم السائق ورقم الجوال"
    override val previewMaintenanceCardBtn = "معاينة كارت الصيانة"
    override val acknowledgmentTitle = "إقرار الاستلام"
    override val acknowledgmentTextAr = "أقر أنا السائق المذكور أعلاه باستلام المركبة بعد الانتهاء من أعمال الصيانة الموضحة في هذا الكارت، وأؤكد استلامها بحالتها الموضحة بعد المعاينة."
    override val acknowledgmentTextEn = "I, the undersigned driver, acknowledge receiving the vehicle after completion of the maintenance work listed in this card, and confirm that I have received it in its inspected condition."
    override val maintenanceDateLabel = "تاريخ الصيانة"
    override val backupScopeInfoV3 = "تشمل النسخة الاحتياطية: جميع القوائم الأساسية، الفنيين ومعدي التقارير ومدراء الورشة مع تواقيعهم، بيانات الشركة والشعار، الشاحنات، التقارير، الصور، كروت الصيانة، والإعدادات."
}

object EnglishStrings : AppStrings {
    override val language = AppLanguage.ENGLISH
    override val isRtl = false

    override val appTitle = "Technical Inspection Reports"
    override val appSubtitle = "Al Shaie Company Trucks"
    override val companyName = "Al Shaie Company"
    override val companyFullBanner = "Al Shaie Company – Truck Technical Inspection Reports"

    override val chooseLanguageTitle = "Select App Language"
    override val chooseLanguageSubtitle = "You can change the language anytime from Settings"
    override val arabicLabel = "العربية"
    override val englishLabel = "English"
    override val offlineBadge = "Works fully offline • Safe local device storage"
    override val continueBtn = "Continue"

    override val navDashboard = "Dashboard"
    override val navReports = "Reports"
    override val navVehicles = "Trucks"
    override val navSettings = "Settings"

    override val dashboardGreeting = "Workshop Control Panel"
    override val totalReports = "Total Reports"
    override val totalTrucks = "Registered Trucks"
    override val reportsToday = "Reports Today"
    override val recentlyUpdated = "Recently Updated"
    override val newReportBtn = "New Report"
    override val reportsHistoryBtn = "Reports History"
    override val vehicleRegistryBtn = "Vehicle Registry"
    override val settingsBackupBtn = "Settings & Backup"
    override val recentReportsTitle = "Recent Reports"
    override val viewAll = "View All"
    override val noReportsYetTitle = "No inspection reports yet"
    override val noReportsYetDesc = "Tap \"New Report\" to document your first truck inspection and repair."
    override val backupReminderTitle = "Backup Reminder"
    override val backupReminderBody = "All reports and photos are stored locally on this phone. Save a full backup regularly."
    override val backupNow = "Backup Now"
    override val localStorageReady = "Offline storage ready"

    override val save = "Save"
    override val cancel = "Cancel"
    override val edit = "Edit"
    override val delete = "Delete"
    override val duplicate = "Duplicate"
    override val close = "Close"
    override val back = "Back"
    override val confirm = "Confirm"
    override val search = "Search"
    override val add = "Add"
    override val clear = "Clear"
    override val next = "Next"
    override val previous = "Previous"
    override val optional = "Optional"
    override val required = "Required"
    override val done = "Done"
    override val yes = "Yes"
    override val no = "No"
    override val partially = "Partially"

    override val newReportTitle = "New Technical Report"
    override val editReportTitle = "Edit Technical Report"
    override val section1Title = "1. Vehicle Information"
    override val section2Title = "2. Customer Complaint & Symptoms"
    override val section3Title = "3. Inspection & Diagnostics"
    override val section4Title = "4. Repair Work & Maintenance"
    override val section5Title = "5. Final Inspection"
    override val section6Title = "6. Technical Recommendations"
    override val section7Title = "7. Technicians & Signature"
    override val sectionPhotosTitle = "8. Photos & Attachments"

    override val reportNumberLabel = "Report Number"
    override val selectRegisteredTruck = "Select Registered Truck"
    override val noRegisteredTrucks = "No trucks registered yet"
    override val clearVehicleSelection = "Unlink"
    override val vehicleMake = "Vehicle Make"
    override val vehicleModel = "Model"
    override val manufacturingYear = "Manufacturing Year"
    override val plateNumber = "Plate Number"
    override val vinNumber = "VIN (Chassis No.)"
    override val odometerReading = "Odometer Reading"
    override val dateOfRepair = "Date of Repair"
    override val workOrderNumber = "Work Order Number"
    override val quotationNumber = "Quotation Number (Optional)"
    override val kmUnit = "km"

    override val customerComplaint = "Customer Complaint"
    override val initialSymptoms = "Initial Symptoms"
    override val vehicleConditionOnArrival = "Vehicle Condition on Arrival"

    override val faultCodesTitle = "Diagnostic Fault Codes (DTC)"
    override val addFaultCode = "Add Fault Code"
    override val faultCodeLabel = "Fault Code"
    override val faultDescLabel = "Fault Description"
    override val diagnosticProceduresTitle = "Diagnostic Procedures"
    override val addProcedure = "Add Procedure"
    override val procedureStepLabel = "Diagnostic Step"
    override val procedureResultLabel = "Result"
    override val actualTestResults = "Actual Test Results"
    override val measurements = "Technical Measurements"
    override val confirmedRootCause = "Confirmed Root Cause"

    override val repairWorkTitle = "Repair Work Carried Out"
    override val addRepairWork = "Add Repair Work"
    override val repairWorkItemHint = "Describe repair work carried out"
    override val partsReplacedTitle = "Parts Replaced"
    override val addPart = "Add Part"
    override val partNameLabel = "Part Name"
    override val partNumberLabel = "Part Number"
    override val quantityLabel = "Quantity"
    override val additionalTechnicalNotes = "Additional Technical Notes"

    override val finalInspectionResults = "Final Inspection Results"
    override val operationalTest = "Operational Test"
    override val roadTestResults = "Road Test Results"
    override val faultResolvedQuestion = "Has the fault been resolved?"

    override val technicalRecommendations = "Technical Recommendations"
    override val similarFaultRecommendations = "Recommendations for Similar Faults"

    override val techniciansTitle = "Assigned Technicians"
    override val addTechnician = "Add Technician"
    override val technicianNameLabel = "Technician Name"
    override val technicianSpecLabel = "Specialization"
    override val preparedByLabel = "Report Prepared By"
    override val technicalSupervisorLabel = "Technical Supervisor"
    override val signatureLabel = "Signature"
    override val signHereHint = "Draw signature inside the frame"
    override val drawSignatureBtn = "Add Signature"
    override val replaceSignatureBtn = "Update Signature"
    override val clearSignature = "Clear"
    override val saveSignature = "Save Signature"
    override val signatureSaved = "Signature attached"

    override val takePhotoBtn = "Take Photo"
    override val chooseFromGalleryBtn = "From Gallery"
    override val photoCaptionLabel = "Photo Description"
    override val photoCategoryLabel = "Category"
    override val photoCatDamaged = "Damaged Part"
    override val photoCatScanner = "Scanner / DTC"
    override val photoCatGeneral = "General"
    override val replacePhoto = "Replace"
    override val deletePhoto = "Delete Photo"
    override val noPhotosAttached = "No photos attached yet"
    override val cameraPermissionDenied = "Camera permission is required to capture photos directly"
    override val includePhotosInPdf = "Include attached photos in PDF"
    override val photoPreviewTitle = "Photo Preview"

    override val reportsHistoryTitle = "Technical Reports History"
    override val searchReportsHint = "Search by plate number or report #..."
    override val filterAllMakes = "All"
    override val filterByDate = "Filter by Date"
    override val clearDateFilter = "Clear Date"
    override val exportSelectedExcel = "Export Selected Excel"
    override val exportAllExcel = "Export All Excel"
    override val faultSummaryLabel = "Fault Summary"
    override val leadTechLabel = "Technician"
    override val deleteReportConfirmTitle = "Delete Report?"
    override val deleteReportConfirmMsg = "This report and all linked photos and signatures will be permanently deleted from the device."
    override val reportSavedMsg = "Report saved successfully"
    override val reportDeletedMsg = "Report deleted"
    override val reportDuplicatedMsg = "Report duplicated successfully"
    override val validationMissingPlateOrMake = "Please enter at least Vehicle Make and Plate Number"
    override val noMatchingReports = "No reports match your search"

    override val vehiclesTitle = "Vehicle Registry"
    override val addTruckBtn = "Add Truck"
    override val editTruckTitle = "Edit Truck Details"
    override val newTruckTitle = "Register New Truck"
    override val additionalNotes = "Additional Notes"
    override val searchVehiclesHint = "Search by plate number or VIN..."
    override val deleteTruckConfirmTitle = "Delete Truck?"
    override val deleteTruckConfirmMsg = "Remove this truck from the registry? Existing reports will remain saved."
    override val duplicatePlateError = "Warning: Plate number is already registered for another truck"
    override val duplicateVinError = "Warning: VIN is already registered for another truck"
    override val truckSavedMsg = "Truck saved successfully"
    override val truckDeletedMsg = "Truck deleted from registry"
    override val validationTruckFields = "Please enter Make, Model, and Plate Number"
    override val truckReportsTitle = "Previous Reports"
    override val noTrucksFound = "No trucks registered yet"
    override val createReportForTruck = "New Report for Truck"
    override val reportsCountSuffix = "reports"

    override val reportDetailsTitle = "Technical Report Details"
    override val exportPdfBtn = "Export PDF"
    override val exportExcelBtn = "Export Excel"
    override val shareBtn = "Share"
    override val exportShareSheetTitle = "Share & Save Report"
    override val shareWhatsApp = "Share via WhatsApp"
    override val shareEmail = "Share via Email"
    override val shareBluetooth = "Share via Bluetooth"
    override val shareOtherApps = "Share via Other Apps"
    override val saveToDevice = "Save to Device"
    override val exportingMsg = "Generating file..."
    override val exportSuccessMsg = "File generated successfully"
    override val exportFailedMsg = "Failed to generate file, please try again"
    override val fileSavedMsg = "File saved to device successfully"
    override val appNotInstalledMsg = "Requested app not available, opening general share menu"
    override val issuedDateLabel = "Issue Date"
    override val reportLanguageLabel = "Report Language"

    override val settingsTitle = "Settings & Backup"
    override val languageSection = "App Language"
    override val appearanceSection = "Appearance"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val themeSystem = "System"
    override val backupSection = "Backup & Restore"
    override val exportBackupBtn = "Export Full Backup"
    override val importBackupBtn = "Import Backup"
    override val lastBackupLabel = "Last Backup Date"
    override val neverBackedUp = "Never backed up"
    override val reminderIntervalLabel = "Backup Reminder"
    override val reminderEveryDays: (Int) -> String = { d -> "Every $d days" }
    override val reminderOff = "Off"
    override val backupScopeInfo = "Includes: all trucks, reports, photos, signatures, settings, and language."
    override val backupCreatedMsg = "Full backup created successfully"
    override val backupFailedMsg = "Failed to create backup"
    override val restoreConfirmTitle = "Warning: Replace Current Data"
    override val restoreConfirmMsg = "Restoring this backup will replace all current trucks and reports with the backup contents. Continue?"
    override val restoreSuccessMsg = "Backup restored successfully"
    override val restoreInvalidMsg = "Invalid or corrupted backup file"
    override val aboutSection = "About"
    override val offlineStorageNote = "All data is stored locally on this phone and works without internet or login."
    override val versionLabel = "Version 1.2"

    // Master Data Management (English)
    override val masterDataTitle = "Master Data Management"
    override val masterDataSubtitle = "Manufacturers, Customers, Technicians, Preparers, Managers & Company Info"
    override val manufacturersTitle = "Vehicle Manufacturers"
    override val customersTitle = "Customers"
    override val vehicleTypesTitle = "Vehicle Types"
    override val techniciansMasterTitle = "Technicians & Signatures"
    override val customerLabel = "Customer"
    override val vehicleTypeLabel = "Vehicle Type"
    override val jobTitleLabel = "Job Title"
    override val nameArLabel = "Arabic Name"
    override val nameEnLabel = "English Name"
    override val jobTitleArLabel = "Job Title (Arabic)"
    override val jobTitleEnLabel = "Job Title (English)"
    override val activeLabel = "Active"
    override val inactiveLabel = "Inactive"
    override val activateAction = "Activate"
    override val deactivateAction = "Deactivate"
    override val addEntryBtn = "Add New Entry"
    override val editEntryTitle = "Edit Entry"
    override val newEntryTitle = "New Entry"
    override val cannotDeleteLinkedMsg = "Cannot delete: this entry is linked to existing trucks or reports. Deactivate it instead or reassign those trucks first."
    override val cannotDeleteTechLinkedMsg = "Cannot delete: this technician appears in saved historical reports. Deactivate instead to preserve history."
    override val entrySavedMsg = "Entry saved successfully"
    override val entryDeletedMsg = "Entry deleted"
    override val entryNameRequiredMsg = "Please enter at least an Arabic or English name"
    override val deleteEntryConfirmTitle = "Confirm Deletion"
    override val deleteEntryConfirmMsg = "Permanently delete this entry from the list?"
    override val selectOptionPlaceholder = "Select from list"
    override val selectTechniciansBtn = "Select Participating Technicians"
    override val participatingTechniciansTitle = "Participating Technicians & Signatures"
    override val supervisorSignatureLabel = "Workshop Manager / Supervisor Signature"
    override val technicianSignatureLabel = "Technician Signature"
    override val signedBadge = "Signed"
    override val unsignedBadge = "Unsigned"
    override val filterAllCustomers = "All Customers"
    override val entriesCountSuffix = "items"
    override val manageMasterDataHint = "Add, edit, deactivate entries, and save permanent signatures without affecting historical records"
    override val noEntriesFound = "No matching entries"
    override val validationSelectMasterFields = "Please select Manufacturer, Customer, Vehicle Type and enter Model and Plate Number"
    override val backupScopeInfoV2 = "Includes: all master data, personnel signatures, company info, trucks, reports, photos, maintenance cards, and settings."
    override val defaultBadge = "Default"
    override val addCustomTechnicianBtn = "Add Custom Technician"

    // Personnel Signatures & New Master Categories
    override val reportPreparersTitle = "Report Preparers"
    override val workshopManagersTitle = "Workshop Managers"
    override val savedSignatureBadge = "Signature Saved"
    override val noSavedSignatureHint = "No saved signature yet"
    override val addSignatureBtn = "Add Signature"
    override val updateSignatureBtn = "Update Signature"
    override val clearSignatureBtn = "Clear Signature"
    override val preparerSignatureLabel = "Report Preparer Signature"
    override val managerSignatureLabel = "Workshop Manager Signature"
    override val selectPreparerPlaceholder = "Select Report Preparer"
    override val selectManagerPlaceholder = "Select Workshop Manager"
    override val cannotDeletePersonnelLinkedMsg = "Cannot delete: this person is linked to saved historical reports. Deactivate instead to preserve history."
    override val repairCompletedLabel = "Completed"
    override val repairPendingLabel = "Pending / Rejected"
    override val autoSignatureAppliedHint = "Saved signature inserted automatically"

    // Company Information
    override val companyInfoTitle = "Company Information"
    override val companyInfoSubtitle = "Bilingual PDF letterhead, footer contact details & logo"
    override val upperHeaderSectionTitle = "Upper Header – Company Information"
    override val lowerFooterSectionTitle = "Lower Footer – Contact Information"
    override val leftEnglishSectionTitle = "Left Side – English (Fixed)"
    override val rightArabicSectionTitle = "Right Side – Arabic (Fixed)"
    override val logoUrlLabel = "Company Logo URL"
    override val downloadLogoBtn = "Download & Save Logo"
    override val pickLogoFromDeviceBtn = "Choose Logo from Device"
    override val removeLogoBtn = "Remove Logo"
    override val logoSavedMsg = "Company logo saved locally"
    override val logoDownloadFailedMsg = "Could not download logo from URL. Check connection or pick an image from your device."
    override val logoPreviewLabel = "Logo Preview"
    override val noLogoSelected = "No logo saved yet"
    override val companyNameEnLabel = "English Company Name"
    override val companyDescEnLabel = "English Company Description"
    override val companyNameArLabel = "Arabic Company Name"
    override val companyDescArLabel = "Arabic Company Description"
    override val crNumberLabel = "Commercial Registration No."
    override val vatNumberLabel = "VAT Registration No."
    override val addressLabel = "Address"
    override val telephoneLabel = "Telephone"
    override val mobileLabel = "Mobile"
    override val emailLabel = "Email"
    override val socialMediaLabel = "Social Media Handle"
    override val companyInfoSavedMsg = "Company information saved"
    override val resetDefaultsBtn = "Reset Defaults"
    override val downloadingMsg = "Downloading..."

    // PDF Preview & Print
    override val pdfPreviewTitle = "PDF Preview"
    override val savePdfBtn = "Save PDF"
    override val sharePdfBtn = "Share PDF"
    override val printPdfBtn = "Print PDF"
    override val returnToEditBtn = "Return to Edit"
    override val pageLabel = "Page"
    override val ofLabel = "of"
    override val printFailedMsg = "Could not start printing service"
    override val previewLoadingMsg = "Rendering pages..."

    // Maintenance Card
    override val maintenanceCardTitle = "Maintenance Card"
    override val maintenanceCardBtn = "Maintenance Card"
    override val completedWorkOnlyTitle = "Completed Maintenance Work Only"
    override val noCompletedWorkMsg = "No repair items are marked as completed in this report."
    override val driverSectionTitle = "Driver Information & Signature"
    override val driverFullNameLabel = "Driver Full Name"
    override val driverMobileLabel = "Driver Mobile Number"
    override val driverSignatureLabel = "Driver Signature"
    override val saveDriverInfoBtn = "Save Driver Info & Signature"
    override val driverInfoSavedMsg = "Driver information and signature saved"
    override val driverFieldsRequiredMsg = "Please enter the driver's full name and mobile number"
    override val previewMaintenanceCardBtn = "Preview Maintenance Card"
    override val acknowledgmentTitle = "Acknowledgment Statement"
    override val acknowledgmentTextAr = "أقر أنا السائق المذكور أعلاه باستلام المركبة بعد الانتهاء من أعمال الصيانة الموضحة في هذا الكارت، وأؤكد استلامها بحالتها الموضحة بعد المعاينة."
    override val acknowledgmentTextEn = "I, the undersigned driver, acknowledge receiving the vehicle after completion of the maintenance work listed in this card, and confirm that I have received it in its inspected condition."
    override val maintenanceDateLabel = "Maintenance Date"
    override val backupScopeInfoV3 = "Includes: master data, technicians, preparers & managers with signatures, company info & logo, trucks, reports, photos, maintenance cards, and settings."
}
