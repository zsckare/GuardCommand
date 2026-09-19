import { apiClient } from '../../../api/apiClient'

import type {
    BillingTimeCorrectionResponse,
    CorrectBillingTimeRequest,
    CorrectPayrollTimeRequest,
    GetTimekeepingRequest,
    PayrollTimeCorrectionResponse,
    TimekeepingResponse,
} from '../types'

export function getTimekeeping(
    request: GetTimekeepingRequest,
): Promise<TimekeepingResponse> {
    const params =
        new URLSearchParams({
            from: request.from,
            to: request.to,
        })

    if (request.branchId) {
        params.set(
            'branchId',
            request.branchId,
        )
    }

    return apiClient.get<TimekeepingResponse>(
        `/api/v1/payroll/timekeeping?${params.toString()}`,
    )
}

export function correctPayrollTime(
    shiftId: string,
    request: CorrectPayrollTimeRequest,
): Promise<PayrollTimeCorrectionResponse> {
    return apiClient.put<PayrollTimeCorrectionResponse>(
        `/api/v1/payroll/timekeeping/shifts/${shiftId}/payroll-time`,
        request,
    )
}

export function correctBillingTime(
    shiftId: string,
    request: CorrectBillingTimeRequest,
): Promise<BillingTimeCorrectionResponse> {
    return apiClient.put<BillingTimeCorrectionResponse>(
        `/api/v1/payroll/timekeeping/shifts/${shiftId}/billing-time`,
        request,
    )
}

import type {
    TimekeepingDashboardResponse,
    TimekeepingPeriodLockRequest,
    TimekeepingPeriodLockResponse,
    TimekeepingReopenRequest,
    TimekeepingReviewRequest,
    TimekeepingShiftReviewResponse,
} from '../types'

export function getTimekeepingDashboard(request: GetTimekeepingRequest): Promise<TimekeepingDashboardResponse> {
    const params = new URLSearchParams({ from: request.from, to: request.to })
    if (request.branchId) params.set('branchId', request.branchId)
    return apiClient.get<TimekeepingDashboardResponse>(
        `/api/v1/payroll/timekeeping/dashboard?${params.toString()}`,
    )
}

export function approveTimesheet(
    shiftId: string,
    request: TimekeepingReviewRequest = {},
): Promise<TimekeepingShiftReviewResponse> {
    return apiClient.post<TimekeepingShiftReviewResponse>(
        `/api/v1/payroll/timekeeping/shifts/${shiftId}/approve`,
        request,
    )
}

export function reopenTimesheet(
    shiftId: string,
    request: TimekeepingReopenRequest,
): Promise<TimekeepingShiftReviewResponse> {
    return apiClient.post<TimekeepingShiftReviewResponse>(
        `/api/v1/payroll/timekeeping/shifts/${shiftId}/reopen`,
        request,
    )
}

export function lockTimekeepingPeriod(
    request: TimekeepingPeriodLockRequest,
): Promise<TimekeepingPeriodLockResponse> {
    return apiClient.post<TimekeepingPeriodLockResponse>(
        '/api/v1/payroll/timekeeping/locks',
        request,
    )
}
