package com.drmaysam.clinic.core

enum class AppLanguage(val code: String, val isRtl: Boolean) {
    AR("ar", true),
    EN("en", false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: AR
    }
}

enum class CurrencyCode(val symbolAr: String, val symbolEn: String) {
    SYP("ل.س", "SYP"),
    USD("$", "USD");

    companion object {
        fun fromString(value: String?): CurrencyCode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SYP
    }
}

enum class UserRole(val titleAr: String, val titleEn: String) {
    ADMIN("المديرة — طبيبة الأسنان", "Clinic Director (Admin)"),
    ASSISTANT_DOCTOR("طبيب/ة أسنان مساعد/ة", "Assistant Dentist"),
    SECRETARY("السكرتيرة / الاستقبال", "Secretary / Reception"),
    NURSE("ممرضة / مساعدة سريرية", "Dental Nurse"),
    ACCOUNTANT("محاسب/ة", "Accountant");

    companion object {
        fun fromString(value: String?): UserRole =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SECRETARY
    }
}

enum class Gender(val titleAr: String, val titleEn: String) {
    FEMALE("أنثى", "Female"),
    MALE("ذكر", "Male");

    companion object {
        fun fromString(value: String?): Gender =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: FEMALE
    }
}

enum class AppointmentStatus(val titleAr: String, val titleEn: String) {
    BOOKED("محجوز", "Booked"),
    CONFIRMED("مؤكد", "Confirmed"),
    ARRIVED("حضر", "Arrived"),
    IN_TREATMENT("قيد العلاج", "In Treatment"),
    COMPLETED("مكتمل", "Completed"),
    NO_SHOW("لم يحضر", "No Show"),
    CANCELLED("ملغي", "Cancelled");

    companion object {
        fun fromString(value: String?): AppointmentStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: BOOKED
    }
}

enum class ToothCondition(val titleAr: String, val titleEn: String, val colorHex: Long) {
    HEALTHY("سليم", "Healthy", 0xFFFAF8F5),
    CARIES("تسوس", "Caries", 0xFFD96B6B),
    FILLING("حشوة", "Filling", 0xFF5B8FB9),
    EXTRACTION("قلع", "Extraction", 0xFF8A817C),
    ROOT_CANAL("علاج عصب", "Root Canal", 0xFFC5A059),
    CROWN("تاج", "Crown", 0xFFD4AF37),
    IMPLANT("زرعة", "Implant", 0xFF4A9079);

    companion object {
        fun fromString(value: String?): ToothCondition =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: HEALTHY
    }
}

enum class PaymentMethod(val titleAr: String, val titleEn: String) {
    CASH("نقدي", "Cash"),
    CARD("بطاقة مصرفية", "Card"),
    BANK_TRANSFER("حوالة مصرفية", "Bank Transfer");

    companion object {
        fun fromString(value: String?): PaymentMethod =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: CASH
    }
}

enum class ExpenseCategory(val titleAr: String, val titleEn: String) {
    RENT("الإيجار", "Rent"),
    ELECTRICITY("الكهرباء", "Electricity"),
    WATER("المياه", "Water"),
    MEDICAL_SUPPLIES("المواد الطبية", "Medical Supplies"),
    MAINTENANCE("الصيانة", "Maintenance"),
    SALARIES("الرواتب", "Salaries"),
    MISCELLANEOUS("مصاريف متنوعة", "Miscellaneous");

    companion object {
        fun fromString(value: String?): ExpenseCategory =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: MISCELLANEOUS
    }
}

enum class CashTransactionType(val titleAr: String, val titleEn: String) {
    RECEIPT("مقبوضات", "Receipt"),
    EXPENSE("مصروفات", "Expense"),
    CLOSING_ADJUSTMENT("تسوية إغلاق يومية", "Daily Closing Adjustment");

    companion object {
        fun fromString(value: String?): CashTransactionType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: RECEIPT
    }
}

enum class Permission {
    MANAGE_PATIENTS,
    MANAGE_APPOINTMENTS,
    RECORD_ATTENDANCE,
    VIEW_MEDICAL_RECORDS,
    EDIT_MEDICAL_RECORDS,
    EDIT_DENTAL_CHART,
    MANAGE_SERVICES,
    MANAGE_BILLING,
    VIEW_SENSITIVE_REPORTS,
    MANAGE_CASH_REGISTER,
    MANAGE_EXPENSES,
    MANAGE_USERS,
    MANAGE_BACKUPS,
    MANAGE_SETTINGS,
    VIEW_AUDIT_LOGS
}
