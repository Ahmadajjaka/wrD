package com.drmaysam.clinic.core

class ClinicStrings(val lang: AppLanguage) {
    private fun t(ar: String, en: String): String = if (lang == AppLanguage.AR) ar else en

    val clinicBrand get() = "DR. MAYSAM"
    val doctorTitle get() = t("د. ميسم ماهر حج حمدو", "Dr. Maysam Maher Haj Hamdo")
    val systemSubtitle get() = t("نظام إدارة عيادة الأسنان الاحترافي", "Professional Dental Clinic Management System")

    // Navigation
    val navDashboard get() = t("لوحة التحكم", "Dashboard")
    val navPatients get() = t("إدارة المرضى", "Patients")
    val navAppointments get() = t("المواعيد والتقويم", "Appointments")
    val navVisits get() = t("سجل الزيارات", "Visits")
    val navDentalChart get() = t("مخطط الأسنان FDI", "FDI Dental Chart")
    val navServices get() = t("الخدمات والأسعار", "Services & Pricing")
    val navAccounting get() = t("المحاسبة والصندوق", "Accounting & Cash")
    val navReports get() = t("التقارير المالية", "Reports")
    val navBackup get() = t("النسخ الاحتياطي", "Backup & Restore")
    val navSettings get() = t("الإعدادات والصلاحيات", "Settings & Users")
    val searchPlaceholder get() = t("بحث بالاسم أو الهاتف أو رقم الملف...", "Search by name, phone, or file #...")

    // Auth / PIN
    val selectAccount get() = t("اختر الحساب", "Select Account")
    val enterPin get() = t("أدخل رمز PIN", "Enter PIN Code")
    val unlock get() = t("دخول آمن", "Secure Unlock")
    val lockApp get() = t("قفل البرنامج", "Lock App")
    val firstRunSetupTitle get() = t("تهيئة رموز الدخول لأول مرة", "First-Run PIN Setup")
    val firstRunSetupDesc get() = t(
        "قم بتعيين رمز PIN لحساب الطبيبة وحساب السكرتيرة للبدء بالعمل الآمن محلياً.",
        "Set local PIN codes for the Doctor (Admin) and Secretary accounts to start securely."
    )
    val adminPinLabel get() = t("رمز PIN الطبيبة (4-8 أرقام)", "Doctor Admin PIN (4-8 digits)")
    val secretaryPinLabel get() = t("رمز PIN السكرتيرة (4-8 أرقام)", "Secretary PIN (4-8 digits)")
    val savePinsAndStart get() = t("حفظ الرموز والبدء", "Save PINs & Launch")

    // Dashboard KPIs
    val totalPatients get() = t("إجمالي المرضى", "Total Patients")
    val newPatientsToday get() = t("المرضى الجدد اليوم", "New Patients Today")
    val todayAppointments get() = t("مواعيد اليوم", "Today's Appointments")
    val arrivedPatients get() = t("المرضى الحاضرون", "Arrived Today")
    val noShowPatients get() = t("لم يحضروا", "No Show")
    val totalVisits get() = t("إجمالي الزيارات", "Total Visits")
    val dailyRevenue get() = t("الإيرادات اليومية", "Daily Revenue")
    val monthlyRevenue get() = t("الإيرادات الشهرية", "Monthly Revenue")
    val totalDebts get() = t("إجمالي الديون", "Total Debts")
    val collectedAmount get() = t("المبالغ المحصلة", "Collected")
    val remainingBalance get() = t("المبالغ المتبقية", "Remaining")
    val openPatientFile get() = t("فتح الملف", "Open File")

    // Common actions
    val add get() = t("إضافة", "Add")
    val save get() = t("حفظ", "Save")
    val edit get() = t("تعديل", "Edit")
    val cancel get() = t("إلغاء", "Cancel")
    val archive get() = t("أرشفة", "Archive")
    val restore get() = t("استعادة", "Restore")
    val delete get() = t("حذف", "Delete")
    val print get() = t("طباعة", "Print")
    val exportPdf get() = t("تصدير PDF", "Export PDF")
    val exportExcel get() = t("تصدير Excel", "Export Excel")
    val exportCsv get() = t("تصدير CSV", "Export CSV")
    val close get() = t("إغلاق", "Close")
    val confirm get() = t("تأكيد", "Confirm")
}
