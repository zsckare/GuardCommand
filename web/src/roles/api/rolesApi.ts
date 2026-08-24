import { apiClient } from '../../api/apiClient'

import type {
    CreateRoleRequest,
    Permission,
    Role,
    RolePermissionsResponse,
    UpdateRolePermissionsRequest,
    UpdateRoleRequest,
} from '../types'

export const rolesApi = {
    list(): Promise<Role[]> {
        return apiClient.get<Role[]>(
            '/api/v1/roles',
        )
    },

    getById(
        roleId: string,
    ): Promise<Role> {
        return apiClient.get<Role>(
            `/api/v1/roles/${roleId}`,
        )
    },

    create(
        request: CreateRoleRequest,
    ): Promise<Role> {
        return apiClient.post<Role>(
            '/api/v1/roles',
            request,
        )
    },

    update(
        roleId: string,
        request: UpdateRoleRequest,
    ): Promise<Role> {
        return apiClient.patch<Role>(
            `/api/v1/roles/${roleId}`,
            request,
        )
    },

    listPermissions(): Promise<Permission[]> {
        return apiClient.get<Permission[]>(
            '/api/v1/permissions',
        )
    },

    getPermissions(
        roleId: string,
    ): Promise<RolePermissionsResponse> {
        return apiClient.get<RolePermissionsResponse>(
            `/api/v1/roles/${roleId}/permissions`,
        )
    },

    updatePermissions(
        roleId: string,
        request: UpdateRolePermissionsRequest,
    ): Promise<RolePermissionsResponse> {
        return apiClient.put<RolePermissionsResponse>(
            `/api/v1/roles/${roleId}/permissions`,
            request,
        )
    },
}