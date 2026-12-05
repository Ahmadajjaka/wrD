package com.drmaysam.clinic.reports

import com.drmaysam.clinic.appointments.AppointmentRepository
import com.drmaysam.clinic.billing.BillingRepository
import com.drmaysam.clinic.core.AppointmentStatus
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.CurrencyCode
import com.drmaysam.clinic.core.DashboardMetrics
import com.drmaysam.clinic.core.Permission
import com.drmaysam.clinic.core.UserAccount
import com.drmaysam.clinic.database.ClinicDatabase
import com.drmaysam.clinic.security.AccessControl
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

enum class ReportPeriod(val titleAr: String, val titleEn: String) {
    DAILY("يومي", "Daily"),
    WEEKLY("أسبوعي", "Weekly"),
    MONTHLY("شهري", "Monthly"),
    YEARLY("سنوي", "Yearly"),
    CUSTOM("فترة مخصصة", "Custom Range")
}

data class TopServiceStat(
    val serviceNameAr: String,
    val serviceNameEn: String,
    val count: Int,
    val revenueSyp: Double
)

data class MonthlyComparisonPoint(
    val yearMonth: String,
    val revenueSyp: Double,
    val collectedSyp: Double,
    val expensesSyp: Double
)

data class ClinicFinancialReport(
    val startDate: String,
    val endDate: String,
    val totalPatientsInPeriod: Int,
    val newPatientsInPeriod: Int,
    val totalVisitsInPeriod: Int,
    val totalAppointmentsInPeriod: Int,
    val billedRevenueSyp: Double,
    val actualCollectedSyp: Double,
    val totalDebtsSyp: Double,
    val totalExpensesSyp: Double,
    val netCashFlowSyp: Double,
    val topServices: List<TopServiceStat>,
    val monthlySeries: List<MonthlyComparisonPoint>
)

