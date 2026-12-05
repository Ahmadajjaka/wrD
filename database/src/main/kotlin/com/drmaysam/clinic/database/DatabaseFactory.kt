package com.drmaysam.clinic.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.drmaysam.clinic.core.ClinicFormatter
import com.drmaysam.clinic.core.UserRole
import java.io.File
import java.util.Properties

object DatabaseFactory {
    fun defaultAppDataRoot(): File {
        val localAppData = System.getenv("LOCALAPPDATA")
        val base = if (!localAppData.isNullOrBlank()) {
            File(localAppData, "DR_MAYSAM")
        } else {
            File(System.getProperty("user.home"), ".dr_maysam_clinic")
        }
        base.mkdirs()
        return base
    }

    fun defaultDatabaseFile(): File {
        val dataDir = File(defaultAppDataRoot(), "data")
        dataDir.mkdirs()
        return File(dataDir, "dr_maysam_clinic.db")
    }

    fun defaultAttachmentsDir(): File {
        val dir = File(defaultAppDataRoot(), "attachments")
        dir.mkdirs()
        return dir
    }

    fun defaultBackupsDir(): File {
        val dir = File(defaultAppDataRoot(), "backups")
        dir.mkdirs()
        return dir
    }

    fun defaultMasterKeyFile(): File {
        val dir = File(defaultAppDataRoot(), "security")
        dir.mkdirs()
        return File(dir, "master.key")
    }

