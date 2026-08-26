// src/schedule/settings/hooks/useScheduleGeneralSettings.ts

import { useQuery } from '@tanstack/react-query'

import {
    getScheduleGeneralSettings,
} from '../api/scheduleSettingsApi'

export const scheduleSettingsKeys = {
    all: [
        'schedule',
        'settings',
    ] as const,

    general: () =>
        [
            ...scheduleSettingsKeys.all,
            'general',
        ] as const,
}

export function useScheduleGeneralSettings() {
    return useQuery({
        queryKey:
            scheduleSettingsKeys.general(),

        queryFn:
            getScheduleGeneralSettings,
    })
}