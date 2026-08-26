import { apiClient } from '../../../api/apiClient'

import type {
    OvertimeSettings,
    OvertimeStateListItem,
    UpdateOvertimeSettingsRequest,
} from '../types'

export async function getOvertimeSettings():
    Promise<OvertimeStateListItem[]> {
    return apiClient.get<
        OvertimeStateListItem[]
    >(
        '/api/v1/payroll/overtime-settings',
    )
}

export async function getOvertimeSetting(
    stateCode: string,
): Promise<OvertimeSettings> {
    return apiClient.get<OvertimeSettings>(
        `/api/v1/payroll/overtime-settings/${stateCode}`,
    )
}

export async function updateOvertimeSetting(
    stateCode: string,
    request: UpdateOvertimeSettingsRequest,
): Promise<OvertimeSettings> {
    return apiClient.put<OvertimeSettings>(
        `/api/v1/payroll/overtime-settings/${stateCode}`,
        request,
    )
}