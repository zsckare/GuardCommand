import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    getCompanyBillingLogo,
    getCompanyBillingSettings,
    removeCompanyBillingLogo,
    updateCompanyBillingSettings,
    uploadCompanyBillingLogo,
} from '../api/billingSettingsApi'
import type {
    UpdateCompanyBillingSettingsRequest,
} from '../types'

export const billingSettingsKey =
    ['billing', 'settings'] as const

export const billingLogoKey =
    ['billing', 'settings', 'logo'] as const

export function useBillingSettings() {
    return useQuery({
        queryKey: billingSettingsKey,
        queryFn: getCompanyBillingSettings,
    })
}

export function useBillingLogo(enabled: boolean) {
    return useQuery({
        queryKey: billingLogoKey,
        queryFn: getCompanyBillingLogo,
        enabled,
        staleTime: Infinity,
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

export function useUploadBillingLogo() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: (file: File) =>
            uploadCompanyBillingLogo(file),
        onSuccess: (settings) => {
            queryClient.setQueryData(
                billingSettingsKey,
                settings,
            )
            queryClient.invalidateQueries({
                queryKey: billingLogoKey,
            })
        },
    })
}

export function useRemoveBillingLogo() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: removeCompanyBillingLogo,
        onSuccess: (settings) => {
            queryClient.setQueryData(
                billingSettingsKey,
                settings,
            )
            queryClient.removeQueries({
                queryKey: billingLogoKey,
            })
        },
    })
}
