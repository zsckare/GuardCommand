package com.modules.site

import com.common.NotFoundException
import com.common.ValidationException
import com.modules.branch.BranchScopeService
import com.modules.location.LocationRepository
import java.math.BigDecimal
import java.util.UUID

class SiteService(
    private val repository:
    SiteRepository,

    private val locationRepository:
    LocationRepository,

    private val branchScopeService:
    BranchScopeService,
) {

    suspend fun create(
        companyId: UUID,
        employeeId: UUID,
        request: CreateSiteRequest,
    ): Site {

        val locationId =
            request.locationId
                .toUUIDOrThrow(
                    "locationId"
                )

        val location =
            locationRepository
                .findByIdAndCompany(
                    id = locationId,
                    companyId = companyId,
                )
                ?: throw locationNotFound()

        /*
         * Site inherits its Branch Scope
         * from its parent Location.
         */
        requireLocationAccess(
            companyId = companyId,
            employeeId = employeeId,
            branchId = location.branchId,
        )

        val name =
            request.name.trim()

        if (name.isBlank()) {
            throw ValidationException(
                message =
                    "Site name is required.",
            )
        }

        val payRate =
            parseMoney(
                value = request.payRate,
                field = "payRate",
            )

        val billRate =
            parseMoney(
                value = request.billRate,
                field = "billRate",
            )

        val geofenceRadius =
            parseDecimal(
                value =
                    request.geofenceRadius,
                field =
                    "geofenceRadius",
            )

        validateGeofence(
            active =
                request.geofenceActive,
            radius =
                geofenceRadius,
        )

        return repository.create(
            companyId = companyId,
            locationId = locationId,

            name = name,

            payRate = payRate,
            billRate = billRate,

            geofenceActive =
                request.geofenceActive,

            geofenceRadius =
                if (
                    request.geofenceActive
                ) {
                    geofenceRadius
                } else {
                    null
                },
        )
    }

    suspend fun findAllByLocation(
        companyId: UUID,
        employeeId: UUID,
        locationId: UUID,
    ): List<Site> {

        val location =
            locationRepository
                .findByIdAndCompany(
                    id = locationId,
                    companyId = companyId,
                )
                ?: throw locationNotFound()

        requireLocationAccess(
            companyId = companyId,
            employeeId = employeeId,
            branchId = location.branchId,
        )

        return repository
            .findAllByLocation(
                companyId = companyId,
                locationId = locationId,
            )
    }

    suspend fun findById(
        companyId: UUID,
        employeeId: UUID,
        id: UUID,
    ): Site {

        val site =
            repository
                .findByIdAndCompany(
                    id = id,
                    companyId = companyId,
                )
                ?: throw siteNotFound()

        /*
         * A Site does not have branchId
         * directly, so resolve its Location.
         */
        val location =
            locationRepository
                .findByIdAndCompany(
                    id = site.locationId,
                    companyId = companyId,
                )
                ?: throw siteNotFound()

        requireSiteAccess(
            companyId = companyId,
            employeeId = employeeId,
            branchId = location.branchId,
        )

        return site
    }

    suspend fun update(
        companyId: UUID,
        employeeId: UUID,
        id: UUID,
        request: UpdateSiteRequest,
    ): Site {

        val current =
            repository
                .findByIdAndCompany(
                    id = id,
                    companyId = companyId,
                )
                ?: throw siteNotFound()

        /*
         * Resolve the Site's Location so
         * Branch Scope can be enforced.
         */
        val location =
            locationRepository
                .findByIdAndCompany(
                    id = current.locationId,
                    companyId = companyId,
                )
                ?: throw siteNotFound()

        requireSiteAccess(
            companyId = companyId,
            employeeId = employeeId,
            branchId = location.branchId,
        )

        if (
            request.name == null &&
            request.status == null &&
            request.payRate == null &&
            request.billRate == null &&
            request.geofenceActive == null &&
            request.geofenceRadius == null
        ) {
            throw ValidationException(
                message =
                    "At least one field must be provided.",
            )
        }

        val name =
            request.name
                ?.trim()
                ?.also {
                    if (it.isBlank()) {
                        throw ValidationException(
                            message =
                                "Site name cannot be blank.",
                        )
                    }
                }

        val status =
            request.status
                ?.let {
                    parseStatus(it)
                }

        val payRate =
            request.payRate
                ?.let {
                    parseMoney(
                        value = it,
                        field = "payRate",
                    )
                }

        val billRate =
            request.billRate
                ?.let {
                    parseMoney(
                        value = it,
                        field = "billRate",
                    )
                }

        val requestedGeofenceRadius =
            request.geofenceRadius
                ?.let {
                    parseDecimal(
                        value = it,
                        field =
                            "geofenceRadius",
                    )
                }

        val finalGeofenceActive =
            request.geofenceActive
                ?: current.geofenceActive

        val finalGeofenceRadius =
            when {
                !finalGeofenceActive ->
                    null

                request.geofenceRadius != null ->
                    requestedGeofenceRadius

                else ->
                    current.geofenceRadius
            }

        validateGeofence(
            active =
                finalGeofenceActive,
            radius =
                finalGeofenceRadius,
        )

        return repository.update(
            id = id,
            companyId = companyId,

            name = name,
            status = status,

            payRate = payRate,
            billRate = billRate,

            geofenceActive =
                finalGeofenceActive,

            geofenceRadius =
                finalGeofenceRadius,
        )
            ?: throw siteNotFound()
    }

    suspend fun findAllByBranch(
        companyId: UUID,
        employeeId: UUID,
        branchId: UUID,
    ): List<Site> {

        val hasAccess =
            branchScopeService
                .hasAccess(
                    companyId =
                        companyId,

                    employeeId =
                        employeeId,

                    branchId =
                        branchId,
                )

        if (!hasAccess) {
            throw NotFoundException(
                code =
                    "BRANCH_NOT_FOUND",

                message =
                    "The requested branch does not exist.",
            )
        }

        return repository
            .findAllByBranch(
                companyId =
                    companyId,

                branchId =
                    branchId,
            )
    }

    /*
     * Used when the parent Location is the
     * resource being accessed directly.
     */
    private suspend fun requireLocationAccess(
        companyId: UUID,
        employeeId: UUID,
        branchId: UUID?,
    ) {

        if (branchId == null) {
            throw locationNotFound()
        }

        val hasAccess =
            branchScopeService
                .hasAccess(
                    companyId = companyId,
                    employeeId = employeeId,
                    branchId = branchId,
                )

        if (!hasAccess) {
            /*
             * Hide Locations outside the
             * employee's Branch Scope.
             */
            throw locationNotFound()
        }
    }

    /*
     * Used when accessing an individual
     * Site.
     *
     * Returning SITE_NOT_FOUND prevents
     * disclosure that a Site exists in a
     * Branch outside the employee's scope.
     */
    private suspend fun requireSiteAccess(
        companyId: UUID,
        employeeId: UUID,
        branchId: UUID?,
    ) {

        if (branchId == null) {
            throw siteNotFound()
        }

        val hasAccess =
            branchScopeService
                .hasAccess(
                    companyId = companyId,
                    employeeId = employeeId,
                    branchId = branchId,
                )

        if (!hasAccess) {
            throw siteNotFound()
        }
    }

    private fun locationNotFound() =
        NotFoundException(
            code =
                "LOCATION_NOT_FOUND",
            message =
                "The requested location does not exist.",
        )

    private fun siteNotFound() =
        NotFoundException(
            code =
                "SITE_NOT_FOUND",
            message =
                "The requested site does not exist.",
        )

    private fun parseStatus(
        value: String,
    ): SiteStatus =
        try {
            SiteStatus.valueOf(
                value
                    .trim()
                    .uppercase()
            )
        } catch (
            _: IllegalArgumentException
        ) {
            throw ValidationException(
                message =
                    "Invalid site status.",
                details = mapOf(
                    "status" to
                            "invalid_value"
                ),
            )
        }

    private fun parseMoney(
        value: String?,
        field: String,
    ): BigDecimal? {

        if (value.isNullOrBlank()) {
            return null
        }

        val amount =
            try {
                value
                    .trim()
                    .toBigDecimal()
            } catch (
                _: NumberFormatException
            ) {
                throw ValidationException(
                    message =
                        "$field must be a valid amount.",
                )
            }

        if (
            amount <
            BigDecimal.ZERO
        ) {
            throw ValidationException(
                message =
                    "$field cannot be negative.",
            )
        }

        return amount
    }

    private fun parseDecimal(
        value: String?,
        field: String,
    ): BigDecimal? {

        if (value.isNullOrBlank()) {
            return null
        }

        val result =
            try {
                value
                    .trim()
                    .toBigDecimal()
            } catch (
                _: NumberFormatException
            ) {
                throw ValidationException(
                    message =
                        "$field must be a valid number.",
                    details = mapOf(
                        field to
                                "invalid_format"
                    ),
                )
            }

        if (
            result <
            BigDecimal.ZERO
        ) {
            throw ValidationException(
                message =
                    "$field cannot be negative.",
                details = mapOf(
                    field to
                            "invalid_value"
                ),
            )
        }

        return result
    }

    private fun validateGeofence(
        active: Boolean,
        radius: BigDecimal?,
    ) {

        if (
            !active &&
            radius != null
        ) {
            throw ValidationException(
                message =
                    "Geofence radius must be empty when geofence is disabled.",
            )
        }

        if (
            active &&
            (
                    radius == null ||
                            radius <=
                            BigDecimal.ZERO
                    )
        ) {
            throw ValidationException(
                message =
                    "Geofence radius must be greater than zero.",
            )
        }
    }

    private fun String.toUUIDOrThrow(
        field: String,
    ): UUID =
        try {
            UUID.fromString(this)
        } catch (
            _: IllegalArgumentException
        ) {
            throw ValidationException(
                message =
                    "$field must be a valid UUID.",
            )
        }
}