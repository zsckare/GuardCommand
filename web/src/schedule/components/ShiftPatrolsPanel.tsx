import {
    useState,
} from 'react'

import {
    getApiErrorMessage,
} from '../api/getApiErrorMessage'

import type {
    ShiftPatrolOption,
} from '../api/shiftPatrols'

import {
    useAssignShiftPatrol,
    useShiftPatrols,
    useUnassignShiftPatrol,
} from '../hooks/useShiftPatrols'

import {
    useFeedback,
} from '../../components/ui/FeedbackProvider'

type Props = {
    shiftId: string
    readOnly?: boolean
}

type AssignmentState = {
    templateId: string
    scheduledDateTime: string
}

/**
 * Administrative Patrol assignment panel for one concrete Shift.
 *
 * Patrol Templates are only definitions. Assigning one materializes a stable
 * Shift Patrol snapshot in the backend, so later Template edits do not alter
 * work already scheduled for the guard.
 */
export function ShiftPatrolsPanel({
    shiftId,
    readOnly = false,
}: Props) {
    const {
        notify,
        confirm,
    } = useFeedback()

    const patrolsQuery =
        useShiftPatrols(
            shiftId,
        )

    const assignPatrol =
        useAssignShiftPatrol(
            shiftId,
        )

    const unassignPatrol =
        useUnassignShiftPatrol(
            shiftId,
        )

    const [
        assignment,
        setAssignment,
    ] =
        useState<
            AssignmentState | null
        >(
            null,
        )

    const [
        localError,
        setLocalError,
    ] =
        useState<
            string | null
        >(
            null,
        )

    const options =
        patrolsQuery.data ??
        []

    const assigned =
        options.filter(
            (option) =>
                option.assigned &&
                option.assignedPatrol,
        )

    const recommended =
        options.filter(
            (option) =>
                !option.assigned &&
                option.recommended &&
                option.templateStatus ===
                    'ACTIVE',
        )

    const other =
        options.filter(
            (option) =>
                !option.assigned &&
                !option.recommended &&
                option.templateStatus ===
                    'ACTIVE',
        )

    async function handleAssign(
        option: ShiftPatrolOption,
    ) {
        setLocalError(
            null,
        )

        const scheduledAt =
            assignment
                ?.templateId ===
                    option.templateId
                ? localDateTimeToIso(
                    assignment
                        .scheduledDateTime,
                )
                : null

        try {
            await assignPatrol
                .mutateAsync({
                    templateId:
                        option.templateId,
                    input: {
                        scheduledAt,
                    },
                })

            setAssignment(
                null,
            )

            notify({
                tone: 'success',
                title:
                    'Patrol assigned',
                message:
                    `${option.name} was added to this shift.`,
            })
        } catch (error) {
            setLocalError(
                getApiErrorMessage(
                    error,
                    'Unable to assign patrol.',
                ),
            )
        }
    }

    async function handleRemove(
        option: ShiftPatrolOption,
    ) {
        const patrol =
            option.assignedPatrol

        if (!patrol) {
            return
        }

        const accepted =
            await confirm({
                title:
                    'Remove Patrol?',
                description:
                    `Remove "${patrol.name}" from this shift?`,
                confirmLabel:
                    'Remove Patrol',
                tone:
                    'danger',
            })

        if (!accepted) {
            return
        }

        setLocalError(
            null,
        )

        try {
            await unassignPatrol
                .mutateAsync(
                    patrol.id,
                )

            notify({
                tone: 'success',
                title:
                    'Patrol removed',
                message:
                    `${patrol.name} was removed from this shift.`,
            })
        } catch (error) {
            setLocalError(
                getApiErrorMessage(
                    error,
                    'Unable to remove patrol.',
                ),
            )
        }
    }

    const isMutating =
        assignPatrol.isPending ||
        unassignPatrol.isPending

    return (
        <section className="rounded-xl border border-gray-200 bg-white">
            <div className="border-b border-gray-200 px-4 py-4">
                <div className="flex items-start justify-between gap-3">
                    <div>
                        <h3 className="text-sm font-semibold text-gray-900">
                            Patrols / Guard Tours
                        </h3>

                        <p className="mt-1 text-xs text-gray-500">
                            Assign patrol routes that the guard will execute during this shift.
                        </p>
                    </div>

                    {assigned.length > 0 && (
                        <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-medium text-gray-700">
                            {assigned.length}{' '}
                            assigned
                        </span>
                    )}
                </div>
            </div>

            <div className="space-y-5 p-4">
                {patrolsQuery.isLoading && (
                    <p className="text-sm text-gray-500">
                        Loading patrols...
                    </p>
                )}

                {patrolsQuery.isError && (
                    <p className="text-sm text-red-600">
                        {getApiErrorMessage(
                            patrolsQuery.error,
                            'Unable to load patrols.',
                        )}
                    </p>
                )}

                {localError && (
                    <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">
                        {localError}
                    </p>
                )}

                {!patrolsQuery.isLoading &&
                    !patrolsQuery.isError &&
                    options.length === 0 && (
                        <p className="text-sm text-gray-500">
                            This client does not have any Patrol Templates yet.
                        </p>
                    )}

                {assigned.length > 0 && (
                    <PatrolSection
                        title="Assigned Patrols"
                        description="Operational patrol snapshots already attached to this shift."
                    >
                        {assigned.map(
                            (option) => (
                                <AssignedPatrolCard
                                    key={
                                        option.templateId
                                    }
                                    option={
                                        option
                                    }
                                    readOnly={
                                        readOnly
                                    }
                                    disabled={
                                        isMutating
                                    }
                                    onRemove={() =>
                                        handleRemove(
                                            option,
                                        )
                                    }
                                />
                            ),
                        )}
                    </PatrolSection>
                )}

                {!readOnly &&
                    recommended.length >
                        0 && (
                        <PatrolSection
                            title="Recommended Patrols"
                            description="These templates match this shift's Location / Site."
                        >
                            {recommended.map(
                                (option) => (
                                    <AvailablePatrolCard
                                        key={
                                            option.templateId
                                        }
                                        option={
                                            option
                                        }
                                        assignment={
                                            assignment
                                        }
                                        disabled={
                                            isMutating
                                        }
                                        onEditAssignment={
                                            setAssignment
                                        }
                                        onAssign={() =>
                                            handleAssign(
                                                option,
                                            )
                                        }
                                    />
                                ),
                            )}
                        </PatrolSection>
                    )}

                {!readOnly &&
                    other.length >
                        0 && (
                        <PatrolSection
                            title="Other Client Patrols"
                            description="Active Patrol Templates that are not scoped to this shift's Location / Site."
                        >
                            {other.map(
                                (option) => (
                                    <AvailablePatrolCard
                                        key={
                                            option.templateId
                                        }
                                        option={
                                            option
                                        }
                                        assignment={
                                            assignment
                                        }
                                        disabled={
                                            isMutating
                                        }
                                        onEditAssignment={
                                            setAssignment
                                        }
                                        onAssign={() =>
                                            handleAssign(
                                                option,
                                            )
                                        }
                                    />
                                ),
                            )}
                        </PatrolSection>
                    )}
            </div>
        </section>
    )
}

