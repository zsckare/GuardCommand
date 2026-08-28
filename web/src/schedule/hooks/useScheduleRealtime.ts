import {
    useEffect,
    useRef,
    useState,
} from 'react'

import {
    useQueryClient,
} from '@tanstack/react-query'

import {
    authStorage,
} from '../../auth/authStorage'

import {
    shiftKeys,
} from './useShifts'

import {
    scheduleWeekKeys,
} from './useScheduleWeekState'

export type ScheduleRealtimeStatus =
    | 'DISCONNECTED'
    | 'CONNECTING'
    | 'LIVE'
    | 'RECONNECTING'
    | 'OFFLINE'

export type ScheduleRealtimeEvent = {
    type:
        | 'CONNECTED'
        | 'SHIFT_CREATED'
        | 'SHIFT_UPDATED'
        | 'SHIFT_BREAK_UPDATED'
        | 'SHIFT_CONFIRMATION_UPDATED'
        | 'SHIFT_CANCELLED'
        | 'SCHEDULE_WEEK_PUBLISHED'
        | 'SCHEDULE_WEEK_UNPUBLISHED'

    branchId: string

    shiftId:
        string | null

    actorEmployeeId:
        string | null

    occurredAt: string
}

const API_BASE_URL =
    import.meta.env.VITE_API_BASE_URL

const MIN_RECONNECT_DELAY_MS =
    1_000

const MAX_RECONNECT_DELAY_MS =
    30_000

