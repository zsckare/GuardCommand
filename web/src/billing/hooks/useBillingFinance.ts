import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    createArCollectionActivity,
    createCreditMemo,
    createInvoicePayment,
    deleteCreditMemo,
    deleteInvoicePayment,
    finalizeCreditMemo,
    getAccountsReceivable,
    getArCollectionActivities,
    getCreditMemos,
    getInvoicePaymentSummary,
    getInvoicePayments,
    getInvoiceRun,
    updateCreditMemo,
    voidCreditMemo,
} from '../api/billingFinanceApi'
import type {
    CreateArCollectionActivityRequest,
    CreateCreditMemoRequest,
    CreateInvoicePaymentRequest,
    AccountsReceivableFilters,
    UpdateCreditMemoRequest,
} from '../types'
import { invoiceKeys } from './useInvoices'

export const financeKeys = {
    all: ['billing', 'finance'] as const,
    ar: (filters: AccountsReceivableFilters = {}) => [...financeKeys.all, 'accounts-receivable', filters] as const,
    run: (runId: string) => [...financeKeys.all, 'run', runId] as const,
    payments: (invoiceId: string) => [...financeKeys.all, 'payments', invoiceId] as const,
    summary: (invoiceId: string) => [...financeKeys.all, 'summary', invoiceId] as const,
    credits: (invoiceId: string) => [...financeKeys.all, 'credits', invoiceId] as const,
    collections: (invoiceId: string) => [...financeKeys.all, 'collections', invoiceId] as const,
}

export const useAccountsReceivable = (
    filters: AccountsReceivableFilters = {},
) =>
    useQuery({
        queryKey: financeKeys.ar(filters),
        queryFn: () => getAccountsReceivable(filters),
    })

export const useInvoiceRun = (runId: string) =>
    useQuery({
        queryKey: financeKeys.run(runId),
        queryFn: () => getInvoiceRun(runId),
        enabled: Boolean(runId),
    })

export const useInvoicePayments = (invoiceId: string, enabled = true) =>
    useQuery({
        queryKey: financeKeys.payments(invoiceId),
        queryFn: () => getInvoicePayments(invoiceId),
        enabled: Boolean(invoiceId) && enabled,
    })

export const useInvoicePaymentSummary = (invoiceId: string, enabled = true) =>
    useQuery({
        queryKey: financeKeys.summary(invoiceId),
        queryFn: () => getInvoicePaymentSummary(invoiceId),
        enabled: Boolean(invoiceId) && enabled,
    })

export const useArCollectionActivities = (invoiceId: string, enabled = true) =>
    useQuery({
        queryKey: financeKeys.collections(invoiceId),
        queryFn: () => getArCollectionActivities(invoiceId),
        enabled: Boolean(invoiceId) && enabled,
    })

export function useCreateArCollectionActivity(invoiceId: string) {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: (request: CreateArCollectionActivityRequest) =>
            createArCollectionActivity(invoiceId, request),
        onSuccess: async () => {
            await queryClient.invalidateQueries({ queryKey: financeKeys.collections(invoiceId) })
        },
    })
}

export const useCreditMemos = (invoiceId: string, enabled = true) =>
    useQuery({
        queryKey: financeKeys.credits(invoiceId),
        queryFn: () => getCreditMemos(invoiceId),
        enabled: Boolean(invoiceId) && enabled,
    })

function useRefreshInvoiceFinance(invoiceId: string) {
    const queryClient = useQueryClient()
    return async () => {
        await Promise.all([
            queryClient.invalidateQueries({ queryKey: financeKeys.payments(invoiceId) }),
            queryClient.invalidateQueries({ queryKey: financeKeys.summary(invoiceId) }),
            queryClient.invalidateQueries({ queryKey: financeKeys.credits(invoiceId) }),
            queryClient.invalidateQueries({ queryKey: [...financeKeys.all, 'accounts-receivable'] }),
            queryClient.invalidateQueries({ queryKey: invoiceKeys.lists() }),
        ])
    }
}

export function useCreateInvoicePayment(invoiceId: string) {
    const refresh = useRefreshInvoiceFinance(invoiceId)
    return useMutation({
        mutationFn: (request: CreateInvoicePaymentRequest) =>
            createInvoicePayment(invoiceId, request),
        onSuccess: refresh,
    })
}

export function useDeleteInvoicePayment(invoiceId: string) {
    const refresh = useRefreshInvoiceFinance(invoiceId)
    return useMutation({
        mutationFn: deleteInvoicePayment,
        onSuccess: refresh,
    })
}

export function useCreateCreditMemo(invoiceId: string) {
    const refresh = useRefreshInvoiceFinance(invoiceId)
    return useMutation({
        mutationFn: (request: CreateCreditMemoRequest) =>
            createCreditMemo(invoiceId, request),
        onSuccess: refresh,
    })
}

export function useUpdateCreditMemo(invoiceId: string) {
    const refresh = useRefreshInvoiceFinance(invoiceId)
    return useMutation({
        mutationFn: ({
            creditMemoId,
            request,
        }: {
            creditMemoId: string
            request: UpdateCreditMemoRequest
        }) => updateCreditMemo(creditMemoId, request),
        onSuccess: refresh,
    })
}

export function useFinalizeCreditMemo(invoiceId: string) {
    const refresh = useRefreshInvoiceFinance(invoiceId)
    return useMutation({
        mutationFn: finalizeCreditMemo,
        onSuccess: refresh,
    })
}

export function useVoidCreditMemo(invoiceId: string) {
    const refresh = useRefreshInvoiceFinance(invoiceId)
    return useMutation({
        mutationFn: voidCreditMemo,
        onSuccess: refresh,
    })
}

export function useDeleteCreditMemo(invoiceId: string) {
    const refresh = useRefreshInvoiceFinance(invoiceId)
    return useMutation({
        mutationFn: deleteCreditMemo,
        onSuccess: refresh,
    })
}
