import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    getCompanyBillingSettings,
    updateCompanyBillingSettings,
} from '../api/billingSettingsApi'
import type {
    UpdateCompanyBillingSettingsRequest,
} from '../types'

export const billingSettingsKey =
    ['billing', 'settings'] as const

export function useBillingSettings() {
    return useQuery({
        queryKey: billingSettingsKey,
        queryFn: getCompanyBillingSettings,
    })
}

export function useUpdateBillingSettings() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: (
            request: UpdateCompanyBillingSettingsRequest,
        ) => updateCompanyBillingSettings(request),
        onSuccess: (settings) => {
            queryClient.setQueryData(
                billingSettingsKey,
                settings,
            )
        },
    })
}
