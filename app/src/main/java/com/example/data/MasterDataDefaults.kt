package com.example.data

object MasterDataDefaults {

    fun defaultManufacturers(): List<ManufacturerEntity> = listOf(
        ManufacturerEntity(nameAr = "مرسيدس اكتروس", nameEn = "Mercedes-Benz Actros", isDefault = true),
        ManufacturerEntity(nameAr = "فولفو", nameEn = "Volvo", isDefault = true),
        ManufacturerEntity(nameAr = "مان", nameEn = "MAN", isDefault = true),
        ManufacturerEntity(nameAr = "ايسوزو", nameEn = "Isuzu", isDefault = true),
        ManufacturerEntity(nameAr = "هيواندي", nameEn = "Hyundai", isDefault = true),
        ManufacturerEntity(nameAr = "ميتسوبشي", nameEn = "Mitsubishi", isDefault = true),
        ManufacturerEntity(nameAr = "رينو", nameEn = "Renault", isDefault = true),
        ManufacturerEntity(nameAr = "سينوترك", nameEn = "SINOTRUK", isDefault = true),
        ManufacturerEntity(nameAr = "شكمان", nameEn = "Shacman", isDefault = true),
        ManufacturerEntity(nameAr = "ايفكو", nameEn = "IVECO", isDefault = true),
        ManufacturerEntity(nameAr = "جاك", nameEn = "JAC", isDefault = true)
    )

    fun defaultCustomers(): List<CustomerEntity> = listOf(
        CustomerEntity(nameAr = "شركة أسواق التميمي", nameEn = "Tamimi Markets Company", isDefault = true),
        CustomerEntity(nameAr = "شركة بن زقر", nameEn = "Binzagr Company", isDefault = true),
        CustomerEntity(nameAr = "شركة العيسائي للتوزيع", nameEn = "Al Essa Distribution Company", isDefault = true),
        CustomerEntity(nameAr = "شركة الطرد الأمن", nameEn = "SAP LOGISTIC Company", isDefault = true),
        CustomerEntity(nameAr = "شركة ايبلس", nameEn = "Aplus Company", isDefault = true),
        CustomerEntity(nameAr = "مؤسسة خطوط الإنجاز للنقليات", nameEn = "Enjaz Lines Transport Establishment", isDefault = true),
        CustomerEntity(nameAr = "عميل نقدي", nameEn = "Cash Customer", isDefault = true)
    )

    fun defaultVehicleTypes(): List<VehicleTypeEntity> = listOf(
        VehicleTypeEntity(nameAr = "شاحنة نقل ثقيل", nameEn = "Heavy Truck", isDefault = true),
        VehicleTypeEntity(nameAr = "بيك أب", nameEn = "Pickup", isDefault = true),
        VehicleTypeEntity(nameAr = "فان", nameEn = "Van", isDefault = true),
        VehicleTypeEntity(nameAr = "دينا", nameEn = "Dyna", isDefault = true),
        VehicleTypeEntity(nameAr = "ثلاجة", nameEn = "Refrigerated Truck", isDefault = true)
    )

    fun defaultTechnicians(): List<MasterTechnicianEntity> = listOf(
        MasterTechnicianEntity(nameAr = "بلال", jobTitleAr = "ميكانيكي", nameEn = "Bilal", jobTitleEn = "Mechanic", isDefault = true),
        MasterTechnicianEntity(nameAr = "عثمان", jobTitleAr = "ميكانيكي", nameEn = "Othman", jobTitleEn = "Mechanic", isDefault = true),
        MasterTechnicianEntity(nameAr = "سلمان", jobTitleAr = "ميكانيكي", nameEn = "Salman", jobTitleEn = "Mechanic", isDefault = true),
        MasterTechnicianEntity(nameAr = "أبو حسين", jobTitleAr = "فني هواء", nameEn = "Abu Hussein", jobTitleEn = "Air Systems Technician", isDefault = true),
        MasterTechnicianEntity(nameAr = "سيفا", jobTitleAr = "فني كمبيوتر", nameEn = "Siva", jobTitleEn = "Computer Diagnostics Technician", isDefault = true),
        MasterTechnicianEntity(nameAr = "بنديت", jobTitleAr = "فني كهرباء", nameEn = "Bandit", jobTitleEn = "Auto Electrician", isDefault = true),
        MasterTechnicianEntity(nameAr = "زين", jobTitleAr = "سمكري وحداد", nameEn = "Zain", jobTitleEn = "Bodywork & Metal Technician", isDefault = true),
        MasterTechnicianEntity(nameAr = "ساجي", jobTitleAr = "سمكري وحداد", nameEn = "Saji", jobTitleEn = "Bodywork & Metal Technician", isDefault = true),
        MasterTechnicianEntity(nameAr = "رضوان", jobTitleAr = "سمكري وحداد", nameEn = "Radwan", jobTitleEn = "Bodywork & Metal Technician", isDefault = true),
        MasterTechnicianEntity(nameAr = "ميتاب", jobTitleAr = "سمكري وحداد", nameEn = "Metab", jobTitleEn = "Bodywork & Metal Technician", isDefault = true),
        MasterTechnicianEntity(nameAr = "لقمان", jobTitleAr = "سمكري وحداد", nameEn = "Luqman", jobTitleEn = "Bodywork & Metal Technician", isDefault = true),
        MasterTechnicianEntity(nameAr = "علي", jobTitleAr = "بوية", nameEn = "Ali", jobTitleEn = "Painter", isDefault = true),
        MasterTechnicianEntity(nameAr = "ساجر", jobTitleAr = "بوية", nameEn = "Sajer", jobTitleEn = "Painter", isDefault = true),
        MasterTechnicianEntity(nameAr = "سالفراج", jobTitleAr = "بوية", nameEn = "Salvraj", jobTitleEn = "Painter", isDefault = true),
        MasterTechnicianEntity(nameAr = "دلشان", jobTitleAr = "بوية", nameEn = "Dilshan", jobTitleEn = "Painter", isDefault = true)
    )
}
