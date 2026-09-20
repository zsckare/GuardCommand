// src/schedule/pages/SchedulePage.tsx

import {
    useEffect,
    useState,
} from 'react'

import {
    ScheduleToolbar,
} from '../components/ScheduleToolbar'

import {
    ScheduleHealthPanel,
} from '../components/ScheduleHealthPanel'

import {
    ScheduleGrid,
    type ScheduleCreateShiftContext,
    type ScheduleMoveShiftContext,
} from '../components/ScheduleGrid'

import {
    EditShiftModal,
    type EditShiftFormValue,
} from '../components/EditShiftModal'

import {
    ReassignShiftModal,
} from '../components/ReassignShiftModal'

import {
    ScheduleCoverageReplacementModal,
} from '../components/ScheduleCoverageReplacementModal'

import {
    useUpdateShift,
} from '../hooks/useUpdateShift'

import {
    CreateShiftModal,
    type CreateShiftFormValue,
    type CreateShiftBreakFormValue,
} from '../components/CreateShiftModal'

import {
    useScheduleView,
} from '../hooks/useScheduleView'

import {
    useScheduleRange,
} from '../hooks/useScheduleRange'

import {
    useShifts,
} from '../hooks/useShifts'

import {
    useScheduleGeneralSettings,
} from '../settings/hooks/useScheduleGeneralSettings'

import {
    toLocalDateTimeString,
} from '../utils/dateTime'

import {
    useBranches,
} from '../../branches/hooks/useBranches'

import {
    useEmployees,
} from '../../employees/hooks/useEmployees'

import {
    useClients,
} from '../../clients/hooks/useClients'

import {
    useBranchLocations,
} from '../../locations/hooks/useLocations'

import {
    useBranchSites,
} from '../../sites/hooks/useSites'

import {
    usePublishScheduleWeek,
} from '../hooks/usePublishScheduleWeek'

import {
    useUnpublishScheduleWeek,
} from '../hooks/useUnpublishScheduleWeek'

import {
    useScheduleWeekState,
} from '../hooks/useScheduleWeekState'

import {
    useScheduleRealtime,
} from '../hooks/useScheduleRealtime'

import {
    useCreateShift,
} from '../hooks/useCreateShift'

import {
    useCreateShiftSeries,
} from '../hooks/useCreateShiftSeries'

import {
    previewShiftSeries,
    previewFutureShiftSeries,
    type CreateShiftSeriesRequest,
    type UpdateFutureShiftSeriesRequest,
} from '../api/shiftSeries'

import {
    useShiftSeries,
} from '../hooks/useShiftSeries'

import {
    useUpdateFutureShiftSeries,
} from '../hooks/useUpdateFutureShiftSeries'

import type {
    Shift,
} from '../types'

import {
    useCancelShift,
} from '../hooks/useCancelShift'

import {
    useClockInShift,
    useClockOutShift,
    useConfirmShift,
} from '../hooks/useShiftAttendanceActions'

import { getApiErrorMessage } from '../api/getApiErrorMessage'

import { preflightScheduleWeek } from '../api/schedulingV2'
import { SchedulingV2Panel } from '../components/SchedulingV2Panel'

import {
    checkShiftConflict,
} from '../api/shifts'

import {
    employeesApi,
} from '../../employees/api/employeesApi'

import {
    useFeedback,
} from '../../components/ui/FeedbackProvider'

import {
    assignShiftTaskGroup,
} from '../api/shiftTaskGroups'

import {
    createShiftTask,
} from '../api/shiftTasks'

import {
    useOpenCoverageCases,
} from '../../operations/coverage/hooks/useCoverage'

import type {
    CoverageBoardItem,
} from '../../operations/coverage/types'



/*
 * Stores the last Branch selected in Schedule for this browser.
 *
 * The stored value is validated against the Branches currently
 * available to the user before it is restored.
 */
const SCHEDULE_LAST_BRANCH_KEY =
    'guardcommand.schedule.lastBranchId'