function PatrolSection({
    title,
    description,
    children,
}: {
    title: string
    description: string
    children:
        React.ReactNode
}) {
    return (
        <div>
            <div className="mb-2">
                <p className="text-xs font-semibold uppercase tracking-wide text-gray-700">
                    {title}
                </p>

                <p className="mt-0.5 text-xs text-gray-500">
                    {description}
                </p>
            </div>

            <div className="space-y-2">
                {children}
            </div>
        </div>
    )
}

function AvailablePatrolCard({
    option,
    assignment,
    disabled,
    onEditAssignment,
    onAssign,
}: {
    option: ShiftPatrolOption
    assignment:
        AssignmentState | null
    disabled: boolean
    onEditAssignment: (
        value:
            AssignmentState | null,
    ) => void
    onAssign: () => void
}) {
    const expanded =
        assignment?.templateId ===
        option.templateId

    return (
        <div className="rounded-lg border border-gray-200 bg-gray-50 p-3">
            <div className="flex items-start justify-between gap-3">
                <div className="min-w-0">
                    <div className="flex flex-wrap items-center gap-2">
                        <p className="text-sm font-semibold text-gray-900">
                            {option.name}
                        </p>

                        {option.recommended && (
                            <span className="rounded-full bg-white px-2 py-0.5 text-[11px] font-medium text-gray-600 ring-1 ring-inset ring-gray-200">
                                Recommended
                            </span>
                        )}
                    </div>

                    {option.description && (
                        <p className="mt-1 text-xs text-gray-500">
                            {option.description}
                        </p>
                    )}

                    <p className="mt-1 text-xs text-gray-500">
                        {option.checkpointCount}{' '}
                        {option.checkpointCount ===
                        1
                            ? 'checkpoint'
                            : 'checkpoints'}
                    </p>
                </div>

                <button
                    type="button"
                    disabled={
                        disabled
                    }
                    onClick={() =>
                        onEditAssignment(
                            expanded
                                ? null
                                : {
                                    templateId:
                                        option.templateId,
                                    scheduledDateTime:
                                        '',
                                },
                        )
                    }
                    className="shrink-0 rounded-lg border border-gray-300 bg-white px-3 py-1.5 text-xs font-semibold text-gray-700 hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                >
                    {expanded
                        ? 'Cancel'
                        : 'Assign'}
                </button>
            </div>

            {expanded && (
                <div className="mt-3 border-t border-gray-200 pt-3">
                    <label className="block text-xs font-medium text-gray-700">
                        Scheduled date & time
                    </label>

                    <div className="mt-1 flex flex-col gap-2 sm:flex-row">
                        <input
                            type="datetime-local"
                            value={
                                assignment
                                    .scheduledDateTime
                            }
                            onChange={(
                                event,
                            ) =>
                                onEditAssignment({
                                    ...assignment,
                                    scheduledDateTime:
                                        event
                                            .target
                                            .value,
                                })
                            }
                            className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm text-gray-900 outline-none focus:border-gray-500"
                        />

                        <button
                            type="button"
                            disabled={
                                disabled
                            }
                            onClick={
                                onAssign
                            }
                            className="rounded-lg bg-gray-900 px-3 py-2 text-xs font-semibold text-white hover:bg-gray-800 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            {disabled
                                ? 'Assigning...'
                                : 'Add Patrol'}
                        </button>
                    </div>

                    <p className="mt-1 text-[11px] text-gray-500">
                        Optional. Leave blank when the patrol can be performed at any time during the shift. The backend validates that the selected moment falls inside the Shift.
                    </p>
                </div>
            )}
        </div>
    )
}

