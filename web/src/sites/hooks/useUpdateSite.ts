import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import {
    updateSite,
} from '../api/sitesApi'

import type {
    UpdateSiteRequest,
} from '../types'

import {
    siteKeys,
} from './useSites'

type UpdateSiteVariables = {
    siteId: string
    request: UpdateSiteRequest
}

export function useUpdateSite() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            siteId,
            request,
        }: UpdateSiteVariables) =>
            updateSite(
                siteId,
                request,
            ),

        onSuccess: (
            site,
        ) => {
            queryClient.setQueryData(
                siteKeys.detail(site.id),
                site,
            )

            queryClient.invalidateQueries({
                queryKey:
                    siteKeys.byLocation(
                        site.locationId,
                    ),
            })
        },
    })
}