package com.modules.location

import com.common.NotFoundException
import com.common.ValidationException
import com.modules.branch.BranchRepository
import com.modules.branch.BranchScopeService
import com.modules.client.ClientRepository
import com.modules.employee.EmployeeRepository
import java.math.BigDecimal
import java.time.ZoneId
import java.util.UUID

class LocationService(
    private val repository: LocationRepository,
    private val clientRepository: ClientRepository,
    private val branchRepository: BranchRepository,
    private val employeeRepository: EmployeeRepository,
    private val branchScopeService: BranchScopeService,
) {

    suspend fun create(
        companyId: UUID,
        employeeId: UUID,
        request: CreateLocationRequest,
    ): Location {

        val clientId =
            request.clientId
                .toUUIDOrThrow(
                    "clientId"
                )

        val client =
            clientRepository
                .findByIdAndCompany(
                    id = clientId,
                    companyId = companyId,
                )
                ?: throw clientNotFound()

        requireClientAccess(
            companyId = companyId,
            employeeId = employeeId,
            clientBranchId = client.branchId,
        )

        val branchId =
            request.branchId
                .toUUIDOrThrow(
                    "branchId"
                )

        branchRepository
            .findByIdAndCompany(
                id = branchId,
                companyId = companyId,
            )
            ?: throw NotFoundException(
                code =
                    "BRANCH_NOT_FOUND",
                message =
                    "The requested branch does not exist.",
            )

        requireLocationBranchAccess(
            companyId = companyId,
            employeeId = employeeId,
            branchId = branchId,
        )

        val name =
            request.name.trim()

        if (name.isBlank()) {
            throw ValidationException(
                message =
                    "Location name is required.",
            )
        }

        val payRate =
            parseMoney(
                request.payRate,
                "payRate",
            )

        val billRate =
            parseMoney(
                request.billRate,
                "billRate",
            )

        val purchaseOrderNumber =
            normalize(
                request.purchaseOrderNumber
            )

        val salesTaxRate =
            parseSalesTaxRate(
                request.salesTaxRate
            )

        val supervisorEmployeeId =
            request.supervisorEmployeeId
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.toUUIDOrThrow(
                    "supervisorEmployeeId"
                )

        if (
            supervisorEmployeeId != null
        ) {
            val employee =
                employeeRepository
                    .findById(
                        supervisorEmployeeId
                    )
                    ?: throw NotFoundException(
                        code =
                            "EMPLOYEE_NOT_FOUND",
                        message =
                            "The requested supervisor does not exist.",
                    )

            if (
                employee.companyId !=
                companyId
            ) {
                throw NotFoundException(
                    code =
                        "EMPLOYEE_NOT_FOUND",
                    message =
                        "The requested supervisor does not exist.",
                )
            }
        }

        validateTimezone(
            request.timezone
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
            companyId =
                companyId,

            clientId =
                clientId,

            branchId =
                branchId,

            name =
                name,

            addressLine1 =
                normalize(
                    request.addressLine1
                ),

            addressLine2 =
                normalize(
                    request.addressLine2
                ),

            city =
                normalize(
                    request.city
                ),

            state =
                normalize(
                    request.state
                ),

            postalCode =
                normalize(
                    request.postalCode
                ),

            country =
                normalize(
                    request.country
                ),

            timezone =
                normalize(
                    request.timezone
                ),

            payRate =
                payRate,

            billRate =
                billRate,

            purchaseOrderNumber =
                purchaseOrderNumber,

            salesTaxRate =
                salesTaxRate,

            supervisorEmployeeId =
                supervisorEmployeeId,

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

    suspend fun findAllByClient(
        companyId: UUID,
        employeeId: UUID,
        clientId: UUID,
    ): List<Location> {

        val client =
            clientRepository
                .findByIdAndCompany(
                    id = clientId,
                    companyId = companyId,
                )
                ?: throw clientNotFound()

        requireClientAccess(
            companyId = companyId,
            employeeId = employeeId,
            clientBranchId = client.branchId,
        )

        val branchIds =
            branchScopeService
                .findAccessibleBranchIds(
                    companyId = companyId,
                    employeeId = employeeId,
                )

        return repository
            .findAllByClientAndBranches(
                companyId =
                    companyId,

                clientId =
                    clientId,

                branchIds =
                    branchIds,
            )
    }

    suspend fun findById(
        companyId: UUID,
        employeeId: UUID,
        id: UUID,
    ): Location {

        val location =
            repository
                .findByIdAndCompany(
                    id = id,
                    companyId = companyId,
                )
                ?: throw locationNotFound()

        requireLocationBranchAccess(
            companyId = companyId,
            employeeId = employeeId,
            branchId = location.branchId,
        )

        return location
    }

    suspend fun update(
        companyId: UUID,
        employeeId: UUID,
        id: UUID,
        request: UpdateLocationRequest,
    ): Location {

        val current =
            repository
                .findByIdAndCompany(
                    id = id,
                    companyId = companyId,
                )
                ?: throw locationNotFound()

        requireLocationBranchAccess(
            companyId = companyId,
            employeeId = employeeId,
            branchId = current.branchId,
        )

        if (
            request.branchId == null &&
            request.name == null &&
            request.addressLine1 == null &&
            request.addressLine2 == null &&
            request.city == null &&
            request.state == null &&
            request.postalCode == null &&
            request.country == null &&
            request.timezone == null &&
            request.status == null &&
            request.payRate == null &&
            request.billRate == null &&
            request.purchaseOrderNumber == null &&
            request.salesTaxRate == null &&
            request.supervisorEmployeeId == null &&
            request.geofenceActive == null &&
            request.geofenceRadius == null
        ) {
            throw ValidationException(
                message =
                    "At least one field must be provided.",
            )
        }

        val branchId =
            request.branchId
                ?.toUUIDOrThrow(
                    "branchId"
                )

        if (branchId != null) {
            branchRepository
                .findByIdAndCompany(
                    id = branchId,
                    companyId = companyId,
                )
                ?: throw NotFoundException(
                    code =
                        "BRANCH_NOT_FOUND",
                    message =
                        "The requested branch does not exist.",
                )

            requireLocationBranchAccess(
                companyId = companyId,
                employeeId = employeeId,
                branchId = branchId,
            )
        }

        val name =
            request.name
                ?.trim()
                ?.also {
                    if (it.isBlank()) {
                        throw ValidationException(
                            message =
                                "Location name cannot be blank.",
                        )
                    }
                }

        val timezone =
            request.timezone
                ?.let {
                    normalize(it)
                }

        validateTimezone(
            timezone
        )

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

        val purchaseOrderNumber =
            request.purchaseOrderNumber
                ?.trim()

        val salesTaxRate =
            request.salesTaxRate
                ?.let {
                    parseSalesTaxRate(it)
                }

        val status =
            request.status
                ?.let {
                    parseStatus(it)
                }

        val supervisorEmployeeId =
            request.supervisorEmployeeId
                ?.takeIf {
                    it.isNotBlank()
                }
                ?.toUUIDOrThrow(
                    "supervisorEmployeeId"
                )

        if (
            supervisorEmployeeId != null
        ) {
            val supervisor =
                employeeRepository
                    .findById(
                        supervisorEmployeeId
                    )
                    ?: throw NotFoundException(
                        code =
                            "EMPLOYEE_NOT_FOUND",
                        message =
                            "The requested supervisor does not exist.",
                    )

            if (
                supervisor.companyId !=
                companyId
            ) {
                throw NotFoundException(
                    code =
                        "EMPLOYEE_NOT_FOUND",
                    message =
                        "The requested supervisor does not exist.",
                )
            }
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
            id =
                id,

            companyId =
                companyId,

            branchId =
                branchId,

            name =
                name,

            addressLine1 =
                request.addressLine1
                    ?.let {
                        normalize(it)
                    },

            addressLine2 =
                request.addressLine2
                    ?.let {
                        normalize(it)
                    },

            city =
                request.city
                    ?.let {
                        normalize(it)
                    },

            state =
                request.state
                    ?.let {
                        normalize(it)
                    },

            postalCode =
                request.postalCode
                    ?.let {
                        normalize(it)
                    },

            country =
                request.country
                    ?.let {
                        normalize(it)
                    },

            timezone =
                timezone,

            status =
                status,

            payRate =
                payRate,

            billRate =
                billRate,

            purchaseOrderNumber =
                purchaseOrderNumber,

            salesTaxRate =
                salesTaxRate,

            supervisorEmployeeId =
                supervisorEmployeeId,

            geofenceActive =
                finalGeofenceActive,

            geofenceRadius =
                finalGeofenceRadius,
        )
            ?: throw locationNotFound()
    }

    suspend fun findAllByBranch(
        companyId: UUID,
        employeeId: UUID,
        branchId: UUID,
    ): List<Location> {

        /*
         * Verify that the Branch exists
         * inside the current Company.
         */

        branchRepository
            .findByIdAndCompany(
                id =
                    branchId,

                companyId =
                    companyId,
            )
            ?: throw NotFoundException(
                code =
                    "BRANCH_NOT_FOUND",

                message =
                    "The requested branch does not exist.",
            )

        /*
         * Verify that the authenticated Employee
         * has access to this Branch.
         */

        requireLocationBranchAccess(
            companyId =
                companyId,

            employeeId =
                employeeId,

            branchId =
                branchId,
        )

        return repository
            .findAllByBranch(
                companyId =
                    companyId,

                branchId =
                    branchId,
            )
    }
    private suspend fun requireClientAccess(
        companyId: UUID,
        employeeId: UUID,
        clientBranchId: UUID?,
    ) {
        if (clientBranchId == null) {
            throw clientNotFound()
        }

        val hasAccess =
            branchScopeService
                .hasAccess(
                    companyId = companyId,
                    employeeId = employeeId,
                    branchId = clientBranchId,
                )

        if (!hasAccess) {
            /*
             * Return 404 rather than 403 so
             * we don't reveal that a Client
             * outside the employee's Branch
             * Scope exists.
             */
            throw clientNotFound()
        }
    }

    private suspend fun requireLocationBranchAccess(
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
             * Returning 404 avoids revealing
             * that a Location outside the
             * employee's branch scope exists.
             */
            throw locationNotFound()
        }
    }

    private fun locationNotFound() =
        NotFoundException(
            code =
                "LOCATION_NOT_FOUND",
            message =
                "The requested location does not exist.",
        )

    private fun clientNotFound() =
        NotFoundException(
            code =
                "CLIENT_NOT_FOUND",
            message =
                "The requested client does not exist.",
        )

    private fun parseStatus(
        value: String,
    ): LocationStatus =
        try {
            LocationStatus.valueOf(
                value
                    .trim()
                    .uppercase()
            )
        } catch (
            _: IllegalArgumentException
        ) {
            throw ValidationException(
                message =
                    "Invalid location status.",

                details =
                    mapOf(
                        "status" to
                                "invalid_value"
                    ),
            )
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

    private fun validateTimezone(
        value: String?,
    ) {
        if (
            value.isNullOrBlank()
        ) {
            return
        }

        try {
            ZoneId.of(
                value.trim()
            )
        } catch (
            _: Exception
        ) {
            throw ValidationException(
                message =
                    "Invalid timezone.",
            )
        }
    }

    /**
     * Parses a percentage used for Location sales tax.
     *
     * A Location always has a tax rate. Zero is a valid value and means that
     * invoice lines for this Location do not add sales tax.
     */
    private fun parseSalesTaxRate(
        value: String,
    ): BigDecimal {
        val parsed =
            try {
                value.trim().toBigDecimal()
            } catch (_: NumberFormatException) {
                throw ValidationException(
                    message =
                        "salesTaxRate must be a valid number.",
                )
            }

        if (
            parsed < BigDecimal.ZERO ||
            parsed > BigDecimal("100")
        ) {
            throw ValidationException(
                message =
                    "salesTaxRate must be between 0 and 100.",
            )
        }

        return parsed
    }

    private fun parseMoney(
        value: String?,
        field: String,
    ): BigDecimal? {

        if (
            value.isNullOrBlank()
        ) {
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

        if (
            value.isNullOrBlank()
        ) {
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

                    details =
                        mapOf(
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

                details =
                    mapOf(
                        field to
                                "invalid_value"
                    ),
            )
        }

        return result
    }

    private fun normalize(
        value: String?,
    ): String? =
        value
            ?.trim()
            ?.takeIf {
                it.isNotEmpty()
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