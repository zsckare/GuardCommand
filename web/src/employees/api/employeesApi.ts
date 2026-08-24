import { apiClient } from '../../api/apiClient'
import type { Employee, CreateEmployeeRequest } from '../types'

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
}