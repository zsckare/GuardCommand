import { useState } from 'react'
import { useNavigate } from 'react-router-dom'

import {
    useMarkAllNotificationsRead,
    useMarkNotificationRead,
    useNotifications,
} from '../hooks/useNotifications'

import type {
    NotificationItem,
} from '../types'

export function NotificationsPage() {
    const navigate = useNavigate()

    const [unreadOnly, setUnreadOnly] =
        useState(false)

    const {
        data,
        isLoading,
    } = useNotifications(
        1,
        100,
        unreadOnly,
    )

    const markRead =
        useMarkNotificationRead()

    const markAll =
        useMarkAllNotificationsRead()

    /**
     * Marks the notification as read before navigating
     * to its associated GuardCommand entity.
     *
     * Marca la notificación como leída antes de navegar
     * hacia la entidad relacionada dentro de GuardCommand.
     */
    async function open(
        item: NotificationItem,
    ) {
        if (!item.isRead) {
            await markRead.mutateAsync(
                item.id,
            )
        }

        if (item.actionPath) {
            navigate(
                item.actionPath,
            )
        }
    }

    return (
        <div className="space-y-6">

            <div className="flex flex-wrap items-end justify-between gap-4">

                <div>
                    <h1 className="text-2xl font-semibold text-gray-900">
                        Notifications
                    </h1>

                    <p className="mt-1 text-sm text-gray-600">
                        Your GuardCommand activity and assignment updates.
                    </p>
                </div>

                <div className="flex items-center gap-2">

                    <label className="flex items-center gap-2 text-sm text-gray-600">
                        <input
                            type="checkbox"
                            checked={unreadOnly}
                            onChange={(event) =>
                                setUnreadOnly(
                                    event.target.checked,
                                )
                            }
                        />

                        Unread only
                    </label>

                    <button
                        type="button"
                        onClick={() =>
                            markAll.mutate()
                        }
                        disabled={
                            (data?.unreadCount ?? 0) === 0 ||
                            markAll.isPending
                        }
                        className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-medium text-gray-700 disabled:opacity-50"
                    >
                        Mark all read
                    </button>

                </div>
            </div>

            <div className="overflow-hidden rounded-xl border border-gray-200 bg-white">

                {isLoading ? (
                    <div className="p-6 text-sm text-gray-500">
                        Loading notifications...
                    </div>
                ) : (data?.items ?? []).length === 0 ? (
                    <div className="p-10 text-center text-sm text-gray-500">
                        No notifications found.
                    </div>
                ) : (
                    (data?.items ?? []).map(
                        (item) => (
                            <button
                                key={item.id}
                                type="button"
                                onClick={() =>
                                    void open(item)
                                }
                                className={`flex w-full gap-4 border-b border-gray-100 px-5 py-4 text-left last:border-b-0 hover:bg-gray-50 ${item.isRead
                                        ? ''
                                        : 'bg-gray-50'
                                    }`}
                            >

                                <span
                                    className={`mt-2 size-2.5 shrink-0 rounded-full ${item.isRead
                                            ? 'bg-gray-200'
                                            : 'bg-gray-900'
                                        }`}
                                />

                                <span className="min-w-0 flex-1">

                                    <span className="flex flex-wrap items-center justify-between gap-2">

                                        <span className="text-sm font-semibold text-gray-900">
                                            {item.title}
                                        </span>

                                        <span className="text-xs text-gray-400">
                                            {new Intl.DateTimeFormat(
                                                undefined,
                                                {
                                                    dateStyle: 'medium',
                                                    timeStyle: 'short',
                                                },
                                            ).format(
                                                new Date(
                                                    item.createdAt,
                                                ),
                                            )}
                                        </span>

                                    </span>

                                    <span className="mt-1 block text-sm text-gray-600">
                                        {item.message}
                                    </span>

                                    <span className="mt-2 block text-xs font-medium text-gray-400">
                                        {item.type.replaceAll(
                                            '_',
                                            ' ',
                                        )}
                                    </span>

                                </span>

                            </button>
                        ),
                    )
                )}

            </div>

        </div>
    )
}