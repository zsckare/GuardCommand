import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { notificationsApi } from '../api/notificationsApi'

export const notificationKeys = {
    all: ['notifications'] as const,
    list: (page: number, pageSize: number, unreadOnly: boolean) =>
        [...notificationKeys.all, 'list', page, pageSize, unreadOnly] as const,
    unreadCount: () => [...notificationKeys.all, 'unread-count'] as const,
}

export function useNotifications(page = 1, pageSize = 25, unreadOnly = false) {
    return useQuery({
        queryKey: notificationKeys.list(page, pageSize, unreadOnly),
        queryFn: () => notificationsApi.list(page, pageSize, unreadOnly),
    })
}

export function useNotificationUnreadCount() {
    return useQuery({
        queryKey: notificationKeys.unreadCount(),
        queryFn: notificationsApi.unreadCount,
    })
}

export function useMarkNotificationRead() {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: (id: string) => notificationsApi.markRead(id),
        onSuccess: async () => {
            await queryClient.invalidateQueries({ queryKey: notificationKeys.all })
        },
    })
}

export function useMarkAllNotificationsRead() {
    const queryClient = useQueryClient()
    return useMutation({
        mutationFn: notificationsApi.markAllRead,
        onSuccess: async () => {
            await queryClient.invalidateQueries({ queryKey: notificationKeys.all })
        },
    })
}
