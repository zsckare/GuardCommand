import {
    useMemo,
    useState,
} from 'react'

import {
    AlertCircle,
    CheckCircle,
    SearchMd,
} from '@untitledui/icons'

 

import type {
    CoverageHistoryItem,
    CoverageHistoryParams,
    CoverageReason,
    CoverageStatus,
} from '../../types'
import { useCoverageHistory } from '../../hooks/useCoverage'
import { useBranches } from '@/branches/hooks/useBranches'
import { useClients } from '@/clients/hooks/useClients'
import { useLocations } from '@/locations/hooks/useLocations'

const PAGE_SIZE = 25

type HistoryStatusFilter =
    | 'COMPLETED'
    | CoverageStatus

const coverageReasonLabels: Record<
    CoverageReason,
    string
> = {
    UNASSIGNED: 'Unassigned',
    CALL_OUT: 'Call Out',
    REPLACEMENT_REQUIRED: 'Replacement Required',
}

/**
 * Coverage History view.
 *
 * The backend owns Company isolation, Branch Scope, ordering, filtering,
 * and pagination. Search remains local to the currently loaded page so the
 * UI can quickly narrow visible audit records without changing the API.
 */
type CoverageHistoryViewProps = {
    useMilitaryTime: boolean
}

export function CoverageHistoryView({
    useMilitaryTime,
}: CoverageHistoryViewProps) {
    const [page, setPage] =
        useState(1)

    const [statusFilter, setStatusFilter] =
        useState<HistoryStatusFilter>(
            'COMPLETED',
        )

    const [fromDate, setFromDate] =
        useState('')

    const [toDate, setToDate] =
        useState('')

    const [search, setSearch] =
        useState('')

    const [branchId, setBranchId] =
        useState('')

    const [clientId, setClientId] =
        useState('')

    const [locationId, setLocationId] =
        useState('')

    const [selectedItem, setSelectedItem] =
        useState<CoverageHistoryItem | null>(
            null,
        )

    const params =
        useMemo<CoverageHistoryParams>(
            () => ({
                page,
                pageSize: PAGE_SIZE,
                status:
                    statusFilter === 'COMPLETED'
                        ? undefined
                        : statusFilter,
                from:
                    fromDate
                        ? `${fromDate}T00:00:00.000Z`
                        : undefined,
                to:
                    toDate
                        ? `${toDate}T23:59:59.999Z`
                        : undefined,
                branchId:
                    branchId || undefined,
                clientId:
                    clientId || undefined,
                locationId:
                    locationId || undefined,
            }),
            [
                branchId,
                clientId,
                fromDate,
                locationId,
                page,
                statusFilter,
                toDate,
            ],
        )

    const historyQuery =
        useCoverageHistory(params)

    const historyPage =
        historyQuery.data

    const visibleItems =
        useMemo(
            () => {
                const items =
                    historyPage?.items ?? []

                const normalizedSearch =
                    search
                        .trim()
                        .toLowerCase()

                if (!normalizedSearch) {
                    return items
                }

                return items.filter(
                    item =>
                        [
                            item.branchCode,
                            item.branchName,
                            item.clientName,
                            item.locationName,
                            item.siteName ?? '',
                            item.originalEmployeeNumber ?? '',
                            item.originalEmployeeFirstName ?? '',
                            item.originalEmployeeLastName ?? '',
                            item.replacementEmployeeNumber ?? '',
                            item.replacementEmployeeFirstName ?? '',
                            item.replacementEmployeeLastName ?? '',
                            item.openedByEmployeeNumber ?? '',
                            item.openedByEmployeeFirstName ?? '',
                            item.openedByEmployeeLastName ?? '',
                            item.notes ?? '',
                            coverageReasonLabels[item.reason],
                            item.status,
                        ]
                            .join(' ')
                            .toLowerCase()
                            .includes(
                                normalizedSearch,
                            ),
                )
            },
            [
                historyPage?.items,
                search,
            ],
        )

    function resetToFirstPage() {
        setPage(1)
    }

    if (historyQuery.isLoading) {
        return (
            <div className="flex min-h-[300px] items-center justify-center rounded-xl border border-gray-200 bg-white">
                <p className="text-sm text-gray-500">
                    Loading Coverage History...
                </p>
            </div>
        )
    }

    if (historyQuery.isError) {
        return (
            <div className="rounded-xl border border-red-200 bg-red-50 p-6">
                <div className="flex items-center gap-3">
                    <AlertCircle className="size-5 text-red-600" />

                    <div>
                        <h2 className="font-semibold text-red-900">
                            Unable to load Coverage History
                        </h2>

                        <p className="mt-1 text-sm text-red-700">
                            An error occurred while loading historical Coverage Cases.
                        </p>
                    </div>
                </div>
            </div>
        )
    }

    return (
        <>
            <div className="space-y-4">
                <HistoryFilters
                    search={search}
                    onSearchChange={setSearch}
                    statusFilter={statusFilter}
                    onStatusFilterChange={value => {
                        setStatusFilter(value)
                        resetToFirstPage()
                    }}
                    fromDate={fromDate}
                    onFromDateChange={value => {
                        setFromDate(value)
                        resetToFirstPage()
                    }}
                    toDate={toDate}
                    onToDateChange={value => {
                        setToDate(value)
                        resetToFirstPage()
                    }}
                    branchId={branchId}
                    onBranchFilterChange={value => {
                        setBranchId(value)

                        // Client and Location selections belong to the previous
                        // Branch scope, so both child filters must reset.
                        setClientId('')
                        setLocationId('')
                        resetToFirstPage()
                    }}
                    clientId={clientId}
                    onClientFilterChange={value => {
                        setClientId(value)

                        // Locations are scoped to the selected Client.
                        setLocationId('')
                        resetToFirstPage()
                    }}
                    locationId={locationId}
                    onLocationFilterChange={value => {
                        setLocationId(value)
                        resetToFirstPage()
                    }}
                    onClearFilters={() => {
                        setSearch('')
                        setStatusFilter('COMPLETED')
                        setFromDate('')
                        setToDate('')
                        setBranchId('')
                        setClientId('')
                        setLocationId('')
                        resetToFirstPage()
                    }}
                />

                <HistorySummary
                    totalItems={
                        historyPage?.totalItems ?? 0
                    }
                    currentPageItems={
                        historyPage?.items.length ?? 0
                    }
                    visibleItems={
                        visibleItems.length
                    }
                />

                <CoverageHistoryTable
                    items={visibleItems}
                    useMilitaryTime={useMilitaryTime}
                    onViewDetails={
                        setSelectedItem
                    }
                />

                <HistoryPagination
                    page={
                        historyPage?.page ?? page
                    }
                    totalPages={
                        historyPage?.totalPages ?? 0
                    }
                    totalItems={
                        historyPage?.totalItems ?? 0
                    }
                    pageSize={
                        historyPage?.pageSize ?? PAGE_SIZE
                    }
                    onPageChange={
                        setPage
                    }
                    isFetching={
                        historyQuery.isFetching
                    }
                />
            </div>

            {selectedItem && (
                <CoverageHistoryDetailModal
                    item={selectedItem}
                    useMilitaryTime={useMilitaryTime}
                    onClose={() =>
                        setSelectedItem(null)
                    }
                />
            )}
        </>
    )
}

