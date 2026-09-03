import { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useMarkNotificationRead, useNotificationUnreadCount, useNotifications } from '../hooks/useNotifications'
import { useNotificationRealtime } from '../hooks/useNotificationRealtime'
import type { NotificationItem } from '../types'

export function NotificationBell() {
    useNotificationRealtime()
    const navigate = useNavigate()
    const wrapperRef = useRef<HTMLDivElement | null>(null)
    const [open, setOpen] = useState(false)
    const { data: count } = useNotificationUnreadCount()
    const { data } = useNotifications(1, 6, false)
    const markRead = useMarkNotificationRead()

    useEffect(() => {
        const close = (event: MouseEvent) => {
            if (wrapperRef.current && !wrapperRef.current.contains(event.target as Node)) setOpen(false)
        }
        document.addEventListener('mousedown', close)
        return () => document.removeEventListener('mousedown', close)
    }, [])

    async function openNotification(item: NotificationItem) {
        if (!item.isRead) await markRead.mutateAsync(item.id)
        setOpen(false)
        if (item.actionPath) navigate(item.actionPath)
    }

    return (
        <div ref={wrapperRef} className="relative">
            <button
                type="button"
                aria-label="Notifications"
                onClick={() => setOpen((value) => !value)}
                className="relative flex size-10 items-center justify-center rounded-lg border border-gray-200 bg-white text-gray-600 shadow-xs hover:bg-gray-50"
            >
                <svg viewBox="0 0 24 24" fill="none" className="size-5" stroke="currentColor" strokeWidth="1.8">
                    <path d="M18 8a6 6 0 1 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9" />
                    <path d="M10 21h4" />
                </svg>
                {(count?.unreadCount ?? 0) > 0 && (
                    <span className="absolute -right-1 -top-1 min-w-5 rounded-full bg-gray-900 px-1 text-center text-[10px] font-semibold leading-5 text-white">
                        {Math.min(count?.unreadCount ?? 0, 99)}
                    </span>
                )}
            </button>

            {open && (
                <div className="absolute right-0 z-50 mt-2 w-[380px] overflow-hidden rounded-xl border border-gray-200 bg-white shadow-lg">
                    <div className="flex items-center justify-between border-b border-gray-100 px-4 py-3">
                        <div>
                            <div className="text-sm font-semibold text-gray-900">Notifications</div>
                            <div className="text-xs text-gray-500">{count?.unreadCount ?? 0} unread</div>
                        </div>
                        <button onClick={() => { setOpen(false); navigate('/notifications') }} className="text-xs font-medium text-gray-700 hover:text-gray-900">View all</button>
                    </div>
                    <div className="max-h-[430px] overflow-y-auto">
                        {(data?.items ?? []).length === 0 ? (
                            <div className="px-5 py-10 text-center text-sm text-gray-500">No notifications yet.</div>
                        ) : (data?.items ?? []).map((item) => (
                            <button key={item.id} onClick={() => void openNotification(item)} className={`block w-full border-b border-gray-100 px-4 py-3 text-left hover:bg-gray-50 ${item.isRead ? 'bg-white' : 'bg-gray-50'}`}>
                                <div className="flex gap-3">
                                    <span className={`mt-1.5 size-2 shrink-0 rounded-full ${item.isRead ? 'bg-gray-200' : 'bg-gray-900'}`} />
                                    <span className="min-w-0">
                                        <span className="block text-sm font-medium text-gray-900">{item.title}</span>
                                        <span className="mt-0.5 block text-xs leading-5 text-gray-600">{item.message}</span>
                                        <span className="mt-1 block text-[11px] text-gray-400">{formatNotificationDate(item.createdAt)}</span>
                                    </span>
                                </div>
                            </button>
                        ))}
                    </div>
                </div>
            )}
        </div>
    )
}

function formatNotificationDate(value: string) {
    return new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(value))
}
