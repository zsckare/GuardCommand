import {
    apiClient,
} from '../../api/apiClient'

import type {
    Shift,
} from '../types'

export type GetShiftsRequest = {
    branchId: string
    from: string
    to: string
}

export async function getShifts(
    request: GetShiftsRequest,
): Promise<Shift[]> {

    const params =
        new URLSearchParams()

    params.append(
        'branchId',
        request.branchId,
    )

    params.set(
        'from',
        request.from,
    )

    params.set(
        'to',
        request.to,
    )

    return apiClient.get<Shift[]>(
        `/api/v1/schedule/shifts?${params.toString()}`,
    )
}