import { apiClient } from '../../api/apiClient'
import type {
    AccountsReceivable,
    CreateCreditMemoRequest,
    CreateInvoicePaymentRequest,
    CreditMemo,
    InvoicePayment,
    InvoicePaymentSummary,
    InvoiceRunDetail,
    UpdateCreditMemoRequest,
} from '../types'

export const getAccountsReceivable = () =>
    apiClient.get<AccountsReceivable>(
        '/api/v1/billing/accounts-receivable',
    )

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
