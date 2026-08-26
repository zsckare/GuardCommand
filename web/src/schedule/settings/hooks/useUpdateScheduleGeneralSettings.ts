// src/schedule/settings/hooks/useUpdateScheduleGeneralSettings.ts

import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    updateScheduleGeneralSettings,
} from '../api/scheduleSettingsApi'

import type {
    UpdateScheduleGeneralSettingsRequest,
} from '../types'

import {
    scheduleSettingsKeys,
} from './useScheduleGeneralSettings'

export function useUpdateScheduleGeneralSettings() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            request:
                UpdateScheduleGeneralSettingsRequest,
        ) =>
            updateScheduleGeneralSettings(
                request,
            ),

        onSuccess: (
            settings,
        ) => {
            queryClient.setQueryData(
                scheduleSettingsKeys.general(),
                settings,
            )
        },
    })
}