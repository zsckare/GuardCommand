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

export type CreateShiftBreakRequest = {
    breakTypeId: string

    startLocalDateTime:
        string | null

    endLocalDateTime:
        string | null

    durationMinutes: number
}

export type CreateShiftRequest = {
    branchId: string

    clientId: string

    locationId: string

    siteId:
        string | null

    employeeId:
        string | null

    startLocalDateTime: string

    endLocalDateTime: string

    billableOt: boolean
    billableOnly: boolean

    notes:
        string | null

    breaks:
        CreateShiftBreakRequest[]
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

export async function createShift(
    request: CreateShiftRequest,
): Promise<Shift> {

    return apiClient.post<Shift>(
        '/api/v1/schedule/shifts',
        request,
    )
}


export type UpdateShiftRequest = {
    version: number

    branchId: string
    clientId: string
    locationId: string

    siteId:
        string | null

    employeeId:
        string | null

    startLocalDateTime: string
    endLocalDateTime: string

    billableOt: boolean
    billableOnly: boolean

    notes:
        string | null

    breaks: {
        breakTypeId: string

        startLocalDateTime:
            string | null

        endLocalDateTime:
            string | null

        durationMinutes: number
    }[]
}

export async function updateShift(
    shiftId: string,
    request: UpdateShiftRequest,
): Promise<Shift> {

    return apiClient.put<Shift>(
        `/api/v1/schedule/shifts/${shiftId}`,
        request,
    )
}

export type CancelShiftRequest = {
    version: number
}

export async function cancelShift(
    shiftId: string,
    request: CancelShiftRequest,
): Promise<Shift> {

    return apiClient.post<Shift>(
        `/api/v1/schedule/shifts/${shiftId}/cancel`,
        request,
    )
}

export type CheckShiftConflictRequest = {
    employeeId: string
    startLocalDateTime: string
    endLocalDateTime: string
    excludeShiftId?: string
}

export type ShiftConflictCheckResponse = {
    conflict: boolean
    conflictingShiftId: string | null
    conflictingStartLocalDateTime: string | null
    conflictingEndLocalDateTime: string | null
}

export async function checkShiftConflict(
    request: CheckShiftConflictRequest,
): Promise<ShiftConflictCheckResponse> {

    const params =
        new URLSearchParams()

    params.set(
        'employeeId',
        request.employeeId,
    )

    params.set(
        'startLocalDateTime',
        request.startLocalDateTime,
    )

    params.set(
        'endLocalDateTime',
        request.endLocalDateTime,
    )

    if (request.excludeShiftId) {
        params.set(
            'excludeShiftId',
            request.excludeShiftId,
        )
    }

    return apiClient.get<ShiftConflictCheckResponse>(
        `/api/v1/schedule/shifts/conflict-check?${params.toString()}`,
    )
}
