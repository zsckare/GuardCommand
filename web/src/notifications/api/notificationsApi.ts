import { apiClient } from '../../api/apiClient'
import type { NotificationItem, NotificationPage, NotificationUnreadCount } from '../types'

export const notificationsApi = {
    list(page = 1, pageSize = 25, unreadOnly = false): Promise<NotificationPage> {
        const query = new URLSearchParams({
            page: String(page),
            pageSize: String(pageSize),
            unreadOnly: String(unreadOnly),
        })
        return apiClient.get<NotificationPage>(`/api/v1/me/notifications?${query.toString()}`)
    },

    unreadCount(): Promise<NotificationUnreadCount> {
        return apiClient.get<NotificationUnreadCount>('/api/v1/me/notifications/unread-count')
    },

    markRead(id: string): Promise<NotificationItem> {
        return apiClient.post<NotificationItem>(`/api/v1/me/notifications/${id}/read`)
    },

    markAllRead(): Promise<void> {
        return apiClient.post<void>('/api/v1/me/notifications/read-all')
    },
}
