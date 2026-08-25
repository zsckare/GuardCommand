import { apiClient } from '../../../api/apiClient'

import type {
    CreateHolidayRequest,
    Holiday,
    UpdateHolidayRequest,
} from '../types'

export async function getHolidays(
    year: number,
): Promise<Holiday[]> {
    return apiClient.get<Holiday[]>(
        `/api/v1/payroll/holidays?year=${year}`,
    )
}

export async function getHolidayYears():
    Promise<number[]> {
    return apiClient.get<number[]>(
        '/api/v1/payroll/holidays/years',
    )
}

export async function getHoliday(
    holidayId: string,
): Promise<Holiday> {
    return apiClient.get<Holiday>(
        `/api/v1/payroll/holidays/${holidayId}`,
    )
}

export async function createHoliday(
    request: CreateHolidayRequest,
): Promise<Holiday> {
    return apiClient.post<Holiday>(
        '/api/v1/payroll/holidays',
        request,
    )
}

export async function updateHoliday(
    holidayId: string,
    request: UpdateHolidayRequest,
): Promise<Holiday> {
    return apiClient.patch<Holiday>(
        `/api/v1/payroll/holidays/${holidayId}`,
        request,
    )
}