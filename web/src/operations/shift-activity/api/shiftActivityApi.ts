import { apiClient } from '../../../api/apiClient'
import type {
    ShiftActivityDetail,
    ShiftActivityFilters,
    ShiftActivityPage,
} from '../types'

/** Loads the administrative Shift Activity projection from the backend. */
export async function getShiftActivity(
    filters: ShiftActivityFilters,
): Promise<ShiftActivityPage> {
    const params = new URLSearchParams({
        from: filters.from,
        to: filters.to,
        page: String(filters.page),
        pageSize: String(filters.pageSize),
    })

    if (filters.branchId) params.set('branchId', filters.branchId)
    if (filters.clientId) params.set('clientId', filters.clientId)
    if (filters.locationId) params.set('locationId', filters.locationId)
    if (filters.siteId) params.set('siteId', filters.siteId)
    if (filters.employeeId) params.set('employeeId', filters.employeeId)
    if (filters.status) params.set('status', filters.status)

    return apiClient.get<ShiftActivityPage>(
        `/api/v1/operations/shift-activity?${params.toString()}`,
    )
}


/** Loads the administrative detail projection for one Shift. */
export async function getShiftActivityDetail(
    shiftId: string,
): Promise<ShiftActivityDetail> {
    return apiClient.get<ShiftActivityDetail>(
        `/api/v1/operations/shift-activity/${encodeURIComponent(shiftId)}`,
    )
}
