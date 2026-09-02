import {

    useMemo,

    useState,

} from 'react'

import {

    AlertCircle,

    CheckCircle,

    SearchMd,

    Shield01,

    UserCheck01,

    Users01,

} from '@untitledui/icons'

import {

    useAssignCoverageReplacement,

    useAssignUnassignedShift,

    useCancelCoverageCase,

    useOpenCoverageCases,
    useReplacementCandidates,

} from '../hooks/useCoverage'

import type {

    CoverageBoardItem,

    CoverageReason,

} from '../types'

import {
    CoverageHistoryView,
} from './components/CoverageHistoryView'
import {
    useScheduleGeneralSettings,
} from '@/schedule/settings/hooks/useScheduleGeneralSettings'


/**

 * Human-readable labels for Coverage reasons.*

 */

const coverageReasonLabels: Record<

    CoverageReason,

    string

> = {

    UNASSIGNED:

        'Unassigned',

    CALL_OUT:

        'Call Out',

    REPLACEMENT_REQUIRED:

        'Replacement Required',

}

/**

 * Main Dispatch / Coverage page.*

 *

 * The backend already applies Branch Scope and returns an enriched read model*

 * containing the Shift and organizational information required by Dispatch.*

 */

export function CoveragePage() {

    const [activeTab, setActiveTab] =

        useState<CoverageTab>('OPEN')

    const coverageQuery =

        useOpenCoverageCases()

    const settingsQuery =
        useScheduleGeneralSettings()

    const useMilitaryTime =
        settingsQuery.data?.useMilitaryTime ??
        false

    const coverageCases =

        coverageQuery.data ?? []

    const [search, setSearch] =

        useState('')

    const [

        reasonFilter,

        setReasonFilter,

    ] =

        useState<

            CoverageReason | 'ALL'

        >('ALL')

    const [

        selectedCoverageCase,

        setSelectedCoverageCase,

    ] =

        useState<

            CoverageBoardItem | null

        >(null)

    const [

        cancellingCoverageCase,

        setCancellingCoverageCase,

    ] =

        useState<

            CoverageBoardItem | null

        >(null)

    /**
     * Client-side filtering is sufficient for the active Coverage board
     * because the backend already restricts results through Branch Scope.
     */
    const filteredCoverageCases =

        useMemo(

            () => {

                const normalizedSearch =

                    search

                        .trim()

                        .toLowerCase()

                return coverageCases.filter(

                    coverageCase => {

                        if (

                            reasonFilter !==

                            'ALL' &&

                            coverageCase.reason !==

                            reasonFilter

                        ) {

                            return false

                        }

                        if (

                            normalizedSearch

                                .length === 0

                        ) {

                            return true

                        }

                        return [

                            coverageCase.branchCode,

                            coverageCase.branchName,

                            coverageCase.clientName,

                            coverageCase.locationName,

                            coverageCase.siteName ??

                            '',

                            coverageCase.originalEmployeeNumber ??

                            '',

                            coverageCase.originalEmployeeFirstName ??

                            '',

                            coverageCase.originalEmployeeLastName ??

                            '',

                            coverageCase.notes ??

                            '',

                            coverageReasonLabels[

                            coverageCase.reason

                            ],

                        ]

                            .join(' ')

                            .toLowerCase()

                            .includes(

                                normalizedSearch,

                            )

                    },

                )

            },

            [

                coverageCases,

                reasonFilter,

                search,

            ],

        )

    const callOutCount =

        coverageCases.filter(

            coverageCase =>

                coverageCase.reason ===

                'CALL_OUT',

        ).length

    const unassignedCount =

        coverageCases.filter(

            coverageCase =>

                coverageCase.reason ===

                'UNASSIGNED',

        ).length

    const replacementCount =

        coverageCases.filter(

            coverageCase =>

                coverageCase.reason ===

                'REPLACEMENT_REQUIRED',

        ).length

    return (

        <>

            <div className="space-y-6">

                <PageHeader />

                <CoverageTabs

                    activeTab={

                        activeTab

                    }

                    onChange={

                        setActiveTab

                    }

                />

                {activeTab === 'OPEN' ? (

                    <>

                        {coverageQuery.isLoading ? (

                            <div className="flex min-h-[300px] items-center justify-center rounded-xl border border-gray-200 bg-white">

                                <p className="text-sm text-gray-500">

                                    Loading coverage...

                                </p>

                            </div>

                        ) : coverageQuery.isError ? (

                            <div className="rounded-xl border border-red-200 bg-red-50 p-6">

                                <div className="flex items-center gap-3">

                                    <AlertCircle className="size-5 text-red-600" />

                                    <div>

                                        <h2 className="font-semibold text-red-900">

                                            Unable to load Coverage

                                        </h2>

                                        <p className="mt-1 text-sm text-red-700">

                                            An error occurred while loading open Coverage Cases.

                                        </p>

                                    </div>

                                </div>

                            </div>

                        ) : (

                            <>

                                <CoverageSummary

                                    total={

                                        coverageCases.length

                                    }

                                    callOutCount={

                                        callOutCount

                                    }

                                    unassignedCount={

                                        unassignedCount

                                    }

                                    replacementCount={

                                        replacementCount

                                    }

                                />

                                <CoverageFilters

                                    search={

                                        search

                                    }

                                    onSearchChange={

                                        setSearch

                                    }

                                    reasonFilter={

                                        reasonFilter

                                    }

                                    onReasonFilterChange={

                                        setReasonFilter

                                    }

                                />

                                <CoverageTable

                                    coverageCases={

                                        filteredCoverageCases

                                    }

                                    useMilitaryTime={

                                        useMilitaryTime

                                    }

                                    onFindReplacement={

                                        setSelectedCoverageCase

                                    }

                                    onCancelCoverage={

                                        setCancellingCoverageCase

                                    }

                                />

                            </>

                        )}

                    </>

                ) : (

                    <CoverageHistoryView
                        useMilitaryTime={useMilitaryTime}
                    />

                )}

            </div>

            {selectedCoverageCase && (

                <ReplacementModal

                    coverageCase={

                        selectedCoverageCase

                    }

                    useMilitaryTime={

                        useMilitaryTime

                    }

                    onClose={() =>

                        setSelectedCoverageCase(

                            null,

                        )

                    }

                />

            )}

            {cancellingCoverageCase && (

                <CancelCoverageModal

                    coverageCase={

                        cancellingCoverageCase

                    }

                    useMilitaryTime={

                        useMilitaryTime

                    }

                    onClose={() =>

                        setCancellingCoverageCase(

                            null,

                        )

                    }

                />

            )}

        </>

    )

}