type HistoryFiltersProps = {
    search: string
    onSearchChange: (value: string) => void
    statusFilter: HistoryStatusFilter
    onStatusFilterChange: (
        value: HistoryStatusFilter,
    ) => void
    fromDate: string
    onFromDateChange: (value: string) => void
    toDate: string
    onToDateChange: (value: string) => void
    branchId: string
    onBranchFilterChange: (value: string) => void
    clientId: string
    onClientFilterChange: (value: string) => void
    locationId: string
    onLocationFilterChange: (value: string) => void
    onClearFilters: () => void
}

function HistoryFilters({
    search,
    onSearchChange,
    statusFilter,
    onStatusFilterChange,
    fromDate,
    onFromDateChange,
    toDate,
    onToDateChange,
    branchId,
    onBranchFilterChange,
    clientId,
    onClientFilterChange,
    locationId,
    onLocationFilterChange,
    onClearFilters,
}: HistoryFiltersProps) {
    const branchesQuery =
        useBranches()

    const clientsQuery =
        useClients()

    const locationsQuery =
        useLocations(clientId)

    /**
     * Clients already include their Branch ID, so Branch -> Client scoping can
     * be applied locally without another request.
     */
    const availableClients =
        useMemo(
            () => {
                const clients =
                    clientsQuery.data ?? []

                if (!branchId) {
                    return clients
                }

                return clients.filter(
                    client =>
                        client.branchId === branchId,
                )
            },
            [
                branchId,
                clientsQuery.data,
            ],
        )

    const hasFilters =
        search.trim().length > 0 ||
        statusFilter !== 'COMPLETED' ||
        fromDate.length > 0 ||
        toDate.length > 0 ||
        branchId.length > 0 ||
        clientId.length > 0 ||
        locationId.length > 0

    return (
        <div className="space-y-3 rounded-xl border border-gray-200 bg-white p-4">
            <div className="grid gap-3 lg:grid-cols-[minmax(260px,1fr)_180px_180px_180px]">
            <div className="relative">
                <SearchMd className="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-gray-400" />

                <input
                    type="text"
                    value={search}
                    onChange={event =>
                        onSearchChange(
                            event.target.value,
                        )
                    }
                    placeholder="Search current page..."
                    className="w-full rounded-lg border border-gray-300 py-2 pl-9 pr-3 text-sm outline-none focus:border-gray-400"
                />
            </div>

            <select
                value={statusFilter}
                onChange={event =>
                    onStatusFilterChange(
                        event.target.value as HistoryStatusFilter,
                    )
                }
                className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm outline-none"
            >
                <option value="COMPLETED">
                    Covered + Cancelled
                </option>
                <option value="COVERED">
                    Covered
                </option>
                <option value="CANCELLED">
                    Cancelled
                </option>
                <option value="OPEN">
                    Open
                </option>
            </select>

            <input
                type="date"
                value={fromDate}
                onChange={event =>
                    onFromDateChange(
                        event.target.value,
                    )
                }
                aria-label="Coverage History from date"
                className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm outline-none"
            />

            <input
                type="date"
                value={toDate}
                onChange={event =>
                    onToDateChange(
                        event.target.value,
                    )
                }
                aria-label="Coverage History to date"
                className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm outline-none"
            />
            </div>

            <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-[1fr_1fr_1fr_auto]">
                <label className="text-sm font-medium text-gray-700">
                    Branch

                    <select
                        value={branchId}
                        onChange={event =>
                            onBranchFilterChange(
                                event.target.value,
                            )
                        }
                        disabled={
                            branchesQuery.isLoading ||
                            branchesQuery.isError
                        }
                        className="mt-1 w-full rounded-lg border border-gray-300 bg-white px-3 py-2 font-normal outline-none disabled:cursor-not-allowed disabled:bg-gray-50 disabled:text-gray-500"
                    >
                        <option value="">
                            All branches
                        </option>

                        {(branchesQuery.data ?? []).map(
                            branch => (
                                <option
                                    key={branch.id}
                                    value={branch.id}
                                >
                                    {branch.name}
                                </option>
                            ),
                        )}
                    </select>
                </label>

                <label className="text-sm font-medium text-gray-700">
                    Client

                    <select
                        value={clientId}
                        onChange={event =>
                            onClientFilterChange(
                                event.target.value,
                            )
                        }
                        disabled={
                            clientsQuery.isLoading ||
                            clientsQuery.isError
                        }
                        className="mt-1 w-full rounded-lg border border-gray-300 bg-white px-3 py-2 font-normal outline-none disabled:cursor-not-allowed disabled:bg-gray-50 disabled:text-gray-500"
                    >
                        <option value="">
                            All clients
                        </option>

                        {availableClients.map(
                            client => (
                                <option
                                    key={client.id}
                                    value={client.id}
                                >
                                    {client.name}
                                </option>
                            ),
                        )}
                    </select>
                </label>

                <label className="text-sm font-medium text-gray-700">
                    Location

                    <select
                        value={locationId}
                        onChange={event =>
                            onLocationFilterChange(
                                event.target.value,
                            )
                        }
                        disabled={
                            !clientId ||
                            locationsQuery.isLoading ||
                            locationsQuery.isError
                        }
                        className="mt-1 w-full rounded-lg border border-gray-300 bg-white px-3 py-2 font-normal outline-none disabled:cursor-not-allowed disabled:bg-gray-50 disabled:text-gray-500"
                    >
                        <option value="">
                            {clientId
                                ? 'All locations'
                                : 'Select a client first'}
                        </option>

                        {(locationsQuery.data ?? []).map(
                            location => (
                                <option
                                    key={location.id}
                                    value={location.id}
                                >
                                    {location.name}
                                </option>
                            ),
                        )}
                    </select>
                </label>

                <div className="flex items-end">
                    <button
                        type="button"
                        onClick={onClearFilters}
                        disabled={!hasFilters}
                        className="w-full rounded-lg border border-gray-300 bg-white px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50 xl:w-auto"
                    >
                        Clear Filters
                    </button>
                </div>
            </div>
        </div>
    )
}

