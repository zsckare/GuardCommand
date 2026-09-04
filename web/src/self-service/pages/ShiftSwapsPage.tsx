import {
    useMemo,
    useState,
} from 'react'
import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    useAuth,
} from '@/auth/hooks/useAuth'
import {
    useFeedback,
} from '@/components/ui/FeedbackProvider'

import {
    selfServiceApi,
} from '../api/api'

import type {
    ShiftEligibility,
    ShiftSwap,
} from '../types'

type DecisionAction =
    | 'approve'
    | 'reject'

type DecisionState = {
    swap: ShiftSwap
    action: DecisionAction
} | null

type QueueFilter =
    | 'ACTION_REQUIRED'
    | 'WAITING_EMPLOYEE'
    | 'COMPLETED'
    | 'ALL'

/**
 * Administrative Shift Swap queue.
 *
 * Employee self-service owns Request / Accept / Cancel. Supervisors use this
 * page for the final decision after another employee has accepted the Swap.
 * The backend re-evaluates eligibility for ACCEPTED rows every time the queue
 * is loaded, and it re-validates again transactionally on Approve.
 */
export function ShiftSwapsPage() {
    const queryClient =
        useQueryClient()

    const {
        hasPermission,
    } = useAuth()

    const {
        notify,
    } = useFeedback()

    const canApprove =
        hasPermission(
            'schedule.shift_swap.approve',
        )

    const [filter, setFilter] =
        useState<QueueFilter>(
            'ACTION_REQUIRED',
        )

    const [search, setSearch] =
        useState('')

    const [decision, setDecision] =
        useState<DecisionState>(null)

    const [decisionNote, setDecisionNote] =
        useState('')

    const query = useQuery({
        queryKey: [
            'self-service',
            'swaps',
        ],
        queryFn:
            selfServiceApi.swaps,
    })

    const decide = useMutation({
        mutationFn: ({
            id,
            action,
            note,
        }: {
            id: string
            action: DecisionAction
            note: string
        }) =>
            action === 'approve'
                ? selfServiceApi.approveSwap(
                    id,
                    note,
                )
                : selfServiceApi.rejectSwap(
                    id,
                    note,
                ),
        onSuccess: async (
            _swap,
            variables,
        ) => {
            setDecision(null)
            setDecisionNote('')

            notify({
                tone: 'success',
                title:
                    variables.action ===
                    'approve'
                        ? 'Shift Swap approved'
                        : 'Shift Swap rejected',
                message:
                    variables.action ===
                    'approve'
                        ? 'The published Shift was reassigned to the accepted replacement.'
                        : 'The Swap was rejected and the current Shift assignment was preserved.',
            })

            await queryClient.invalidateQueries({
                queryKey: [
                    'self-service',
                    'swaps',
                ],
            })
        },
    })

    const swaps =
        query.data ?? []

    const counts = useMemo(
        () => ({
            actionRequired:
                swaps.filter(
                    (swap) =>
                        swap.status ===
                        'ACCEPTED',
                ).length,
            blocked:
                swaps.filter(
                    (swap) =>
                        swap.status ===
                            'ACCEPTED' &&
                        swap.replacementEligibility
                            ?.eligible ===
                            false,
                ).length,
            waiting:
                swaps.filter(
                    (swap) =>
                        swap.status ===
                        'REQUESTED',
                ).length,
            completed:
                swaps.filter(
                    (swap) =>
                        swap.status ===
                            'APPROVED' ||
                        swap.status ===
                            'REJECTED' ||
                        swap.status ===
                            'CANCELLED' ||
                        swap.status ===
                            'EXPIRED',
                ).length,
        }),
        [swaps],
    )

    const visibleSwaps = useMemo(
        () => {
            const normalizedSearch =
                search
                    .trim()
                    .toLowerCase()

            return swaps.filter(
                (swap) => {
                    const filterMatches =
                        filter === 'ALL' ||
                        (filter ===
                            'ACTION_REQUIRED' &&
                            swap.status ===
                                'ACCEPTED') ||
                        (filter ===
                            'WAITING_EMPLOYEE' &&
                            swap.status ===
                                'REQUESTED') ||
                        (filter ===
                            'COMPLETED' &&
                            swap.status !==
                                'REQUESTED' &&
                            swap.status !==
                                'ACCEPTED')

                    if (!filterMatches) {
                        return false
                    }

                    if (
                        !normalizedSearch
                    ) {
                        return true
                    }

                    return [
                        swap.requestedByEmployeeName,
                        swap.proposedEmployeeName,
                        swap.acceptedByEmployeeName,
                        swap.clientName,
                        swap.locationName,
                        swap.siteName,
                        swap.status,
                    ]
                        .filter(Boolean)
                        .some((value) =>
                            value!
                                .toLowerCase()
                                .includes(
                                    normalizedSearch,
                                ),
                        )
                },
            )
        },
        [
            swaps,
            filter,
            search,
        ],
    )

    function openDecision(
        swap: ShiftSwap,
        action: DecisionAction,
    ) {
        setDecision({
            swap,
            action,
        })
        setDecisionNote('')
        decide.reset()
    }

    return (
        <section className="mx-auto max-w-7xl space-y-6">
            <header className="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between">
                <div>
                    <h1 className="text-2xl font-semibold text-gray-950">
                        Shift Swaps
                    </h1>
                    <p className="mt-1 max-w-3xl text-sm text-gray-500">
                        Review accepted employee replacements before they change the published Schedule.
                    </p>
                </div>

                <button
                    type="button"
                    onClick={() =>
                        query.refetch()
                    }
                    disabled={
                        query.isFetching
                    }
                    className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                >
                    {query.isFetching
                        ? 'Refreshing...'
                        : 'Refresh'}
                </button>
            </header>

            <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
                <SummaryCard
                    label="Action required"
                    value={
                        counts.actionRequired
                    }
                    hint="Accepted swaps waiting for a supervisor decision."
                />
                <SummaryCard
                    label="Blocked now"
                    value={
                        counts.blocked
                    }
                    hint="Accepted replacements that currently fail eligibility."
                    warning={
                        counts.blocked > 0
                    }
                />
                <SummaryCard
                    label="Waiting on employees"
                    value={
                        counts.waiting
                    }
                    hint="Requests that still need a replacement to accept."
                />
                <SummaryCard
                    label="Completed"
                    value={
                        counts.completed
                    }
                    hint="Approved, rejected, cancelled or expired history."
                />
            </div>

            <div className="rounded-xl border border-gray-200 bg-white p-4">
                <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
                    <div className="flex flex-wrap gap-2">
                        <FilterButton
                            active={
                                filter ===
                                'ACTION_REQUIRED'
                            }
                            onClick={() =>
                                setFilter(
                                    'ACTION_REQUIRED',
                                )
                            }
                        >
                            Action Required
                        </FilterButton>

                        <FilterButton
                            active={
                                filter ===
                                'WAITING_EMPLOYEE'
                            }
                            onClick={() =>
                                setFilter(
                                    'WAITING_EMPLOYEE',
                                )
                            }
                        >
                            Waiting on Employees
                        </FilterButton>

                        <FilterButton
                            active={
                                filter ===
                                'COMPLETED'
                            }
                            onClick={() =>
                                setFilter(
                                    'COMPLETED',
                                )
                            }
                        >
                            Completed
                        </FilterButton>

                        <FilterButton
                            active={
                                filter ===
                                'ALL'
                            }
                            onClick={() =>
                                setFilter('ALL')
                            }
                        >
                            All
                        </FilterButton>
                    </div>

                    <input
                        type="search"
                        value={search}
                        onChange={(event) =>
                            setSearch(
                                event.target.value,
                            )
                        }
                        placeholder="Search employee, client, location..."
                        className="h-10 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 outline-none focus:border-gray-500 lg:max-w-sm"
                    />
                </div>
            </div>

            {query.isLoading && (
                <MessagePanel>
                    Loading Shift Swaps...
                </MessagePanel>
            )}

            {query.isError && (
                <div className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">
                    Unable to load Shift Swaps.
                </div>
            )}

            {!query.isLoading &&
                !query.isError &&
                visibleSwaps.length ===
                    0 && (
                    <MessagePanel>
                        No Shift Swaps match this view.
                    </MessagePanel>
                )}

            <div className="space-y-4">
                {visibleSwaps.map(
                    (swap) => (
                        <ShiftSwapCard
                            key={swap.id}
                            swap={swap}
                            disabled={
                                decide.isPending
                            }
                            canDecide={
                                canApprove
                            }
                            onApprove={() =>
                                openDecision(
                                    swap,
                                    'approve',
                                )
                            }
                            onReject={() =>
                                openDecision(
                                    swap,
                                    'reject',
                                )
                            }
                        />
                    ),
                )}
            </div>

            {decision && (
                <DecisionDialog
                    decision={
                        decision
                    }
                    note={
                        decisionNote
                    }
                    pending={
                        decide.isPending
                    }
                    errorMessage={
                        decide.isError
                            ? 'The decision could not be completed. Refresh the queue because the Shift or employee eligibility may have changed.'
                            : null
                    }
                    onNoteChange={
                        setDecisionNote
                    }
                    onClose={() => {
                        if (
                            decide.isPending
                        ) {
                            return
                        }

                        setDecision(null)
                        setDecisionNote('')
                        decide.reset()
                    }}
                    onSubmit={() =>
                        decide.mutate({
                            id:
                                decision
                                    .swap.id,
                            action:
                                decision
                                    .action,
                            note:
                                decisionNote.trim(),
                        })
                    }
                />
            )}
        </section>
    )
}