type CoverageTab =

    | 'OPEN'

    | 'HISTORY'


type CoverageTabsProps = {

    activeTab: CoverageTab

    onChange:

    (tab: CoverageTab) => void

}

/**
 * Separates active Dispatch work from completed Coverage audit history.
 */
function CoverageTabs({

    activeTab,

    onChange,

}: CoverageTabsProps) {

    return (

        <div className="border-b border-gray-200">

            <div className="flex gap-6">

                <button

                    type="button"

                    onClick={() =>

                        onChange('OPEN')

                    }

                    className={`border-b-2 px-1 pb-3 text-sm font-medium ${activeTab === 'OPEN'

                            ? 'border-gray-900 text-gray-900'

                            : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-700'

                        }`}

                >

                    Open Coverage

                </button>

                <button

                    type="button"

                    onClick={() =>

                        onChange('HISTORY')

                    }

                    className={`border-b-2 px-1 pb-3 text-sm font-medium ${activeTab === 'HISTORY'

                            ? 'border-gray-900 text-gray-900'

                            : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-700'

                        }`}

                >

                    History

                </button>

            </div>

        </div>

    )

}

/**

 * Page title and operational context.*

 */

function PageHeader() {

    return (

        <div>

            <h1 className="text-2xl font-semibold text-gray-900">

                Dispatch / Coverage

            </h1>

            <p className="mt-1 text-sm text-gray-500">

                Review open coverage requirements and assign replacement employees.

            </p>

        </div>

    )

}

type CoverageSummaryProps = {

    total: number

    callOutCount: number

    unassignedCount: number

    replacementCount: number

}

/**

 * High-level operational counters.*

 */

