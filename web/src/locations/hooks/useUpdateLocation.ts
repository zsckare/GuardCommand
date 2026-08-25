import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    updateLocation,
} from '../api/locationsApi'
import type {
    UpdateLocationRequest,
} from '../types'
import {
    locationQueryKey,
} from './useLocation'

type Variables = {
    locationId: string
    request: UpdateLocationRequest
}

export function useUpdateLocation() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            locationId,
            request,
        }: Variables) =>
            updateLocation(
                locationId,
                request,
            ),

        onSuccess: async (
            location,
        ) => {
            await Promise.all([
                queryClient.invalidateQueries({
                    queryKey:
                        locationQueryKey(
                            location.id,
                        ),
                }),

                queryClient.invalidateQueries({
                    queryKey: [
                        'clients',
                        location.clientId,
                        'locations',
                    ],
                }),
            ])
        },
    })
}