function ShiftSwapCard({
    swap,
    disabled,
    canDecide,
    onApprove,
    onReject,
}: {
    swap: ShiftSwap
    disabled: boolean
    canDecide: boolean
    onApprove: () => void
    onReject: () => void
}) {
    const requiresDecision =
        swap.status === 'ACCEPTED'

    const eligibility =
        swap.replacementEligibility

    return (
        <article className="overflow-hidden rounded-xl border border-gray-200 bg-white shadow-sm">
            <div className="flex flex-col gap-3 border-b border-gray-100 px-5 py-4 sm:flex-row sm:items-center sm:justify-between">
                <div>
                    <div className="flex flex-wrap items-center gap-2">
                        <h2 className="font-semibold text-gray-950">
                            {swap.requestedByEmployeeName}
                        </h2>
                        <span className="text-sm text-gray-400">
                            requested a Shift replacement
                        </span>
                    </div>

                    <p className="mt-1 text-xs text-gray-500">
                        Requested{' '}
                        {formatInstant(
                            swap.createdAt,
                        )}
                    </p>
                </div>

                <StatusBadge
                    status={
                        swap.status
                    }
                />
            </div>

            <div className="grid gap-5 px-5 py-5 xl:grid-cols-[1.2fr_1fr_1fr]">
                <div>
                    <SectionLabel>
                        Shift
                    </SectionLabel>

                    <p className="mt-1 font-semibold text-gray-950">
                        {formatShiftDate(
                            swap.startLocalDateTime,
                        )}
                    </p>

                    <p className="mt-1 text-sm text-gray-700">
                        {formatShiftTimeRange(
                            swap.startLocalDateTime,
                            swap.endLocalDateTime,
                        )}
                    </p>

                    <p className="mt-2 text-sm font-medium text-gray-900">
                        {swap.clientName}
                    </p>

                    <p className="text-sm text-gray-600">
                        {swap.locationName}
                        {swap.siteName
                            ? ` · ${swap.siteName}`
                            : ''}
                    </p>

                    {swap.locationTimezone && (
                        <p className="mt-1 text-xs text-gray-400">
                            Shift local time ·{' '}
                            {swap.locationTimezone}
                        </p>
                    )}
                </div>

                <div>
                    <SectionLabel>
                        Replacement
                    </SectionLabel>

                    {swap.acceptedByEmployeeName ? (
                        <>
                            <p className="mt-1 font-semibold text-gray-950">
                                {swap.acceptedByEmployeeName}
                            </p>
                            <p className="mt-1 text-xs text-gray-500">
                                Accepted the Swap and is waiting for supervisor approval.
                            </p>
                        </>
                    ) : swap.proposedEmployeeName ? (
                        <>
                            <p className="mt-1 font-semibold text-gray-950">
                                {swap.proposedEmployeeName}
                            </p>
                            <p className="mt-1 text-xs text-gray-500">
                                Proposed replacement. Waiting for this employee to accept.
                            </p>
                        </>
                    ) : (
                        <>
                            <p className="mt-1 font-semibold text-gray-700">
                                Open to eligible employees
                            </p>
                            <p className="mt-1 text-xs text-gray-500">
                                Any currently eligible coworker may accept.
                            </p>
                        </>
                    )}

                    {requiresDecision && (
                        <div className="mt-3">
                            <EligibilitySummary
                                eligibility={
                                    eligibility
                                }
                            />
                        </div>
                    )}
                </div>

                <div>
                    <SectionLabel>
                        Employee note
                    </SectionLabel>

                    <p className="mt-1 whitespace-pre-wrap text-sm text-gray-700">
                        {swap.employeeNote?.trim() ||
                            'No note provided.'}
                    </p>
                </div>
            </div>

            {(swap.supervisorNote ||
                swap.decidedByEmployeeName ||
                swap.decidedAt) && (
                <div className="border-t border-gray-100 bg-gray-50 px-5 py-3">
                    <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                        Supervisor decision
                    </p>

                    <p className="mt-1 text-sm text-gray-700">
                        {swap.supervisorNote?.trim() ||
                            'No decision note.'}
                    </p>

                    {(swap.decidedByEmployeeName ||
                        swap.decidedAt) && (
                        <p className="mt-1 text-xs text-gray-500">
                            {swap.decidedByEmployeeName ??
                                'Supervisor'}
                            {swap.decidedAt
                                ? ` · ${formatInstant(swap.decidedAt)}`
                                : ''}
                        </p>
                    )}
                </div>
            )}

            {requiresDecision && (
                <div className="flex flex-col gap-3 border-t border-gray-200 bg-gray-50 px-5 py-4 sm:flex-row sm:items-center sm:justify-between">
                    <p className="text-xs text-gray-500">
                        {canDecide
                            ? 'Approval validates eligibility again and uses optimistic locking before changing Schedule.'
                            : 'You can review this Swap, but schedule.shift_swap.approve is required to approve or reject it.'}
                    </p>

                    {canDecide && (
                    <div className="flex gap-2">
                        <button
                            type="button"
                            onClick={
                                onReject
                            }
                            disabled={
                                disabled
                            }
                            className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-100 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            Reject
                        </button>

                        <button
                            type="button"
                            onClick={
                                onApprove
                            }
                            disabled={
                                disabled ||
                                eligibility
                                    ?.eligible ===
                                    false
                            }
                            title={
                                eligibility
                                    ?.eligible ===
                                false
                                    ? 'Resolve eligibility blockers before approving.'
                                    : undefined
                            }
                            className="rounded-lg bg-gray-900 px-3 py-2 text-sm font-semibold text-white hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            Review & Approve
                        </button>
                    </div>
                    )}
                </div>
            )}
        </article>
    )
}

