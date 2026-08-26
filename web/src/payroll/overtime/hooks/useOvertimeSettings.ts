import { useQuery } from '@tanstack/react-query'

import {
    getOvertimeSettings,
} from '../api/overtimeSettingsApi'

export const overtimeSettingsKeys = {
    all: [
        'payroll',
        'overtime-settings',
    ] as const,

    list: () =>
        [
            ...overtimeSettingsKeys.all,
            'list',
        ] as const,

    detail: (
        stateCode: string,
    ) =>
        [
            ...overtimeSettingsKeys.all,
            'detail',
            stateCode,
        ] as const,
}

export function useOvertimeSettings() {
    return useQuery({
        queryKey:
            overtimeSettingsKeys.list(),

        queryFn:
            getOvertimeSettings,
    })
}