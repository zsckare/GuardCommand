import { apiClient } from '@/api/apiClient'
import type { CommandCenterResponse } from '../types'

function localDateValue(date: Date) {
    const year = date.getFullYear()
    const month = String(date.getMonth() + 1).padStart(2, '0')
    const day = String(date.getDate()).padStart(2, '0')
    return `${year}-${month}-${day}`
}

export function getCommandCenter() {
    const params = new URLSearchParams({
        date: localDateValue(new Date()),
    })

    return apiClient.get<CommandCenterResponse>(
        `/api/v1/operations/command-center?${params.toString()}`,
    )
}
