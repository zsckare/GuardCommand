export type NotificationItem = {
    id: string
    type: string
    title: string
    message: string
    entityType: string | null
    entityId: string | null
    actionPath: string | null
    metadata: Record<string, string>
    isRead: boolean
    readAt: string | null
    createdAt: string
}

export type NotificationPage = {
    items: NotificationItem[]
    page: number
    pageSize: number
    total: number
    unreadCount: number
}

export type NotificationUnreadCount = {
    unreadCount: number
}

export type NotificationRealtimeEvent = {
    type: 'CONNECTED' | 'NOTIFICATION_CREATED' | 'NOTIFICATION_READ' | 'NOTIFICATIONS_READ_ALL'
    notification: NotificationItem | null
    unreadCount: number | null
}
