import {
    createContext,
    useCallback,
    useContext,
    useMemo,
    useState,
    type ReactNode,
} from 'react'

type NotificationTone =
    | 'success'
    | 'error'
    | 'info'
    | 'warning'

type NotificationInput = {
    title: string
    message?: string
    tone?: NotificationTone
}

type ConfirmInput = {
    title: string
    description?: string
    confirmLabel?: string
    cancelLabel?: string
    tone?: 'default' | 'danger'
    details?: string[]
}

type NotificationItem =
    NotificationInput & {
        id: string
    }

type ConfirmState = {
    input: ConfirmInput
    resolve: (value: boolean) => void
}

type FeedbackContextValue = {
    notify: (
        input: NotificationInput,
    ) => void
    confirm: (
        input: ConfirmInput,
    ) => Promise<boolean>
}

const FeedbackContext =
    createContext<
        FeedbackContextValue |
        null
    >(null)

type FeedbackProviderProps = {
    children: ReactNode
}

export function FeedbackProvider({
    children,
}: FeedbackProviderProps) {
    const [
        notifications,
        setNotifications,
    ] = useState<
        NotificationItem[]
    >([])

    const [
        confirmState,
        setConfirmState,
    ] = useState<
        ConfirmState | null
    >(null)

    const notify =
        useCallback(
            (
                input:
                    NotificationInput,
            ) => {
                const id =
                    crypto.randomUUID()

                setNotifications(
                    (current) => [
                        ...current,
                        {
                            ...input,
                            id,
                            tone:
                                input.tone ??
                                'info',
                        },
                    ],
                )

                window.setTimeout(
                    () => {
                        setNotifications(
                            (current) =>
                                current.filter(
                                    (
                                        notification,
                                    ) =>
                                        notification.id !==
                                        id,
                                ),
                        )
                    },
                    4500,
                )
            },
            [],
        )

    const confirm =
        useCallback(
            (
                input:
                    ConfirmInput,
            ) =>
                new Promise<boolean>(
                    (resolve) => {
                        setConfirmState({
                            input,
                            resolve,
                        })
                    },
                ),
            [],
        )

    const closeConfirmation =
        useCallback(
            (
                result: boolean,
            ) => {
                setConfirmState(
                    (current) => {
                        current?.resolve(
                            result,
                        )
                        return null
                    },
                )
            },
            [],
        )

    const value =
        useMemo(
            () => ({
                notify,
                confirm,
            }),
            [
                notify,
                confirm,
            ],
        )

    return (
        <FeedbackContext.Provider
            value={value}
        >
            {children}

            <NotificationViewport
                notifications={
                    notifications
                }
                onDismiss={(
                    id,
                ) =>
                    setNotifications(
                        (current) =>
                            current.filter(
                                (
                                    notification,
                                ) =>
                                    notification.id !==
                                    id,
                            ),
                    )
                }
            />

            {confirmState && (
                <ConfirmationDialog
                    input={
                        confirmState.input
                    }
                    onCancel={() =>
                        closeConfirmation(
                            false,
                        )
                    }
                    onConfirm={() =>
                        closeConfirmation(
                            true,
                        )
                    }
                />
            )}
        </FeedbackContext.Provider>
    )
}

export function useFeedback() {
    const context =
        useContext(
            FeedbackContext,
        )

    if (!context) {
        throw new Error(
            'useFeedback must be used inside FeedbackProvider.',
        )
    }

    return context
}

type NotificationViewportProps = {
    notifications:
        NotificationItem[]
    onDismiss: (
        id: string,
    ) => void
}

