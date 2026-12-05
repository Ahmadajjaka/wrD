package com.drmaysam.clinic.billing

import com.drmaysam.clinic.core.CashRegisterSummary
import com.drmaysam.clinic.core.CashTransaction
import com.drmaysam.clinic.core.CashTransactionType
import com.drmaysam.clinic.core.ClinicException
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.CurrencyCode
import com.drmaysam.clinic.core.Expense
import com.drmaysam.clinic.core.ExpenseCategory
import com.drmaysam.clinic.core.Invoice
import com.drmaysam.clinic.core.InvoiceItem
import com.drmaysam.clinic.core.PatientAccountLedger
import com.drmaysam.clinic.core.Payment
import com.drmaysam.clinic.core.PaymentMethod
import com.drmaysam.clinic.core.Permission
import com.drmaysam.clinic.core.UserAccount
import com.drmaysam.clinic.database.AuditRepository
import com.drmaysam.clinic.database.ClinicDatabase
import com.drmaysam.clinic.patients.PatientRepository
import com.drmaysam.clinic.security.AccessControl

data class InvoiceLineRequest(
    val serviceId: String?,
    val serviceNameAr: String,
    val serviceNameEn: String,
    val quantity: Int,
    val unitPriceInInvoiceCurrency: Double,
    val customOverrideApplied: Boolean = false
)