export function SchedulePage() {

    const {
        notify,
        confirm,
    } = useFeedback()

    const schedule =
        useScheduleView()

    const realtime =
        useScheduleRealtime(
            schedule.selectedBranchId,
        )

    const createShift =
        useCreateShift()

    const createShiftSeries =
        useCreateShiftSeries()

    const updateShift =
        useUpdateShift()

    const updateFutureShiftSeries =
        useUpdateFutureShiftSeries()

    const cancelShift =
        useCancelShift()

    const clockInShift =
        useClockInShift()

    const clockOutShift =
        useClockOutShift()

    const confirmShift =
        useConfirmShift()

    const publishScheduleWeek =
        usePublishScheduleWeek()

    const unpublishScheduleWeek =
        useUnpublishScheduleWeek()

    /*
     * ------------------------------------------------
     * Branches
     * ------------------------------------------------
     */

    const branchesQuery =
        useBranches()

    const branches =
        branchesQuery.data ??
        []

    /*
     * Restore the last Branch selected in Schedule.
     *
     * The saved Branch is only restored when it still exists in
     * the Branches available to the current user. This prevents a
     * stale localStorage value from selecting a Branch the user can
     * no longer access.
     *
     * When there is no valid saved Branch, Schedule falls back to
     * the first available Branch, preserving the previous behavior.
     */
    useEffect(
        () => {

            if (
                schedule.selectedBranchId !=
                null
            ) {
                return
            }

            if (branches.length === 0) {
                return
            }

            const savedBranchId =
                window.localStorage.getItem(
                    SCHEDULE_LAST_BRANCH_KEY,
                )

            const savedBranch =
                savedBranchId
                    ? branches.find(
                        (branch) =>
                            branch.id ===
                            savedBranchId,
                    )
                    : undefined

            const branchToSelect =
                savedBranch ??
                branches[0]

            schedule.changeBranch(
                branchToSelect.id,
            )
        },
        [
            branches,
            schedule.selectedBranchId,
        ],
    )

    /*
     * Persist every valid Branch selection.
     *
     * We wait until the Branch catalog is available and confirm the
     * selected ID belongs to it before writing to localStorage.
     */
    useEffect(
        () => {

            const selectedBranchId =
                schedule.selectedBranchId

            if (!selectedBranchId) {
                return
            }

            const branchIsAvailable =
                branches.some(
                    (branch) =>
                        branch.id ===
                        selectedBranchId,
                )

            if (!branchIsAvailable) {
                return
            }

            window.localStorage.setItem(
                SCHEDULE_LAST_BRANCH_KEY,
                selectedBranchId,
            )
        },
        [
            branches,
            schedule.selectedBranchId,
        ],
    )

    /*
     * ------------------------------------------------
     * Employees
     * ------------------------------------------------
     *
     * Only employees with access to the selected
     * Branch are loaded.
     */

    const employeesQuery =
        useEmployees(
            schedule.selectedBranchId ??
            undefined,
        )

    const employees =
        employeesQuery.data ??
        []

    /*
     * ------------------------------------------------
     * Schedule Grouping Catalogs
     * ------------------------------------------------
     *
     * These collections are loaded for the selected
     * Branch so ScheduleGrid can group Shifts by
     * Client, Location or Site without issuing
     * additional requests per row.
     */

    const clientsQuery =
        useClients()

    const clients =
        (
            clientsQuery.data ??
            []
        ).filter(
            (client) =>
                !schedule.selectedBranchId ||
                client.branchId ===
                schedule.selectedBranchId,
        )

    const locationsQuery =
        useBranchLocations(
            schedule.selectedBranchId ??
            '',
        )

    const locations =
        locationsQuery.data ??
        []

    const sitesQuery =
        useBranchSites(
            schedule.selectedBranchId ??
            '',
        )

    const sites =
        sitesQuery.data ??
        []

    /*
     * ------------------------------------------------
     * Schedule Settings
     * ------------------------------------------------
     */

    const settingsQuery =
        useScheduleGeneralSettings()

    const settings =
        settingsQuery.data

    /*
     * ------------------------------------------------
     * Create Shift Context
     * ------------------------------------------------
     *
     * This is populated by ScheduleGrid when the
     * user double-clicks a Schedule cell.
     */

    const [
        createShiftContext,
        setCreateShiftContext,
    ] = useState<
        ScheduleCreateShiftContext |
        null
    >(
        null,
    )

    /*
     * ------------------------------------------------
     * Edit Shift
     * ------------------------------------------------
     */

    const [
        editShift,
        setEditShift,
    ] = useState<Shift | null>(
        null,
    )

    /*
     * ------------------------------------------------
     * Quick Employee Reassignment
     * ------------------------------------------------
     *
     * Kept separate from the full Edit Shift modal because this action only
     * changes the Employee assignment and preserves every other Shift field.
     */
    const [
        reassignShift,
        setReassignShift,
    ] = useState<Shift | null>(
        null,
    )

    /*
     * ------------------------------------------------
     * Schedule -> Coverage
     * ------------------------------------------------
     *
     * Selected Shift whose operational Coverage need is being resolved.
     */
    const [
        coverageShift,
        setCoverageShift,
    ] = useState<Shift | null>(
        null,
    )

    const shiftSeriesQuery =
        useShiftSeries(
            editShift
                ?.shiftSeriesId ??
            null,
        )

    const [
        concurrentEditChange,
        setConcurrentEditChange,
    ] = useState<
        'UPDATED' |
        'CANCELLED' |
        null
    >(
        null,
    )

    const [
        editOpenedAtRealtimeSequence,
        setEditOpenedAtRealtimeSequence,
    ] = useState(
        0,
    )

    /*
     * ------------------------------------------------
     * Visible Schedule Range
     * ------------------------------------------------
     *
     * The UI only uses weekStartDay.
     *
     * weekStartTime remains an internal business
     * setting and does not affect how the calendar
     * is visually divided.
     */

    const range =
        useScheduleRange({
            selectedDate:
                schedule.selectedDate,

            viewMode:
                schedule.viewMode,

            weekStartDay:
                settings?.weekStartDay ??
                'MONDAY',
        })

    /*
     * The Schedule API works with LocalDateTime,
     * therefore we intentionally do NOT use
     * Date.toISOString().
     */

    const from =
        toLocalDateTimeString(
            range.start,
        )

    const to =
        toLocalDateTimeString(
            range.end,
        )

    /*
     * ------------------------------------------------
     * Schedule Week State
     * ------------------------------------------------
     *
     * Use noon on the first visible day as the
     * reference point for the operational week.
     *
     * Using 00:00 could resolve to the previous
     * operational week when weekStartTime is
     * later than midnight.
     */

    const weekReferenceDate =
        new Date(
            range.start,
        )

    weekReferenceDate.setHours(
        12,
        0,
        0,
        0,
    )

    const weekStateLocalDateTime =
        toLocalDateTimeString(
            weekReferenceDate,
        )

    const weekStateQuery =
        useScheduleWeekState({
            branchId:
                schedule.selectedBranchId,

            localDateTime:
                weekStateLocalDateTime,
        })

    const isWeekPublished =
        weekStateQuery.data
            ?.published ??
        false

    /*
     * ------------------------------------------------
     * Shifts
     * ------------------------------------------------
     */

    const shiftsQuery =
        useShifts({
            branchId:
                schedule.selectedBranchId,

            from,

            to,
        })

    const shifts =
        shiftsQuery.data ??
        []

    /*
     * Coverage is loaded once for Schedule so Shift cards can identify both
     * implicit UNASSIGNED work and persisted CALL_OUT / REPLACEMENT_REQUIRED
     * cases without issuing a request per card.
     */
    const coverageQuery =
        useOpenCoverageCases()

    const openCoverageCases =
        coverageQuery.data ??
        []

    const coverageShiftIds =
        openCoverageCases.map(
            (coverageCase) =>
                coverageCase.shiftId,
        )

    const activeShiftCount =
        shifts.filter(
            (shift) =>
                shift.lifecycleStatus !==
                'CANCELLED',
        ).length

    /*
     * ------------------------------------------------
     * Concurrent Edit Detection
     * ------------------------------------------------
     *
     * The grid is refreshed normally by realtime.
     * The open form intentionally keeps its original
     * snapshot until the user chooses to reload.
     */

    useEffect(
        () => {

            const event =
                realtime.lastEvent

            if (
                !editShift ||
                !event ||
                realtime.eventSequence <=
                    editOpenedAtRealtimeSequence ||
                event.shiftId !==
                    editShift.id
            ) {
                return
            }

            if (
                event.type ===
                    'SHIFT_UPDATED'
            ) {
                setConcurrentEditChange(
                    'UPDATED',
                )
            }

            if (
                event.type ===
                    'SHIFT_CANCELLED'
            ) {
                setConcurrentEditChange(
                    'CANCELLED',
                )
            }
        },
        [
            realtime.eventSequence,
            realtime.lastEvent,
            editShift,
            editOpenedAtRealtimeSequence,
        ],
    )

    /*
     * ------------------------------------------------
     * Realtime Break Activity Sync
     * ------------------------------------------------
     *
     * Break clocks are operational activity, not a form edit.
     * When mobile starts/ends a break, the shifts query refreshes.
     * If the editor is open, replace its snapshot with the refreshed
     * Shift so Break Activity updates immediately without showing the
     * concurrent-edit warning.
     */
    useEffect(
        () => {
            const event =
                realtime.lastEvent

            if (
                !editShift ||
                !event ||
                event.type !==
                    'SHIFT_BREAK_UPDATED' ||
                event.shiftId !==
                    editShift.id
            ) {
                return
            }

            const latestShift =
                shifts.find(
                    (shift) =>
                        shift.id ===
                        editShift.id,
                )

            if (!latestShift) {
                return
            }

            setEditShift(
                latestShift,
            )
        },
        [
            shifts,
            realtime.eventSequence,
            realtime.lastEvent,
            editShift,
        ],
    )

    function handleReloadEditShift() {

        if (!editShift) {
            return
        }

        const latestShift =
            shifts.find(
                (shift) =>
                    shift.id ===
                    editShift.id,
            )

        /*
         * A cancelled shift may no longer be part of
         * the visible query result. In that case the
         * safest action is to close the stale editor.
         */

        if (
            !latestShift ||
            latestShift.lifecycleStatus ===
                'CANCELLED'
        ) {
            updateShift.reset()
            cancelShift.reset()

            setConcurrentEditChange(
                null,
            )

            setEditShift(
                null,
            )

            return
        }

        updateShift.reset()
        cancelShift.reset()

        setEditShift(
            latestShift,
        )

        setConcurrentEditChange(
            null,
        )

        setEditOpenedAtRealtimeSequence(
            realtime.eventSequence,
        )
    }

    /*
     * ------------------------------------------------
     * Edit Shift
     * ------------------------------------------------
     */

    async function handleEditShiftSubmit(
        value:
            EditShiftFormValue,

        scope:
            'THIS_SHIFT' |
            'THIS_AND_FUTURE',
    ) {

        if (!editShift) {
            return
        }

        if (
            scope ===
                'THIS_AND_FUTURE' &&
            editShift.shiftSeriesId
        ) {
            const recurrence =
                value.recurrence

            if (!recurrence) {
                return
            }

            const request:
                UpdateFutureShiftSeriesRequest = {
                selectedShiftId:
                    editShift.id,

                selectedShiftVersion:
                    editShift.version,

                branchId:
                    value.branchId,

                clientId:
                    value.clientId,

                locationId:
                    value.locationId,

                siteId:
                    value.siteId,

                employeeId:
                    value.employeeId,

                endDate:
                    recurrence.endDate,

                startTime:
                    value.startTime,

                endTime:
                    value.endTime,

                daysOfWeek:
                    recurrence.daysOfWeek,

                billableOt:
                    value.billableOt,

                billableOnly:
                    value.billableOnly,

                notes:
                    value.notes,

                breaks:
                    value.breaks.map(
                        (breakItem) => ({
                            breakTypeId:
                                breakItem.breakTypeId,

                            startTime:
                                breakItem.startTime,

                            durationMinutes:
                                breakItem.durationMinutes,
                        }),
                    ),

                allowWarnings:
                    false,
            }

            try {
                const preview =
                    await previewFutureShiftSeries(
                        editShift.shiftSeriesId,
                        request,
                    )

                let allowWarnings =
                    false

                if (
                    preview.warnings.length >
                    0
                ) {
                    const details =
                        preview.warnings
                            .slice(
                                0,
                                8,
                            )
                            .map(
                                (warning) => {
                                    const reasons =
                                        [
                                            warning.unavailable
                                                ? 'Unavailable'
                                                : null,

                                            warning.scheduleConflict
                                                ? 'Schedule conflict'
                                                : null,
                                        ]
                                            .filter(
                                                Boolean,
                                            )
                                            .join(
                                                ', ',
                                            )

                                    return `${formatSeriesWarningDate(
                                        warning.date,
                                    )}: ${reasons}`
                                },
                            )

                    if (
                        preview.warnings.length >
                        details.length
                    ) {
                        details.push(
                            `+${
                                preview.warnings.length -
                                details.length
                            } more warning(s)`,
                        )
                    }

                    const confirmed =
                        await confirm({
                            title:
                                'Update this and future shifts?',

                            description:
                                `${preview.occurrenceCount} future occurrence(s) will replace the current series from this shift forward. ${preview.warnings.length} occurrence(s) have scheduling warnings.`,

                            confirmLabel:
                                'Update Anyway',

                            cancelLabel:
                                'Review Changes',

                            tone:
                                'danger',

                            details,
                        })

                    if (!confirmed) {
                        return
                    }

                    allowWarnings =
                        true
                } else {
                    const confirmed =
                        await confirm({
                            title:
                                'Update this and future shifts?',

                            description:
                                `${preview.occurrenceCount} occurrence(s) will replace the current series from this shift forward. Earlier shifts will not be changed.`,

                            confirmLabel:
                                'Update Future Shifts',

                            cancelLabel:
                                'Cancel',
                        })

                    if (!confirmed) {
                        return
                    }
                }

                const result =
                    await updateFutureShiftSeries
                        .mutateAsync({
                            seriesId:
                                editShift.shiftSeriesId,

                            request: {
                                ...request,
                                allowWarnings,
                            },
                        })

                updateShift.reset()
                updateFutureShiftSeries.reset()
                cancelShift.reset()

                setConcurrentEditChange(
                    null,
                )

                setEditShift(
                    null,
                )

                notify({
                    tone:
                        'success',

                    title:
                        'Recurring shifts updated',

                    message:
                        `${result.shifts.length} shift(s) were created from this occurrence forward.`,
                })
            } catch (
                error
            ) {
                notify({
                    tone:
                        'error',

                    title:
                        'Unable to update recurring shifts',

                    message:
                        getApiErrorMessage(
                            error,
                            'The recurring shifts could not be updated.',
                        ),
                })
            }

            return
        }

        const startLocalDateTime =
            `${value.date}T${value.startTime}:00`

        const startDate =
            new Date(
                `${value.date}T${value.startTime}:00`,
            )

        const endDate =
            new Date(
                `${value.date}T${value.endTime}:00`,
            )

        /*
         * Overnight Shift.
         */

        if (
            endDate <=
            startDate
        ) {

            endDate.setDate(
                endDate.getDate() +
                1,
            )
        }

        const endLocalDateTime =
            toLocalDateTimeString(
                endDate,
            )

        const breaks =
            value.breaks.map(
                (breakItem) =>
                    buildShiftBreakRequest(
                        value.date,
                        breakItem,
                    ),
            )

        let changeReason: string | null = null

        if (editShift.publicationStatus === 'PUBLISHED') {
            changeReason = window.prompt(
                'This shift is already published. Enter the reason for this schedule change:',
                '',
            )?.trim() ?? null

            if (!changeReason) {
                notify({
                    tone: 'warning',
                    title: 'Change reason required',
                    message: 'Published schedule changes require a reason and were not saved.',
                })
                return
            }
        }

        try {

            await updateShift
                .mutateAsync({
                    shiftId:
                        editShift.id,

                    request: {
                        version:
                            editShift.version,

                        branchId:
                            value.branchId,

                        clientId:
                            value.clientId,

                        locationId:
                            value.locationId,

                        siteId:
                            value.siteId,

                        employeeId:
                            value.employeeId,

                        startLocalDateTime,

                        endLocalDateTime,

                        billableOt:
                            value.billableOt,

                        billableOnly:
                            value.billableOnly,

                        notes:
                            value.notes,

                        changeReason,

                        breaks,
                    },
                })

            updateShift.reset()
            cancelShift.reset()

            setConcurrentEditChange(
                null,
            )

            setEditShift(
                null,
            )

            notify({
                tone:
                    'success',
                title:
                    'Shift updated',
                message:
                    'The shift was updated successfully.',
            })

        } catch {

            /*
             * Mutation error is displayed
             * by EditShiftModal.
             */
        }
    }

    /*
     * ------------------------------------------------
     * Drag & Drop Shift
     * ------------------------------------------------
     *
     * V1:
     * - Employee grouping only.
     * - Keeps the original start/end time.
     * - Moves the shift to the dropped calendar day.
     * - Reassigns the employee to the target row.
     * - Availability/conflicts warn before moving.
     */

    async function handleMoveShift({
        shift,
        employeeId,
        date,
    }: ScheduleMoveShiftContext) {

        const originalStart =
            new Date(
                shift.startLocalDateTime,
            )

        const originalEnd =
            new Date(
                shift.endLocalDateTime,
            )

        const targetStart =
            new Date(
                date,
            )

        targetStart.setHours(
            originalStart.getHours(),
            originalStart.getMinutes(),
            originalStart.getSeconds(),
            0,
        )

        const durationMs =
            originalEnd.getTime() -
            originalStart.getTime()

        const targetEnd =
            new Date(
                targetStart.getTime() +
                durationMs,
            )

        const startLocalDateTime =
            toLocalDateTimeString(
                targetStart,
            )

        const endLocalDateTime =
            toLocalDateTimeString(
                targetEnd,
            )

        /*
         * Dropping back onto the same employee/day
         * does not change the shift.
         */

        if (
            employeeId ===
                shift.employeeId &&
            originalStart.getFullYear() ===
                targetStart.getFullYear() &&
            originalStart.getMonth() ===
                targetStart.getMonth() &&
            originalStart.getDate() ===
                targetStart.getDate()
        ) {
            return
        }

        try {

            const warnings:
                string[] = []

            if (employeeId) {

                const [
                    availability,
                    conflict,
                ] =
                    await Promise.all([
                        employeesApi
                            .checkAvailability(
                                employeeId,
                                startLocalDateTime,
                                endLocalDateTime,
                            ),

                        checkShiftConflict({
                            employeeId,
                            locationId:
                                shift.locationId,
                            startLocalDateTime,
                            endLocalDateTime,
                            excludeShiftId:
                                shift.id,
                        }),
                    ])

                if (!availability.available) {
                    warnings.push(
                        'The employee is unavailable during part or all of this shift.',
                    )
                }

                if (conflict.conflict) {
                    warnings.push(
                        'The employee already has another shift during part or all of this time.',
                    )
                }
            }

            if (
                warnings.length >
                0
            ) {

                const confirmed =
                    await confirm({
                        title:
                            'Move this shift anyway?',
                        description:
                            'This move has scheduling warnings.',
                        confirmLabel:
                            'Move shift',
                        details:
                            warnings,
                    })

                if (!confirmed) {
                    return
                }
            }

            const dayDifference =
                calendarDayDifference(
                    originalStart,
                    targetStart,
                )

            await updateShift
                .mutateAsync({
                    shiftId:
                        shift.id,

                    request: {
                        version:
                            shift.version,

                        branchId:
                            shift.branchId,

                        clientId:
                            shift.clientId,

                        locationId:
                            shift.locationId,

                        siteId:
                            shift.siteId,

                        employeeId,

                        startLocalDateTime,

                        endLocalDateTime,

                        billableOt:
                            shift.billableOt,

                        billableOnly:
                            shift.billableOnly,

                        notes:
                            shift.notes,

                        breaks:
                            shift.breaks.map(
                                (breakItem) => ({
                                    breakTypeId:
                                        breakItem.breakTypeId,

                                    startLocalDateTime:
                                        moveLocalDateTimeByDays(
                                            breakItem.startLocalDateTime,
                                            dayDifference,
                                        ),

                                    endLocalDateTime:
                                        moveLocalDateTimeByDays(
                                            breakItem.endLocalDateTime,
                                            dayDifference,
                                        ),

                                    durationMinutes:
                                        breakItem.durationMinutes,
                                }),
                            ),
                    },
                })

        } catch (error) {

            notify({
                tone:
                    'error',
                title:
                    'Unable to move shift',
                message:
                    getApiErrorMessage(
                        error,
                        'Unable to move shift.',
                    ),
            })
        }
    }

    /*
     * ------------------------------------------------
     * Quick Employee Reassignment
     * ------------------------------------------------
     *
     * The modal already checks Employee availability and schedule conflicts.
     * This mutation intentionally changes only employeeId while sending the
     * current Shift values required by the existing update endpoint.
     */
    async function handleReassignEmployee(
        employeeId: string,
    ) {
        if (!reassignShift) {
            return
        }

        try {
            await updateShift
                .mutateAsync({
                    shiftId:
                        reassignShift.id,

                    request: {
                        version:
                            reassignShift.version,

                        branchId:
                            reassignShift.branchId,

                        clientId:
                            reassignShift.clientId,

                        locationId:
                            reassignShift.locationId,

                        siteId:
                            reassignShift.siteId,

                        employeeId,

                        startLocalDateTime:
                            reassignShift.startLocalDateTime,

                        endLocalDateTime:
                            reassignShift.endLocalDateTime,

                        billableOt:
                            reassignShift.billableOt,

                        billableOnly:
                            reassignShift.billableOnly,

                        notes:
                            reassignShift.notes,

                        breaks:
                            reassignShift.breaks.map(
                                (breakItem) => ({
                                    breakTypeId:
                                        breakItem.breakTypeId,

                                    startLocalDateTime:
                                        breakItem.startLocalDateTime,

                                    endLocalDateTime:
                                        breakItem.endLocalDateTime,

                                    durationMinutes:
                                        breakItem.durationMinutes,
                                }),
                            ),
                    },
                })

            setReassignShift(
                null,
            )

            notify({
                tone:
                    'success',
                title:
                    'Employee reassigned',
                message:
                    'The Shift assignment was updated successfully.',
            })
        } catch {
            /*
             * Mutation error is rendered inside ReassignShiftModal.
             */
        }
    }

    /*
     * ------------------------------------------------
     * Shift Operational Actions
     * ------------------------------------------------
     */

    async function handleClockInShift(
        shift: Shift,
    ) {
        const confirmed =
            await confirm({
                title:
                    'Clock in this employee?',
                description:
                    'Clock In will be recorded now using the server time.',
                confirmLabel:
                    'Clock In',
            })

        if (!confirmed) {
            return
        }

        try {
            const updatedShift =
                await clockInShift
                    .mutateAsync(
                        shift.id,
                    )

            if (
                editShift?.id ===
                updatedShift.id
            ) {
                setEditShift(
                    updatedShift,
                )
            }

            notify({
                tone: 'success',
                title: 'Employee clocked in',
                message: 'Clock In was recorded from Schedule.',
            })
        } catch (error) {
            notify({
                tone: 'error',
                title: 'Unable to clock in',
                message:
                    getApiErrorMessage(
                        error,
                        'Clock In could not be recorded.',
                    ),
            })
        }
    }

    async function handleClockOutShift(
        shift: Shift,
    ) {
        const confirmed =
            await confirm({
                title:
                    'Clock out this employee?',
                description:
                    'Clock Out will be recorded now using the server time.',
                confirmLabel:
                    'Clock Out',
            })

        if (!confirmed) {
            return
        }

        try {
            const updatedShift =
                await clockOutShift
                    .mutateAsync(
                        shift.id,
                    )

            if (
                editShift?.id ===
                updatedShift.id
            ) {
                setEditShift(
                    updatedShift,
                )
            }

            notify({
                tone: 'success',
                title: 'Employee clocked out',
                message: 'Clock Out was recorded from Schedule.',
            })
        } catch (error) {
            notify({
                tone: 'error',
                title: 'Unable to clock out',
                message:
                    getApiErrorMessage(
                        error,
                        'Clock Out could not be recorded.',
                    ),
            })
        }
    }

    async function handleConfirmShift(
        shift: Shift,
    ) {
        const confirmed =
            await confirm({
                title:
                    'Confirm this past shift?',
                description:
                    'GuardCommand will use the scheduled start and end times as the effective Clock In and Clock Out times.',
                confirmLabel:
                    'Confirm Shift',
            })

        if (!confirmed) {
            return
        }

        try {
            const updatedShift =
                await confirmShift
                    .mutateAsync(
                        shift.id,
                    )

            if (
                editShift?.id ===
                updatedShift.id
            ) {
                setEditShift(
                    updatedShift,
                )
            }

            notify({
                tone: 'success',
                title: 'Shift confirmed',
                message:
                    'Scheduled start and end times were recorded as attendance.',
            })
        } catch (error) {
            notify({
                tone: 'error',
                title: 'Unable to confirm shift',
                message:
                    getApiErrorMessage(
                        error,
                        'The shift could not be confirmed.',
                    ),
            })
        }
    }

    async function handleCancelShift(
        shift: Shift,
    ) {
        const confirmed =
            await confirm({
                title:
                    'Cancel this shift?',
                description:
                    'The shift will remain in history but will no longer be active.',
                confirmLabel:
                    'Cancel shift',
                tone:
                    'danger',
            })

        if (!confirmed) {
            return
        }

        try {
            const updatedShift =
                await cancelShift
                    .mutateAsync({
                        shiftId:
                            shift.id,
                        request: {
                            version:
                                shift.version,
                        },
                    })

            if (
                editShift?.id ===
                updatedShift.id
            ) {
                setEditShift(
                    null,
                )
            }

            notify({
                tone: 'success',
                title: 'Shift cancelled',
                message: 'The shift was cancelled successfully.',
            })
        } catch (error) {
            notify({
                tone: 'error',
                title: 'Unable to cancel shift',
                message:
                    getApiErrorMessage(
                        error,
                        'Unable to cancel shift.',
                    ),
            })
        }
    }

    /*
     * ------------------------------------------------
     * Publish Week
     * ------------------------------------------------
     */

    async function handlePublishWeek() {

        if (
            !schedule.selectedBranchId
        ) {
            return
        }

        let preflight

        try {
            preflight = await preflightScheduleWeek({
                branchId: schedule.selectedBranchId,
                localDateTime: weekStateLocalDateTime,
            })
        } catch (error) {
            notify({
                tone: 'error',
                title: 'Unable to validate schedule',
                message: getApiErrorMessage(error, 'Schedule preflight failed.'),
            })
            return
        }

        if (!preflight.readyToPublish) {
            notify({
                tone: 'error',
                title: 'Schedule is not ready to publish',
                message: `${preflight.blockingIssues} blocking issue(s) must be resolved first.`,
            })
            return
        }

        const confirmed =
            await confirm({
                title:
                    'Publish this week?',
                description:
                    `Preflight passed for ${preflight.totalShifts} shift(s) with ${preflight.warnings} warning(s). All draft shifts in this schedule week will become published.`,
                confirmLabel:
                    'Publish week',
            })

        if (!confirmed) {
            return
        }

        try {

            const result =
                await publishScheduleWeek
                    .mutateAsync({
                        branchId:
                            schedule
                                .selectedBranchId,

                        localDateTime:
                            weekStateLocalDateTime,
                    })

            if (
                result.alreadyPublished
            ) {

                notify({
                    tone:
                        'info',
                    title:
                        'Week already published',
                    message:
                        'No schedule changes were required.',
                })

                return
            }

            notify({
                tone:
                    'success',
                title:
                    'Week published',
                message:
                    `${result.publishedShifts} ${result.publishedShifts === 1
                        ? 'shift'
                        : 'shifts'
                    } published successfully.`,
            })

        } catch {

            notify({
                tone:
                    'error',
                title:
                    'Unable to publish week',
            })
        }
    }

    /*
     * ------------------------------------------------
     * Unpublish Week
     * ------------------------------------------------
     */

    async function handleUnpublishWeek() {

        if (
            !schedule.selectedBranchId
        ) {
            return
        }

        const confirmed =
            await confirm({
                title:
                    'Unpublish this week?',
                description:
                    'Published shifts in this schedule week will return to draft.',
                confirmLabel:
                    'Unpublish week',
                tone:
                    'danger',
            })

        if (!confirmed) {
            return
        }

        try {

            const result =
                await unpublishScheduleWeek
                    .mutateAsync({
                        branchId:
                            schedule
                                .selectedBranchId,

                        localDateTime:
                            weekStateLocalDateTime,
                    })

            if (
                result.alreadyUnpublished
            ) {

                notify({
                    tone:
                        'info',
                    title:
                        'Week already unpublished',
                    message:
                        'No schedule changes were required.',
                })

                return
            }

            notify({
                tone:
                    'success',
                title:
                    'Week unpublished',
                message:
                    `${result.unpublishedShifts} ${result.unpublishedShifts === 1
                        ? 'shift'
                        : 'shifts'
                    } returned to draft.`,
            })

        } catch {

            notify({
                tone:
                    'error',
                title:
                    'Unable to unpublish week',
            })
        }
    }

    /*
     * ------------------------------------------------
     * Create Shift
     * ------------------------------------------------
     */

    async function handleCreateShiftSubmit(
        value:
            CreateShiftFormValue,
    ) {

        /*
         * Recurring Shift Series.
         *
         * Preview first so the user can confirm
         * Employee availability/schedule warnings
         * before any Shift is created.
         */
        if (
            value.recurrence
                ?.enabled
        ) {
            const request:
                CreateShiftSeriesRequest = {
                branchId:
                    value.branchId,

                clientId:
                    value.clientId,

                locationId:
                    value.locationId,

                siteId:
                    value.siteId,

                employeeId:
                    value.employeeId,

                startDate:
                    value.date,

                endDate:
                    value.recurrence
                        .endDate,

                startTime:
                    value.startTime,

                endTime:
                    value.endTime,

                daysOfWeek:
                    value.recurrence
                        .daysOfWeek,

                billableOt:
                    value.billableOt,

                billableOnly:
                    value.billableOnly,

                notes:
                    value.notes,

                breaks:
                    value.breaks.map(
                        (breakItem) => ({
                            breakTypeId:
                                breakItem
                                    .breakTypeId,

                            startTime:
                                breakItem
                                    .startTime,

                            durationMinutes:
                                breakItem
                                    .durationMinutes,
                        }),
                    ),

                allowWarnings:
                    false,
            }

            try {

                const preview =
                    await previewShiftSeries(
                        request,
                    )

                let allowWarnings =
                    false

                if (
                    preview.warnings.length >
                    0
                ) {
                    const warningDetails =
                        preview.warnings
                            .slice(
                                0,
                                8,
                            )
                            .map(
                                (warning) => {

                                    const reasons =
                                        [
                                            warning.unavailable
                                                ? 'Unavailable'
                                                : null,

                                            warning.scheduleConflict
                                                ? 'Schedule conflict'
                                                : null,
                                        ]
                                            .filter(
                                                Boolean,
                                            )
                                            .join(
                                                ', ',
                                            )

                                    return `${formatSeriesWarningDate(
                                        warning.date,
                                    )}: ${reasons}`
                                },
                            )

                    if (
                        preview.warnings.length >
                        warningDetails.length
                    ) {
                        warningDetails.push(
                            `+${
                                preview.warnings.length -
                                warningDetails.length
                            } more warning(s)`,
                        )
                    }

                    const confirmed =
                        await confirm({
                            title:
                                'Create recurring shifts with warnings?',

                            description:
                                `${preview.occurrenceCount} shifts will be created. ${preview.warnings.length} occurrence(s) have employee availability or schedule conflicts.`,

                            confirmLabel:
                                'Create Anyway',

                            cancelLabel:
                                'Review Shift',

                            tone:
                                'danger',

                            details:
                                warningDetails,
                        })

                    if (!confirmed) {
                        return
                    }

                    allowWarnings =
                        true
                }

                const result =
                    await createShiftSeries
                        .mutateAsync({
                            ...request,

                            allowWarnings,
                        })

                createShift.reset()
                createShiftSeries.reset()

                setCreateShiftContext(
                    null,
                )

                notify({
                    tone:
                        'success',

                    title:
                        'Recurring shifts created',

                    message:
                        `${result.occurrenceCount} shifts were created successfully.`,
                })

            } catch (
                error
            ) {

                notify({
                    tone:
                        'error',

                    title:
                        'Unable to create recurring shifts',

                    message:
                        getApiErrorMessage(
                            error,
                            'The recurring shifts could not be created.',
                        ),
                })
            }

            return
        }

        /*
         * Single Shift.
         */

        const startLocalDateTime =
            `${value.date}T${value.startTime}:00`

        const endDate =
            new Date(
                `${value.date}T${value.endTime}:00`,
            )

        const startDate =
            new Date(
                `${value.date}T${value.startTime}:00`,
            )

        /*
         * Overnight Shift.
         */
        if (
            endDate <=
            startDate
        ) {
            endDate.setDate(
                endDate.getDate() +
                1,
            )
        }

        const endLocalDateTime =
            toLocalDateTimeString(
                endDate,
            )

        const breaks =
            value.breaks.map(
                (breakItem) =>
                    buildShiftBreakRequest(
                        value.date,
                        breakItem,
                    ),
            )

        try {

            const createdShift =
                await createShift
                    .mutateAsync({
                    branchId:
                        value.branchId,

                    clientId:
                        value.clientId,

                    locationId:
                        value.locationId,

                    siteId:
                        value.siteId,

                    employeeId:
                        value.employeeId,

                    startLocalDateTime,

                    endLocalDateTime,

                    billableOt:
                        value.billableOt,

                    billableOnly:
                        value.billableOnly,

                    notes:
                        value.notes,

                    breaks,
                })

            /*
             * The Shift must exist before Task Groups can materialize their
             * snapshot tasks. Assign groups first, then append one-off tasks.
             */
            for (
                const groupId of
                value.taskGroupIds
            ) {
                await assignShiftTaskGroup(
                    createdShift.id,
                    groupId,
                )
            }

            for (
                const [
                    index,
                    task,
                ] of
                value.individualTasks.entries()
            ) {
                await createShiftTask(
                    createdShift.id,
                    {
                        title:
                            task.title.trim(),
                        instructions:
                            task.instructions
                                .trim() ||
                            null,
                        sortOrder:
                            10000 +
                            index,
                        dueAt:
                            null,
                        required:
                            task.required,
                    },
                )
            }

            createShift.reset()
            createShiftSeries.reset()

            setCreateShiftContext(
                null,
            )

            notify({
                tone:
                    'success',
                title:
                    'Shift created',
                message:
                    'The shift was created successfully.',
            })

        } catch {

            /*
             * Mutation error is passed
             * to the modal below.
             */
        }
    }

    function formatSeriesWarningDate(
        value: string,
    ) {

        const date =
            new Date(
                `${value}T12:00:00`,
            )

        if (
            Number.isNaN(
                date.getTime(),
            )
        ) {
            return value
        }

        return new Intl.DateTimeFormat(
            'en-US',
            {
                weekday:
                    'short',

                month:
                    'short',

                day:
                    'numeric',
            },
        ).format(
            date,
        )
    }

    /*
     * ------------------------------------------------
     * Schedule Loading / Error State
     * ------------------------------------------------
     */

    const isGroupingDataLoading =
        schedule.groupBy === 'location'
            ? locationsQuery.isLoading
            : schedule.groupBy === 'site'
                ? (
                    locationsQuery.isLoading ||
                    sitesQuery.isLoading
                )
                : false

    const isScheduleLoading =
        shiftsQuery.isLoading ||
        employeesQuery.isLoading ||
        clientsQuery.isLoading ||
        isGroupingDataLoading

    const isScheduleError =
        shiftsQuery.isError ||
        employeesQuery.isError ||
        clientsQuery.isError

    /*
     * ------------------------------------------------
     * Render
     * ------------------------------------------------
     */

    return (
        <section className="space-y-6">

            {/* Page Header */}

            <div>

                <h1 className="text-2xl font-semibold text-gray-900">
                    Schedule
                </h1>

                <p className="mt-1 text-sm text-gray-600">
                    Build and manage employee
                    schedules across clients,
                    locations and sites.
                </p>

            </div>

            {/* Toolbar */}

            <ScheduleToolbar
                selectedBranchId={
                    schedule.selectedBranchId
                }

                selectedDate={
                    schedule.selectedDate
                }

                viewMode={
                    schedule.viewMode
                }

                groupBy={
                    schedule.groupBy
                }

                filters={
                    schedule.filters
                }

                realtimeStatus={
                    realtime.status
                }

                onBranchChange={
                    schedule.changeBranch
                }

                onViewModeChange={
                    schedule.setViewMode
                }

                onGroupByChange={
                    schedule.setGroupBy
                }

                onEmployeeFilterChange={
                    schedule
                        .setEmployeeFilter
                }

                onClientFilterChange={
                    schedule
                        .setClientFilter
                }

                onLocationFilterChange={
                    schedule
                        .setLocationFilter
                }

                onSiteFilterChange={
                    schedule
                        .setSiteFilter
                }

                onPrevious={
                    schedule.goPrevious
                }

                onToday={
                    schedule.goToday
                }

                onNext={
                    schedule.goNext
                }

                onClearFilters={
                    schedule.clearFilters
                }

                isWeekPublished={
                    isWeekPublished
                }

                isWeekPublicationLoading={
                    weekStateQuery.isLoading
                }

                isWeekPublicationPending={
                    publishScheduleWeek.isPending ||
                    unpublishScheduleWeek.isPending
                }

                onPublishWeek={
                    handlePublishWeek
                }

                onUnpublishWeek={
                    handleUnpublishWeek
                }
            />

            <ScheduleHealthPanel
                branchId={
                    schedule.selectedBranchId
                }
                from={from}
                to={to}
            />

            <SchedulingV2Panel
                branchId={schedule.selectedBranchId}
                selectedDate={schedule.selectedDate}
                onChanged={() => { void shiftsQuery.refetch() }}
            />

            {/* Schedule */}

            {schedule.selectedBranchId ? (

                <div className="overflow-hidden rounded-xl border border-gray-200 bg-white">

                    {/* Range Header */}

                    <div className="flex items-center justify-between border-b border-gray-200 px-5 py-4">

                        <div>

                            <div className="text-sm font-semibold text-gray-900">
                                {formatRangeLabel(
                                    range.start,
                                    range.end,
                                    schedule.viewMode,
                                )}
                            </div>

                            <div className="mt-1 text-xs text-gray-500">

                                {schedule.viewMode ===
                                    'week'
                                    ? 'Week View'
                                    : 'Day View'}

                                {' · '}

                                Grouped by{' '}

                                {formatGroupBy(
                                    schedule.groupBy,
                                )}

                            </div>

                        </div>

                        {!shiftsQuery.isLoading &&
                            !shiftsQuery.isError && (

                                <div className="text-sm text-gray-500">

                                    {activeShiftCount}{' '}

                                    {activeShiftCount ===
                                        1
                                        ? 'shift'
                                        : 'shifts'}

                                </div>
                            )}

                    </div>

                    {/* Loading */}

                    {isScheduleLoading && (

                        <div className="px-6 py-20 text-center">

                            <p className="text-sm text-gray-500">
                                Loading schedule...
                            </p>

                        </div>
                    )}

                    {/* Error */}

                    {isScheduleError && (

                        <div className="px-6 py-20 text-center">

                            <p className="text-sm font-semibold text-gray-900">
                                Unable to load schedule
                            </p>

                            <p className="mt-1 text-sm text-gray-500">
                                Please try again.
                            </p>

                        </div>
                    )}

                    {/* Loaded */}

                    {!isScheduleLoading &&
                        !isScheduleError && (

                            <ScheduleGrid
                                rangeStart={
                                    range.start
                                }

                                groupBy={
                                    schedule.groupBy
                                }

                                employees={
                                    employees
                                }

                                viewMode={
                                    schedule.viewMode
                                }

                                clients={
                                    clients
                                }

                                locations={
                                    locations
                                }

                                sites={
                                    sites
                                }

                                shifts={
                                    shifts
                                }

                                useMilitaryTime={
                                    settings?.useMilitaryTime ??
                                    false
                                }

                                coverageShiftIds={
                                    coverageShiftIds
                                }

                                employeeFilterId={
                                    schedule
                                        .filters
                                        .employeeId
                                }

                                onCreateShift={(
                                    context,
                                ) => {

                                    createShift.reset()

                                    setCreateShiftContext(
                                        context,
                                    )
                                }}

                                onEditShift={(
                                    shift,
                                ) => {

                                    updateShift.reset()
                                    cancelShift.reset()

                                    setConcurrentEditChange(
                                        null,
                                    )

                                    setEditOpenedAtRealtimeSequence(
                                        realtime.eventSequence,
                                    )

                                    setEditShift(
                                        shift,
                                    )
                                }}

                                onReassignEmployee={(
                                    shift,
                                ) => {
                                    updateShift.reset()

                                    setReassignShift(
                                        shift,
                                    )
                                }}

                                onFindReplacement={(
                                    shift,
                                ) => {
                                    setCoverageShift(
                                        shift,
                                    )
                                }}

                                onClockInShift={
                                    handleClockInShift
                                }

                                onClockOutShift={
                                    handleClockOutShift
                                }

                                onConfirmShift={
                                    handleConfirmShift
                                }

                                onCancelShift={
                                    handleCancelShift
                                }

                                onMoveShift={
                                    handleMoveShift
                                }
                            />
                        )}

                </div>

            ) : (

                /*
                 * No Branch selected.
                 */

                <div className="rounded-xl border border-dashed border-gray-300 bg-white px-6 py-20 text-center">

                    {branchesQuery.isLoading ? (

                        <p className="text-sm text-gray-500">
                            Loading branches...
                        </p>

                    ) : (

                        <>
                            <p className="text-sm font-semibold text-gray-900">
                                No Branch Available
                            </p>

                            <p className="mt-1 text-sm text-gray-500">
                                Create a Branch before
                                working with the
                                Schedule.
                            </p>
                        </>
                    )}

                </div>
            )}

            {/* Create Shift Modal */}

            {createShiftContext &&
                schedule.selectedBranchId && (

                    <CreateShiftModal
                        branchId={
                            schedule.selectedBranchId
                        }

                        context={
                            createShiftContext
                        }

                        employees={
                            employees
                        }

                        useMilitaryTime={
                            settings?.useMilitaryTime ??
                            false
                        }

                        onClose={() => {

                            createShift.reset()
                            createShiftSeries.reset()

                            setCreateShiftContext(
                                null,
                            )
                        }}


                        onSubmit={
                            handleCreateShiftSubmit
                        }

                        isSubmitting={
                            createShift.isPending ||
                            createShiftSeries.isPending
                        }

                        errorMessage={
                            createShift.isError
                                ? getApiErrorMessage(
                                    createShift.error,
                                    'Unable to create shift.',
                                )
                                : createShiftSeries.isError
                                    ? getApiErrorMessage(
                                        createShiftSeries.error,
                                        'Unable to create recurring shifts.',
                                    )
                                    : null
                        }
                    />
                )}

            {/* Schedule -> Coverage Replacement Modal */}

            {coverageShift && (
                <ScheduleCoverageReplacementModal
                    shift={
                        coverageShift
                    }

                    useMilitaryTime={
                        settings?.useMilitaryTime ??
                        false
                    }

                    coverageCase={
                        findCoverageCaseForShift(
                            openCoverageCases,
                            coverageShift.id,
                        )
                    }

                    onClose={() => {
                        setCoverageShift(
                            null,
                        )
                    }}

                    onAssigned={async () => {
                        await shiftsQuery.refetch()

                        setCoverageShift(
                            null,
                        )

                        notify({
                            tone:
                                'success',
                            title:
                                'Coverage resolved',
                            message:
                                'The replacement Employee was assigned successfully.',
                        })
                    }}
                />
            )}

            {/* Quick Employee Reassignment Modal */}

            {reassignShift && (

                <ReassignShiftModal
                    shift={
                        reassignShift
                    }

                    employees={
                        employees
                    }

                    useMilitaryTime={
                        settings?.useMilitaryTime ??
                        false
                    }

                    isSubmitting={
                        updateShift.isPending
                    }

                    errorMessage={
                        updateShift.isError
                            ? getApiErrorMessage(
                                updateShift.error,
                                'The Employee could not be reassigned.',
                            )
                            : null
                    }

                    onClose={() => {
                        updateShift.reset()

                        setReassignShift(
                            null,
                        )
                    }}

                    onSubmit={
                        handleReassignEmployee
                    }
                />
            )}

            {/* Edit Shift Modal */}

            {editShift && (

                <EditShiftModal
                    shift={
                        editShift
                    }

                    employees={
                        employees
                    }

                    useMilitaryTime={
                        settings?.useMilitaryTime ??
                        false
                    }

                    locationTimezone={
                        locations.find(
                            (location) =>
                                location.id ===
                                editShift.locationId,
                        )?.timezone ??
                        null
                    }

                    series={
                        shiftSeriesQuery.data ??
                        null
                    }

                    isSeriesLoading={
                        shiftSeriesQuery.isLoading
                    }

                    onClose={() => {
                        updateShift.reset()
                        cancelShift.reset()

                        setConcurrentEditChange(
                            null,
                        )

                        setEditShift(
                            null,
                        )
                    }}

                    onSubmit={
                        handleEditShiftSubmit
                    }

                    concurrentChangeType={
                        concurrentEditChange
                    }

                    onReloadLatest={
                        handleReloadEditShift
                    }

                    isSubmitting={
                        updateShift.isPending ||
                        updateFutureShiftSeries.isPending
                    }

                    errorMessage={
                        updateShift.isError
                            ? getApiErrorMessage(
                                updateShift.error,
                                'Unable to update shift.',
                            )
                            : updateFutureShiftSeries.isError
                                ? getApiErrorMessage(
                                    updateFutureShiftSeries.error,
                                    'Unable to update recurring shifts.',
                                )
                                : shiftSeriesQuery.isError
                                    ? getApiErrorMessage(
                                        shiftSeriesQuery.error,
                                        'Unable to load recurrence settings.',
                                    )
                                    : null
                    }
                />
            )}

        </section>
    )
}

