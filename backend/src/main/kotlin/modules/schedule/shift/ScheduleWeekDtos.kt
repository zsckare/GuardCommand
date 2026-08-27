package com.modules.schedule.week

import kotlinx.serialization.Serializable

@Serializable
data class PublishScheduleWeekRequest(
    val branchId: String,
    val localDateTime: String,
)

@Serializable
data class PublishScheduleWeekResponse(
    val branchId: String,
    val weekStart: String,

    val rangeStart: String,
    val rangeEnd: String,

    val published: Boolean,

    val publishedShifts: Int,
    val alreadyPublished: Boolean,

    val publishedAt: String?,
    val publishedByEmployeeId: String?,
)

fun PublishScheduleWeekResult.toResponse():
        PublishScheduleWeekResponse =
    PublishScheduleWeekResponse(
        branchId =
            weekState.branchId
                .toString(),

        weekStart =
            weekState.weekStart
                .toString(),

        rangeStart =
            rangeStart
                .toString(),

        rangeEnd =
            rangeEnd
                .toString(),

        published =
            weekState.published,

        publishedShifts =
            publishedShifts,

        alreadyPublished =
            alreadyPublished,

        publishedAt =
            weekState.publishedAt
                ?.toString(),

        publishedByEmployeeId =
            weekState
                .publishedByEmployeeId
                ?.toString(),
    )


@Serializable
data class UnpublishScheduleWeekRequest(
    val branchId: String,
    val localDateTime: String,
)

@Serializable
data class UnpublishScheduleWeekResponse(
    val branchId: String,
    val weekStart: String,

    val rangeStart: String,
    val rangeEnd: String,

    val published: Boolean,

    val unpublishedShifts: Int,
    val alreadyUnpublished: Boolean,

    val publishedAt: String?,
    val publishedByEmployeeId: String?,
)


fun UnpublishScheduleWeekResult.toResponse():
        UnpublishScheduleWeekResponse =
    UnpublishScheduleWeekResponse(
        branchId =
            weekState.branchId
                .toString(),

        weekStart =
            weekState.weekStart
                .toString(),

        rangeStart =
            rangeStart
                .toString(),

        rangeEnd =
            rangeEnd
                .toString(),

        published =
            weekState.published,

        unpublishedShifts =
            unpublishedShifts,

        alreadyUnpublished =
            alreadyUnpublished,

        publishedAt =
            weekState.publishedAt
                ?.toString(),

        publishedByEmployeeId =
            weekState
                .publishedByEmployeeId
                ?.toString(),
    )

@Serializable
data class ScheduleWeekStateResponse(
    val branchId: String,
    val weekStart: String,

    val published: Boolean,

    val publishedAt: String?,
    val publishedByEmployeeId: String?,
)

fun ScheduleWeekState.toResponse():
        ScheduleWeekStateResponse =
    ScheduleWeekStateResponse(
        branchId =
            branchId.toString(),

        weekStart =
            weekStart.toString(),

        published =
            published,

        publishedAt =
            publishedAt
                ?.toString(),

        publishedByEmployeeId =
            publishedByEmployeeId
                ?.toString(),
    )