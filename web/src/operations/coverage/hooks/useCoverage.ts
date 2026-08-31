import {
    useMutation,
    useQuery,
    useQueryClient,
} from '@tanstack/react-query'

import {
    assignCoverageReplacement,
    assignUnassignedShift,
    cancelCoverageCase,
    getOpenCoverageCases,
    openCoverageCase,
    requireShiftReplacement,
} from '../api/coverageApi'

import type {
    AssignCoverageReplacementRequest,
    OpenCoverageCaseRequest,
} from '../types'
import {
    liveOperationsKeys,
} from '../../live/hooks/useLiveOperations'
/**
 * React Query keys owned by the Coverage module.
 */
export const coverageKeys = {
    all: ['operations', 'coverage'] as const,

    open: () =>
        [
            ...coverageKeys.all,
            'open',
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

        onSuccess: () => {
            /**
             * The assigned Coverage Case is no longer OPEN,
             * so refresh the Coverage projection.
             */
            queryClient.invalidateQueries({
                queryKey:
                    coverageKeys.open(),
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

        onSuccess: () => {
            queryClient.invalidateQueries({
                queryKey:
                    coverageKeys.open(),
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

        onSuccess: () => {
            queryClient.invalidateQueries({
                queryKey:
                    coverageKeys.open(),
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