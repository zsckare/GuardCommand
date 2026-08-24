import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import { employeesApi } from '../api/employeesApi'

type Variables = {
    employeeId: string
    roleIds: string[]
}

export function useUpdateEmployeeRoles() {
    const queryClient = useQueryClient()

    return useMutation({
        mutationFn: ({
            employeeId,
            roleIds,
        }: Variables) =>
            employeesApi.updateRoles(
                employeeId,
                { roleIds },
            ),

        onSuccess: async (_, variables) => {
            await queryClient.invalidateQueries({
                queryKey: [
                    'employees',
                    variables.employeeId,
                    'roles',
                ],
            })
        },
    })
}