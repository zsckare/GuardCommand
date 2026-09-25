import { useEffect, useRef, useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { authStorage } from '../../auth/authStorage'
import { notificationKeys } from './useNotifications'
import type { NotificationRealtimeEvent } from '../types'

const API_BASE_URL =
    import.meta.env.VITE_API_BASE_URL ||
    window.location.origin
    
const MIN_RECONNECT_DELAY_MS = 1_000
const MAX_RECONNECT_DELAY_MS = 30_000

export function useNotificationRealtime() {
    const queryClient = useQueryClient()
    const reconnectAttempt = useRef(0)
    const [isLive, setIsLive] = useState(false)

    useEffect(() => {
        let socket: WebSocket | null = null
        let timer: ReturnType<typeof setTimeout> | null = null
        let disposed = false

        const invalidate = () => {
            void queryClient.invalidateQueries({ queryKey: notificationKeys.all })
        }

        const scheduleReconnect = () => {
            if (disposed || timer) return
            const delay = Math.min(
                MAX_RECONNECT_DELAY_MS,
                MIN_RECONNECT_DELAY_MS * 2 ** reconnectAttempt.current,
            )
            reconnectAttempt.current += 1
            timer = setTimeout(() => {
                timer = null
                connect()
            }, delay)
        }

        const connect = () => {
            if (disposed) return
            const token = authStorage.getAccessToken()
            if (!token) {
                setIsLive(false)
                scheduleReconnect()
                return
            }
            const next = new WebSocket(buildRealtimeUrl())
            socket = next
            next.onopen = () => {
                if (disposed || socket !== next) return
                next.send(JSON.stringify({ type: 'AUTHENTICATE', accessToken: token }))
            }
            next.onmessage = (message) => {
                if (disposed || socket !== next) return
                try {
                    const event = JSON.parse(String(message.data)) as NotificationRealtimeEvent
                    if (event.type === 'CONNECTED') {
                        reconnectAttempt.current = 0
                        setIsLive(true)
                    }
                    invalidate()
                } catch {
                    // Ignore malformed realtime frames.
                }
            }
            next.onclose = () => {
                if (socket === next) socket = null
                setIsLive(false)
                scheduleReconnect()
            }
            next.onerror = () => next.close()
        }

        connect()
        return () => {
            disposed = true
            if (timer) clearTimeout(timer)
            socket?.close()
        }
    }, [queryClient])

    return { isLive }
}

function buildRealtimeUrl(): string {
    const url = new URL(API_BASE_URL)
    url.protocol = url.protocol === 'https:' ? 'wss:' : 'ws:'
    url.pathname = '/api/v1/notifications/realtime'
    url.search = ''
    return url.toString()
}
