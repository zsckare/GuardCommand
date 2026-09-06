import {
    apiClient,
} from '@/api/apiClient'

import type {
    Profitability,
} from '../types'

export const analyticsApi = {
    profitability: ({
        from,
        to,
        clientId,
        locationId,
    }: {
        from: string
        to: string
        clientId?: string
        locationId?: string
    }) => {
        const params =
            new URLSearchParams({
                from,
                to,
            })

        if (clientId) {
            params.set(
                'clientId',
                clientId,
            )
        }

        if (locationId) {
            params.set(
                'locationId',
                locationId,
            )
        }

        return apiClient.get<Profitability>(
            `/api/v1/analytics/profitability?${params.toString()}`,
        )
    },
}
