import {
    apiClient,
} from '../../api/apiClient'

export type EmployeeLoginAccess = {
    employeeId: string
    tenantCode: string
    employeeNumber: string
    enabled: boolean
    passwordConfigured: boolean
    passwordChangedAt: string | null
}

export const employeeLoginAccessApi = {
    get(
        employeeId: string,
    ): Promise<EmployeeLoginAccess> {
        return apiClient.get<EmployeeLoginAccess>(
            `/api/v1/auth/employee-access/${employeeId}`,
        )
    },

    setPassword(
        employeeId: string,
        password: string,
    ): Promise<EmployeeLoginAccess> {
        return apiClient.put<EmployeeLoginAccess>(
            `/api/v1/auth/employee-access/${employeeId}/password`,
            { password },
        )
    },

    updateAccess(
        employeeId: string,
        enabled: boolean,
    ): Promise<EmployeeLoginAccess> {
        return apiClient.patch<EmployeeLoginAccess>(
            `/api/v1/auth/employee-access/${employeeId}`,
            { enabled },
        )
    },
}
