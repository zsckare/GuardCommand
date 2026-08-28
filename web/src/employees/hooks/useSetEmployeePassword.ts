import { useMutation, useQueryClient } from '@tanstack/react-query'
import { employeeLoginAccessApi } from '../api/employeeLoginAccessApi'
import { employeeLoginAccessKeys } from './useEmployeeLoginAccess'

type Variables = { employeeId: string; password: string }

export function useSetEmployeePassword() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: ({ employeeId, password }: Variables) =>
            employeeLoginAccessApi.setPassword(employeeId, password),
        onSuccess: (access) => {
            queryClient.setQueryData(
                employeeLoginAccessKeys.detail(access.employeeId),
                access,
            )
        },
    })
}