function EligibilitySummary({
    eligibility,
}: {
    eligibility?: ShiftEligibility | null
}) {
    if (!eligibility) {
        return (
            <div className="rounded-lg border border-gray-200 bg-gray-50 px-3 py-2 text-xs text-gray-600">
                Eligibility will be revalidated on approval.
            </div>
        )
    }

    const blockers =
        eligibility.reasons.filter(
            (reason) =>
                reason.blocking,
        )

    const warnings =
        eligibility.reasons.filter(
            (reason) =>
                !reason.blocking,
        )

    return (
        <div
            className={
                eligibility.eligible
                    ? 'rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2'
                    : 'rounded-lg border border-red-200 bg-red-50 px-3 py-2'
            }
        >
            <p
                className={
                    eligibility.eligible
                        ? 'text-xs font-semibold text-emerald-800'
                        : 'text-xs font-semibold text-red-800'
                }
            >
                {eligibility.eligible
                    ? 'Eligible now'
                    : 'Blocked'}
            </p>

            {eligibility.projectedWeeklyHours && (
                <p className="mt-1 text-xs text-gray-700">
                    Projected weekly hours:{' '}
                    <strong>
                        {eligibility.projectedWeeklyHours}
                    </strong>
                </p>
            )}

            {blockers.map(
                (reason) => (
                    <p
                        key={
                            reason.code
                        }
                        className="mt-1 text-xs text-red-700"
                    >
                        • {reason.message}
                    </p>
                ),
            )}

            {warnings.map(
                (reason) => (
                    <p
                        key={
                            reason.code
                        }
                        className="mt-1 text-xs text-amber-700"
                    >
                        ⚠ {reason.message}
                    </p>
                ),
            )}
        </div>
    )
}