/*
 * ------------------------------------------------
 * Create Shift Break Request
 * ------------------------------------------------
 *
 * Converts the form representation:
 *
 * startTime + duration
 *
 * into:
 *
 * startLocalDateTime
 * endLocalDateTime
 * durationMinutes
 *
 * which is what the backend expects.
 */

function buildShiftBreakRequest(
    date: string,

    breakItem:
        CreateShiftBreakFormValue,
) {

    const start =
        new Date(
            `${date}T${breakItem.startTime}:00`,
        )

    const end =
        new Date(
            start,
        )

    end.setMinutes(
        end.getMinutes() +
        breakItem.durationMinutes,
    )

    return {
        breakTypeId:
            breakItem.breakTypeId,

        startLocalDateTime:
            toLocalDateTimeString(
                start,
            ),

        endLocalDateTime:
            toLocalDateTimeString(
                end,
            ),

        durationMinutes:
            breakItem.durationMinutes,
    }
}


function calendarDayDifference(
    from: Date,
    to: Date,
): number {
    const fromDay =
        new Date(
            from.getFullYear(),
            from.getMonth(),
            from.getDate(),
        )

    const toDay =
        new Date(
            to.getFullYear(),
            to.getMonth(),
            to.getDate(),
        )

    return Math.round(
        (
            toDay.getTime() -
            fromDay.getTime()
        ) /
        86_400_000,
    )
}

