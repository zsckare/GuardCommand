import { useQuery } from '@tanstack/react-query'

import { getAdditionalItems } from '../api/additionalItemsApi'

export const additionalItemKeys = {
    all: ['additional-items'] as const,

    list: () => [...additionalItemKeys.all, 'list'] as const,

    detail: (additionalItemId: string) =>
        [...additionalItemKeys.all, 'detail', additionalItemId] as const,
}

export function useAdditionalItems() {
    return useQuery({
        queryKey: additionalItemKeys.list(),
        queryFn: getAdditionalItems,
    })
}