function NotificationViewport({
    notifications,
    onDismiss,
}: NotificationViewportProps) {
    return (
        <div className="pointer-events-none fixed right-4 top-4 z-[100] flex w-[calc(100%-2rem)] max-w-sm flex-col gap-3 sm:right-6 sm:top-6">
            {notifications.map(
                (
                    notification,
                ) => (
                    <div
                        key={
                            notification.id
                        }
                        className="pointer-events-auto overflow-hidden rounded-xl border border-gray-200 bg-white shadow-lg"
                    >
                        <div className="flex gap-3 p-4">
                            <span
                                className={[
                                    'mt-1 size-2.5 shrink-0 rounded-full',
                                    toneDotClass(
                                        notification.tone ??
                                        'info',
                                    ),
                                ].join(
                                    ' ',
                                )}
                            />

                            <div className="min-w-0 flex-1">
                                <p className="text-sm font-semibold text-gray-900">
                                    {
                                        notification.title
                                    }
                                </p>

                                {notification.message && (
                                    <p className="mt-1 text-sm leading-5 text-gray-600">
                                        {
                                            notification.message
                                        }
                                    </p>
                                )}
                            </div>

                            <button
                                type="button"
                                aria-label="Dismiss notification"
                                onClick={() =>
                                    onDismiss(
                                        notification.id,
                                    )
                                }
                                className="flex size-7 shrink-0 items-center justify-center rounded-md text-lg leading-none text-gray-400 transition hover:bg-gray-100 hover:text-gray-700"
                            >
                                ×
                            </button>
                        </div>
                    </div>
                ),
            )}
        </div>
    )
}

type ConfirmationDialogProps = {
    input: ConfirmInput
    onCancel: () => void
    onConfirm: () => void
}

function ConfirmationDialog({
    input,
    onCancel,
    onConfirm,
}: ConfirmationDialogProps) {
    const danger =
        input.tone ===
        'danger'

    return (
        <div
            className="fixed inset-0 z-[110] flex items-center justify-center bg-gray-950/40 p-4 backdrop-blur-[2px]"
            role="presentation"
            onMouseDown={(
                event,
            ) => {
                if (
                    event.target ===
                    event.currentTarget
                ) {
                    onCancel()
                }
            }}
        >
            <div
                role="alertdialog"
                aria-modal="true"
                aria-labelledby="feedback-confirm-title"
                className="w-full max-w-md rounded-2xl border border-gray-200 bg-white p-6 shadow-xl"
            >
                <div
                    className={[
                        'flex size-10 items-center justify-center rounded-full text-lg font-semibold',
                        danger
                            ? 'bg-error-50 text-error-600'
                            : 'bg-brand-50 text-brand-700',
                    ].join(
                        ' ',
                    )}
                >
                    !
                </div>

                <h2
                    id="feedback-confirm-title"
                    className="mt-4 text-lg font-semibold text-gray-900"
                >
                    {input.title}
                </h2>

                {input.description && (
                    <p className="mt-2 text-sm leading-6 text-gray-600">
                        {
                            input.description
                        }
                    </p>
                )}

                {input.details &&
                    input.details.length >
                        0 && (
                        <div className="mt-4 rounded-xl border border-warning-200 bg-warning-50 p-3">
                            <ul className="space-y-1.5 text-sm text-warning-800">
                                {input.details.map(
                                    (
                                        detail,
                                    ) => (
                                        <li
                                            key={
                                                detail
                                            }
                                            className="flex gap-2"
                                        >
                                            <span>
                                                •
                                            </span>
                                            <span>
                                                {
                                                    detail
                                                }
                                            </span>
                                        </li>
                                    ),
                                )}
                            </ul>
                        </div>
                    )}

                <div className="mt-6 flex flex-col-reverse gap-3 sm:flex-row sm:justify-end">
                    <button
                        type="button"
                        onClick={
                            onCancel
                        }
                        className="inline-flex h-10 items-center justify-center rounded-lg border border-gray-300 bg-white px-4 text-sm font-semibold text-gray-900 shadow-xs transition hover:bg-gray-50 hover:text-gray-950"
                    >
                        {input.cancelLabel ??
                            'Cancel'}
                    </button>

                    <button
                        type="button"
                        onClick={
                            onConfirm
                        }
                        className={[
                            'inline-flex h-10 items-center justify-center rounded-lg px-4 text-sm font-semibold text-white shadow-xs transition',
                            danger
                                ? 'bg-red-600 text-white hover:bg-red-700'
                                : 'bg-gray-900 text-white hover:bg-gray-800',
                        ].join(
                            ' ',
                        )}
                    >
                        {input.confirmLabel ??
                            'Confirm'}
                    </button>
                </div>
            </div>
        </div>
    )
}

function toneDotClass(
    tone: NotificationTone,
) {
    switch (tone) {
        case 'success':
            return 'bg-success-500'

        case 'error':
            return 'bg-error-500'

        case 'warning':
            return 'bg-warning-500'

        default:
            return 'bg-brand-500'
    }
}
