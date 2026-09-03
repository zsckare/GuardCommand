import { useMutation, useQueryClient } from '@tanstack/react-query'


import type { UpdateAdditionalItemRequest } from '../types'
import { updateAdditionalItem } from '../api/additionalItemsApi'
import { additionalItemKeys } from '../api/useAdditionalItems'


type Variables = {
    additionalItemId: string
    request: UpdateAdditionalItemRequest
}

export function useUpdateAdditionalItem() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: ({ additionalItemId, request }: Variables) =>
            updateAdditionalItem(additionalItemId, request),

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
