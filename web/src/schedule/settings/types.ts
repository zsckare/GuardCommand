// src/schedule/settings/types.ts

export type ScheduleGeneralSettings = {
    id: string
    companyId: string

    weekStartDay:
    | 'MONDAY'
    | 'TUESDAY'
    | 'WEDNESDAY'
    | 'THURSDAY'
    | 'FRIDAY'
    | 'SATURDAY'
    | 'SUNDAY'

    weekStartTime: string

    payrollSplitDay: boolean
    billingSplitDay: boolean
    useMilitaryTime: boolean
}

export type UpdateScheduleGeneralSettingsRequest = {
    weekStartDay: ScheduleGeneralSettings['weekStartDay']
    weekStartTime: string

    payrollSplitDay: boolean
    billingSplitDay: boolean
    useMilitaryTime: boolean
}

export type BreakTreatment =
    | 'NONE'
    | 'BASE'
    | 'WORK'

export type BreakTypeStatus =
    | 'ACTIVE'
    | 'INACTIVE'

export type BreakType = {
    id: string
    companyId: string

    code: string
    name: string

    payrollTreatment: BreakTreatment
    billingTreatment: BreakTreatment

    defaultDurationMinutes:
    number | null

    status: BreakTypeStatus
}

export type CreateBreakTypeRequest = {
    code: string
    name: string

    payrollTreatment: BreakTreatment
    billingTreatment: BreakTreatment

    defaultDurationMinutes:
    number | null
}

export type UpdateBreakTypeRequest = {
    code: string
    name: string

    payrollTreatment: BreakTreatment
    billingTreatment: BreakTreatment

    defaultDurationMinutes:
    number | null

    status: BreakTypeStatus
}