function AssignedPatrolCard({
    option,
    readOnly,
    disabled,
    onRemove,
}: {
    option: ShiftPatrolOption
    readOnly: boolean
    disabled: boolean
    onRemove: () => void
}) {
    const patrol =
        option.assignedPatrol

    if (!patrol) {
        return null
    }

    const completed =
        patrol.checkpoints.filter(
            (checkpoint) =>
                checkpoint.status ===
                'COMPLETED',
        ).length

    const skipped =
        patrol.checkpoints.filter(
            (checkpoint) =>
                checkpoint.status ===
                'SKIPPED',
        ).length

    const resolved =
        completed +
        skipped

    return (
        <div className="rounded-lg border border-gray-200 p-3">
            <div className="flex items-start justify-between gap-3">
                <div className="min-w-0">
                    <div className="flex flex-wrap items-center gap-2">
                        <p className="text-sm font-semibold text-gray-900">
                            {patrol.name}
                        </p>

                        <StatusBadge
                            status={
                                patrol.status
                            }
                        />
                    </div>

                    {patrol.description && (
                        <p className="mt-1 text-xs text-gray-500">
                            {patrol.description}
                        </p>
                    )}

                    <div className="mt-2 flex flex-wrap gap-x-4 gap-y-1 text-xs text-gray-500">
                        <span>
                            {resolved}/
                            {patrol
                                .checkpoints
                                .length}{' '}
                            resolved
                        </span>

                        {skipped > 0 && (
                            <span className="text-amber-700">
                                {skipped}{' '}
                                skipped
                            </span>
                        )}

                        <span>
                            {patrol.scheduledAt
                                ? `Due ${formatTime(
                                    patrol.scheduledAt,
                                )}`
                                : 'No scheduled time'}
                        </span>
                    </div>
                </div>

                {!readOnly &&
                    patrol.status ===
                        'PENDING' && (
                        <button
                            type="button"
                            disabled={
                                disabled
                            }
                            onClick={
                                onRemove
                            }
                            className="shrink-0 text-xs font-semibold text-red-600 hover:text-red-700 disabled:cursor-not-allowed disabled:opacity-50"
                        >
                            Remove
                        </button>
                    )}
            </div>

            <div className="mt-3 space-y-1.5 border-t border-gray-100 pt-3">
                {[
                    ...patrol.checkpoints,
                ]
                    .sort(
                        (
                            left,
                            right,
                        ) =>
                            left.sortOrder -
                            right.sortOrder,
                    )
                    .map(
                        (
                            checkpoint,
                            index,
                        ) => (
                            <div
                                key={
                                    checkpoint.id
                                }
                                className="flex items-start gap-2 text-xs"
                            >
                                <span className="mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-gray-100 text-[10px] font-semibold text-gray-600">
                                    {index +
                                        1}
                                </span>

                                <div className="min-w-0">
                                    <div className="flex flex-wrap items-center gap-1.5">
                                        <p className="font-medium text-gray-700">
                                            {checkpoint.name}
                                        </p>

                                        {!checkpoint.required && (
                                            <span className="rounded-full bg-gray-100 px-1.5 py-0.5 text-[10px] font-semibold text-gray-600">
                                                Optional
                                            </span>
                                        )}

                                        {checkpoint.requireNote && (
                                            <CheckpointRequirementBadge label="Note" />
                                        )}

                                        {checkpoint.requirePhoto && (
                                            <CheckpointRequirementBadge label="Photo" />
                                        )}

                                        {checkpoint.requireGps && (
                                            <CheckpointRequirementBadge label="GPS" />
                                        )}

                                        {checkpoint.status === 'SKIPPED' && (
                                            <span className="rounded-full bg-amber-50 px-1.5 py-0.5 text-[10px] font-semibold text-amber-700">
                                                Skipped
                                            </span>
                                        )}

                                        {checkpoint.status === 'COMPLETED' && (
                                            <span className="rounded-full bg-emerald-50 px-1.5 py-0.5 text-[10px] font-semibold text-emerald-700">
                                                Completed
                                            </span>
                                        )}
                                    </div>

                                    {checkpoint.instructions && (
                                        <p className="mt-0.5 text-gray-500">
                                            {checkpoint.instructions}
                                        </p>
                                    )}

                                    {checkpoint.completionNote && (
                                        <p className="mt-1 whitespace-pre-wrap rounded-md bg-gray-50 px-2 py-1.5 text-gray-600">
                                            {checkpoint.completionNote}
                                        </p>
                                    )}

                                    {checkpoint.completionLatitude != null &&
                                        checkpoint.completionLongitude != null && (
                                        <p className="mt-1 text-[11px] text-gray-500">
                                            GPS {formatCoordinates(
                                                checkpoint.completionLatitude,
                                                checkpoint.completionLongitude,
                                            )}
                                        </p>
                                    )}

                                    {checkpoint.completedAt && (
                                        <p className="mt-1 text-[11px] text-gray-400">
                                            Resolved {formatTime(checkpoint.completedAt)}
                                        </p>
                                    )}
                                </div>
                            </div>
                        ),
                    )}
            </div>
        </div>
    )
}

