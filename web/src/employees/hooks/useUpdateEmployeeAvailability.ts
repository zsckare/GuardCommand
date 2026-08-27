import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import { employeesApi } from '../api/employeesApi'
import type {
    UpdateEmployeeAvailabilityRequest,
} from '../types'
import {
    employeeAvailabilityKeys,
} from './useEmployeeAvailability'

type Variables = {
    employeeId: string
    request: UpdateEmployeeAvailabilityRequest
}

export function useUpdateEmployeeAvailability() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: ({ employeeId, request }: Variables) =>
            employeesApi.updateAvailability(
                employeeId,
                request,
            ),
        onSuccess: (availability, variables) => {
            queryClient.setQueryData(
                employeeAvailabilityKeys.detail(
                    variables.employeeId,
                ),
                availability,
            )
        },
    })
}