    fun openDatabase(dbFile: File = defaultDatabaseFile()): Pair<ClinicDatabase, JdbcSqliteDriver> {
        dbFile.parentFile?.mkdirs()
        val props = Properties().apply {
            put("foreign_keys", "true")
            put("busy_timeout", "5000")
        }
        val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}", props)
        configureSqlitePragmas(driver)
        ensureSchemaAndSeed(driver)
        val database = ClinicDatabase(driver)
        seedInitialData(database)
        return database to driver
    }

    fun openInMemoryDatabase(): Pair<ClinicDatabase, JdbcSqliteDriver> {
        val props = Properties().apply {
            put("foreign_keys", "true")
        }
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, props)
        configureSqlitePragmas(driver)
        ClinicDatabase.Schema.create(driver)
        val database = ClinicDatabase(driver)
        seedInitialData(database)
        return database to driver
    }

    private fun configureSqlitePragmas(driver: SqlDriver) {
        driver.execute(null, "PRAGMA foreign_keys = ON;", 0)
        driver.execute(null, "PRAGMA journal_mode = WAL;", 0)
        driver.execute(null, "PRAGMA synchronous = NORMAL;", 0)
    }

    private fun ensureSchemaAndSeed(driver: SqlDriver) {
        val currentVersion = driver.executeQuery(
            identifier = null,
            sql = "PRAGMA user_version;",
            mapper = { cursor ->
                if (cursor.next().value) {
                    app.cash.sqldelight.db.QueryResult.Value(cursor.getLong(0) ?: 0L)
                } else {
                    app.cash.sqldelight.db.QueryResult.Value(0L)
                }
            },
            parameters = 0
        ).value

        if (currentVersion == 0L) {
            ClinicDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA user_version = 2;", 0)
        } else if (currentVersion == 1L) {
            runCatching {
                driver.execute(null, "ALTER TABLE Users ADD COLUMN custom_permissions TEXT NOT NULL DEFAULT '';", 0)
            }
            driver.execute(null, "PRAGMA user_version = 2;", 0)
        }
    }

    private fun seedInitialData(db: ClinicDatabase) {
        val now = ClinicFormatter.nowMillis()
        val queries = db.clinicDatabaseQueries

        // Seed default clinic settings if absent
        val existingSettings = queries.getAllSettings().executeAsList()
        if (existingSettings.isEmpty()) {
            val defaults = mapOf(
                "clinic_name" to "DR. MAYSAM",
                "doctor_name_ar" to "د. ميسم ماهر حج حمدو",
                "doctor_name_en" to "Dr. Maysam Maher Haj Hamdo",
                "language" to "ar",
                "active_currency" to "SYP",
                "exchange_rate_syp_per_usd" to "13500.0",
                "exam_fee_syp" to "100000.0",
                "consultation_fee_syp" to "75000.0",
                "auto_lock_minutes" to "10",
                "backup_directory" to defaultBackupsDir().absolutePath,
                "secretary_can_view_financials" to "false",
                "startup_sound_muted" to "false"
            )
            defaults.forEach { (k, v) -> queries.upsertSetting(k, v, now) }
        }

        // Seed default users (empty pin_hash until First-Run Manager Setup sets credentials)
        val users = queries.getAllUsers().executeAsList()
        if (users.isEmpty()) {
            queries.insertUser(
                id = "user-admin-drmaysam",
                username = "dr.maysam",
                display_name_ar = "د. ميسم ماهر حج حمدو",
                display_name_en = "Dr. Maysam Haj Hamdo",
                role = UserRole.ADMIN.name,
                pin_hash = "",
                pin_salt = "",
                is_active = 1L,
                can_secretary_view_financials = 1L,
                custom_permissions = "",
                created_at = now
            )
            queries.insertUser(
                id = "user-secretary-default",
                username = "secretary",
                display_name_ar = "سكرتيرة العيادة",
                display_name_en = "Clinic Secretary",
                role = UserRole.SECRETARY.name,
                pin_hash = "",
                pin_salt = "",
                is_active = 1L,
                can_secretary_view_financials = 0L,
                custom_permissions = "",
                created_at = now
            )
        }

        // Seed the 13 core dental services if absent
        if (queries.getAllServices().executeAsList().isEmpty()) {
            data class SeedService(
                val code: String,
                val ar: String,
                val en: String,
                val syp: Double,
                val mins: Int,
                val isExam: Long
            )
            val defaultServices = listOf(
                SeedService("SRV-EXAM", "الكشفية", "Clinical Examination", 100_000.0, 20, 1L),
                SeedService("SRV-CHECK", "المعاينة", "Follow-up Checkup", 75_000.0, 15, 1L),
                SeedService("SRV-CONS", "الاستشارة", "Dental Consultation", 75_000.0, 20, 1L),
                SeedService("SRV-CLEAN", "التنظيف", "Scaling & Polishing", 250_000.0, 30, 0L),
                SeedService("SRV-FILL", "الحشوات", "Dental Filling", 350_000.0, 40, 0L),
                SeedService("SRV-EXT", "القلع", "Tooth Extraction", 300_000.0, 30, 0L),
                SeedService("SRV-ENDO", "علاج العصب", "Root Canal Treatment", 900_000.0, 60, 0L),
                SeedService("SRV-CROWN", "التيجان", "Dental Crown", 1_400_000.0, 45, 0L),
                SeedService("SRV-BRIDGE", "الجسور", "Dental Bridge", 2_800_000.0, 60, 0L),
                SeedService("SRV-WHITE", "التبييض", "Teeth Whitening", 1_200_000.0, 60, 0L),
                SeedService("SRV-ORTHO", "التقويم", "Orthodontics", 6_500_000.0, 45, 0L),
                SeedService("SRV-IMPLANT", "الزراعة", "Dental Implant", 5_500_000.0, 75, 0L),
                SeedService("SRV-DENTURE", "الأطقم", "Dental Prosthesis / Dentures", 3_200_000.0, 45, 0L)
            )
            val rate = 13500.0
            defaultServices.forEach { s ->
                queries.insertService(
                    id = ClinicFormatter.newUuid(),
                    code = s.code,
                    name_ar = s.ar,
                    name_en = s.en,
                    default_price_syp = s.syp,
                    default_price_usd = kotlin.math.round((s.syp / rate) * 100.0) / 100.0,
                    duration_minutes = s.mins.toLong(),
                    is_exam_or_consultation = s.isExam,
                    is_active = 1L,
                    updated_at = now
                )
            }
        }
    }
}