class BillingRepository(
    private val db: ClinicDatabase,
    private val patientRepo: PatientRepository,
    private val audit: AuditRepository
) {
    fun createInvoice(
        actor: UserAccount?,
        patientId: String,
        visitId: String?,
        currency: CurrencyCode,
        exchangeRateSypPerUsd: Double,
        items: List<InvoiceLineRequest>,
        discountAmount: Double = 0.0,
        initialPaymentAmount: Double = 0.0,
        paymentMethod: PaymentMethod = PaymentMethod.CASH,
        notes: String = ""
    ): Invoice {
        AccessControl.requirePermission(actor, Permission.MANAGE_BILLING)
        if (items.isEmpty()) {
            throw ClinicException.ValidationError("Invoice requires at least one service", "يجب إضافة خدمة واحدة على الأقل للفاتورة")
        }
        if (discountAmount < 0.0 || initialPaymentAmount < 0.0) {
            throw ClinicException.ValidationError("Amounts cannot be negative", "لا يمكن أن تكون المبالغ سالبة")
        }
        val subtotal = items.sumOf { it.quantity.coerceAtLeast(1) * it.unitPriceInInvoiceCurrency }
        val total = (subtotal - discountAmount).coerceAtLeast(0.0)
        if (initialPaymentAmount > total + 0.001) {
            throw ClinicException.ValidationError("Initial payment exceeds invoice total", "الدفعة الأولى تتجاوز إجمالي الفاتورة")
        }

        val invoiceId = ClinicFormatter.newUuid()
        val now = ClinicFormatter.nowMillis()
        val seq = db.clinicDatabaseQueries.countInvoices().executeAsOne() + 1
        val invoiceNumber = "INV-${java.time.Year.now().value}-${"%04d".format(seq)}"
        val remaining = (total - initialPaymentAmount).coerceAtLeast(0.0)

        db.transaction {
            db.clinicDatabaseQueries.insertInvoice(
                id = invoiceId,
                invoice_number = invoiceNumber,
                patient_id = patientId,
                visit_id = visitId,
                currency = currency.name,
                exchange_rate_syp_per_usd = exchangeRateSypPerUsd,
                subtotal_amount = subtotal,
                discount_amount = discountAmount,
                total_amount = total,
                paid_amount = initialPaymentAmount,
                remaining_amount = remaining,
                issued_at = now,
                notes = notes.trim()
            )
            items.forEach { item ->
                val qty = item.quantity.coerceAtLeast(1)
                db.clinicDatabaseQueries.insertInvoiceItem(
                    id = ClinicFormatter.newUuid(),
                    invoice_id = invoiceId,
                    service_id = item.serviceId,
                    service_name_ar = item.serviceNameAr,
                    service_name_en = item.serviceNameEn,
                    quantity = qty.toLong(),
                    unit_price = item.unitPriceInInvoiceCurrency,
                    total_price = qty * item.unitPriceInInvoiceCurrency,
                    custom_override_applied = if (item.customOverrideApplied) 1L else 0L
                )
            }
            if (initialPaymentAmount > 0.0) {
                insertPaymentInternal(
                    actor = actor,
                    invoiceId = invoiceId,
                    invoiceNumber = invoiceNumber,
                    patientId = patientId,
                    amount = initialPaymentAmount,
                    currency = currency,
                    exchangeRateSypPerUsd = exchangeRateSypPerUsd,
                    paymentMethod = paymentMethod,
                    notes = "دفعة أولى - $invoiceNumber",
                    now = now
                )
            }
            audit.log(actor, "CREATE_INVOICE", "Invoices", invoiceId, "Issued $invoiceNumber total=$total $currency")
        }
        return getInvoiceById(invoiceId)!!
    }

    fun recordPayment(
        actor: UserAccount?,
        invoiceId: String,
        amount: Double,
        currency: CurrencyCode,
        exchangeRateSypPerUsd: Double,
        paymentMethod: PaymentMethod,
        notes: String = ""
    ): Payment {
        AccessControl.requirePermission(actor, Permission.MANAGE_BILLING)
        if (amount <= 0.0) {
            throw ClinicException.ValidationError("Payment amount must be positive", "يجب أن يكون مبلغ الدفعة أكبر من صفر")
        }
        val invoice = getInvoiceById(invoiceId)
            ?: throw ClinicException.NotFoundError("Invoice not found", "الفاتورة غير موجودة")

        // Convert payment amount into invoice currency to verify it doesn't exceed remaining balance
        val amountInSyp = if (currency == CurrencyCode.SYP) amount else ClinicFormatter.convertUsdToSyp(amount, exchangeRateSypPerUsd)
        val amountInInvoiceCurrency = when {
            currency == invoice.currency -> amount
            invoice.currency == CurrencyCode.SYP -> amountInSyp
            else -> ClinicFormatter.convertSypToUsd(amountInSyp, invoice.exchangeRateSypPerUsd)
        }

        if (amountInInvoiceCurrency > invoice.remainingAmount + 0.01) {
            throw ClinicException.ValidationError(
                "Payment exceeds remaining balance (${invoice.remainingAmount})",
                "الدفعة تتجاوز المبلغ المتبقي على الفاتورة"
            )
        }

        val now = ClinicFormatter.nowMillis()
        var createdPaymentId = ""
        db.transaction {
            createdPaymentId = insertPaymentInternal(
                actor = actor,
                invoiceId = invoice.id,
                invoiceNumber = invoice.invoiceNumber,
                patientId = invoice.patientId,
                amount = amount,
                currency = currency,
                exchangeRateSypPerUsd = exchangeRateSypPerUsd,
                paymentMethod = paymentMethod,
                notes = notes,
                now = now
            )
            val newPaid = invoice.paidAmount + amountInInvoiceCurrency
            val newRemaining = (invoice.totalAmount - newPaid).coerceAtLeast(0.0)
            db.clinicDatabaseQueries.updateInvoicePaymentTotals(newPaid, newRemaining, invoice.id)
            audit.log(
                actor,
                "RECORD_PAYMENT",
                "Payments",
                createdPaymentId,
                "Paid $amount $currency for ${invoice.invoiceNumber}, remaining=$newRemaining"
            )
        }
        return getPaymentsForInvoice(invoiceId).first { it.id == createdPaymentId }
    }

    private fun insertPaymentInternal(
        actor: UserAccount?,
        invoiceId: String,
        invoiceNumber: String,
        patientId: String,
        amount: Double,
        currency: CurrencyCode,
        exchangeRateSypPerUsd: Double,
        paymentMethod: PaymentMethod,
        notes: String,
        now: Long
    ): String {
        val paymentId = ClinicFormatter.newUuid()
        val paySeq = db.clinicDatabaseQueries.countPayments().executeAsOne() + 1
        val receiptNo = "RCP-${java.time.Year.now().value}-${"%04d".format(paySeq)}"
        val amountInSyp = if (currency == CurrencyCode.SYP) amount else ClinicFormatter.convertUsdToSyp(amount, exchangeRateSypPerUsd)
        val amountInUsd = if (currency == CurrencyCode.USD) amount else ClinicFormatter.convertSypToUsd(amount, exchangeRateSypPerUsd)

        db.clinicDatabaseQueries.insertPayment(
            id = paymentId,
            receipt_number = receiptNo,
            invoice_id = invoiceId,
            patient_id = patientId,
            amount = amount,
            currency = currency.name,
            exchange_rate_syp_per_usd = exchangeRateSypPerUsd,
            amount_in_syp = amountInSyp,
            payment_method = paymentMethod.name,
            paid_at = now,
            notes = notes.trim()
        )
        db.clinicDatabaseQueries.insertCashTransaction(
            id = ClinicFormatter.newUuid(),
            type = CashTransactionType.RECEIPT.name,
            reference_id = paymentId,
            description = "إيصال قبض $receiptNo ($invoiceNumber)",
            amount_in_syp = amountInSyp,
            amount_in_usd = amountInUsd,
            currency = currency.name,
            created_at = now
        )
        return paymentId
    }

    fun recordExpense(
        actor: UserAccount?,
        category: ExpenseCategory,
        description: String,
        amount: Double,
        currency: CurrencyCode,
        exchangeRateSypPerUsd: Double,
        notes: String = ""
    ): Expense {
        AccessControl.requirePermission(actor, Permission.MANAGE_EXPENSES)
        if (description.isBlank() || amount <= 0.0) {
            throw ClinicException.ValidationError("Description and positive amount required", "الوصف والمبلغ الموجب مطلوبان")
        }
        val id = ClinicFormatter.newUuid()
        val now = ClinicFormatter.nowMillis()
        val amountInSyp = if (currency == CurrencyCode.SYP) amount else ClinicFormatter.convertUsdToSyp(amount, exchangeRateSypPerUsd)
        val amountInUsd = if (currency == CurrencyCode.USD) amount else ClinicFormatter.convertSypToUsd(amount, exchangeRateSypPerUsd)

        db.transaction {
            db.clinicDatabaseQueries.insertExpense(
                id = id,
                category = category.name,
                description = description.trim(),
                amount = amount,
                currency = currency.name,
                exchange_rate_syp_per_usd = exchangeRateSypPerUsd,
                amount_in_syp = amountInSyp,
                spent_at = now,
                notes = notes.trim()
            )
            db.clinicDatabaseQueries.insertCashTransaction(
                id = ClinicFormatter.newUuid(),
                type = CashTransactionType.EXPENSE.name,
                reference_id = id,
                description = "${category.titleAr}: ${description.trim()}",
                amount_in_syp = amountInSyp,
                amount_in_usd = amountInUsd,
                currency = currency.name,
                created_at = now
            )
            audit.log(actor, "RECORD_EXPENSE", "Expenses", id, "Expense ${category.name} $amount $currency")
        }
        return Expense(id, category, description.trim(), amount, currency, exchangeRateSypPerUsd, amountInSyp, now, notes.trim())
    }

    fun closeDailyRegister(
        actor: UserAccount?,
        actualCountedSyp: Double,
        exchangeRateSypPerUsd: Double,
        notes: String
    ): CashRegisterSummary {
        AccessControl.requirePermission(actor, Permission.MANAGE_CASH_REGISTER)
        val current = getCashRegisterSummary(exchangeRateSypPerUsd)
        val differenceSyp = actualCountedSyp - current.expectedBalanceSyp
        val now = ClinicFormatter.nowMillis()
        db.transaction {
            db.clinicDatabaseQueries.insertCashTransaction(
                id = ClinicFormatter.newUuid(),
                type = CashTransactionType.CLOSING_ADJUSTMENT.name,
                reference_id = null,
                description = "إغلاق يومية الصندوق (الرصيد الفعلي: $actualCountedSyp ل.س) - ${notes.trim()}",
                amount_in_syp = differenceSyp,
                amount_in_usd = ClinicFormatter.convertSypToUsd(differenceSyp, exchangeRateSypPerUsd),
                currency = CurrencyCode.SYP.name,
                created_at = now
            )
            db.clinicDatabaseQueries.upsertSetting("last_cash_closing_at", now.toString(), now)
            db.clinicDatabaseQueries.upsertSetting("last_cash_closing_actual_syp", actualCountedSyp.toString(), now)
            audit.log(
                actor,
                "DAILY_CASH_CLOSING",
                "CashTransactions",
                "closing-$now",
                "Expected=${current.expectedBalanceSyp}, Actual=$actualCountedSyp, Diff=$differenceSyp"
            )
        }
        return getCashRegisterSummary(exchangeRateSypPerUsd)
    }

    fun getCashRegisterSummary(exchangeRateSypPerUsd: Double): CashRegisterSummary {
        val txs = getAllCashTransactions()
        val receipts = txs.filter { it.type == CashTransactionType.RECEIPT }.sumOf { it.amountInSyp }
        val expenses = txs.filter { it.type == CashTransactionType.EXPENSE }.sumOf { it.amountInSyp }
        val adjustments = txs.filter { it.type == CashTransactionType.CLOSING_ADJUSTMENT }.sumOf { it.amountInSyp }
        val balance = receipts - expenses + adjustments
        val lastAt = db.clinicDatabaseQueries.getSetting("last_cash_closing_at").executeAsOneOrNull()?.toLongOrNull()
        val lastActual = db.clinicDatabaseQueries.getSetting("last_cash_closing_actual_syp").executeAsOneOrNull()?.toDoubleOrNull()
        return CashRegisterSummary(
            totalReceiptsSyp = receipts,
            totalExpensesSyp = expenses,
            expectedBalanceSyp = balance,
            expectedBalanceUsd = ClinicFormatter.convertSypToUsd(balance, exchangeRateSypPerUsd),
            lastClosingAt = lastAt,
            lastActualCountedSyp = lastActual
        )
    }

    fun getPatientAccountLedger(patientId: String, exchangeRateSypPerUsd: Double): PatientAccountLedger {
        val patient = patientRepo.getPatientById(patientId)
            ?: throw ClinicException.NotFoundError("Patient not found", "المريض غير موجود")
        val invoices = getInvoicesForPatient(patientId)
        val payments = getPaymentsForPatient(patientId)

        val totalTreatmentsSyp = invoices.sumOf { inv ->
            if (inv.currency == CurrencyCode.SYP) inv.totalAmount
            else ClinicFormatter.convertUsdToSyp(inv.totalAmount, inv.exchangeRateSypPerUsd)
        }
        val totalPaidSyp = invoices.sumOf { inv ->
            if (inv.currency == CurrencyCode.SYP) inv.paidAmount
            else ClinicFormatter.convertUsdToSyp(inv.paidAmount, inv.exchangeRateSypPerUsd)
        }
        val totalDebtSyp = invoices.sumOf { inv ->
            if (inv.currency == CurrencyCode.SYP) inv.remainingAmount
            else ClinicFormatter.convertUsdToSyp(inv.remainingAmount, inv.exchangeRateSypPerUsd)
        }
        return PatientAccountLedger(
            patient = patient,
            totalTreatmentsSyp = totalTreatmentsSyp,
            totalPaidSyp = totalPaidSyp,
            totalDebtSyp = totalDebtSyp,
            exchangeRateSypPerUsd = exchangeRateSypPerUsd,
            invoices = invoices,
            payments = payments
        )
    }

    fun getInvoiceById(invoiceId: String): Invoice? {
        return db.clinicDatabaseQueries.getInvoiceById(invoiceId).executeAsOneOrNull()?.let { row ->
            Invoice(
                id = row.id,
                invoiceNumber = row.invoice_number,
                patientId = row.patient_id,
                patientName = row.patient_name,
                visitId = row.visit_id,
                currency = CurrencyCode.fromString(row.currency),
                exchangeRateSypPerUsd = row.exchange_rate_syp_per_usd,
                subtotalAmount = row.subtotal_amount,
                discountAmount = row.discount_amount,
                totalAmount = row.total_amount,
                paidAmount = row.paid_amount,
                remainingAmount = row.remaining_amount,
                issuedAt = row.issued_at,
                notes = row.notes
            )
        }
    }

    fun getInvoiceItems(invoiceId: String): List<InvoiceItem> {
        return db.clinicDatabaseQueries.getInvoiceItems(invoiceId).executeAsList().map { row ->
            InvoiceItem(
                id = row.id,
                invoiceId = row.invoice_id,
                serviceId = row.service_id,
                serviceNameAr = row.service_name_ar,
                serviceNameEn = row.service_name_en,
                quantity = row.quantity.toInt(),
                unitPrice = row.unit_price,
                totalPrice = row.total_price,
                customOverrideApplied = row.custom_override_applied == 1L
            )
        }
    }

    fun getAllInvoices(): List<Invoice> {
        return db.clinicDatabaseQueries.getAllInvoices().executeAsList().map { row ->
            Invoice(
                id = row.id,
                invoiceNumber = row.invoice_number,
                patientId = row.patient_id,
                patientName = row.patient_name,
                visitId = row.visit_id,
                currency = CurrencyCode.fromString(row.currency),
                exchangeRateSypPerUsd = row.exchange_rate_syp_per_usd,
                subtotalAmount = row.subtotal_amount,
                discountAmount = row.discount_amount,
                totalAmount = row.total_amount,
                paidAmount = row.paid_amount,
                remainingAmount = row.remaining_amount,
                issuedAt = row.issued_at,
                notes = row.notes
            )
        }
    }

    fun getInvoicesForPatient(patientId: String): List<Invoice> {
        return db.clinicDatabaseQueries.getInvoicesForPatient(patientId).executeAsList().map { row ->
            Invoice(
                id = row.id,
                invoiceNumber = row.invoice_number,
                patientId = row.patient_id,
                patientName = row.patient_name,
                visitId = row.visit_id,
                currency = CurrencyCode.fromString(row.currency),
                exchangeRateSypPerUsd = row.exchange_rate_syp_per_usd,
                subtotalAmount = row.subtotal_amount,
                discountAmount = row.discount_amount,
                totalAmount = row.total_amount,
                paidAmount = row.paid_amount,
                remainingAmount = row.remaining_amount,
                issuedAt = row.issued_at,
                notes = row.notes
            )
        }
    }

    fun getPaymentsForInvoice(invoiceId: String): List<Payment> {
        return db.clinicDatabaseQueries.getPaymentsForInvoice(invoiceId).executeAsList().map { row ->
            Payment(
                id = row.id,
                receiptNumber = row.receipt_number,
                invoiceId = row.invoice_id,
                patientId = row.patient_id,
                amount = row.amount,
                currency = CurrencyCode.fromString(row.currency),
                exchangeRateSypPerUsd = row.exchange_rate_syp_per_usd,
                amountInSyp = row.amount_in_syp,
                paymentMethod = PaymentMethod.fromString(row.payment_method),
                paidAt = row.paid_at,
                notes = row.notes
            )
        }
    }

    fun getPaymentsForPatient(patientId: String): List<Payment> {
        return db.clinicDatabaseQueries.getPaymentsForPatient(patientId).executeAsList().map { row ->
            Payment(
                id = row.id,
                receiptNumber = row.receipt_number,
                invoiceId = row.invoice_id,
                patientId = row.patient_id,
                amount = row.amount,
                currency = CurrencyCode.fromString(row.currency),
                exchangeRateSypPerUsd = row.exchange_rate_syp_per_usd,
                amountInSyp = row.amount_in_syp,
                paymentMethod = PaymentMethod.fromString(row.payment_method),
                paidAt = row.paid_at,
                notes = row.notes
            )
        }
    }

    fun getAllExpenses(): List<Expense> {
        return db.clinicDatabaseQueries.getAllExpenses().executeAsList().map { row ->
            Expense(
                id = row.id,
                category = ExpenseCategory.fromString(row.category),
                description = row.description,
                amount = row.amount,
                currency = CurrencyCode.fromString(row.currency),
                exchangeRateSypPerUsd = row.exchange_rate_syp_per_usd,
                amountInSyp = row.amount_in_syp,
                spentAt = row.spent_at,
                notes = row.notes
            )
        }
    }

    fun getAllCashTransactions(): List<CashTransaction> {
        return db.clinicDatabaseQueries.getAllCashTransactions().executeAsList().map { row ->
            CashTransaction(
                id = row.id,
                type = CashTransactionType.fromString(row.type),
                referenceId = row.reference_id,
                description = row.description,
                amountInSyp = row.amount_in_syp,
                amountInUsd = row.amount_in_usd,
                currency = CurrencyCode.fromString(row.currency),
                createdAt = row.created_at
            )
        }
    }
}