class ReportsRepository(
    private val db: ClinicDatabase,
    private val appointmentRepo: AppointmentRepository,
    private val billingRepo: BillingRepository
) {
    fun getDashboardMetrics(): DashboardMetrics {
        val q = db.clinicDatabaseQueries
        val todayStr = ClinicFormatter.todayDate()
        val startOfToday = ClinicFormatter.startOfTodayMillis()
        val startOfMonth = ClinicFormatter.startOfMonthMillis()
        val now = ClinicFormatter.nowMillis()

        val totalPatients = q.countAllActivePatients().executeAsOne().toInt()
        val newPatientsToday = q.countPatientsCreatedSince(startOfToday).executeAsOne().toInt()
        val todayAppointments = appointmentRepo.getAppointmentsForDay(todayStr)
        val arrivedCount = todayAppointments.count {
            it.status == AppointmentStatus.ARRIVED ||
                it.status == AppointmentStatus.IN_TREATMENT ||
                it.status == AppointmentStatus.COMPLETED
        }
        val noShowCount = todayAppointments.count { it.status == AppointmentStatus.NO_SHOW }
        val totalVisits = q.countAllVisits().executeAsOne().toInt()

        val dailyRevenueSyp = q.getPaymentsInRange(startOfToday, now).executeAsList().sumOf { it.amount_in_syp }
        val monthlyRevenueSyp = q.getPaymentsInRange(startOfMonth, now).executeAsList().sumOf { it.amount_in_syp }

        val allInvoices = billingRepo.getAllInvoices()
        val totalDebtsSyp = allInvoices.sumOf { inv ->
            if (inv.currency == CurrencyCode.SYP) inv.remainingAmount
            else ClinicFormatter.convertUsdToSyp(inv.remainingAmount, inv.exchangeRateSypPerUsd)
        }
        val collectedAmountSyp = allInvoices.sumOf { inv ->
            if (inv.currency == CurrencyCode.SYP) inv.paidAmount
            else ClinicFormatter.convertUsdToSyp(inv.paidAmount, inv.exchangeRateSypPerUsd)
        }

        return DashboardMetrics(
            totalPatients = totalPatients,
            newPatientsToday = newPatientsToday,
            todayAppointmentsCount = todayAppointments.size,
            arrivedTodayCount = arrivedCount,
            noShowTodayCount = noShowCount,
            totalVisits = totalVisits,
            dailyRevenueSyp = dailyRevenueSyp,
            monthlyRevenueSyp = monthlyRevenueSyp,
            totalDebtsSyp = totalDebtsSyp,
            collectedAmountSyp = collectedAmountSyp,
            remainingBalanceSyp = totalDebtsSyp,
            todayAppointments = todayAppointments
        )
    }

    fun generateReport(
        actor: UserAccount?,
        startDateStr: String,
        endDateStr: String,
        startMillis: Long,
        endMillis: Long
    ): ClinicFinancialReport {
        AccessControl.requirePermission(actor, Permission.VIEW_SENSITIVE_REPORTS)

        val q = db.clinicDatabaseQueries
        val totalActivePatients = q.countAllActivePatients().executeAsOne().toInt()
        val newPatients = q.getAllPatients(0L).executeAsList()
            .count { it.created_at in startMillis..endMillis }

        val visits = q.getAllVisits().executeAsList()
            .filter { it.created_at in startMillis..endMillis }
        val appointments = appointmentRepo.getAppointmentsInRange(startDateStr, endDateStr)

        val allInvoices = billingRepo.getAllInvoices()
        val invoicesInPeriod = allInvoices.filter { it.issuedAt in startMillis..endMillis }
        val billedRevenueSyp = invoicesInPeriod.sumOf { inv ->
            if (inv.currency == CurrencyCode.SYP) inv.totalAmount
            else ClinicFormatter.convertUsdToSyp(inv.totalAmount, inv.exchangeRateSypPerUsd)
        }
        val totalDebtsSyp = allInvoices.sumOf { inv ->
            if (inv.currency == CurrencyCode.SYP) inv.remainingAmount
            else ClinicFormatter.convertUsdToSyp(inv.remainingAmount, inv.exchangeRateSypPerUsd)
        }

        val paymentsInPeriod = q.getPaymentsInRange(startMillis, endMillis).executeAsList()
        val actualCollectedSyp = paymentsInPeriod.sumOf { it.amount_in_syp }

        val expensesInPeriod = q.getExpensesInRange(startMillis, endMillis).executeAsList()
        val totalExpensesSyp = expensesInPeriod.sumOf { it.amount_in_syp }
        val netCashFlowSyp = actualCollectedSyp - totalExpensesSyp

        // Top requested services from invoice items in period
        val serviceBuckets = mutableMapOf<String, TopServiceStat>()
        invoicesInPeriod.forEach { inv ->
            val items = billingRepo.getInvoiceItems(inv.id)
            items.forEach { item ->
                val priceSyp = if (inv.currency == CurrencyCode.SYP) item.totalPrice
                else ClinicFormatter.convertUsdToSyp(item.totalPrice, inv.exchangeRateSypPerUsd)
                val key = item.serviceNameAr
                val prev = serviceBuckets[key]
                serviceBuckets[key] = if (prev == null) {
                    TopServiceStat(item.serviceNameAr, item.serviceNameEn, item.quantity, priceSyp)
                } else {
                    prev.copy(
                        count = prev.count + item.quantity,
                        revenueSyp = prev.revenueSyp + priceSyp
                    )
                }
            }
        }
        val topServices = serviceBuckets.values.sortedByDescending { it.count }.take(8)

        // Monthly comparison across last 6 months from real SQLite records
        val zone = ZoneId.systemDefault()
        val currentYm = YearMonth.now()
        val last6Months = (5 downTo 0).map { currentYm.minusMonths(it.toLong()) }
        val allPayments = q.getPaymentsInRange(0L, Long.MAX_VALUE).executeAsList()
        val allExpenses = q.getAllExpenses().executeAsList()

        val monthlySeries = last6Months.map { ym ->
            val rev = allInvoices.filter {
                YearMonth.from(Instant.ofEpochMilli(it.issuedAt).atZone(zone)) == ym
            }.sumOf { inv ->
                if (inv.currency == CurrencyCode.SYP) inv.totalAmount
                else ClinicFormatter.convertUsdToSyp(inv.totalAmount, inv.exchangeRateSypPerUsd)
            }
            val col = allPayments.filter {
                YearMonth.from(Instant.ofEpochMilli(it.paid_at).atZone(zone)) == ym
            }.sumOf { it.amount_in_syp }
            val exp = allExpenses.filter {
                YearMonth.from(Instant.ofEpochMilli(it.spent_at).atZone(zone)) == ym
            }.sumOf { it.amount_in_syp }

            MonthlyComparisonPoint(ym.toString(), rev, col, exp)
        }

        return ClinicFinancialReport(
            startDate = startDateStr,
            endDate = endDateStr,
            totalPatientsInPeriod = totalActivePatients,
            newPatientsInPeriod = newPatients,
            totalVisitsInPeriod = visits.size,
            totalAppointmentsInPeriod = appointments.size,
            billedRevenueSyp = billedRevenueSyp,
            actualCollectedSyp = actualCollectedSyp,
            totalDebtsSyp = totalDebtsSyp,
            totalExpensesSyp = totalExpensesSyp,
            netCashFlowSyp = netCashFlowSyp,
            topServices = topServices,
            monthlySeries = monthlySeries
        )
    }
}
