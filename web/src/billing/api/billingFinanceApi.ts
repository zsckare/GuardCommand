import { apiClient } from '../../api/apiClient'
import type {
    AccountsReceivable,
    ArCollectionActivity,
    CreateArCollectionActivityRequest,
    AccountsReceivableFilters,
    CreateCreditMemoRequest,
    CreateInvoicePaymentRequest,
    CreditMemo,
    InvoicePayment,
    InvoicePaymentSummary,
    InvoiceRunDetail,
    UpdateCreditMemoRequest,
} from '../types'

export const getAccountsReceivable = (
    filters: AccountsReceivableFilters = {},
) => {
    const params = new URLSearchParams()

    if (filters.search?.trim()) params.set('search', filters.search.trim())
    if (filters.periodFrom) params.set('periodFrom', filters.periodFrom)
    if (filters.periodTo) params.set('periodTo', filters.periodTo)
    if (filters.agingBucket) params.set('agingBucket', filters.agingBucket)
    if (filters.clientId) params.set('clientId', filters.clientId)

    const query = params.toString()

    return apiClient.get<AccountsReceivable>(
        `/api/v1/billing/accounts-receivable${query ? `?${query}` : ''}`,
    )
}

export const getInvoiceRun = (runId: string) =>
    apiClient.get<InvoiceRunDetail>(
        `/api/v1/billing/invoice-runs/${runId}`,
    )

export const getInvoicePayments = (invoiceId: string) =>
    apiClient.get<InvoicePayment[]>(
        `/api/v1/billing/invoices/${invoiceId}/payments`,
    )

export const getInvoicePaymentSummary = (invoiceId: string) =>
    apiClient.get<InvoicePaymentSummary>(
        `/api/v1/billing/invoices/${invoiceId}/payment-summary`,
    )

export const createInvoicePayment = (
    invoiceId: string,
    request: CreateInvoicePaymentRequest,
) =>
    apiClient.post<InvoicePayment>(
        `/api/v1/billing/invoices/${invoiceId}/payments`,
        request,
    )

export const deleteInvoicePayment = (paymentId: string) =>
    apiClient.delete<{ deleted: boolean }>(
        `/api/v1/billing/payments/${paymentId}`,
    )

export const getCreditMemos = (invoiceId: string) =>
    apiClient.get<CreditMemo[]>(
        `/api/v1/billing/invoices/${invoiceId}/credit-memos`,
    )

export const createCreditMemo = (
    invoiceId: string,
    request: CreateCreditMemoRequest,
) =>
    apiClient.post<CreditMemo>(
        `/api/v1/billing/invoices/${invoiceId}/credit-memos`,
        request,
    )

export const updateCreditMemo = (
    creditMemoId: string,
    request: UpdateCreditMemoRequest,
) =>
    apiClient.patch<CreditMemo>(
        `/api/v1/billing/credit-memos/${creditMemoId}`,
        request,
    )

export const finalizeCreditMemo = (creditMemoId: string) =>
    apiClient.post<CreditMemo>(
        `/api/v1/billing/credit-memos/${creditMemoId}/finalize`,
    )

export const voidCreditMemo = (creditMemoId: string) =>
    apiClient.post<CreditMemo>(
        `/api/v1/billing/credit-memos/${creditMemoId}/void`,
    )

export const deleteCreditMemo = (creditMemoId: string) =>
    apiClient.delete<{ deleted: boolean }>(
        `/api/v1/billing/credit-memos/${creditMemoId}`,
    )


export const downloadPaymentReceipt = (paymentId: string) =>
    apiClient.getBlob(
        `/api/v1/billing/payments/${paymentId}/receipt.pdf`,
    )

export const downloadCreditMemoPdf = (creditMemoId: string) =>
    apiClient.getBlob(
        `/api/v1/billing/credit-memos/${creditMemoId}/pdf`,
    )


export const getArCollectionActivities = (invoiceId: string) =>
    apiClient.get<ArCollectionActivity[]>(
        `/api/v1/billing/invoices/${invoiceId}/collection-activities`,
    )

export const createArCollectionActivity = (
    invoiceId: string,
    request: CreateArCollectionActivityRequest,
) =>
    apiClient.post<ArCollectionActivity>(
        `/api/v1/billing/invoices/${invoiceId}/collection-activities`,
        request,
    )
