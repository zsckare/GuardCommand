import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    addPostOrderVersion,
    createPostOrder,
    getClientPostOrders,
} from '../api/postOrdersApi'

import type {
    AddPostOrderVersionInput,
    CreatePostOrderInput,
} from '../types'

export const postOrderKeys = {
    all:
        [
            'post-orders',
        ] as const,

    client:
        (
            clientId: string,
        ) =>
            [
                ...postOrderKeys.all,
                'client',
                clientId,
            ] as const,
}

export function useClientPostOrders(
    clientId: string,
) {
    return useQuery({
        queryKey:
            postOrderKeys.client(
                clientId,
            ),
        queryFn:
            () =>
                getClientPostOrders(
                    clientId,
                ),
        enabled:
            Boolean(clientId),
    })
}

export function useCreatePostOrder() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn:
            (
                input:
                    CreatePostOrderInput,
            ) =>
                createPostOrder(
                    input,
                ),

        onSuccess:
            async (
                postOrder,
            ) => {
                await queryClient
                    .invalidateQueries({
                        queryKey:
                            postOrderKeys.client(
                                postOrder.clientId,
                            ),
                    })
            },
    })
}

export function useAddPostOrderVersion(
    clientId: string,
) {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn:
            (
                input:
                    AddPostOrderVersionInput,
            ) =>
                addPostOrderVersion(
                    input,
                ),

        onSuccess:
            async () => {
                await queryClient
                    .invalidateQueries({
                        queryKey:
                            postOrderKeys.client(
                                clientId,
                            ),
                    })
            },
    })
}
