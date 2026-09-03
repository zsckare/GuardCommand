import { useQuery } from '@tanstack/react-query'

import { getAdditionalItem } from '../api/additionalItemsApi'
import { additionalItemKeys } from './useAdditionalItems'

export function useAdditionalItem(additionalItemId: string) {
    return useQuery({
        queryKey: additionalItemKeys.detail(additionalItemId),
        queryFn: () => getAdditionalItem(additionalItemId),
        enabled: Boolean(additionalItemId),
    })
}