function CoverageSummary({

    total,

    callOutCount,

    unassignedCount,

    replacementCount,

}: CoverageSummaryProps) {

    return (

        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">

            <SummaryCard

                label="Open Coverage"

                value={total}

                icon={

                    <Shield01 className="size-5" />

                }

            />

            <SummaryCard

                label="Call Outs"

                value={

                    callOutCount

                }

                icon={

                    <AlertCircle className="size-5" />

                }

            />

            <SummaryCard

                label="Unassigned"

                value={

                    unassignedCount

                }

                icon={

                    <Users01 className="size-5" />

                }

            />

            <SummaryCard

                label="Replacement Required"

                value={

                    replacementCount

                }

                icon={

                    <UserCheck01 className="size-5" />

                }

            />

        </div>

    )

}

type SummaryCardProps = {

    label: string

    value: number

    icon: React.ReactNode

}

function SummaryCard({

    label,

    value,

    icon,

}: SummaryCardProps) {

    return (

        <div className="rounded-xl border border-gray-200 bg-white p-5 shadow-sm">

            <div className="flex items-center justify-between">

                <div>

                    <p className="text-sm text-gray-500">

                        {label}

                    </p>

                    <p className="mt-2 text-2xl font-semibold text-gray-900">

                        {value}

                    </p>

                </div>

                <div className="rounded-lg bg-gray-100 p-3 text-gray-600">

                    {icon}

                </div>

            </div>

        </div>

    )

}

type CoverageFiltersProps = {

    search: string

    onSearchChange:

    (value: string) => void

    reasonFilter:

    CoverageReason | 'ALL'

    onReasonFilterChange:

    (

        value:

            CoverageReason |

            'ALL',

    ) => void

}

/**

 * Local V1 filtering.*

 */

function CoverageFilters({

    search,

    onSearchChange,

    reasonFilter,

    onReasonFilterChange,

}: CoverageFiltersProps) {

    return (

        <div className="flex flex-col gap-3 rounded-xl border border-gray-200 bg-white p-4 md:flex-row">

            <div className="relative flex-1">

                <SearchMd className="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-gray-400" />

                <input

                    type="text"

                    value={

                        search

                    }

                    onChange={

                        event =>

                            onSearchChange(

                                event.target.value,

                            )

                    }

                    placeholder="Search employee, client, location, site, or branch..."

                    className="w-full rounded-lg border border-gray-300 py-2 pl-9 pr-3 text-sm outline-none focus:border-gray-400"

                />

            </div>

            <select

                value={

                    reasonFilter

                }

                onChange={

                    event =>

                        onReasonFilterChange(

                            event.target

                                .value as

                            CoverageReason |

                            'ALL',

                        )

                }

                className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm outline-none"

            >

                <option value="ALL">

                    All reasons

                </option>

                <option value="CALL_OUT">

                    Call Out

                </option>

                <option value="UNASSIGNED">

                    Unassigned

                </option>

                <option value="REPLACEMENT_REQUIRED">

                    Replacement Required

                </option>

            </select>

        </div>

    )

}

type CoverageTableProps = {

    coverageCases:

    CoverageBoardItem[]

    useMilitaryTime:

    boolean

    onFindReplacement:

    (

        coverageCase:

            CoverageBoardItem,

    ) => void

    onCancelCoverage:

    (

        coverageCase:

            CoverageBoardItem,

    ) => void

}

/**

 * Operational Dispatch table.*

 *

 * Rows are ordered by Shift start time by the backend.*

 */

