// src/schedule/hooks/useScheduleView.ts

import {
    useState,
} from 'react'

import type {
    ScheduleFilters,
    ScheduleGroupBy,
    ScheduleViewMode,
} from '../types'

const EMPTY_FILTERS:
    ScheduleFilters = {
    employeeId: null,
    clientId: null,
    locationId: null,
    siteId: null,
}

export function useScheduleView() {

    const [
        viewMode,
        setViewMode,
    ] = useState<ScheduleViewMode>(
        'week',
    )

    const [
        groupBy,
        setGroupBy,
    ] = useState<ScheduleGroupBy>(
        'employee',
    )

    const [
        selectedDate,
        setSelectedDate,
    ] = useState(
        startOfToday(),
    )

    /*
     * Branch is part of the Schedule context,
     * not a secondary filter.
     */
    const [
        selectedBranchId,
        setSelectedBranchId,
    ] = useState<string | null>(
        null,
    )

    const [
        filters,
        setFilters,
    ] = useState<ScheduleFilters>(
        EMPTY_FILTERS,
    )

    function goToday() {
        setSelectedDate(
            startOfToday(),
        )
    }

    function goPrevious() {
        setSelectedDate(
            (current) =>
                addDays(
                    current,
                    viewMode === 'week'
                        ? -7
                        : -1,
                ),
        )
    }

    function goNext() {
        setSelectedDate(
            (current) =>
                addDays(
                    current,
                    viewMode === 'week'
                        ? 7
                        : 1,
                ),
        )
    }

    function changeBranch(
        branchId: string | null,
    ) {
        setSelectedBranchId(
            branchId,
        )

        /*
         * Filters depend on the Branch
         * context, so reset them when the
         * operational Branch changes.
         */
        setFilters(
            EMPTY_FILTERS,
        )
    }

    function setEmployeeFilter(
        employeeId: string | null,
    ) {
        setFilters(
            (current) => ({
                ...current,
                employeeId,
            }),
        )
    }

    function setClientFilter(
        clientId: string | null,
    ) {
        setFilters(
            (current) => ({
                ...current,

                clientId,

                /*
                 * Location and Site belong to
                 * the previous Client and must
                 * be cleared.
                 */
                locationId: null,
                siteId: null,
            }),
        )
    }

    function setLocationFilter(
        locationId: string | null,
    ) {
        setFilters(
            (current) => ({
                ...current,

                locationId,

                /*
                 * Site belongs to Location.
                 */
                siteId: null,
            }),
        )
    }

    function setSiteFilter(
        siteId: string | null,
    ) {
        setFilters(
            (current) => ({
                ...current,
                siteId,
            }),
        )
    }

    function clearFilters() {
        setFilters(
            EMPTY_FILTERS,
        )
    }

    return {
        viewMode,
        setViewMode,

        groupBy,
        setGroupBy,

        selectedDate,
        setSelectedDate,

        selectedBranchId,
        changeBranch,

        filters,

        setEmployeeFilter,
        setClientFilter,
        setLocationFilter,
        setSiteFilter,

        clearFilters,

        goToday,
        goPrevious,
        goNext,
    }
}

function startOfToday():
    Date {

    const now =
        new Date()

    return new Date(
        now.getFullYear(),
        now.getMonth(),
        now.getDate(),
    )
}

function addDays(
    date: Date,
    days: number,
): Date {

    const result =
        new Date(
            date,
        )

    result.setDate(
        result.getDate() +
            days,
    )

    return result
}