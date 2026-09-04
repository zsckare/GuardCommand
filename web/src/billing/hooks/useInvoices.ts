import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    deleteInvoiceLine,
    finalizeInvoice,
    generateInvoices,
    getInvoice,
    getInvoiceRuns,
    getInvoices,
    updateInvoice,
    voidInvoice,
    type InvoiceListFilters,
} from '../api/invoicesApi'

import type {
    GenerateInvoicesRequest,
    UpdateInvoiceRequest,
} from '../types'

export const invoiceKeys = {
    all: ['billing-invoices'] as const,

    lists: () =>
        [...invoiceKeys.all, 'list'] as const,

    list: (
        filters: InvoiceListFilters,
    ) =>
        [
            ...invoiceKeys.lists(),
            filters,
        ] as const,

    detail: (
        invoiceId: string,
    ) =>
        [
            ...invoiceKeys.all,
            'detail',
            invoiceId,
        ] as const,

    runs: () =>
        [
            ...invoiceKeys.all,
            'runs',
        ] as const,
}

export function useInvoices(
    filters: InvoiceListFilters,
) {
    return useQuery({
        queryKey:
            invoiceKeys.list(filters),

        queryFn:
            () =>
                getInvoices(filters),
    })
}

export function useInvoice(
    invoiceId: string,
) {
    return useQuery({
        queryKey:
            invoiceKeys.detail(
                invoiceId,
            ),

        queryFn:
            () =>
                getInvoice(
                    invoiceId,
                ),

        enabled:
            Boolean(invoiceId),
    })
}

export function useInvoiceRuns() {
    return useQuery({
        queryKey:
            invoiceKeys.runs(),

        queryFn:
            getInvoiceRuns,
    })
}

export function useGenerateInvoices() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            request:
                GenerateInvoicesRequest,
        ) =>
            generateInvoices(
                request,
            ),

        onSuccess: async () => {
            await Promise.all([
                queryClient
                    .invalidateQueries({
                        queryKey:
                            invoiceKeys.lists(),
                    }),

                queryClient
                    .invalidateQueries({
                        queryKey:
                            invoiceKeys.runs(),
                    }),
            ])
        },
    })
}

export function useUpdateInvoice(
    invoiceId: string,
) {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            request:
                UpdateInvoiceRequest,
        ) =>
            updateInvoice(
                invoiceId,
                request,
            ),

        onSuccess: (
            invoice,
        ) => {
            queryClient.setQueryData(
                invoiceKeys.detail(
                    invoiceId,
                ),
                invoice,
            )

            queryClient.invalidateQueries({
                queryKey:
                    invoiceKeys.lists(),
            })
        },
    })
}

export function useDeleteInvoiceLine(
    invoiceId: string,
) {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            lineId: string,
        ) =>
            deleteInvoiceLine(
                invoiceId,
                lineId,
            ),

        onSuccess: (
            invoice,
        ) => {
            queryClient.setQueryData(
                invoiceKeys.detail(
                    invoiceId,
                ),
                invoice,
            )

            queryClient.invalidateQueries({
                queryKey:
                    invoiceKeys.lists(),
            })
        },
    })
}

export function useFinalizeInvoice(
    invoiceId: string,
) {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn:
            () =>
                finalizeInvoice(
                    invoiceId,
                ),

        onSuccess: (
            invoice,
        ) => {
            queryClient.setQueryData(
                invoiceKeys.detail(
                    invoiceId,
                ),
                invoice,
            )

            queryClient.invalidateQueries({
                queryKey:
                    invoiceKeys.lists(),
            })
        },
    })
}

export function useVoidInvoice(
    invoiceId: string,
) {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn:
            () =>
                voidInvoice(
                    invoiceId,
                ),

        onSuccess: (
            invoice,
        ) => {
            queryClient.setQueryData(
                invoiceKeys.detail(
                    invoiceId,
                ),
                invoice,
            )

            queryClient.invalidateQueries({
                queryKey:
                    invoiceKeys.lists(),
            })
        },
    })
}
