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