function CoverageTable({

    coverageCases,

    useMilitaryTime,

    onFindReplacement,

    onCancelCoverage,

}: CoverageTableProps) {

    if (

        coverageCases.length === 0

    ) {

        return (

            <div className="rounded-xl border border-gray-200 bg-white px-6 py-12 text-center">

                <CheckCircle className="mx-auto size-8 text-gray-400" />

                <h2 className="mt-3 font-semibold text-gray-900">

                    No open coverage

                </h2>

                <p className="mt-1 text-sm text-gray-500">

                    There are no Coverage Cases matching the current filters.

                </p>

            </div>

        )

    }

    return (

        <div className="overflow-hidden rounded-xl border border-gray-200 bg-white">

            <div className="overflow-x-auto">

                <table className="min-w-full divide-y divide-gray-200">

                    <thead className="bg-gray-50">

                        <tr>

                            <TableHeader>

                                Reason

                            </TableHeader>

                            <TableHeader>

                                Shift

                            </TableHeader>

                            <TableHeader>

                                Client / Location

                            </TableHeader>

                            <TableHeader>

                                Original Employee

                            </TableHeader>

                            <TableHeader>

                                Branch

                            </TableHeader>

                            <TableHeader>

                                Notes

                            </TableHeader>

                            <TableHeader>

                                Action

                            </TableHeader>

                        </tr>

                    </thead>

                    <tbody className="divide-y divide-gray-100">

                        {coverageCases.map(

                            coverageCase => (

                                <CoverageRow

                                    key={

                                        coverageCase.id ??

                                        `shift:${coverageCase.shiftId}`

                                    }

                                    coverageCase={

                                        coverageCase

                                    }

                                    useMilitaryTime={

                                        useMilitaryTime

                                    }

                                    onFindReplacement={

                                        onFindReplacement

                                    }

                                    onCancelCoverage={

                                        onCancelCoverage

                                    }

                                />

                            ),

                        )}

                    </tbody>

                </table>

            </div>

        </div>

    )

}

function TableHeader({

    children,

}: {

    children:

    React.ReactNode

}) {

    return (

        <th className="px-4 py-3 text-left text-xs font-medium uppercase tracking-wide text-gray-500">

            {children}

        </th>

    )

}

type CoverageRowProps = {

    coverageCase:

    CoverageBoardItem

    useMilitaryTime:

    boolean

    onFindReplacement:

    (

        coverageCase:

            CoverageBoardItem,

    ) => void

    onCancelCoverage:

    (

        coverageCase:

            CoverageBoardItem,

    ) => void

}

/**

 * Single Dispatch row.*

 */

function CoverageRow({

    coverageCase,

    useMilitaryTime,

    onFindReplacement,

    onCancelCoverage,

}: CoverageRowProps) {

    const originalEmployeeName =

        getOriginalEmployeeName(

            coverageCase,

        )

    return (

        <tr>

            <td className="whitespace-nowrap px-4 py-4 align-top">

                <ReasonBadge

                    reason={

                        coverageCase.reason

                    }

                />

            </td>

            <td className="whitespace-nowrap px-4 py-4 align-top">

                <p className="text-sm font-medium text-gray-900">

                    {formatShiftDate(

                        coverageCase

                            .shiftStartLocalDateTime,

                    )}

                </p>

                <p className="mt-1 text-sm text-gray-500">

                    {formatShiftTimeRange(

                        coverageCase

                            .shiftStartLocalDateTime,

                        coverageCase

                            .shiftEndLocalDateTime,

                        useMilitaryTime,

                    )}

                </p>

            </td>

            <td className="px-4 py-4 align-top">

                <p className="text-sm font-medium text-gray-900">

                    {coverageCase.clientName}

                </p>

                <p className="mt-1 text-sm text-gray-600">

                    {coverageCase.locationName}

                </p>

                {coverageCase.siteName && (

                    <p className="mt-1 text-xs text-gray-500">

                        {coverageCase.siteName}

                    </p>

                )}

            </td>

            <td className="px-4 py-4 align-top">

                <p className="text-sm font-medium text-gray-900">

                    {originalEmployeeName}

                </p>

                {coverageCase.originalEmployeeNumber && (

                    <p className="mt-1 text-xs text-gray-500">

                        {

                            coverageCase

                                .originalEmployeeNumber

                        }

                    </p>

                )}

            </td>

            <td className="px-4 py-4 align-top">

                <p className="text-sm font-medium text-gray-900">

                    {coverageCase.branchName}

                </p>

                <p className="mt-1 text-xs text-gray-500">

                    {coverageCase.branchCode}

                </p>

            </td>

            <td className="px-4 py-4 align-top">

                <p

                    className="max-w-[240px] text-sm text-gray-600"

                    title={

                        coverageCase.notes ??

                        undefined

                    }

                >

                    {coverageCase.notes ??

                        '—'}

                </p>

            </td>

            <td className="whitespace-nowrap px-4 py-4 align-top">

                <div className="flex flex-col items-start gap-2">

                    <button

                        type="button"

                        onClick={() =>

                            onFindReplacement(

                                coverageCase,

                            )

                        }

                        className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50"

                    >

                        Find Replacement

                    </button>

                    {coverageCase.id && (

                        <button

                            type="button"

                            onClick={() =>

                                onCancelCoverage(

                                    coverageCase,

                                )

                            }

                            className="px-1 text-xs font-medium text-red-600 hover:text-red-700 hover:underline"

                        >

                            Cancel Coverage

                        </button>

                    )}

                </div>

            </td>

        </tr>

    )

}

