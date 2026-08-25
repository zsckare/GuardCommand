import { apiClient } from '../../api/apiClient'

import type {
    Branch,
    CreateBranchRequest,
    UpdateBranchRequest,
} from '../types'

export async function getBranches():
    Promise<Branch[]> {
    return apiClient.get<Branch[]>(
        '/api/v1/branches',
    )
}

export async function getBranch(
    branchId: string,
): Promise<Branch> {
    return apiClient.get<Branch>(
        `/api/v1/branches/${branchId}`,
    )
}

export async function createBranch(
    request: CreateBranchRequest,
): Promise<Branch> {
    return apiClient.post<Branch>(
        '/api/v1/branches',
        request,
    )
}

export async function updateBranch(
    branchId: string,
    request: UpdateBranchRequest,
): Promise<Branch> {
    return apiClient.patch<Branch>(
        `/api/v1/branches/${branchId}`,
        request,
    )
}