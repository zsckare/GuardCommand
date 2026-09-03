import { useMutation, useQueryClient } from '@tanstack/react-query'


import type { CreateAdditionalItemRequest } from '../types'
import { additionalItemKeys } from '../api/useAdditionalItems'
import { createAdditionalItem } from '../api/additionalItemsApi'

export function useCreateAdditionalItem() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: (request: CreateAdditionalItemRequest) =>
            createAdditionalItem(request),

        onSuccess: (item) => {
            queryClient.setQueryData(
                additionalItemKeys.detail(item.id),
                item,
            )

            queryClient.invalidateQueries({
                queryKey: additionalItemKeys.all,
            })
        },
    })
}
