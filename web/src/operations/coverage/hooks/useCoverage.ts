import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    assignCoverageReplacement,
    assignUnassignedShift,
    cancelCoverageCase,
    getCoverageHistory,
    getOpenCoverageCases,
    getReplacementCandidates,
    openCoverageCase,
    requireShiftReplacement,
} from '../api/coverageApi'

import type {
    AssignCoverageReplacementRequest,
    CoverageHistoryParams,
    OpenCoverageCaseRequest,
} from '../types'

import {
    liveOperationsKeys,
} from '../../live/hooks/useLiveOperations'

/**
 * React Query keys owned by the Coverage module.
 */
export const coverageKeys = {
    all: [
        'operations',
        'coverage',
    ] as const,

    open: () =>
        [
            ...coverageKeys.all,
            'open',
        ] as const,

    /**
     * Cache key for paginated Coverage History.
     *
     * Filters and pagination are part of the key so React Query keeps
     * independent cache entries for each History query.
     */
    history: (
        params: CoverageHistoryParams,
    ) =>
        [
            ...coverageKeys.all,
            'history',
            params,
        ] as const,

    /**
     * Cache key for replacement candidates belonging to a Shift.
     *
     * The Shift ID is part of the key so each Coverage Case gets its own
     * candidate list.
     */
    replacementCandidates: (
        shiftId: string,
    ) =>
        [
            ...coverageKeys.all,
            'replacement-candidates',
            shiftId,
        ] as const,
}

/**
 * Loads all currently OPEN Coverage Cases.
 */
export function useOpenCoverageCases() {
    return useQuery({
        queryKey:
            coverageKeys.open(),

        queryFn:
            getOpenCoverageCases,

        refetchInterval:
            30_000,
    })
}

/**
 * Loads paginated Coverage History.
 *
 * Company isolation and Branch Scope are enforced by the backend.
 *
 * Filters and pagination are included in the React Query cache key so
 * navigating between pages or changing filters maintains independent
 * cached results.
 */
export function useCoverageHistory(
    params: CoverageHistoryParams,
) {
    return useQuery({
        queryKey:
            coverageKeys.history(
                params,
            ),

        queryFn:
            () =>
                getCoverageHistory(
                    params,
                ),

        /**
         * Historical Coverage changes less frequently than the active
         * Dispatch board, so a short stale window avoids unnecessary
         * network requests while navigating between History pages.
         */
        staleTime:
            30_000,
    })
}

/**
 * Loads possible replacement Employees for a Shift.
 *
 * The backend is responsible for determining:
 *
 * - Employee ACTIVE status
 * - Employee -> Branch Access
 * - original Employee exclusion
 * - schedule conflicts
 *
 * A candidate with a schedule conflict remains in the response with
 * available=false so the UI can explain why that Employee cannot be selected.
 *
 * The query is disabled when no Shift ID is available.
 */
export function useReplacementCandidates(
    shiftId:
        string | null,
) {
    return useQuery({
        queryKey:
            coverageKeys.replacementCandidates(
                shiftId ?? 'none',
            ),

        queryFn:
            () =>
                getReplacementCandidates(
                    shiftId as string,
                ),

        enabled:
            shiftId !== null,

        staleTime:
            10_000,
    })
}

type OpenCoverageVariables = {
    shiftId: string
    request: OpenCoverageCaseRequest
}

/**
 * Opens a Coverage workflow for a Shift.
 */
export function useOpenCoverageCase() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            shiftId,
            request,
        }: OpenCoverageVariables) =>
            openCoverageCase(
                shiftId,
                request,
            ),

        onSuccess: () => {
            queryClient.invalidateQueries({
                queryKey:
                    coverageKeys.open(),
            })
        },
    })
}

type AssignReplacementVariables = {
    coverageCaseId: string
    request: AssignCoverageReplacementRequest
}

/**
 * Assigns a replacement Employee and refreshes Coverage state.
 */
