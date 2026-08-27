import {
    apiClient,
} from '../../api/apiClient'

export type PublishScheduleWeekRequest = {
    branchId: string
    localDateTime: string
}

export type PublishScheduleWeekResponse = {
    branchId: string
    weekStart: string

    rangeStart: string
    rangeEnd: string

    published: boolean

    publishedShifts: number
    alreadyPublished: boolean

    publishedAt:
    string | null

    publishedByEmployeeId:
    string | null
}

export async function publishScheduleWeek(
    request:
        PublishScheduleWeekRequest,
): Promise<PublishScheduleWeekResponse> {

    return apiClient
        .post<PublishScheduleWeekResponse>(
            '/api/v1/schedule/weeks/publish',
            request,
        )
}

export type UnpublishScheduleWeekRequest = {
    branchId: string
    localDateTime: string
}

export type UnpublishScheduleWeekResponse = {
    branchId: string
    weekStart: string

    rangeStart: string
    rangeEnd: string

    published: boolean

    unpublishedShifts: number
    alreadyUnpublished: boolean

    publishedAt:
        string | null

    publishedByEmployeeId:
        string | null
}

export async function unpublishScheduleWeek(
    request:
        UnpublishScheduleWeekRequest,
): Promise<UnpublishScheduleWeekResponse> {

    return apiClient
        .post<UnpublishScheduleWeekResponse>(
            '/api/v1/schedule/weeks/unpublish',
            request,
        )
}

export type ScheduleWeekState = {
    branchId: string
    weekStart: string

    published: boolean

    publishedAt:
        string | null

    publishedByEmployeeId:
        string | null
}

export type GetScheduleWeekStateRequest = {
    branchId: string
    localDateTime: string
}

export async function getScheduleWeekState(
    request:
        GetScheduleWeekStateRequest,
): Promise<ScheduleWeekState> {

    const params =
        new URLSearchParams()

    params.set(
        'branchId',
        request.branchId,
    )

    params.set(
        'localDateTime',
        request.localDateTime,
    )

    return apiClient
        .get<ScheduleWeekState>(
            `/api/v1/schedule/weeks/state?${params.toString()}`,
        )
}