export function useScheduleRealtime(
    branchId: string | null,
) {

    const queryClient =
        useQueryClient()

    const [
        status,
        setStatus,
    ] =
        useState<ScheduleRealtimeStatus>(
            branchId
                ? 'CONNECTING'
                : 'DISCONNECTED',
        )

    const [
        lastEvent,
        setLastEvent,
    ] =
        useState<
            ScheduleRealtimeEvent |
            null
        >(
            null,
        )

    const [
        eventSequence,
        setEventSequence,
    ] =
        useState(
            0,
        )

    const reconnectAttemptRef =
        useRef(
            0,
        )

    useEffect(
        () => {

            if (!branchId) {
                setStatus(
                    'DISCONNECTED',
                )

                return
            }

            let socket:
                WebSocket | null =
                null

            let reconnectTimer:
                ReturnType<
                    typeof setTimeout
                > |
                null =
                null

            let disposed =
                false

            let hasConnected =
                false

            function clearReconnectTimer() {
                if (
                    reconnectTimer ==
                    null
                ) {
                    return
                }

                clearTimeout(
                    reconnectTimer,
                )

                reconnectTimer =
                    null
            }

            function invalidateAllScheduleQueries() {
                void queryClient
                    .invalidateQueries({
                        queryKey:
                            shiftKeys.all,
                    })

                void queryClient
                    .invalidateQueries({
                        queryKey:
                            scheduleWeekKeys.all,
                    })
            }

            function connect() {
                if (disposed) {
                    return
                }

                clearReconnectTimer()

                const accessToken =
                    authStorage
                        .getAccessToken()

                if (!accessToken) {
                    setStatus(
                        'OFFLINE',
                    )

                    scheduleReconnect()

                    return
                }

                setStatus(
                    hasConnected
                        ? 'RECONNECTING'
                        : 'CONNECTING',
                )

                const nextSocket =
                    new WebSocket(
                        buildScheduleRealtimeUrl(),
                    )

                socket =
                    nextSocket

                nextSocket.onopen =
                    () => {

                        if (
                            disposed ||
                            socket !==
                                nextSocket
                        ) {
                            return
                        }

                        nextSocket.send(
                            JSON.stringify({
                                type:
                                    'AUTHENTICATE',

                                accessToken,

                                branchId,
                            }),
                        )
                    }

                nextSocket.onmessage =
                    (message) => {

                        if (
                            disposed ||
                            socket !==
                                nextSocket
                        ) {
                            return
                        }

                        const event =
                            parseRealtimeEvent(
                                message.data,
                            )

                        if (
                            !event ||
                            event.branchId !==
                                branchId
                        ) {
                            return
                        }

                        switch (
                            event.type
                        ) {

                            case 'CONNECTED':
                                hasConnected =
                                    true

                                reconnectAttemptRef.current =
                                    0

                                setStatus(
                                    'LIVE',
                                )

                                /*
                                 * A reconnect may have missed events.
                                 * Synchronize both data sets immediately.
                                 */
                                invalidateAllScheduleQueries()

                                break

                            case 'SHIFT_CREATED':
                            case 'SHIFT_UPDATED':
                            case 'SHIFT_BREAK_UPDATED':
                            case 'SHIFT_CONFIRMATION_UPDATED':
                            case 'SHIFT_CANCELLED':
                                setLastEvent(
                                    event,
                                )

                                setEventSequence(
                                    (current) =>
                                        current + 1,
                                )

                                void queryClient
                                    .invalidateQueries({
                                        queryKey:
                                            shiftKeys.all,
                                    })

                                break

                            case 'SCHEDULE_WEEK_PUBLISHED':
                            case 'SCHEDULE_WEEK_UNPUBLISHED':
                                void queryClient
                                    .invalidateQueries({
                                        queryKey:
                                            scheduleWeekKeys.all,
                                    })

                                /*
                                 * Publish/unpublish changes shift
                                 * publication state too.
                                 */
                                void queryClient
                                    .invalidateQueries({
                                        queryKey:
                                            shiftKeys.all,
                                    })

                                break
                        }
                    }

                nextSocket.onerror =
                    () => {

                        /*
                         * onclose owns reconnect scheduling.
                         * Closing here makes browser behavior
                         * consistent across WebSocket failures.
                         */
                        nextSocket.close()
                    }

                nextSocket.onclose =
                    () => {

                        if (
                            disposed ||
                            socket !==
                                nextSocket
                        ) {
                            return
                        }

                        socket =
                            null

                        setStatus(
                            hasConnected
                                ? 'RECONNECTING'
                                : 'OFFLINE',
                        )

                        scheduleReconnect()
                    }
            }

            function scheduleReconnect() {
                if (
                    disposed ||
                    reconnectTimer !=
                        null
                ) {
                    return
                }

                const attempt =
                    reconnectAttemptRef
                        .current

                const delay =
                    Math.min(
                        MIN_RECONNECT_DELAY_MS *
                            2 ** attempt,
                        MAX_RECONNECT_DELAY_MS,
                    )

                reconnectAttemptRef.current =
                    Math.min(
                        attempt + 1,
                        10,
                    )

                reconnectTimer =
                    setTimeout(
                        () => {
                            reconnectTimer =
                                null

                            connect()
                        },
                        delay,
                    )
            }

            connect()

            return () => {
                disposed =
                    true

                clearReconnectTimer()

                reconnectAttemptRef.current =
                    0

                if (socket) {
                    socket.onopen =
                        null

                    socket.onmessage =
                        null

                    socket.onerror =
                        null

                    socket.onclose =
                        null

                    socket.close()

                    socket =
                        null
                }
            }
        },
        [
            branchId,
            queryClient,
        ],
    )

    return {
        status,
        lastEvent,
        eventSequence,
    }
}

function buildScheduleRealtimeUrl():
    string {

    if (!API_BASE_URL) {
        throw new Error(
            'VITE_API_BASE_URL is not configured.',
        )
    }

    const url =
        new URL(
            '/api/v1/schedule/realtime',
            ensureTrailingSlash(
                API_BASE_URL,
            ),
        )

    url.protocol =
        url.protocol ===
            'https:'
            ? 'wss:'
            : 'ws:'

    return url.toString()
}

function ensureTrailingSlash(
    value: string,
): string {
    return value.endsWith(
        '/',
    )
        ? value
        : `${value}/`
}

function parseRealtimeEvent(
    value: unknown,
): ScheduleRealtimeEvent | null {

    if (
        typeof value !==
        'string'
    ) {
        return null
    }

    try {
        const parsed =
            JSON.parse(
                value,
            ) as Partial<
                ScheduleRealtimeEvent
            >

        if (
            typeof parsed.type !==
                'string' ||
            typeof parsed.branchId !==
                'string' ||
            typeof parsed.occurredAt !==
                'string'
        ) {
            return null
        }

        return parsed as
            ScheduleRealtimeEvent

    } catch {
        return null
    }
}
