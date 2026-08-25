import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    createSite,
} from '../api/sitesApi'

import type {
    CreateSiteRequest,
} from '../types'

import {
    siteKeys,
} from './useSites'

type CreateSiteVariables = {
    locationId: string
    request: CreateSiteRequest
}

export function useCreateSite() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            locationId,
            request,
        }: CreateSiteVariables) =>
            createSite(
                locationId,
                request,
            ),

        onSuccess: (
            _site,
            variables,
        ) => {
            queryClient.invalidateQueries({
                queryKey:
                    siteKeys.byLocation(
                        variables.locationId,
                    ),
            })
        },
    })
}