function ReasonBadge({

    reason,

}: {

    reason:

    CoverageReason

}) {

    const className =

        reason === 'CALL_OUT'

            ? 'bg-red-50 text-red-700'

            : reason ===

                'REPLACEMENT_REQUIRED'

                ? 'bg-amber-50 text-amber-700'

                : 'bg-blue-50 text-blue-700'

    return (

        <span

            className={`inline-flex rounded-full px-2.5 py-1 text-xs font-medium ${className}`}

        >

            {

                coverageReasonLabels[

                reason

                ]

            }

        </span>

    )

}

type ReplacementModalProps = {

    coverageCase:

    CoverageBoardItem

    useMilitaryTime:

    boolean

    onClose:

    () => void

}

/**

 * Replacement selector.*

 *

 * Employees are loaded using the Coverage Case Branch so the dispatcher is*

 * not presented with Employees from unrelated Branches.*

 *

 * Schedule conflicts remain authoritative on the backend.*

 */

function ReplacementModal({
    coverageCase,
    useMilitaryTime,
    onClose,
}: ReplacementModalProps) {
    /**
     * Replacement candidates are resolved by the Coverage backend.
     *
     * The backend applies Branch Access, ACTIVE employee status,
     * original employee exclusion, and schedule-conflict validation.
     */
    const candidatesQuery =
        useReplacementCandidates(
            coverageCase.shiftId,
        )

    const assignMutation =
        useAssignCoverageReplacement()

    const assignUnassignedMutation =
        useAssignUnassignedShift()

    const assignmentInProgress: boolean =
        assignMutation.isPending ||
        assignUnassignedMutation.isPending

    const hasAssignError =
        assignMutation.isError ||
        assignUnassignedMutation.isError

    const [
        employeeSearch,
        setEmployeeSearch,
    ] =
        useState('')

    const [
        selectedEmployeeId,
        setSelectedEmployeeId,
    ] =
        useState<
            string | null
        >(null)

    /**
     * Filter the backend-provided candidates locally by name or employee
     * number. We intentionally keep unavailable candidates visible so the
     * dispatcher can understand why they cannot be selected.
     */
    const filteredCandidates =
        useMemo(
            () => {
                const normalizedSearch =
                    employeeSearch
                        .trim()
                        .toLowerCase()

                const candidates =
                    candidatesQuery.data ?? []

                if (
                    normalizedSearch.length === 0
                ) {
                    return candidates
                }

                return candidates.filter(
                    candidate => {
                        const employeeName =
                            [
                                candidate.firstName,
                                candidate.lastName,
                                candidate.employeeNumber,
                            ]
                                .filter(Boolean)
                                .join(' ')
                                .toLowerCase()

                        return employeeName.includes(
                            normalizedSearch,
                        )
                    },
                )
            },
            [
                candidatesQuery.data,
                employeeSearch,
            ],
        )

    const handleAssign =
        async () => {
            if (
                !selectedEmployeeId
            ) {
                return
            }

            /**
             * Never allow the UI to submit an unavailable candidate.
             *
             * The backend remains authoritative and validates the assignment
             * again, but this prevents an obvious invalid action in the UI.
             */
            const selectedCandidate =
                (
                    candidatesQuery.data ?? []
                ).find(
                    candidate =>
                        candidate.employeeId ===
                        selectedEmployeeId,
                )

            if (
                !selectedCandidate ||
                !selectedCandidate.available
            ) {
                return
            }

            try {
                if (coverageCase.id) {
                    await assignMutation.mutateAsync(
                        {
                            coverageCaseId:
                                coverageCase.id,

                            request: {
                                replacementEmployeeId:
                                    selectedEmployeeId,
                            },
                        },
                    )
                } else {
                    /**
                     * Implicit UNASSIGNED rows do not have a persisted Coverage
                     * Case.
                     *
                     * The dedicated backend endpoint creates the UNASSIGNED
                     * Coverage Case, assigns the Employee, and marks the case
                     * COVERED in one transaction.
                     */
                    await assignUnassignedMutation.mutateAsync(
                        {
                            shiftId:
                                coverageCase.shiftId,

                            replacementEmployeeId:
                                selectedEmployeeId,
                        },
                    )
                }

                onClose()
            } catch (error) {
                console.error(
                    'Unable to assign replacement Employee.',
                    error,
                )
            }
        }

    return (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 p-4">
            <div className="w-full max-w-lg rounded-xl bg-white shadow-xl">
                <div className="border-b border-gray-200 p-5">
                    <h2 className="text-lg font-semibold text-gray-900">
                        Find Replacement
                    </h2>

                    <p className="mt-1 text-sm text-gray-500">
                        Select an available employee from the same branch.
                    </p>

                    <div className="mt-4 rounded-lg bg-gray-50 p-3">
                        <p className="text-sm font-medium text-gray-900">
                            {coverageCase.clientName}
                        </p>

                        <p className="mt-1 text-sm text-gray-600">
                            {coverageCase.locationName}
                            {coverageCase.siteName
                                ? ` · ${coverageCase.siteName}`
                                : ''}
                        </p>

                        <p className="mt-1 text-xs text-gray-500">
                            {formatShiftDate(
                                coverageCase.shiftStartLocalDateTime,
                            )}
                            {' · '}
                            {formatShiftTimeRange(
                                coverageCase.shiftStartLocalDateTime,
                                coverageCase.shiftEndLocalDateTime,
                                useMilitaryTime,
                            )}
                        </p>
                    </div>
                </div>

                <div className="space-y-4 p-5">
                    <div className="relative">
                        <SearchMd className="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-gray-400" />

                        <input
                            type="text"
                            value={employeeSearch}
                            onChange={event =>
                                setEmployeeSearch(
                                    event.target.value,
                                )
                            }
                            placeholder="Search employees..."
                            className="w-full rounded-lg border border-gray-300 py-2 pl-9 pr-3 text-sm outline-none"
                        />
                    </div>

                    <div className="max-h-72 overflow-y-auto rounded-lg border border-gray-200">
                        {candidatesQuery.isLoading ? (
                            <p className="p-4 text-sm text-gray-500">
                                Loading replacement candidates...
                            </p>
                        ) : candidatesQuery.isError ? (
                            <p className="p-4 text-sm text-red-600">
                                Unable to load replacement candidates.
                            </p>
                        ) : filteredCandidates.length === 0 ? (
                            <p className="p-4 text-sm text-gray-500">
                                No replacement candidates found.
                            </p>
                        ) : (
                            filteredCandidates.map(
                                candidate => {
                                    const selected =
                                        selectedEmployeeId ===
                                        candidate.employeeId

                                    const available =
                                        candidate.available

                                    return (
                                        <button
                                            key={
                                                candidate.employeeId
                                            }
                                            type="button"
                                            disabled={
                                                !available ||
                                                assignmentInProgress
                                            }
                                            onClick={() => {
                                                if (
                                                    !available
                                                ) {
                                                    return
                                                }

                                                setSelectedEmployeeId(
                                                    candidate.employeeId,
                                                )
                                            }}
                                            className={`flex w-full items-center justify-between border-b border-gray-100 px-4 py-3 text-left last:border-b-0 ${!available
                                                    ? 'cursor-not-allowed bg-gray-50 opacity-70'
                                                    : selected
                                                        ? 'bg-gray-100'
                                                        : 'hover:bg-gray-50'
                                                }`}
                                        >
                                            <div className="min-w-0">
                                                <p className="text-sm font-medium text-gray-900">
                                                    {
                                                        candidate.firstName
                                                    }{' '}
                                                    {
                                                        candidate.lastName
                                                    }
                                                </p>

                                                <p className="mt-1 text-xs text-gray-500">
                                                    {
                                                        candidate.employeeNumber
                                                    }
                                                </p>

                                                {available ? (
                                                    <p className="mt-1 text-xs font-medium text-green-700">
                                                        Available
                                                    </p>
                                                ) : (
                                                    <div className="mt-1">
                                                        <p className="text-xs font-medium text-amber-700">
                                                            Schedule conflict
                                                        </p>

                                                        {candidate.conflictingStartLocalDateTime &&
                                                            candidate.conflictingEndLocalDateTime && (
                                                                <p className="mt-0.5 text-xs text-gray-500">
                                                                    Conflicting shift:{' '}
                                                                    {formatShiftDate(
                                                                        candidate.conflictingStartLocalDateTime,
                                                                    )}
                                                                    {' · '}
                                                                    {formatShiftTimeRange(
                                                                        candidate.conflictingStartLocalDateTime,
                                                                        candidate.conflictingEndLocalDateTime,
                                                                        useMilitaryTime,
                                                                    )}
                                                                </p>
                                                            )}
                                                    </div>
                                                )}
                                            </div>

                                            {selected &&
                                                available && (
                                                    <CheckCircle className="size-5 shrink-0 text-gray-700" />
                                                )}
                                        </button>
                                    )
                                },
                            )
                        )}
                    </div>

                    {hasAssignError && (
                        <div className="rounded-lg bg-red-50 p-3 text-sm text-red-700">
                            The replacement could not be assigned. The employee may have a schedule conflict or the Coverage Case may have changed.
                        </div>
                    )}
                </div>

                <div className="flex justify-end gap-3 border-t border-gray-200 p-5">
                    <button
                        type="button"
                        onClick={
                            onClose
                        }
                        disabled={
                            assignmentInProgress
                        }
                        className="rounded-lg border border-gray-300 bg-white px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50"
                    >
                        Cancel
                    </button>

                    <button
                        type="button"
                        disabled={
                            !selectedEmployeeId ||
                            assignmentInProgress
                        }
                        onClick={
                            () => {
                                void handleAssign()
                            }
                        }
                        className="rounded-lg bg-gray-900 px-4 py-2 text-sm font-medium text-white disabled:cursor-not-allowed disabled:opacity-50"
                    >
                        {assignmentInProgress
                            ? 'Assigning...'
                            : 'Assign Replacement'}
                    </button>
                </div>
            </div>
        </div>
    )
}

