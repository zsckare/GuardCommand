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