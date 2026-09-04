import { apiClient } from '../../api/apiClient'

import type {
    GenerateInvoicesRequest,
    GenerateInvoicesResponse,
    InvoiceDetail,
    InvoiceListItem,
    InvoiceRunListItem,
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

export function deleteInvoiceLine(
    invoiceId: string,
    lineId: string,
): Promise<InvoiceDetail> {
    return apiClient.delete<InvoiceDetail>(
        `/api/v1/billing/invoices/${invoiceId}/lines/${lineId}`,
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