type CancelCoverageModalProps = {
    coverageCase:
    CoverageBoardItem

    useMilitaryTime:
    boolean

    onClose:
    () => void
}

/**

 * Confirms cancellation of an OPEN Coverage Case.*

 *

 * Cancelling Coverage only closes the Coverage workflow. It does not*

 * modify the Employee currently assigned to the Shift.*

 */

function CancelCoverageModal({

    coverageCase,
    useMilitaryTime,
    onClose,


}: CancelCoverageModalProps) {

    const cancelMutation =

        useCancelCoverageCase()

    const handleCancel =

        async () => {

            if (!coverageCase.id) {

                return

            }

            try {

                await cancelMutation.mutateAsync(

                    coverageCase.id,

                )

                onClose()

            } catch (error) {

                console.error(

                    'Unable to cancel Coverage Case.',

                    error,

                )

            }

        }

    return (

        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 p-4">

            <div className="w-full max-w-md rounded-xl bg-white shadow-xl">

                <div className="p-5">

                    <div className="flex items-start gap-3">

                        <div className="rounded-full bg-red-50 p-2">

                            <AlertCircle className="size-5 text-red-600" />

                        </div>

                        <div>

                            <h2 className="text-lg font-semibold text-gray-900">

                                Cancel Coverage?

                            </h2>

                            <p className="mt-2 text-sm text-gray-600">

                                This will close the open Coverage Case for this Shift.

                            </p>

                        </div>

                    </div>

                    <div className="mt-5 rounded-lg bg-gray-50 p-4">

                        <p className="text-sm font-medium text-gray-900">

                            {coverageCase.clientName}

                        </p>

                        <p className="mt-1 text-sm text-gray-600">

                            {coverageCase.locationName}

                            {coverageCase.siteName

                                ? ` · ${coverageCase.siteName}`

                                : ''}

                        </p>

                        <p className="mt-1 text-xs text-gray-500">

                            {formatShiftDate(

                                coverageCase

                                    .shiftStartLocalDateTime,

                            )}

                            {' · '}

                            {formatShiftTimeRange(

                                coverageCase

                                    .shiftStartLocalDateTime,

                                coverageCase

                                    .shiftEndLocalDateTime,

                                useMilitaryTime,

                            )}

                        </p>

                    </div>

                    <div className="mt-4 rounded-lg border border-amber-200 bg-amber-50 p-3">

                        <p className="text-sm text-amber-800">

                            The Shift assignment will not be changed.

                        </p>

                    </div>

                    {cancelMutation.isError && (

                        <div className="mt-4 rounded-lg border border-red-200 bg-red-50 p-3">

                            <p className="text-sm text-red-700">

                                The Coverage Case could not be cancelled. It may have already been covered or cancelled.

                            </p>

                        </div>

                    )}

                </div>

                <div className="flex justify-end gap-3 border-t border-gray-200 p-5">

                    <button

                        type="button"

                        onClick={

                            onClose

                        }

                        disabled={

                            cancelMutation.isPending

                        }

                        className="rounded-lg border border-gray-300 bg-white px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"

                    >

                        Keep Coverage

                    </button>

                    <button

                        type="button"

                        onClick={() => {

                            void handleCancel()

                        }}

                        disabled={

                            cancelMutation.isPending

                        }

                        className="rounded-lg bg-red-600 px-4 py-2 text-sm font-medium text-white hover:bg-red-700 disabled:cursor-not-allowed disabled:opacity-50"

                    >

                        {cancelMutation.isPending

                            ? 'Cancelling...'

                            : 'Cancel Coverage'}

                    </button>

                </div>

            </div>

        </div>

    )

}

