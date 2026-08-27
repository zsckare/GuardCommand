import {
    apiClient,
} from '../../api/apiClient'

import type {
    CreateEmployeeRequest,
    Employee,
    EmployeeAvailability,
    EmployeeAvailabilityCheck,
    EmployeeAvailabilityException,
    EmployeeBranchAccess,
    EmployeeRolesResponse,
    UpdateEmployeeAvailabilityExceptionRequest,
    UpdateEmployeeAvailabilityRequest,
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

    getAvailability(
        employeeId: string,
    ): Promise<EmployeeAvailability> {

        return apiClient.get<EmployeeAvailability>(
            `/api/v1/employees/${employeeId}/availability`,
        )
    },

    updateAvailability(
        employeeId: string,
        request: UpdateEmployeeAvailabilityRequest,
    ): Promise<EmployeeAvailability> {

        return apiClient.put<EmployeeAvailability>(
            `/api/v1/employees/${employeeId}/availability`,
            request,
        )
    },

    checkAvailability(
        employeeId: string,
        startLocalDateTime: string,
        endLocalDateTime: string,
    ): Promise<EmployeeAvailabilityCheck> {

        const params = new URLSearchParams({
            startLocalDateTime,
            endLocalDateTime,
        })

        return apiClient.get<EmployeeAvailabilityCheck>(
            `/api/v1/employees/${employeeId}/availability/check?${params.toString()}`,
        )
    },

    getAvailabilityExceptions(
        employeeId: string,
        from: string,
        to: string,
    ): Promise<EmployeeAvailabilityException[]> {

        const params = new URLSearchParams({
            from,
            to,
        })

        return apiClient.get<EmployeeAvailabilityException[]>(
            `/api/v1/employees/${employeeId}/availability/exceptions?${params.toString()}`,
        )
    },

    updateAvailabilityException(
        employeeId: string,
        date: string,
        request: UpdateEmployeeAvailabilityExceptionRequest,
    ): Promise<EmployeeAvailabilityException> {

        return apiClient.put<EmployeeAvailabilityException>(
            `/api/v1/employees/${employeeId}/availability/exceptions/${date}`,
            request,
        )
    },

    deleteAvailabilityException(
        employeeId: string,
        date: string,
    ): Promise<void> {

        return apiClient.delete<void>(
            `/api/v1/employees/${employeeId}/availability/exceptions/${date}`,
        )
    },

}