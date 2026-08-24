import { apiClient } from '../../api/apiClient'
import type { Employee, CreateEmployeeRequest, EmployeeRolesResponse, UpdateEmployeeRolesRequest, UpdateEmployeeRequest } from '../types'

export const employeesApi = {
    list(): Promise<Employee[]> {
        return apiClient.get<Employee[]>(
            '/api/v1/employees',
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

    update(
        employeeId: string,
        request: UpdateEmployeeRequest,
    ): Promise<Employee> {
        return apiClient.patch<Employee>(
            `/api/v1/employees/${employeeId}`,
            request,
        )
    },
}