function DecisionDialog({
    decision,
    note,
    pending,
    errorMessage,
    onNoteChange,
    onClose,
    onSubmit,
}: {
    decision: Exclude<
        DecisionState,
        null
    >
    note: string
    pending: boolean
    errorMessage: string | null
    onNoteChange: (
        value: string,
    ) => void
    onClose: () => void
    onSubmit: () => void
}) {
    const approving =
        decision.action ===
        'approve'

    const eligibility =
        decision.swap
            .replacementEligibility

    const approvalBlocked =
        approving &&
        eligibility?.eligible === false

    return (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
            <div className="w-full max-w-xl rounded-2xl bg-white shadow-xl">
                <div className="border-b border-gray-200 px-5 py-4">
                    <h2 className="text-lg font-semibold text-gray-950">
                        {approving
                            ? 'Approve Shift Swap?'
                            : 'Reject Shift Swap?'}
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        {decision.swap.requestedByEmployeeName}
                        {' → '}
                        {decision.swap.acceptedByEmployeeName ??
                            'replacement'}
                    </p>
                </div>

                <div className="max-h-[70vh] space-y-4 overflow-y-auto px-5 py-5">
                    <div className="rounded-xl bg-gray-50 p-4 text-sm">
                        <p className="font-semibold text-gray-900">
                            {formatShiftDate(
                                decision.swap.startLocalDateTime,
                            )}
                            {' · '}
                            {formatShiftTimeRange(
                                decision.swap.startLocalDateTime,
                                decision.swap.endLocalDateTime,
                            )}
                        </p>

                        <p className="mt-1 text-gray-600">
                            {decision.swap.clientName}
                            {' · '}
                            {decision.swap.locationName}
                            {decision.swap.siteName
                                ? ` · ${decision.swap.siteName}`
                                : ''}
                        </p>
                    </div>

                    {approving && (
                        <EligibilitySummary
                            eligibility={
                                eligibility
                            }
                        />
                    )}

                    {approving && (
                        <p className="rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-sm text-amber-800">
                            Approval changes the employee on the published Shift and recalculates its Payroll/Billing hour classification. The backend validates eligibility and optimistic concurrency again before committing the assignment.
                        </p>
                    )}

                    <div>
                        <label
                            htmlFor="shift-swap-decision-note"
                            className="text-sm font-semibold text-gray-800"
                        >
                            Supervisor note
                            {!approving && (
                                <span className="ml-1 font-normal text-gray-500">
                                    (recommended)
                                </span>
                            )}
                        </label>

                        <textarea
                            id="shift-swap-decision-note"
                            value={note}
                            onChange={(event) =>
                                onNoteChange(
                                    event.target.value,
                                )
                            }
                            maxLength={500}
                            rows={4}
                            placeholder={
                                approving
                                    ? 'Optional approval note...'
                                    : 'Reason for rejection...'
                            }
                            className="mt-2 w-full rounded-lg border border-gray-300 px-3 py-2 text-sm text-gray-900 outline-none focus:border-gray-500"
                        />

                        <p className="mt-1 text-right text-xs text-gray-400">
                            {note.length}/500
                        </p>
                    </div>

                    {errorMessage && (
                        <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">
                            {errorMessage}
                        </p>
                    )}
                </div>

                <div className="flex justify-end gap-2 border-t border-gray-200 px-5 py-4">
                    <button
                        type="button"
                        onClick={
                            onClose
                        }
                        disabled={
                            pending
                        }
                        className="rounded-lg border border-gray-300 bg-white px-4 py-2 text-sm font-semibold text-gray-700 hover:bg-gray-50 disabled:opacity-50"
                    >
                        Cancel
                    </button>

                    <button
                        type="button"
                        onClick={
                            onSubmit
                        }
                        disabled={
                            pending ||
                            approvalBlocked
                        }
                        className={
                            approving
                                ? 'rounded-lg bg-gray-900 px-4 py-2 text-sm font-semibold text-white hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50'
                                : 'rounded-lg bg-red-600 px-4 py-2 text-sm font-semibold text-white hover:bg-red-500 disabled:cursor-not-allowed disabled:opacity-50'
                        }
                    >
                        {pending
                            ? 'Saving...'
                            : approving
                              ? 'Approve Swap'
                              : 'Reject Swap'}
                    </button>
                </div>
            </div>
        </div>
    )
}

