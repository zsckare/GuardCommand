import { apiClient } from '../../api/apiClient'

import type {
    CreateManualInvoiceLineRequest,
    BillingReadiness,
    GenerateInvoicesRequest,
    GenerateInvoicesResponse,
    InvoiceDetail,
    InvoiceListItem,
    InvoiceRunListItem,
    UpdateInvoiceLineRequest,
    UpdateInvoiceRequest,
} from '../types'

export type InvoiceListFilters = {
    status?: string
    clientId?: string
    periodFrom?: string
    periodTo?: string
}

export function getInvoices(
    filters: InvoiceListFilters = {},
): Promise<InvoiceListItem[]> {
    const params = new URLSearchParams()

    if (filters.status) {
        params.set('status', filters.status)
    }

    if (filters.clientId) {
        params.set('clientId', filters.clientId)
    }

    if (filters.periodFrom) {
        params.set('periodFrom', filters.periodFrom)
    }

    if (filters.periodTo) {
        params.set('periodTo', filters.periodTo)
    }

    const suffix =
        params.size > 0
            ? `?${params.toString()}`
            : ''

    return apiClient.get<InvoiceListItem[]>(
        `/api/v1/billing/invoices${suffix}`,
    )
}

export function getInvoice(
    invoiceId: string,
): Promise<InvoiceDetail> {
    return apiClient.get<InvoiceDetail>(
        `/api/v1/billing/invoices/${invoiceId}`,
    )
}

export function getInvoiceRuns():
    Promise<InvoiceRunListItem[]> {
    return apiClient.get<InvoiceRunListItem[]>(
        '/api/v1/billing/invoice-runs',
    )
}

export function getBillingReadiness(
    request: GenerateInvoicesRequest,
): Promise<BillingReadiness> {
    return apiClient.post<BillingReadiness>(
        '/api/v1/billing/invoices/readiness',
        request,
    )
}

export function generateInvoices(
    request: GenerateInvoicesRequest,
): Promise<GenerateInvoicesResponse> {
    return apiClient.post<GenerateInvoicesResponse>(
        '/api/v1/billing/invoices/generate',
        request,
    )
}

export function updateInvoice(
    invoiceId: string,
    request: UpdateInvoiceRequest,
): Promise<InvoiceDetail> {
    return apiClient.patch<InvoiceDetail>(
        `/api/v1/billing/invoices/${invoiceId}`,
        request,
    )
}


export function restoreInvoiceAdditionalItem(
    invoiceId: string,
    invoiceLocationId: string,
    sourceId: string,
): Promise<InvoiceDetail> {
    return apiClient.post<InvoiceDetail>(
        `/api/v1/billing/invoices/${invoiceId}/locations/${invoiceLocationId}/additional-items/${sourceId}/restore`,
    )
}

export function createManualInvoiceLine(
    invoiceId: string,
    invoiceLocationId: string,
    request: CreateManualInvoiceLineRequest,
): Promise<InvoiceDetail> {
    return apiClient.post<InvoiceDetail>(
        `/api/v1/billing/invoices/${invoiceId}/locations/${invoiceLocationId}/manual-lines`,
        request,
    )
}

export function updateInvoiceLine(
    invoiceId: string,
    lineId: string,
    request: UpdateInvoiceLineRequest,
): Promise<InvoiceDetail> {
    return apiClient.patch<InvoiceDetail>(
        `/api/v1/billing/invoices/${invoiceId}/lines/${lineId}`,
        request,
    )
}

export function deleteInvoiceLine(
    invoiceId: string,
    lineId: string,
): Promise<InvoiceDetail> {
    return apiClient.delete<InvoiceDetail>(
        `/api/v1/billing/invoices/${invoiceId}/lines/${lineId}`,
    )
}

export function deleteInvoice(
    invoiceId: string,
): Promise<{ deleted: boolean }> {
    return apiClient.delete<{ deleted: boolean }>(
        `/api/v1/billing/invoices/${invoiceId}`,
    )
}

export function finalizeInvoice(
    invoiceId: string,
): Promise<InvoiceDetail> {
    return apiClient.post<InvoiceDetail>(
        `/api/v1/billing/invoices/${invoiceId}/finalize`,
    )
}

export function voidInvoice(
    invoiceId: string,
): Promise<InvoiceDetail> {
    return apiClient.post<InvoiceDetail>(
        `/api/v1/billing/invoices/${invoiceId}/void`,
    )
}

export function getInvoicePdf(
    invoiceId: string,
): Promise<Blob> {
    return apiClient.getBlob(
        `/api/v1/billing/invoices/${invoiceId}/pdf`,
    )
}

export function getInvoiceLogo(
    invoiceId: string,
): Promise<Blob> {
    return apiClient.getBlob(
        `/api/v1/billing/invoices/${invoiceId}/logo`,
    )
}