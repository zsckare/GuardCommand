import { useMutation, useQueryClient } from '@tanstack/react-query'
import { employeeLoginAccessApi } from '../api/employeeLoginAccessApi'
import { employeeLoginAccessKeys } from './useEmployeeLoginAccess'

type Variables = { employeeId: string; enabled: boolean }

export function useUpdateEmployeeLoginAccess() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: ({ employeeId, enabled }: Variables) =>
            employeeLoginAccessApi.updateAccess(employeeId, enabled),
        onSuccess: (access) => {
            queryClient.setQueryData(
                employeeLoginAccessKeys.detail(access.employeeId),
                access,
            )
        },
    })
}
