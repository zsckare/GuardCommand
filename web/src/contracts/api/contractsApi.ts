import { apiClient } from '../../api/apiClient'

import type {
    Contract,
    ContractVersion,
    CreateContractRequest,
    CreateContractRevisionRequest,
    UpdateContractVersionRequest,
} from '../types'

export async function getClientContract(
    clientId: string,
): Promise<Contract> {
    return apiClient.get<Contract>(
        `/api/v1/clients/${clientId}/contract`,
    )
}

export async function getContractVersions(
    contractId: string,
): Promise<ContractVersion[]> {
    return apiClient.get<ContractVersion[]>(
        `/api/v1/contracts/${contractId}/versions`,
    )
}

export async function getContractVersion(
    versionId: string,
): Promise<ContractVersion> {
    return apiClient.get<ContractVersion>(
        `/api/v1/contract-versions/${versionId}`,
    )
}

export async function createContract(
    request: CreateContractRequest,
): Promise<Contract> {
    return apiClient.post<Contract>(
        '/api/v1/contracts',
        request,
    )
}

export async function createContractRevision(
    contractId: string,
    request: CreateContractRevisionRequest = {},
): Promise<ContractVersion> {
    return apiClient.post<ContractVersion>(
        `/api/v1/contracts/${contractId}/versions`,
        request,
    )
}

export async function updateContractVersion(
    versionId: string,
    request: UpdateContractVersionRequest,
): Promise<ContractVersion> {
    return apiClient.patch<ContractVersion>(
        `/api/v1/contract-versions/${versionId}`,
        request,
    )
}

export async function activateContractVersion(
    versionId: string,
): Promise<ContractVersion> {
    return apiClient.post<ContractVersion>(
        `/api/v1/contract-versions/${versionId}/activate`,
        {},
    )
}