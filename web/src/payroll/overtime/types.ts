export type OvertimeStateListItem = {
    stateId: string
    stateCode: string
    stateName: string
    configured: boolean
}

export type OvertimeRule = {
    active: boolean
    minimumHours: string
    multiplier: string
}

export type OvertimeSettings = {
    stateId: string
    stateCode: string
    stateName: string
    configured: boolean

    dailyOvertime: OvertimeRule
    dailyDoubleOvertime: OvertimeRule

    weeklyOvertime: OvertimeRule
    weeklyDoubleOvertime: OvertimeRule

    seventhDayOvertime: OvertimeRule
    seventhDayDoubleOvertime: OvertimeRule

    allowPyramidOvertime: boolean
}

export type UpdateOvertimeSettingsRequest = {
    dailyOvertime: OvertimeRule
    dailyDoubleOvertime: OvertimeRule

    weeklyOvertime: OvertimeRule
    weeklyDoubleOvertime: OvertimeRule

    seventhDayOvertime: OvertimeRule
    seventhDayDoubleOvertime: OvertimeRule

    allowPyramidOvertime: boolean
}