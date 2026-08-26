// src/schedule/settings/api/scheduleSettingsApi.ts

import { apiClient } from '../../../api/apiClient'

import type {
    ScheduleGeneralSettings,
    UpdateScheduleGeneralSettingsRequest,
} from '../types'

export async function getScheduleGeneralSettings():
    Promise<ScheduleGeneralSettings> {
    return apiClient.get<ScheduleGeneralSettings>(
        '/api/v1/schedule/settings/general',
    )
}

export async function updateScheduleGeneralSettings(
    request: UpdateScheduleGeneralSettingsRequest,
): Promise<ScheduleGeneralSettings> {
    return apiClient.put<ScheduleGeneralSettings>(
        '/api/v1/schedule/settings/general',
        request,
    )
}