/**

 * Returns the original Employee's display name.*

 *

 * UNASSIGNED Coverage Cases legitimately have no original Employee.*

 */

function getOriginalEmployeeName(

    coverageCase:

        CoverageBoardItem,

): string {

    const name =

        [

            coverageCase

                .originalEmployeeFirstName,

            coverageCase

                .originalEmployeeLastName,

        ]

            .filter(Boolean)

            .join(' ')

            .trim()

    return name || 'Unassigned'

}

/**

 * Formats a Shift local date without timezone conversion.*

 *

 * Scheduled Shift values are LocalDateTime values representing the*

 * Location's local wall-clock time. Appending a timezone or using Date here*

 * could incorrectly shift the displayed scheduled time.*

 */

function formatShiftDate(

    value: string,

): string {

    const [

        datePart,

    ] =

        value.split('T')

    if (!datePart) {

        return value

    }

    const [

        year,

        month,

        day,

    ] =

        datePart

            .split('-')

            .map(Number)

    if (

        !year ||

        !month ||

        !day

    ) {

        return value

    }

    return new Intl.DateTimeFormat(

        undefined,

        {

            month: 'short',

            day: 'numeric',

            year: 'numeric',

        },

    ).format(

        new Date(

            year,

            month - 1,

            day,

        ),

    )

}

/**

 * Formats the scheduled local Shift time without timezone conversion.*

 */

function formatShiftTime(

    value: string,

    useMilitaryTime: boolean,

): string {

    const [

        ,

        timePart,

    ] =

        value.split('T')

    if (!timePart) {

        return value

    }

    const [

        hour,

        minute,

    ] =

        timePart

            .split(':')

            .map(Number)

    if (

        Number.isNaN(hour) ||

        Number.isNaN(minute)

    ) {

        return value

    }

    if (useMilitaryTime) {

        return `${String(

            hour,

        ).padStart(2, '0')}${String(

            minute,

        ).padStart(2, '0')}`

    }

    const period =

        hour >= 12

            ? 'PM'

            : 'AM'

    const displayHour =

        hour % 12 || 12

    return `${String(

        displayHour,

    ).padStart(2, '0')}:${String(

        minute,

    ).padStart(2, '0')} ${period}`

}

/**

 * Formats a scheduled Shift time range.*

 */

function formatShiftTimeRange(

    start: string,

    end: string,

    useMilitaryTime: boolean,

): string {

    return `${formatShiftTime(

        start,

        useMilitaryTime,

    )} – ${formatShiftTime(

        end,

        useMilitaryTime,

    )}`

}