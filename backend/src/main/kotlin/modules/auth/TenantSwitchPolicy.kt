package com.modules.auth

import java.util.UUID

/**
 * Pure authorization policy for a request to change the active tenant.
 * This does not grant access by itself: callers MUST load these facts
 * from trusted server-side repositories, never from request JSON/JWT roles.
 */
internal object TenantSwitchPolicy {
    fun maySwitch(
        sessionIsActive: Boolean,
        employeeIsActive: Boolean,
        hasActivePlatformSuperAdminRole: Boolean,
        targetCompanyExistsAndIsActive: Boolean,
        targetCompanyId: UUID?,
    ): Boolean =
        sessionIsActive &&
            employeeIsActive &&
            hasActivePlatformSuperAdminRole &&
            targetCompanyExistsAndIsActive &&
            targetCompanyId != null
}