function moveLocalDateTimeByDays(
    value: string | null,
    days: number,
): string | null {
    if (!value) {
        return null
    }

    const date =
        new Date(
            value,
        )

    date.setDate(
        date.getDate() +
        days,
    )

    return toLocalDateTimeString(
        date,
    )
}

/*
 * ------------------------------------------------
 * Range Label
 * ------------------------------------------------
 */

function formatRangeLabel(
    start: Date,
    end: Date,

    viewMode:
        'week' | 'day',
): string {

    if (
        viewMode ===
        'day'
    ) {

        return new Intl.DateTimeFormat(
            'en-US',
            {
                weekday:
                    'long',

                month:
                    'long',

                day:
                    'numeric',

                year:
                    'numeric',
            },
        ).format(
            start,
        )
    }

    const visibleEnd =
        new Date(
            end,
        )

    visibleEnd.setDate(
        visibleEnd.getDate() -
        1,
    )

    const startLabel =
        new Intl.DateTimeFormat(
            'en-US',
            {
                month:
                    'short',

                day:
                    'numeric',
            },
        ).format(
            start,
        )

    const endLabel =
        new Intl.DateTimeFormat(
            'en-US',
            {
                month:
                    'short',

                day:
                    'numeric',

                year:
                    'numeric',
            },
        ).format(
            visibleEnd,
        )

    return (
        `${startLabel} – ${endLabel}`
    )
}

/*
 * ------------------------------------------------
 * Group By
 * ------------------------------------------------
 */

function formatGroupBy(
    value:
        | 'employee'
        | 'client'
        | 'location'
        | 'site',
): string {

    switch (value) {

        case 'employee':
            return 'Employee'

        case 'client':
            return 'Client'

        case 'location':
            return 'Location'

        case 'site':
            return 'Site'
    }
}

/**
 * Finds the persisted/implicit Coverage board item associated with a Shift.
 *
 * UNASSIGNED Shifts can still resolve correctly when the board item has no ID;
 * the modal uses the dedicated unassigned assignment endpoint in that case.
 */
function findCoverageCaseForShift(
    coverageCases: CoverageBoardItem[],
    shiftId: string,
): CoverageBoardItem | null {
    return coverageCases.find(
        (coverageCase) =>
            coverageCase.shiftId ===
            shiftId,
    ) ?? null
}