type HistorySummaryProps = {
    totalItems: number
    currentPageItems: number
    visibleItems: number
}

function HistorySummary({
    totalItems,
    currentPageItems,
    visibleItems,
}: HistorySummaryProps) {
    return (
        <div className="flex flex-col gap-1 text-sm text-gray-500 sm:flex-row sm:items-center sm:justify-between">
            <p>
                {totalItems} historical Coverage Case{totalItems === 1 ? '' : 's'}
            </p>

            <p>
                Showing {visibleItems} of {currentPageItems} on this page
            </p>
        </div>
    )
}

type CoverageHistoryTableProps = {
    items: CoverageHistoryItem[]
    useMilitaryTime: boolean
    onViewDetails: (
        item: CoverageHistoryItem,
    ) => void
}

function CoverageHistoryTable({
    items,
    useMilitaryTime,
    onViewDetails,
}: CoverageHistoryTableProps) {
    if (items.length === 0) {
        return (
            <div className="rounded-xl border border-gray-200 bg-white px-6 py-12 text-center">
                <CheckCircle className="mx-auto size-8 text-gray-400" />

                <h2 className="mt-3 font-semibold text-gray-900">
                    No Coverage History
                </h2>

                <p className="mt-1 text-sm text-gray-500">
                    There are no historical Coverage Cases matching the current filters.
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
                            <TableHeader>Status</TableHeader>
                            <TableHeader>Reason</TableHeader>
                            <TableHeader>Shift</TableHeader>
                            <TableHeader>Client / Location</TableHeader>
                            <TableHeader>Original Employee</TableHeader>
                            <TableHeader>Replacement</TableHeader>
                            <TableHeader>Opened</TableHeader>
                            <TableHeader>Action</TableHeader>
                        </tr>
                    </thead>

                    <tbody className="divide-y divide-gray-100">
                        {items.map(item => (
                            <tr key={item.id}>
                                <td className="whitespace-nowrap px-4 py-4 align-top">
                                    <StatusBadge status={item.status} />
                                </td>

                                <td className="whitespace-nowrap px-4 py-4 align-top">
                                    <ReasonBadge reason={item.reason} />
                                </td>

                                <td className="whitespace-nowrap px-4 py-4 align-top">
                                    <p className="text-sm font-medium text-gray-900">
                                        {formatShiftDate(
                                            item.shiftStartLocalDateTime,
                                        )}
                                    </p>

                                    <p className="mt-1 text-sm text-gray-500">
                                        {formatShiftTimeRange(
                                            item.shiftStartLocalDateTime,
                                            item.shiftEndLocalDateTime,
                                            useMilitaryTime,
                                        )}
                                    </p>
                                </td>

                                <td className="px-4 py-4 align-top">
                                    <p className="text-sm font-medium text-gray-900">
                                        {item.clientName}
                                    </p>

                                    <p className="mt-1 text-sm text-gray-600">
                                        {item.locationName}
                                    </p>

                                    {item.siteName && (
                                        <p className="mt-1 text-xs text-gray-500">
                                            {item.siteName}
                                        </p>
                                    )}
                                </td>

                                <td className="px-4 py-4 align-top">
                                    <EmployeeDisplay
                                        firstName={item.originalEmployeeFirstName}
                                        lastName={item.originalEmployeeLastName}
                                        employeeNumber={item.originalEmployeeNumber}
                                        fallback="Unassigned"
                                    />
                                </td>

                                <td className="px-4 py-4 align-top">
                                    <EmployeeDisplay
                                        firstName={item.replacementEmployeeFirstName}
                                        lastName={item.replacementEmployeeLastName}
                                        employeeNumber={item.replacementEmployeeNumber}
                                        fallback="—"
                                    />
                                </td>

                                <td className="whitespace-nowrap px-4 py-4 align-top">
                                    <p className="text-sm text-gray-900">
                                        {formatAuditDateTime(
                                            item.openedAt,
                                        )}
                                    </p>

                                    <p className="mt-1 text-xs text-gray-500">
                                        by {employeeName(
                                            item.openedByEmployeeFirstName,
                                            item.openedByEmployeeLastName,
                                            'Unknown employee',
                                        )}
                                    </p>
                                </td>

                                <td className="whitespace-nowrap px-4 py-4 align-top">
                                    <button
                                        type="button"
                                        onClick={() =>
                                            onViewDetails(item)
                                        }
                                        className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50"
                                    >
                                        View Details
                                    </button>
                                </td>
                            </tr>
                        ))}
                    </tbody>
                </table>
            </div>
        </div>
    )
}

function TableHeader({
    children,
}: {
    children: React.ReactNode
}) {
    return (
        <th className="px-4 py-3 text-left text-xs font-medium uppercase tracking-wide text-gray-500">
            {children}
        </th>
    )
}

function StatusBadge({
    status,
}: {
    status: CoverageStatus
}) {
    const className =
        status === 'COVERED'
            ? 'bg-green-50 text-green-700'
            : status === 'CANCELLED'
              ? 'bg-gray-100 text-gray-700'
              : 'bg-amber-50 text-amber-700'

    return (
        <span
            className={`inline-flex rounded-full px-2.5 py-1 text-xs font-medium ${className}`}
        >
            {status === 'COVERED'
                ? 'Covered'
                : status === 'CANCELLED'
                  ? 'Cancelled'
                  : 'Open'}
        </span>
    )
}

function ReasonBadge({
    reason,
}: {
    reason: CoverageReason
}) {
    const className =
        reason === 'CALL_OUT'
            ? 'bg-red-50 text-red-700'
            : reason === 'REPLACEMENT_REQUIRED'
              ? 'bg-amber-50 text-amber-700'
              : 'bg-blue-50 text-blue-700'

    return (
        <span
            className={`inline-flex rounded-full px-2.5 py-1 text-xs font-medium ${className}`}
        >
            {coverageReasonLabels[reason]}
        </span>
    )
}

type EmployeeDisplayProps = {
    firstName: string | null
    lastName: string | null
    employeeNumber: string | null
    fallback: string
}

function EmployeeDisplay({
    firstName,
    lastName,
    employeeNumber,
    fallback,
}: EmployeeDisplayProps) {
    return (
        <div>
            <p className="text-sm font-medium text-gray-900">
                {employeeName(
                    firstName,
                    lastName,
                    fallback,
                )}
            </p>

            {employeeNumber && (
                <p className="mt-1 text-xs text-gray-500">
                    {employeeNumber}
                </p>
            )}
        </div>
    )
}

type HistoryPaginationProps = {
    page: number
    totalPages: number
    totalItems: number
    pageSize: number
    onPageChange: (page: number) => void
    isFetching: boolean
}

function HistoryPagination({
    page,
    totalPages,
    totalItems,
    pageSize,
    onPageChange,
    isFetching,
}: HistoryPaginationProps) {
    if (totalItems === 0) {
        return null
    }

    const firstItem =
        (page - 1) * pageSize + 1

    const lastItem =
        Math.min(
            page * pageSize,
            totalItems,
        )

    return (
        <div className="flex flex-col gap-3 rounded-xl border border-gray-200 bg-white px-4 py-3 sm:flex-row sm:items-center sm:justify-between">
            <p className="text-sm text-gray-500">
                Showing {firstItem}–{lastItem} of {totalItems}
                {isFetching ? ' · Refreshing…' : ''}
            </p>

            <div className="flex items-center gap-2">
                <button
                    type="button"
                    disabled={
                        page <= 1 ||
                        isFetching
                    }
                    onClick={() =>
                        onPageChange(page - 1)
                    }
                    className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                >
                    Previous
                </button>

                <span className="px-2 text-sm text-gray-600">
                    Page {page} of {Math.max(totalPages, 1)}
                </span>

                <button
                    type="button"
                    disabled={
                        page >= totalPages ||
                        isFetching
                    }
                    onClick={() =>
                        onPageChange(page + 1)
                    }
                    className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
                >
                    Next
                </button>
            </div>
        </div>
    )
}

type CoverageHistoryDetailModalProps = {
    item: CoverageHistoryItem
    useMilitaryTime: boolean
    onClose: () => void
}

function CoverageHistoryDetailModal({
    item,
    useMilitaryTime,
    onClose,
}: CoverageHistoryDetailModalProps) {
    return (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 p-4">
            <div className="max-h-[90vh] w-full max-w-2xl overflow-y-auto rounded-xl bg-white shadow-xl">
                <div className="flex items-start justify-between gap-4 border-b border-gray-200 p-5">
                    <div>
                        <div className="flex flex-wrap items-center gap-2">
                            <StatusBadge status={item.status} />
                            <ReasonBadge reason={item.reason} />
                        </div>

                        <h2 className="mt-3 text-lg font-semibold text-gray-900">
                            Coverage Audit Details
                        </h2>

                        <p className="mt-1 text-sm text-gray-500">
                            {item.clientName} · {item.locationName}
                        </p>
                    </div>

                    <button
                        type="button"
                        onClick={onClose}
                        className="rounded-lg border border-gray-300 bg-white px-3 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50"
                    >
                        Close
                    </button>
                </div>

                <div className="space-y-6 p-5">
                    <DetailSection title="Shift">
                        <DetailRow
                            label="Schedule"
                            value={`${formatShiftDate(
                                item.shiftStartLocalDateTime,
                            )} · ${formatShiftTimeRange(
                                item.shiftStartLocalDateTime,
                                item.shiftEndLocalDateTime,
                                useMilitaryTime,
                            )}`}
                        />
                        <DetailRow
                            label="Branch"
                            value={`${item.branchName} (${item.branchCode})`}
                        />
                        <DetailRow
                            label="Location"
                            value={[
                                item.locationName,
                                item.siteName,
                            ]
                                .filter(Boolean)
                                .join(' · ')}
                        />
                    </DetailSection>

                    <DetailSection title="Assignment">
                        <DetailRow
                            label="Original Employee"
                            value={employeeWithNumber(
                                item.originalEmployeeFirstName,
                                item.originalEmployeeLastName,
                                item.originalEmployeeNumber,
                                'Unassigned',
                            )}
                        />
                        <DetailRow
                            label="Replacement Employee"
                            value={employeeWithNumber(
                                item.replacementEmployeeFirstName,
                                item.replacementEmployeeLastName,
                                item.replacementEmployeeNumber,
                                '—',
                            )}
                        />
                    </DetailSection>

                    <DetailSection title="Audit Timeline">
                        <AuditEvent
                            label="Opened"
                            timestamp={item.openedAt}
                            firstName={item.openedByEmployeeFirstName}
                            lastName={item.openedByEmployeeLastName}
                            employeeNumber={item.openedByEmployeeNumber}
                        />

                        {item.coveredAt && (
                            <AuditEvent
                                label="Covered"
                                timestamp={item.coveredAt}
                                firstName={item.coveredByEmployeeFirstName}
                                lastName={item.coveredByEmployeeLastName}
                                employeeNumber={item.coveredByEmployeeNumber}
                            />
                        )}

                        {item.cancelledAt && (
                            <AuditEvent
                                label="Cancelled"
                                timestamp={item.cancelledAt}
                                firstName={item.cancelledByEmployeeFirstName}
                                lastName={item.cancelledByEmployeeLastName}
                                employeeNumber={item.cancelledByEmployeeNumber}
                            />
                        )}
                    </DetailSection>

                    <DetailSection title="Notes">
                        <p className="whitespace-pre-wrap text-sm text-gray-700">
                            {item.notes || 'No notes.'}
                        </p>
                    </DetailSection>
                </div>
            </div>
        </div>
    )
}

function DetailSection({
    title,
    children,
}: {
    title: string
    children: React.ReactNode
}) {
    return (
        <section>
            <h3 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
                {title}
            </h3>

            <div className="mt-3 space-y-3 rounded-lg border border-gray-200 p-4">
                {children}
            </div>
        </section>
    )
}

function DetailRow({
    label,
    value,
}: {
    label: string
    value: string
}) {
    return (
        <div className="grid gap-1 sm:grid-cols-[150px_1fr]">
            <p className="text-sm text-gray-500">
                {label}
            </p>

            <p className="text-sm font-medium text-gray-900">
                {value}
            </p>
        </div>
    )
}

type AuditEventProps = {
    label: string
    timestamp: string
    firstName: string | null
    lastName: string | null
    employeeNumber: string | null
}

function AuditEvent({
    label,
    timestamp,
    firstName,
    lastName,
    employeeNumber,
}: AuditEventProps) {
    return (
        <div className="grid gap-1 sm:grid-cols-[150px_1fr]">
            <p className="text-sm text-gray-500">
                {label}
            </p>

            <div>
                <p className="text-sm font-medium text-gray-900">
                    {formatAuditDateTime(timestamp)}
                </p>

                <p className="mt-1 text-xs text-gray-500">
                    {employeeWithNumber(
                        firstName,
                        lastName,
                        employeeNumber,
                        'Unknown employee',
                    )}
                </p>
            </div>
        </div>
    )
}

function employeeName(
    firstName: string | null,
    lastName: string | null,
    fallback: string,
): string {
    return [
        firstName,
        lastName,
    ]
        .filter(Boolean)
        .join(' ')
        .trim() || fallback
}

function employeeWithNumber(
    firstName: string | null,
    lastName: string | null,
    employeeNumber: string | null,
    fallback: string,
): string {
    const name =
        employeeName(
            firstName,
            lastName,
            fallback,
        )

    return employeeNumber
        ? `${name} (${employeeNumber})`
        : name
}

/**
 * Scheduled Shift values are LocalDateTime values representing the
 * Location's local wall-clock time, so they are formatted without timezone
 * conversion.
 */
function formatShiftDate(
    value: string,
): string {
    const [datePart] =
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

    if (!year || !month || !day) {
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

function formatShiftTime(
    value: string,
    useMilitaryTime: boolean,
): string {
    const [, timePart] =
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

/**
 * Coverage audit timestamps are UTC Instants, so normal Date formatting is
 * appropriate and displays the value in the browser's local timezone.
 */
function formatAuditDateTime(
    value: string,
): string {
    const date =
        new Date(value)

    if (Number.isNaN(date.getTime())) {
        return value
    }

    return new Intl.DateTimeFormat(
        undefined,
        {
            dateStyle: 'medium',
            timeStyle: 'short',
        },
    ).format(date)
}
