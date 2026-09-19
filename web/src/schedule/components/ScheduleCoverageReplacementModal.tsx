import {
    useMemo,
    useState,
} from 'react'

import type {
    CoverageBoardItem,
} from '../../operations/coverage/types'

import {
    useAssignCoverageReplacement,
    useAssignUnassignedShift,
    useReplacementCandidates,
} from '../../operations/coverage/hooks/useCoverage'

import type {
    Shift,
} from '../types'

type ScheduleCoverageReplacementModalProps = {
    shift: Shift
    coverageCase: CoverageBoardItem | null
    useMilitaryTime?: boolean
    onClose: () => void
    onAssigned: () => void | Promise<void>
}

/**
 * Resolves an operational Coverage need directly from Schedule.
 *
 * Candidate eligibility comes entirely from the Coverage backend so this
 * surface uses the shared Eligibility Engine: availability, schedule conflicts,
 * credentials, training and projected weekly overtime. Eligible candidates are
 * ordered by operational fit; assignment is always a supervisor decision.
 */
export function ScheduleCoverageReplacementModal({
    shift,
    coverageCase,
    useMilitaryTime = false,
    onClose,
    onAssigned,
}: ScheduleCoverageReplacementModalProps) {
    const candidatesQuery =
        useReplacementCandidates(
            shift.id,
        )

    const assignReplacement =
        useAssignCoverageReplacement()

    const assignUnassigned =
        useAssignUnassignedShift()

    const [
        employeeSearch,
        setEmployeeSearch,
    ] = useState('')

    const [
        selectedEmployeeId,
        setSelectedEmployeeId,
    ] = useState<string | null>(
        null,
    )

    const candidates =
        candidatesQuery.data ?? []

    const filteredCandidates =
        useMemo(
            () => {
                const search =
                    employeeSearch
                        .trim()
                        .toLowerCase()

                if (!search) {
                    return candidates
                }

                return candidates.filter(
                    (candidate) =>
                        [
                            candidate.firstName,
                            candidate.lastName,
                            candidate.employeeNumber,
                        ]
                            .join(' ')
                            .toLowerCase()
                            .includes(search),
                )
            },
            [
                candidates,
                employeeSearch,
            ],
        )

    const selectedCandidate =
        candidates.find(
            (candidate) =>
                candidate.employeeId ===
                selectedEmployeeId,
        ) ?? null

    const isSubmitting =
        assignReplacement.isPending ||
        assignUnassigned.isPending

    const hasAssignmentError =
        assignReplacement.isError ||
        assignUnassigned.isError

    const coverageReason =
        coverageCase?.reason ??
        (shift.employeeId == null
            ? 'UNASSIGNED'
            : null)

    async function handleAssign() {
        if (
            !selectedCandidate ||
            !selectedCandidate.available ||
            isSubmitting
        ) {
            return
        }

        try {
            if (coverageCase?.id) {
                await assignReplacement
                    .mutateAsync({
                        coverageCaseId:
                            coverageCase.id,
                        request: {
                            replacementEmployeeId:
                                selectedCandidate.employeeId,
                        },
                    })
            } else if (
                shift.employeeId == null
            ) {
                /*
                 * Unassigned Shifts are represented as implicit Coverage rows.
                 * The backend creates/completes the Coverage workflow and
                 * updates the Shift assignment atomically.
                 */
                await assignUnassigned
                    .mutateAsync({
                        shiftId:
                            shift.id,
                        replacementEmployeeId:
                            selectedCandidate.employeeId,
                    })
            } else {
                return
            }

            await onAssigned()
        } catch {
            /*
             * Mutation state is rendered below. The Coverage backend remains
             * authoritative if the Case or candidate changed concurrently.
             */
        }
    }

    return (
        <div className="fixed inset-0 z-[90] flex items-center justify-center bg-black/30 p-4">
            <div className="flex max-h-[85vh] w-full max-w-xl flex-col overflow-hidden rounded-xl bg-white shadow-2xl">
                <div className="border-b border-gray-200 px-5 py-4">
                    <div className="flex items-start justify-between gap-4">
                        <div>
                            <h2 className="text-lg font-semibold text-gray-900">
                                Find Replacement
                            </h2>

                            <p className="mt-1 text-sm text-gray-500">
                                Resolve this Shift through Dispatch / Coverage.
                            </p>
                        </div>

                        {coverageReason && (
                            <span className="rounded-full bg-amber-50 px-2.5 py-1 text-xs font-medium text-amber-700">
                                {formatCoverageReason(
                                    coverageReason,
                                )}
                            </span>
                        )}
                    </div>
                </div>

                <div className="space-y-4 overflow-y-auto p-5">
                    <div className="rounded-lg border border-gray-200 bg-gray-50 p-3">
                        <p className="text-xs font-medium uppercase tracking-wide text-gray-500">
                            Shift
                        </p>

                        <p className="mt-1 text-sm font-medium text-gray-900">
                            {formatScheduleDateTime(
                                shift.startLocalDateTime,
                                useMilitaryTime,
                            )}
                            {' – '}
                            {formatScheduleTime(
                                shift.endLocalDateTime,
                                useMilitaryTime,
                            )}
                        </p>
                    </div>

                    <div>
                        <label
                            htmlFor="coverage-employee-search"
                            className="text-sm font-medium text-gray-700"
                        >
                            Replacement Employee
                        </label>

                        <input
                            id="coverage-employee-search"
                            type="text"
                            value={
                                employeeSearch
                            }
                            onChange={(event) => {
                                setEmployeeSearch(
                                    event.target.value,
                                )
                            }}
                            placeholder="Search by name or employee number"
                            className="mt-2 w-full rounded-lg border border-gray-300 px-3 py-2 text-sm text-gray-900 outline-none focus:border-gray-500"
                        />
                    </div>

                    <div className="max-h-80 overflow-y-auto rounded-lg border border-gray-200">
                        {candidatesQuery.isLoading && (
                            <div className="px-4 py-6 text-center text-sm text-gray-500">
                                Loading replacement candidates...
                            </div>
                        )}

                        {candidatesQuery.isError && (
                            <div className="px-4 py-6 text-center text-sm text-red-600">
                                Unable to load replacement candidates.
                            </div>
                        )}

                        {!candidatesQuery.isLoading &&
                            !candidatesQuery.isError &&
                            filteredCandidates.length ===
                                0 && (
                                <div className="px-4 py-6 text-center text-sm text-gray-500">
                                    No replacement candidates found.
                                </div>
                            )}

                        {filteredCandidates.map(
                            (candidate) => {
                                const selected =
                                    candidate.employeeId ===
                                    selectedEmployeeId

                                return (
                                    <button
                                        key={
                                            candidate.employeeId
                                        }
                                        type="button"
                                        disabled={
                                            !candidate.available ||
                                            isSubmitting
                                        }
                                        onClick={() => {
                                            setSelectedEmployeeId(
                                                candidate.employeeId,
                                            )
                                        }}
                                        className={[
                                            'flex w-full items-start justify-between gap-4 border-b border-gray-100 px-4 py-3 text-left last:border-b-0',
                                            'disabled:cursor-not-allowed',
                                            selected
                                                ? 'bg-gray-100'
                                                : candidate.available
                                                    ? 'hover:bg-gray-50'
                                                    : 'bg-gray-50 opacity-60',
                                        ].join(' ')}
                                    >
                                        <div>
                                            <p className="text-sm font-medium text-gray-900">
                                                {candidate.firstName}{' '}
                                                {candidate.lastName}
                                            </p>

                                            <p className="mt-0.5 text-xs text-gray-500">
                                                {candidate.employeeNumber}
                                            </p>

                                            <div className="mt-1 flex flex-wrap gap-1.5">
                                                {candidate.projectedWeeklyHours && (
                                                    <span className="rounded bg-gray-100 px-1.5 py-0.5 text-[11px] text-gray-600">
                                                        {candidate.projectedWeeklyHours} projected hrs
                                                    </span>
                                                )}

                                                {candidate.eligibilityReasons.map((reason) => (
                                                    <span
                                                        key={reason.code}
                                                        title={reason.message}
                                                        className={[
                                                            'rounded px-1.5 py-0.5 text-[11px] font-medium',
                                                            reason.blocking
                                                                ? 'bg-red-50 text-red-700'
                                                                : 'bg-amber-50 text-amber-700',
                                                        ].join(' ')}
                                                    >
                                                        {formatEligibilityReason(reason.code)}
                                                    </span>
                                                ))}
                                            </div>

                                            {candidate.eligibilityReasons.length > 0 && (
                                                <div className="mt-1.5 space-y-0.5">
                                                    {candidate.eligibilityReasons.map((reason) => (
                                                        <p
                                                            key={`${reason.code}-detail`}
                                                            className={[
                                                                'text-xs',
                                                                reason.blocking
                                                                    ? 'text-red-600'
                                                                    : 'text-amber-700',
                                                            ].join(' ')}
                                                        >
                                                            {reason.message}
                                                        </p>
                                                    ))}
                                                </div>
                                            )}
                                        </div>

                                        <span
                                            className={[
                                                'mt-0.5 rounded-full px-2 py-1 text-[11px] font-medium',
                                                candidate.available
                                                    ? 'bg-green-50 text-green-700'
                                                    : 'bg-red-50 text-red-700',
                                            ].join(' ')}
                                        >
                                            {candidate.available
                                                ? selected
                                                    ? 'Selected'
                                                    : 'Available'
                                                : 'Unavailable'}
                                        </span>
                                    </button>
                                )
                            },
                        )}
                    </div>

                    {hasAssignmentError && (
                        <div className="rounded-lg bg-red-50 p-3 text-sm text-red-700">
                            The replacement could not be assigned. Eligibility or the Coverage Case may have changed; refresh the candidates and try again.
                        </div>
                    )}
                </div>

                <div className="flex justify-end gap-3 border-t border-gray-200 p-5">
                    <button
                        type="button"
                        disabled={
                            isSubmitting
                        }
                        onClick={
                            onClose
                        }
                        className="rounded-lg border border-gray-300 bg-white px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 disabled:opacity-50"
                    >
                        Cancel
                    </button>

                    <button
                        type="button"
                        disabled={
                            !selectedCandidate?.available ||
                            isSubmitting
                        }
                        onClick={
                            handleAssign
                        }
                        className="rounded-lg bg-gray-900 px-4 py-2 text-sm font-medium text-white disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {isSubmitting
                            ? 'Assigning...'
                            : 'Assign Replacement'}
                    </button>
                </div>
            </div>
        </div>
    )
}