function CheckpointRequirementBadge({
    label,
}: {
    label: string
}) {
    return (
        <span className="rounded-full bg-blue-50 px-1.5 py-0.5 text-[10px] font-semibold text-blue-700">
            {label}
        </span>
    )
}

function formatCoordinates(
    latitude: number,
    longitude: number,
) {
    return `${latitude.toFixed(6)}, ${longitude.toFixed(6)}`
}

function StatusBadge({
    status,
}: {
    status:
        'PENDING' |
        'IN_PROGRESS' |
        'COMPLETED'
}) {
    const label =
        status === 'IN_PROGRESS'
            ? 'In Progress'
            : status === 'COMPLETED'
                ? 'Completed'
                : 'Pending'

    return (
        <span className="rounded-full bg-gray-100 px-2 py-0.5 text-[11px] font-medium text-gray-700">
            {label}
        </span>
    )
}

/**
 * `datetime-local` intentionally has no timezone. The browser interprets the
 * admin's entered local date/time and sends the backend an absolute ISO value.
 * The backend is still authoritative and validates it against the Shift window
 * using the Location timezone.
 */
function localDateTimeToIso(
    value: string,
): string | null {
    if (!value) {
        return null
    }

    const date =
        new Date(
            value,
        )

    if (
        Number.isNaN(
            date.getTime(),
        )
    ) {
        return null
    }

    return date.toISOString()
}

function formatTime(
    value: string,
) {
    return new Intl.DateTimeFormat(
        undefined,
        {
            hour: 'numeric',
            minute: '2-digit',
        },
    ).format(
        new Date(
            value,
        ),
    )
}
