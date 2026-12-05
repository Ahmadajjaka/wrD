package com.drmaysam.clinic.core

class ClinicStrings(val lang: AppLanguage) {
    private fun t(ar: String, en: String): String = if (lang == AppLanguage.AR) ar else en

    val clinicBrand get() = "DR. MAYSAM"
    val doctorTitle get() = t("د. ميسم ماهر حج حمدو", "Dr. Maysam Maher Haj Hamdo")
    val systemSubtitle get() = t("إدارة عيادة طب الأسنان", "DENTAL CLINIC MANAGEMENT")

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
    val navSettings get() = t("الإعدادات والموظفون", "Settings & Staff")
    val searchPlaceholder get() = t("بحث بالاسم أو الهاتف أو رقم الملف...", "Search by name, phone, or file #...")

    // Auth / Login
    val selectAccount get() = t("اختر الحساب أو اكتب اسم المستخدم", "Select Account or Enter Username")
    val usernameLabel get() = t("اسم المستخدم", "Username")
    val secretPasswordLabel get() = t("الرقم السري / كلمة المرور", "Secret Password")
    val enterPin get() = t("أدخل الرقم السري", "Enter Secret Code")
    val unlock get() = t("تسجيل الدخول", "Sign In")
    val lockApp get() = t("قفل البرنامج", "Lock Session")
    val firstRunSetupTitle get() = t("تهيئة حساب المديرة للعيادة", "Manager Account First-Run Setup")
    val firstRunSetupDesc get() = t(
        "أنشئي اسم المستخدم والرقم السري الخاص بمديرة العيادة للعمل الآمن محلياً، ويمكنك إضافة الموظفين من الإعدادات في أي وقت.",
        "Configure the Clinic Director username and secret password for local authentication. Employees can be added anytime in Settings."
    )
    val adminPinLabel get() = t("الرقم السري للمديرة (4 أحرف/أرقام فأكثر)", "Manager Secret (4+ chars)")
    val secretaryPinLabel get() = t("الرقم السري للموظفة الأولى (اختياري)", "Initial Staff Secret (Optional)")
    val savePinsAndStart get() = t("حفظ الحساب والدخول للعيادة", "Save & Open Clinic")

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
