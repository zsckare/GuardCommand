package com.modules.authorization

import com.common.ConflictException
import com.common.NotFoundException
import com.common.ValidationException
import com.modules.company.CompanyRepository
import java.util.UUID

class RoleService(
    private val roleRepository:
    RoleRepository,

    private val permissionRepository:
    PermissionRepository,

    private val authorizationRepository:
    AuthorizationRepository,

    private val companyRepository:
    CompanyRepository,
) {

    suspend fun create(
        companyId: UUID,
        request: CreateRoleRequest,
    ): Role {

        companyRepository
            .findById(
                companyId
            )
            ?: throw NotFoundException(
                code =
                    "COMPANY_NOT_FOUND",
                message =
                    "The requested company does not exist.",
            )

        val name =
            request.name.trim()

        if (name.isBlank()) {
            throw ValidationException(
                message =
                    "Role name is required.",
                details =
                    mapOf(
                        "name" to
                                "required",
                    ),
            )
        }

        if (name.length > 100) {
            throw ValidationException(
                message =
                    "Role name is too long.",
                details =
                    mapOf(
                        "name" to
                                "max_length",
                    ),
            )
        }

        /*
         * System role names are reserved.
         *
         * They must only be created by
         * provisioning/migrations.
         */
        if (
            name.equals(
                SystemRoles
                    .TENANT_ADMINISTRATOR,
                ignoreCase = true,
            ) ||
            name.equals(
                SystemRoles.SUPER_ADMIN,
                ignoreCase = true,
            )
        ) {
            throw ValidationException(
                message =
                    "This role name is reserved.",
                details =
                    mapOf(
                        "name" to
                                "reserved",
                    ),
            )
        }

        if (
            roleRepository
                .findByName(
                    companyId,
                    name,
                ) != null
        ) {
            throw ConflictException(
                code =
                    "ROLE_ALREADY_EXISTS",
                message =
                    "A role with this name already exists.",
            )
        }

        return roleRepository.create(
            companyId =
                companyId,

            name =
                name,

            scope =
                RoleScope.TENANT,

            description =
                request.description
                    ?.trim()
                    ?.takeIf {
                        it.isNotBlank()
                    },
        )
    }

    suspend fun findById(
        id: UUID,
        companyId: UUID,
    ): Role {

        val role =
            roleRepository
                .findById(
                    id
                )
                ?: throw roleNotFound()

        if (
            role.companyId !=
            companyId
        ) {
            throw roleNotFound()
        }

        return role
    }

    suspend fun findAll(
        companyId: UUID,
    ): List<Role> =
        roleRepository
            .findAllByCompany(
                companyId
            )

    suspend fun getPermissions(
        roleId: UUID,
        companyId: UUID,
    ): RolePermissionsResponse {

        val role =
            findById(
                id =
                    roleId,

                companyId =
                    companyId,
            )

        val permissions =
            authorizationRepository
                .getPermissionsForRole(
                    role.id
                )

        return RolePermissionsResponse(
            roleId =
                role.id.toString(),

            permissions =
                permissions.map {
                    it.toResponse()
                },
        )
    }

    suspend fun updatePermissions(
        roleId: UUID,
        companyId: UUID,
        request:
        UpdateRolePermissionsRequest,
    ): RolePermissionsResponse {

        val role =
            findById(
                id =
                    roleId,

                companyId =
                    companyId,
            )

        /*
         * TENANT_ADMINISTRATOR permissions
         * are managed by the platform.
         *
         * The invariant is that this role
         * always has every tenant permission.
         */
        if (
            role.name ==
            SystemRoles.TENANT_ADMINISTRATOR
        ) {
            throw ValidationException(
                message =
                    "TENANT_ADMINISTRATOR permissions cannot be modified.",
            )
        }

        /*
         * Platform roles must never be
         * modified through tenant endpoints.
         *
         * findById() normally prevents this
         * already because PLATFORM roles do
         * not belong to the tenant, but keep
         * the invariant explicit here.
         */
        if (
            role.scope ==
            RoleScope.PLATFORM
        ) {
            throw ValidationException(
                message =
                    "Platform roles cannot be modified from this endpoint.",
            )
        }

        val permissionIds =
            request.permissionIds
                .map { rawId ->

                    try {
                        UUID.fromString(
                            rawId
                        )
                    } catch (
                        _: IllegalArgumentException
                    ) {
                        throw ValidationException(
                            message =
                                "Invalid permission ID.",
                        )
                    }
                }
                .distinct()

        val permissions =
            permissionRepository
                .findByIds(
                    permissionIds
                )

        if (
            permissions.size !=
            permissionIds.size
        ) {
            throw ValidationException(
                message =
                    "One or more permissions do not exist.",
            )
        }

        /*
         * Tenant roles can never receive
         * platform permissions.
         */
        if (
            permissions.any {
                it.module ==
                        "platform"
            }
        ) {
            throw ValidationException(
                message =
                    "Platform permissions cannot be assigned to tenant roles.",
            )
        }

        authorizationRepository
            .replaceRolePermissions(
                roleId =
                    role.id,

                permissionIds =
                    permissionIds,
            )

        return RolePermissionsResponse(
            roleId =
                role.id.toString(),

            permissions =
                permissions.map {
                    it.toResponse()
                },
        )
    }

    private fun roleNotFound() =
        NotFoundException(
            code =
                "ROLE_NOT_FOUND",
            message =
                "The requested role does not exist.",
        )
}