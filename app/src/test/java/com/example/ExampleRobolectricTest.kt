package com.example

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.test.core.app.ApplicationProvider
import com.example.data.ImageEncodingHelper
import com.example.data.UserRole
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("DigSafe", appName)
    }

    @Test
    fun `manifest disables auto backup and cleartext traffic`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appInfo = context.applicationInfo
        val allowsBackup = (appInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP) != 0
        val usesCleartext = (appInfo.flags and ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC) != 0
        assertFalse("Auto-backup must be disabled in production manifest", allowsBackup)
        assertFalse("Cleartext HTTP traffic must be disabled in production manifest", usesCleartext)
    }

    @Test
    fun `firestore error handler redacts user path segments`() {
        val result = handleFirestoreError(
            exception = RuntimeException("PERMISSION_DENIED"),
            operationType = OperationType.UPDATE,
            path = "users/secret_uid_98765/proposals/PROP-001"
        )
        val parsed = org.json.JSONObject(result)
        assertFalse("Raw user ID must not appear in formatted error", result.contains("secret_uid_98765"))
        assertEquals("users/[redacted]/proposals/PROP-001", parsed.getString("path"))
        assertFalse("Raw email key must not be emitted", result.contains("\"email\""))
    }

    @Test
    fun `image decoder rejects oversized base64 payloads`() {
        val huge = "A".repeat(450_000)
        assertNull("Oversized Base64 payload must be rejected", ImageEncodingHelper.decodeBase64ToBitmap(huge))
    }

    @Test
    fun `user role parser defaults safely for unknown values`() {
        assertEquals(UserRole.CITIZEN, UserRole.safeFrom("UNKNOWN_PRIVILEGED_ROLE"))
        assertEquals(UserRole.CITIZEN, UserRole.safeFrom(null))
    }

    @Test
    fun `role badge ids and offline demo workspaces match all five domains`() {
        val expected = mapOf(
            UserRole.CITIZEN to "CL-01",
            UserRole.UTILITY_COMPANY to "UTIL-01",
            UserRole.MUNICIPAL_AUTHORITY to "BMC-officer-01",
            UserRole.AUDITOR to "AUD-01",
            UserRole.TRAFFIC_AUTHORITY to "TRF-01"
        )
        expected.forEach { (role, badge) ->
            assertEquals(badge, role.badgeId)
            val workspace = com.example.data.DigSafeSeedData.buildGuestWorkspaceData(role)
            assertEquals(role, workspace.activeRole)
            assertTrue("Expected roads in offline demo for $role", workspace.roads.isNotEmpty())
            assertTrue("Expected proposals in offline demo for $role", workspace.proposals.isNotEmpty())
        }
    }

    @Test
    fun `workspace profile preserves assigned non citizen roles`() {
        val bmc = com.example.data.UserProfile(activeRole = UserRole.MUNICIPAL_AUTHORITY.name)
        val util = com.example.data.UserProfile(activeRole = UserRole.UTILITY_COMPANY.name)
        val aud = com.example.data.UserProfile(activeRole = UserRole.AUDITOR.name)
        val traf = com.example.data.UserProfile(activeRole = UserRole.TRAFFIC_AUTHORITY.name)
        assertEquals(UserRole.MUNICIPAL_AUTHORITY, bmc.roleEnum)
        assertEquals(UserRole.UTILITY_COMPANY, util.roleEnum)
        assertEquals(UserRole.AUDITOR, aud.roleEnum)
        assertEquals(UserRole.TRAFFIC_AUTHORITY, traf.roleEnum)
        assertFalse(com.example.viewmodel.DigSafeWorkspaceData().profileLoaded)
    }
}
