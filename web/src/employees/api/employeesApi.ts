import {
    apiClient,
} from '../../api/apiClient'

import type {
    CreateEmployeeRequest,
    Employee,
    EmployeeBranchAccess,
    EmployeeRolesResponse,
    UpdateEmployeeBranchAccessRequest,
    UpdateEmployeeRequest,
    UpdateEmployeeRolesRequest,
} from '../types'

export const employeesApi = {

    list(
        branchId?: string,
    ): Promise<Employee[]> {

        const params =
            new URLSearchParams()

        if (branchId) {
            params.set(
                'branchId',
                branchId,
            )
        }

        const query =
            params.toString()

        return apiClient.get<Employee[]>(
            query
                ? `/api/v1/employees?${query}`
                : '/api/v1/employees',
        )
    },

    getById(
        employeeId: string,
    ): Promise<Employee> {

        return apiClient.get<Employee>(
            `/api/v1/employees/${employeeId}`,
        )
    },

    create(
        request: CreateEmployeeRequest,
    ): Promise<Employee> {

        return apiClient.post<Employee>(
            '/api/v1/employees',
            request,
        )
    },

    update(
        employeeId: string,
        request: UpdateEmployeeRequest,
    ): Promise<Employee> {

        return apiClient.patch<Employee>(
            `/api/v1/employees/${employeeId}`,
            request,
        )
    },

    getRoles(
        employeeId: string,
    ): Promise<EmployeeRolesResponse> {

        return apiClient.get<EmployeeRolesResponse>(
            `/api/v1/employees/${employeeId}/roles`,
        )
    },

    updateRoles(
        employeeId: string,
        request: UpdateEmployeeRolesRequest,
    ): Promise<EmployeeRolesResponse> {

        return apiClient.put<EmployeeRolesResponse>(
            `/api/v1/employees/${employeeId}/roles`,
            request,
        )
    },

    getBranchAccess(
        employeeId: string,
    ): Promise<EmployeeBranchAccess> {

        return apiClient.get<EmployeeBranchAccess>(
            `/api/v1/employees/${employeeId}/branches`,
        )
    },

    updateBranchAccess(
        employeeId: string,
        request:
            UpdateEmployeeBranchAccessRequest,
    ): Promise<EmployeeBranchAccess> {

        return apiClient.put<EmployeeBranchAccess>(
            `/api/v1/employees/${employeeId}/branches`,
            request,
        )
    },
}