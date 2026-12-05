package com.drmaysam.clinic.security

import com.drmaysam.clinic.core.Permission
import com.drmaysam.clinic.core.UserAccount
import com.drmaysam.clinic.core.UserRole
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SecurityTest {
    @Test
    fun `pin hashing and verification works with random salt`() {
        val h1 = PinHasher.hashPin("2580")
        val h2 = PinHasher.hashPin("2580")
        assertNotEquals(h1.saltBase64, h2.saltBase64)
        assertTrue(PinHasher.verifyPin("2580", h1.hashBase64, h1.saltBase64))
        assertFalse(PinHasher.verifyPin("9999", h1.hashBase64, h1.saltBase64))
    }

    @Test
    fun `aes gcm encryption roundtrip protects sensitive clinical text`() {
        val dir = Files.createTempDirectory("sec_test_").toFile()
        try {
            val keyFile = dir.resolve("master.key")
            val crypto = AesCryptoManager(keyFile)
            val secret = "حساسية بنسلين - ضغط دم مرتفع"
            val encrypted = crypto.encryptText(secret)
            assertNotEquals(secret, encrypted)
            assertTrue(encrypted.startsWith("ENCv1:"))
            assertEquals(secret, crypto.decryptText(encrypted))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `rbac enforces doctor vs secretary and multi-role custom permissions boundaries`() {
        val doctor = UserAccount("1", "dr.maysam", "د. ميسم", "Dr. Maysam", UserRole.ADMIN, "h", "s", true, true, 0L)
        val secretary = UserAccount("2", "sec", "السكرتيرة", "Secretary", UserRole.SECRETARY, "h", "s", true, false, 0L)
        val assistant = UserAccount("3", "asst", "طبيب مساعد", "Assistant", UserRole.ASSISTANT_DOCTOR, "h", "s", true, false, 0L)
        val nurseCustom = UserAccount(
            "4", "nurse", "الممرضة", "Nurse", UserRole.NURSE, "h", "s", true, false, 0L,
            customPermissions = setOf(Permission.MANAGE_PATIENTS, Permission.MANAGE_APPOINTMENTS, Permission.RECORD_ATTENDANCE)
        )

        assertTrue(PinHasher.validateSecretFormat("Maysam@2026"))
        assertFalse(PinHasher.validateSecretFormat("123"))

        assertTrue(AccessControl.hasPermission(doctor, Permission.VIEW_SENSITIVE_REPORTS))
        assertTrue(AccessControl.hasPermission(doctor, Permission.MANAGE_USERS))
        assertTrue(AccessControl.hasPermission(secretary, Permission.MANAGE_PATIENTS))
        assertTrue(AccessControl.hasPermission(secretary, Permission.MANAGE_APPOINTMENTS))
        assertFalse(AccessControl.hasPermission(secretary, Permission.VIEW_SENSITIVE_REPORTS))
        assertFalse(AccessControl.hasPermission(secretary, Permission.MANAGE_BACKUPS))

        assertTrue(AccessControl.hasPermission(assistant, Permission.EDIT_DENTAL_CHART))
        assertFalse(AccessControl.hasPermission(assistant, Permission.MANAGE_USERS))

        assertTrue(AccessControl.hasPermission(nurseCustom, Permission.RECORD_ATTENDANCE))
        assertFalse(AccessControl.hasPermission(nurseCustom, Permission.EDIT_DENTAL_CHART))
    }
}
