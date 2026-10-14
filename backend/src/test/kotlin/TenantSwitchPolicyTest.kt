package com.modules.auth

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import java.util.UUID

class TenantSwitchPolicyTest {
    private val companyId = UUID.randomUUID()

    @Test
    fun `allows active platform superadmin with active session and target`() {
        assertTrue(TenantSwitchPolicy.maySwitch(true, true, true, true, companyId))
    }

    @Test
    fun `denies tenant administrators and regular employees`() {
        assertFalse(TenantSwitchPolicy.maySwitch(true, true, false, true, companyId))
    }

    @Test
    fun `denies revoked sessions`() {
        assertFalse(TenantSwitchPolicy.maySwitch(false, true, true, true, companyId))
    }

    @Test
    fun `denies inactive identities`() {
        assertFalse(TenantSwitchPolicy.maySwitch(true, false, true, true, companyId))
    }

    @Test
    fun `denies inactive or missing tenants`() {
        assertFalse(TenantSwitchPolicy.maySwitch(true, true, true, false, companyId))
        assertFalse(TenantSwitchPolicy.maySwitch(true, true, true, true, null))
    }
}