function SummaryCard({
    label,
    value,
    hint,
    warning = false,
}: {
    label: string
    value: number
    hint: string
    warning?: boolean
}) {
    return (
        <div
            className={
                warning
                    ? 'rounded-xl border border-amber-200 bg-amber-50 p-4'
                    : 'rounded-xl border border-gray-200 bg-white p-4'
            }
        >
            <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">
                {label}
            </p>

            <p className="mt-2 text-3xl font-semibold text-gray-950">
                {value}
            </p>

            <p className="mt-1 text-xs text-gray-500">
                {hint}
            </p>
        </div>
    )
}

function FilterButton({
    active,
    onClick,
    children,
}: {
    active: boolean
    onClick: () => void
    children: string
}) {
    return (
        <button
            type="button"
            onClick={
                onClick
            }
            className={
                active
                    ? 'rounded-full bg-gray-900 px-3 py-1.5 text-sm font-semibold text-white'
                    : 'rounded-full border border-gray-300 bg-white px-3 py-1.5 text-sm font-semibold text-gray-600 hover:bg-gray-50'
            }
        >
            {children}
        </button>
    )
}

function SectionLabel({
    children,
}: {
    children: string
}) {
    return (
        <p className="text-xs font-semibold uppercase tracking-wide text-gray-500">
            {children}
        </p>
    )
}

