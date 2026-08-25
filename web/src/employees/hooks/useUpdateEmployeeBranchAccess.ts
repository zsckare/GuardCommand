import {
    useMutation,
    useQueryClient,
} from '@tanstack/react-query'

import { employeesApi } from '../api/employeesApi'

import type {
    UpdateEmployeeBranchAccessRequest,
} from '../types'

import {
    employeeBranchAccessKeys,
} from './useEmployeeBranchAccess'

type Variables = {
    employeeId: string
    request: UpdateEmployeeBranchAccessRequest
}

export function useUpdateEmployeeBranchAccess() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            employeeId,
            request,
        }: Variables) =>
            employeesApi.updateBranchAccess(
                employeeId,
                request,
            ),

        onSuccess: (
            branchAccess,
            variables,
        ) => {
            queryClient.setQueryData(
                employeeBranchAccessKeys.detail(
                    variables.employeeId,
                ),
                branchAccess,
            )
        },
    })
}