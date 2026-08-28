import {
    apiClient,
} from '../../api/apiClient'

import type {
    Shift,
} from '../types'

export type CreateShiftSeriesBreakRequest = {
    breakTypeId: string
    startTime: string
    durationMinutes: number
}

export type CreateShiftSeriesRequest = {
    branchId: string
    clientId: string
    locationId: string

    siteId:
        string | null

    employeeId:
        string | null

    startDate: string
    endDate: string

    startTime: string
    endTime: string

    daysOfWeek: string[]

    billableOt: boolean
    billableOnly: boolean

    notes:
        string | null

    breaks:
        CreateShiftSeriesBreakRequest[]

    allowWarnings: boolean
}

export type ShiftSeriesOccurrenceWarning = {
    date: string
    startLocalDateTime: string
    endLocalDateTime: string

    unavailable: boolean

    scheduleConflict: boolean
    conflictingShiftId:
        string | null
}

export type ShiftSeriesPreviewResponse = {
    occurrenceCount: number

    warnings:
        ShiftSeriesOccurrenceWarning[]
}

export type ShiftSeries = {
    id: string

    companyId: string
    branchId: string
    clientId: string
    locationId: string

    siteId:
        string | null

    employeeId:
        string | null

    startDate: string
    endDate: string

    startTime: string
    endTime: string

    daysOfWeek: string[]

    billableOt: boolean
    billableOnly: boolean

    notes:
        string | null

    status:
        'ACTIVE' |
        'ENDED' |
        'CANCELLED'

    createdByEmployeeId: string
    updatedByEmployeeId: string

    createdAt: string
    updatedAt: string
}

export type CreateShiftSeriesResponse = {
    series: ShiftSeries
    occurrenceCount: number
    shifts: Shift[]

    warnings:
        ShiftSeriesOccurrenceWarning[]
}

export async function previewShiftSeries(
    request:
        CreateShiftSeriesRequest,
): Promise<ShiftSeriesPreviewResponse> {

    return apiClient.post<
        ShiftSeriesPreviewResponse
    >(
        '/api/v1/schedule/shift-series/preview',
        request,
    )
}

export async function createShiftSeries(
    request:
        CreateShiftSeriesRequest,
): Promise<CreateShiftSeriesResponse> {

    return apiClient.post<
        CreateShiftSeriesResponse
    >(
        '/api/v1/schedule/shift-series',
        request,
    )
}


export type UpdateFutureShiftSeriesRequest = {
    selectedShiftId: string
    selectedShiftVersion: number

    branchId: string
    clientId: string
    locationId: string

    siteId:
        string | null

    employeeId:
        string | null

    endDate: string
    startTime: string
    endTime: string
    daysOfWeek: string[]

    billableOt: boolean
    billableOnly: boolean

    notes:
        string | null

    breaks:
        CreateShiftSeriesBreakRequest[]

    allowWarnings: boolean
}

export type UpdateFutureShiftSeriesResponse = {
    previousSeries: ShiftSeries
    newSeries: ShiftSeries
    cancelledShiftIds: string[]
    shifts: Shift[]

    warnings:
        ShiftSeriesOccurrenceWarning[]
}

export async function getShiftSeries(
    seriesId: string,
): Promise<ShiftSeries> {

    return apiClient.get<ShiftSeries>(
        `/api/v1/schedule/shift-series/${seriesId}`,
    )
}

export async function previewFutureShiftSeries(
    seriesId: string,
    request:
        UpdateFutureShiftSeriesRequest,
): Promise<ShiftSeriesPreviewResponse> {

    return apiClient.post<
        ShiftSeriesPreviewResponse
    >(
        `/api/v1/schedule/shift-series/${seriesId}/future/preview`,
        request,
    )
}

export async function updateFutureShiftSeries(
    seriesId: string,
    request:
        UpdateFutureShiftSeriesRequest,
): Promise<UpdateFutureShiftSeriesResponse> {

    return apiClient.put<
        UpdateFutureShiftSeriesResponse
    >(
        `/api/v1/schedule/shift-series/${seriesId}/future`,
        request,
    )
}
