import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    updateOvertimeSetting,
} from '../api/overtimeSettingsApi'

import type {
    UpdateOvertimeSettingsRequest,
} from '../types'

import {
    overtimeSettingsKeys,
} from './useOvertimeSettings'

type UpdateVariables = {
    stateCode: string
    request:
        UpdateOvertimeSettingsRequest
}

export function useUpdateOvertimeSetting() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            stateCode,
            request,
        }: UpdateVariables) =>
            updateOvertimeSetting(
                stateCode,
                request,
            ),

        onSuccess: (
            settings,
        ) => {
            queryClient.setQueryData(
                overtimeSettingsKeys
                    .detail(
                        settings.stateCode,
                    ),
                settings,
            )

            queryClient.invalidateQueries({
                queryKey:
                    overtimeSettingsKeys
                        .all,
            })
        },
    })
}