function formatEligibilityReason(
    code: string,
): string {
    switch (code) {
        case 'UNAVAILABLE':
            return 'Unavailable'
        case 'SCHEDULE_CONFLICT':
            return 'Schedule conflict'
        case 'PROJECTED_OVERTIME':
            return 'OT risk'
        case 'CREDENTIAL_REQUIRED':
            return 'Credential required'
        case 'TRAINING_REQUIRED':
            return 'Training required'
        case 'EMPLOYEE_INACTIVE':
            return 'Inactive'
        default:
            return code
                .toLowerCase()
                .replaceAll('_', ' ')
                .replace(/^./, (value) => value.toUpperCase())
    }
}

function formatCoverageReason(
    reason: string,
): string {
    switch (reason) {
        case 'CALL_OUT':
            return 'Call Out'
        case 'REPLACEMENT_REQUIRED':
            return 'Replacement Required'
        case 'UNASSIGNED':
            return 'Unassigned'
        default:
            return reason
    }
}

function formatScheduleDateTime(
    value: string,
    useMilitaryTime: boolean,
): string {
    const dateValue =
        value.substring(
            0,
            10,
        )

    const date =
        new Date(
            `${dateValue}T12:00:00`,
        )

    const dateLabel =
        Number.isNaN(date.getTime())
            ? dateValue
            : new Intl.DateTimeFormat(
                'en-US',
                {
                    month: 'short',
                    day: 'numeric',
                },
            ).format(date)

    return `${dateLabel}, ${formatScheduleTime(
        value,
        useMilitaryTime,
    )}`
}

function formatScheduleTime(
    value: string,
    useMilitaryTime: boolean,
): string {
    const time =
        value.includes('T')
            ? value.split('T')[1]
            : value

    const match =
        /^(\d{2}):(\d{2})/
            .exec(time)

    if (!match) {
        return value
    }

    const hour = Number(match[1])
    const minute = match[2]

    if (useMilitaryTime) {
        return `${String(hour).padStart(2, '0')}${minute}`
    }

    const period = hour >= 12 ? 'PM' : 'AM'
    const displayHour = hour % 12 || 12

    return `${String(displayHour).padStart(2, '0')}:${minute} ${period}`
}