export function useAssignCoverageReplacement() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            coverageCaseId,
            request,
        }: AssignReplacementVariables) =>
            assignCoverageReplacement(
                coverageCaseId,
                request,
            ),

        onSuccess: (
            coverageCase,
        ) => {

            /**
             * The assigned Coverage Case is no longer OPEN,
             * so refresh the Coverage projection.
             */
            queryClient.invalidateQueries({
                queryKey:
                    coverageKeys.open(),
            })

            /**
             * The completed Coverage Case now belongs to History.
             *
             * Using the History key prefix invalidates every cached History
             * page/filter combination without affecting unrelated queries.
             */
            queryClient.invalidateQueries({
                queryKey: [
                    ...coverageKeys.all,
                    'history',
                ],
            })

            /**
             * The replacement candidate list for this Shift is now stale.
             */
            queryClient.invalidateQueries({
                queryKey:
                    coverageKeys.replacementCandidates(
                        coverageCase.shiftId,
                    ),
            })

            /**
             * Assigning a replacement changes ShiftsTable.employeeId.
             *
             * Live Operations must refresh immediately so the dashboard
             * displays the replacement Employee without waiting for the
             * automatic polling interval.
             */
            queryClient.invalidateQueries({
                queryKey:
                    liveOperationsKeys.all,
            })
        },
    })
}

/**
 * Cancels an OPEN Coverage Case.
 *
 * Once cancelled, the Case disappears from both Dispatch / Coverage
 * and Live Operations because both consume the OPEN Coverage query.
 *
 * It also becomes part of Coverage History.
 */
export function useCancelCoverageCase() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: (
            coverageCaseId: string,
        ) =>
            cancelCoverageCase(
                coverageCaseId,
            ),

        onSuccess: (
            coverageCase,
        ) => {

            queryClient.invalidateQueries({
                queryKey:
                    coverageKeys.open(),
            })

            /**
             * The cancelled Coverage Case now belongs to History.
             */
            queryClient.invalidateQueries({
                queryKey: [
                    ...coverageKeys.all,
                    'history',
                ],
            })

            /**
             * The Coverage Case is no longer active, so any cached candidate
             * list associated with its Shift should be refreshed if requested
             * again.
             */
            queryClient.invalidateQueries({
                queryKey:
                    coverageKeys.replacementCandidates(
                        coverageCase.shiftId,
                    ),
            })

            queryClient.invalidateQueries({
                queryKey:
                    liveOperationsKeys.all,
            })
        },
    })
}

type AssignUnassignedShiftVariables = {
    shiftId: string
    replacementEmployeeId: string
}

/**
 * Assigns an Employee directly to an unassigned Shift.
 */
export function useAssignUnassignedShift() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            shiftId,
            replacementEmployeeId,
        }: AssignUnassignedShiftVariables) =>
            assignUnassignedShift(
                shiftId,
                replacementEmployeeId,
            ),

        onSuccess: (
            coverageCase,
        ) => {

            queryClient.invalidateQueries({
                queryKey:
                    coverageKeys.open(),
            })

            /**
             * Assigning an Employee to an implicit UNASSIGNED Shift creates
             * and completes a persisted Coverage Case in one transaction.
             *
             * The newly COVERED Case must therefore appear in History.
             */
            queryClient.invalidateQueries({
                queryKey: [
                    ...coverageKeys.all,
                    'history',
                ],
            })

            queryClient.invalidateQueries({
                queryKey:
                    coverageKeys.replacementCandidates(
                        coverageCase.shiftId,
                    ),
            })

            queryClient.invalidateQueries({
                queryKey:
                    liveOperationsKeys.all,
            })
        },
    })
}

type RequireShiftReplacementVariables = {
    shiftId: string
    notes?: string
}

/**
 * Opens a REPLACEMENT_REQUIRED Coverage Case for a Shift.
 *
 * Live Operations uses this when an assigned Employee is confirmed as
 * a No Show and Dispatch needs to find another Employee.
 */
export function useRequireShiftReplacement() {
    const queryClient =
        useQueryClient()

    return useMutation({
        mutationFn: ({
            shiftId,
            notes,
        }: RequireShiftReplacementVariables) =>
            requireShiftReplacement(
                shiftId,
                notes,
            ),

        onSuccess: () => {

            /**
             * The new Coverage Case must appear immediately in Dispatch.
             */
            queryClient.invalidateQueries({
                queryKey:
                    coverageKeys.open(),
            })

            /**
             * Refresh Live Operations so the page can react to the new
             * operational state without waiting for the polling interval.
             */
            queryClient.invalidateQueries({
                queryKey:
                    liveOperationsKeys.all,
            })
        },
    })
}