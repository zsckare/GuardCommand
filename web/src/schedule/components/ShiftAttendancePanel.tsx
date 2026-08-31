import type {
    ShiftAttendanceAction,
    ShiftAttendanceEvent,
    ShiftAttendanceSource,
} from '../types'

import {
    useShiftAttendanceHistory,
} from '../hooks/useShiftAttendanceHistory'

type ShiftAttendancePanelProps = {
    shiftId: string
}

/**
 * Read-only Attendance audit shown inside the Shift details modal.
 *
 * Operational actions intentionally do not live here. Clock In, Clock Out,
 * Confirm Shift and Cancel Shift remain in the Shift card context menu.
 */
export function ShiftAttendancePanel({
    shiftId,
}: ShiftAttendancePanelProps) {
    const attendanceQuery =
        useShiftAttendanceHistory(
            shiftId,
        )

    return (
        <section className="rounded-xl border border-gray-200 bg-white p-4">
            <div>
                <h3 className="text-sm font-semibold text-gray-900">
                    Attendance
                </h3>

                <p className="mt-1 text-xs text-gray-500">
                    Immutable Clock In and Clock Out audit for this Shift.
                </p>
            </div>

            {attendanceQuery.isPending && (
                <div className="mt-4 rounded-lg bg-gray-50 px-4 py-3 text-sm text-gray-500">
                    Loading attendance...
                </div>
            )}

            {attendanceQuery.isError && (
                <div className="mt-4 rounded-lg border border-red-200 bg-red-50 px-4 py-3">
                    <p className="text-sm font-medium text-red-700">
                        Attendance history could not be loaded.
                    </p>

                    <button
                        type="button"
                        onClick={() => {
                            void attendanceQuery.refetch()
                        }}
                        className="mt-2 text-xs font-semibold text-red-700 underline underline-offset-2"
                    >
                        Try again
                    </button>
                </div>
            )}

            {attendanceQuery.isSuccess &&
                attendanceQuery.data.events.length === 0 && (
                    <div className="mt-4 rounded-lg bg-gray-50 px-4 py-3">
                        <p className="text-sm text-gray-600">
                            No attendance has been recorded for this Shift yet.
                        </p>
                    </div>
                )}

            {attendanceQuery.isSuccess &&
                attendanceQuery.data.events.length > 0 && (
                    <div className="mt-4 divide-y divide-gray-100 rounded-lg border border-gray-200">
                        {attendanceQuery.data.events.map(
                            (event) => (
                                <AttendanceEventRow
                                    key={event.id}
                                    event={event}
                                />
                            ),
                        )}
                    </div>
                )}
        </section>
    )
}

type AttendanceEventRowProps = {
    event: ShiftAttendanceEvent
}

/**
 * Renders one attendance event using effective time as the primary timestamp.
 * recordedAt is shown only when it differs from the effective attendance time,
 * which is particularly important for historical Confirm Shift operations.
 */
function AttendanceEventRow({
    event,
}: AttendanceEventRowProps) {
    const showRecordedAt =
        event.recordedAt !==
        event.effectiveAt

    return (
        <div className="p-4">
            <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                    <p className="text-sm font-semibold text-gray-900">
                        {getActionLabel(
                            event.action,
                        )}
                    </p>

                    <p className="mt-1 text-sm text-gray-700">
                        {formatUtcDateTime(
                            event.effectiveAt,
                        )}
                    </p>
                </div>

                <span className="rounded-full bg-gray-100 px-2.5 py-1 text-xs font-medium text-gray-700">
                    {getSourceLabel(
                        event.source,
                    )}
                </span>
            </div>

            <div className="mt-3 space-y-1 text-xs text-gray-500">
                <p>
                    Performed by{' '}
                    <span className="font-medium text-gray-700">
                        {getPerformedByLabel(
                            event,
                        )}
                    </span>
                </p>

                {showRecordedAt && (
                    <p>
                        Recorded{' '}
                        <span className="font-medium text-gray-700">
                            {formatUtcDateTime(
                                event.recordedAt,
                            )}
                        </span>
                    </p>
                )}
            </div>
        </div>
    )
}

function getActionLabel(
    action: ShiftAttendanceAction,
): string {
    switch (action) {
        case 'CLOCK_IN':
            return 'Clock In'

        case 'CLOCK_OUT':
            return 'Clock Out'
    }
}

function getSourceLabel(
    source: ShiftAttendanceSource,
): string {
    switch (source) {
        case 'MOBILE_APP':
            return 'Mobile App'

        case 'WEB_SCHEDULE':
            return 'Schedule'

        case 'WEB_SCHEDULE_CONFIRMATION':
            return 'Confirmed from Schedule'

        case 'WEB_LIVE_OPERATIONS':
            return 'Live Operations'

        case 'ADMIN_API':
            return 'Admin API'
    }
}

function getPerformedByLabel(
    event: ShiftAttendanceEvent,
): string {
    const name =
        event.performedByName
            ?.trim()

    if (name) {
        return name
    }

    if (
        event.performedByEmployeeNumber
    ) {
        return event
            .performedByEmployeeNumber
    }

    return 'Unknown employee'
}

/**
 * Attendance timestamps are returned as UTC ISO-8601 instants. Date converts
 * them to the browser's local timezone, which is appropriate for the current
 * administrative Schedule UI.
 */
function formatUtcDateTime(
    value: string,
): string {
    const date =
        new Date(
            value,
        )

    if (
        Number.isNaN(
            date.getTime(),
        )
    ) {
        return value
    }

    return new Intl.DateTimeFormat(
        undefined,
        {
            year: 'numeric',
            month: 'short',
            day: 'numeric',
            hour: 'numeric',
            minute: '2-digit',
        },
    ).format(
        date,
    )
}