function MessagePanel({
    children,
}: {
    children: string
}) {
    return (
        <div className="rounded-xl border border-gray-200 bg-white p-8 text-center text-sm text-gray-500">
            {children}
        </div>
    )
}

function StatusBadge({
    status,
}: {
    status: string
}) {
    const config =
        statusConfig[status] ?? {
            label: status,
            className:
                'bg-gray-100 text-gray-700',
        }

    return (
        <span
            className={`inline-flex w-fit rounded-full px-2.5 py-1 text-xs font-semibold ${config.className}`}
        >
            {config.label}
        </span>
    )
}

const statusConfig: Record<
    string,
    {
        label: string
        className: string
    }
> = {
    REQUESTED: {
        label:
            'Waiting for employee',
        className:
            'bg-blue-50 text-blue-700',
    },
    ACCEPTED: {
        label:
            'Supervisor review',
        className:
            'bg-amber-50 text-amber-800',
    },
    APPROVED: {
        label: 'Approved',
        className:
            'bg-emerald-50 text-emerald-700',
    },
    REJECTED: {
        label: 'Rejected',
        className:
            'bg-red-50 text-red-700',
    },
    CANCELLED: {
        label: 'Cancelled',
        className:
            'bg-gray-100 text-gray-600',
    },
    EXPIRED: {
        label: 'Expired',
        className:
            'bg-gray-100 text-gray-500',
    },
}

function formatShiftDate(
    value: string,
) {
    const date =
        localDate(value)

    return date.toLocaleDateString(
        'en-US',
        {
            weekday: 'short',
            month: 'short',
            day: 'numeric',
            year: 'numeric',
        },
    )
}

function formatShiftTimeRange(
    start: string,
    end: string,
) {
    return `${formatLocalTime(start)} – ${formatLocalTime(end)}`
}

function formatLocalTime(
    value: string,
) {
    return localDate(
        value,
    ).toLocaleTimeString(
        'en-US',
        {
            hour: 'numeric',
            minute: '2-digit',
        },
    )
}

/**
 * Backend Shift times are LocalDateTime values for the Location. Creating a
 * Date from numeric pieces prevents the browser from interpreting the value
 * as UTC and shifting the displayed wall-clock time.
 */
function localDate(
    value: string,
) {
    const [
        datePart,
        timePart = '00:00:00',
    ] = value.split('T')

    const [
        year,
        month,
        day,
    ] = datePart
        .split('-')
        .map(Number)

    const [
        hour = 0,
        minute = 0,
        second = 0,
    ] = timePart
        .split(':')
        .map(Number)

    return new Date(
        year,
        month - 1,
        day,
        hour,
        minute,
        second,
    )
}

function formatInstant(
    value: string,
) {
    const date =
        new Date(value)

    if (
        Number.isNaN(
            date.getTime(),
        )
    ) {
        return value
    }

    return date.toLocaleString(
        'en-US',
        {
            month: 'short',
            day: 'numeric',
            year: 'numeric',
            hour: 'numeric',
            minute: '2-digit',
        },
    )
}
