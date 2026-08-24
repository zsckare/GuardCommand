export type RoleScope =
    | 'TENANT'
    | 'PLATFORM'

export type RoleStatus =
    | 'ACTIVE'
    | 'INACTIVE'

export type Role = {
    id: string
    companyId: string | null
    name: string
    scope: RoleScope
    description: string | null
    status: RoleStatus
    createdAt: string
    updatedAt: string
}

export type Permission = {
    id: string
    code: string
    name: string
    description: string | null
    module: string
}

export type CreateRoleRequest = {
    name: string
    description?: string | null
}

export type UpdateRoleRequest = {
    name?: string
    description?: string | null
    status?: RoleStatus
}

export type UpdateRolePermissionsRequest = {
    permissionIds: string[]
}

export type RolePermissionsResponse = {
    roleId: string
    permissions: Permission[]
}