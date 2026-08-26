import { useQuery } from '@tanstack/react-query'

import {
    getOvertimeSetting,
} from '../api/overtimeSettingsApi'

import {
    overtimeSettingsKeys,
} from './useOvertimeSettings'

export function useOvertimeSetting(
    stateCode: string,
) {
    return useQuery({
        queryKey:
            overtimeSettingsKeys.detail(
                stateCode,
            ),

        queryFn: () =>
            getOvertimeSetting(
                stateCode,
            ),

        enabled:
            Boolean(stateCode),
    })
}