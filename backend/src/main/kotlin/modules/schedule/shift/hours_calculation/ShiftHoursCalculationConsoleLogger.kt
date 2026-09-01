package com.modules.schedule.shift.hours_calculation

import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationInput
import com.modules.schedule.shift.hours_calculation.model.ShiftHoursCalculationResult
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Development logger used to inspect Shift Hours Calculation results
 * directly from the Kotlin console.
 *
 * Logger de desarrollo utilizado para inspeccionar los resultados de
 * Shift Hours Calculation directamente desde la consola de Kotlin.
 *
 * This logger does not persist anything.
 *
 * Este logger no persiste ningún dato.
 */
class ShiftHoursCalculationConsoleLogger {

    /**
     * Prints calculation input information, overtime rules, generated
     * segments, accumulation snapshots and aggregate totals.
     *
     * Imprime información del input de cálculo, reglas de overtime,
     * segmentos generados, snapshots de acumulación y totales
     * agregados.
     */
    fun log(
        shift: ShiftHoursCalculationInput,
        result: ShiftHoursCalculationResult,
    ) {

        println()
        println(
            "============================================================"
        )
        println(
            "SHIFT HOURS CALCULATION"
        )
        println(
            "============================================================"
        )

        println(
            "Shift:       ${shift.shiftId}"
        )

        println(
            "Employee:    ${shift.employeeId ?: "UNASSIGNED"}"
        )

        println(
            "Location:    ${shift.locationId}"
        )

        println(
            "Timezone:    ${shift.locationTimezone}"
        )

        println(
            "Scheduled:   " +
                    "${shift.scheduledStartUtc} -> " +
                    "${shift.scheduledEndUtc}"
        )

        println(
            "Publication: ${shift.publicationStatus}"
        )

        println(
            "Lifecycle:   ${shift.lifecycleStatus}"
        )

        println()

        logOvertimeRules(
            shift =
                shift,
        )

        println()

        logSegments(
            result =
                result,
        )

        println()

        logAccumulation(
            result =
                result,
        )

        println()

        logTotals(
            result =
                result,
        )

        println(
            "============================================================"
        )
        println()
    }

    /**
     * Prints the overtime configuration received from PostgreSQL.
     *
     * Imprime la configuración de overtime recibida desde PostgreSQL.
     */
    private fun logOvertimeRules(
        shift: ShiftHoursCalculationInput,
    ) {

        println(
            "OVERTIME RULES"
        )

        println(
            "------------------------------------------------------------"
        )

        val rules =
            shift.overtimeRules

        if (
            rules == null
        ) {
            println(
                "No overtime rules configured."
            )

            return
        }

        println(
            "Daily OT Active:        " +
                    rules.dailyOtActive
        )

        println(
            "Daily OT Threshold:     " +
                    (
                            rules.dailyOtMinHours
                                ?: "-"
                            )
        )

        println(
            "Daily Double Active:    " +
                    rules.dailyDoubleOtActive
        )

        println(
            "Daily Double Threshold: " +
                    (
                            rules.dailyDoubleOtMinHours
                                ?: "-"
                            )
        )

        println(
            "Weekly OT Active:       " +
                    rules.weeklyOtActive
        )

        println(
            "Weekly OT Threshold:    " +
                    (
                            rules.weeklyOtMinHours
                                ?: "-"
                            )
        )

        println(
            "Weekly Double Active:   " +
                    rules.weeklyDoubleOtActive
        )

        println(
            "Weekly Double Threshold:" +
                    " " +
                    (
                            rules.weeklyDoubleOtMinHours
                                ?: "-"
                            )
        )

        println(
            "Seventh Day OT Active:  " +
                    rules.seventhDayOtActive
        )

        println(
            "Seventh Day Threshold:  " +
                    (
                            rules.seventhDayOtMinHours
                                ?: "-"
                            )
        )

        println(
            "7th Day Double Active:  " +
                    rules.seventhDayDoubleOtActive
        )

        println(
            "7th Day Double Threshold: " +
                    (
                            rules.seventhDayDoubleOtMinHours
                                ?: "-"
                            )
        )

        println(
            "Pyramid OT:             " +
                    rules.allowPyramidOt
        )
    }

    /**
     * Prints every generated calculation segment.
     *
     * Imprime cada segmento generado por el cálculo.
     */
    private fun logSegments(
        result: ShiftHoursCalculationResult,
    ) {

        println(
            "SEGMENTS"
        )

        println(
            "------------------------------------------------------------"
        )

        if (
            result.segments.isEmpty()
        ) {
            println(
                "No segments."
            )

            return
        }

        result.segments
            .forEachIndexed { index, segment ->

                println(
                    "#${index + 1}"
                )

                println(
                    "  Type:     ${segment.type}"
                )

                println(
                    "  Start:    ${segment.start}"
                )

                println(
                    "  End:      ${segment.end}"
                )

                println(
                    "  Seconds:  ${segment.durationSeconds}"
                )

                println(
                    "  Hours:    " +
                            formatHours(
                                segment.durationSeconds
                            )
                )

                println()
            }
    }

    /**
     * Prints Daily and Weekly accumulation snapshots.
     *
     * Imprime los snapshots de acumulación Daily y Weekly.
     *
     * Daily accumulation can contain more than one calculation day when a
     * Shift crosses one or more PostgreSQL-resolved UTC day boundaries.
     *
     * La acumulación Daily puede contener más de un día de cálculo cuando
     * un Shift cruza una o más fronteras UTC de día resueltas por
     * PostgreSQL.
     *
     * WORKED and PROJECTED are displayed independently while Total
     * represents their combined accumulated duration.
     *
     * WORKED y PROJECTED se muestran de manera independiente mientras
     * Total representa su duración acumulada combinada.
     */
    private fun logAccumulation(
        result: ShiftHoursCalculationResult,
    ) {

        println(
            "ACCUMULATION"
        )

        println(
            "------------------------------------------------------------"
        )

        /*
         * Prefer the new per-day accumulation model.
         *
         * Preferimos el nuevo modelo de acumulación por día.
         *
         * This is especially important for cross-midnight Shifts because
         * the singular legacy snapshots cannot represent multiple Daily
         * accumulators correctly.
         *
         * Esto es especialmente importante para Shifts cross-midnight
         * porque los snapshots singulares legacy no pueden representar
         * correctamente múltiples acumuladores Daily.
         */
        if (
            result.dailyAccumulations.isNotEmpty()
        ) {

            println(
                "Daily:"
            )

            result.dailyAccumulations
                .forEachIndexed { index, daily ->

                    println()

                    println(
                        "  Day #${index + 1}"
                    )

                    println(
                        "  Calculation Day Start: " +
                                daily.calculationDayStartUtc
                    )

                    println()

                    println(
                        "  Before:"
                    )

                    println(
                        "    Worked:      " +
                                formatHours(
                                    daily.before.workedSeconds
                                ) +
                                "h"
                    )

                    println(
                        "    Projected:   " +
                                formatHours(
                                    daily.before.projectedSeconds
                                ) +
                                "h"
                    )

                    println(
                        "    Total:       " +
                                formatHours(
                                    daily.before.accumulatedSeconds
                                ) +
                                "h"
                    )

                    println()

                    println(
                        "  After:"
                    )

                    println(
                        "    Worked:      " +
                                formatHours(
                                    daily.after.workedSeconds
                                ) +
                                "h"
                    )

                    println(
                        "    Projected:   " +
                                formatHours(
                                    daily.after.projectedSeconds
                                ) +
                                "h"
                    )

                    println(
                        "    Total:       " +
                                formatHours(
                                    daily.after.accumulatedSeconds
                                ) +
                                "h"
                    )

                    println()

                    println(
                        "  Contributed:"
                    )

                    println(
                        "    Worked:      " +
                                formatHours(
                                    daily.contributedWorkedSeconds
                                ) +
                                "h"
                    )

                    println(
                        "    Projected:   " +
                                formatHours(
                                    daily.contributedProjectedSeconds
                                ) +
                                "h"
                    )

                    println(
                        "    Total:       " +
                                formatHours(
                                    daily.contributedSeconds
                                ) +
                                "h"
                    )
                }
        } else {

            /*
             * Defensive compatibility fallback.
             *
             * Fallback defensivo de compatibilidad.
             *
             * Some isolated or legacy results may still expose only the
             * singular Daily snapshots.
             *
             * Algunos resultados aislados o legacy todavía pueden exponer
             * solamente los snapshots Daily singulares.
             */
            println(
                "Daily Before:"
            )

            println(
                "  Worked:      " +
                        formatHours(
                            result
                                .dailyAccumulationBefore
                                .workedSeconds
                        ) +
                        "h"
            )

            println(
                "  Projected:   " +
                        formatHours(
                            result
                                .dailyAccumulationBefore
                                .projectedSeconds
                        ) +
                        "h"
            )

            println(
                "  Total:       " +
                        formatHours(
                            result
                                .dailyAccumulationBefore
                                .accumulatedSeconds
                        ) +
                        "h"
            )

            println()

            println(
                "Daily After:"
            )

            println(
                "  Worked:      " +
                        formatHours(
                            result
                                .dailyAccumulationAfter
                                .workedSeconds
                        ) +
                        "h"
            )

            println(
                "  Projected:   " +
                        formatHours(
                            result
                                .dailyAccumulationAfter
                                .projectedSeconds
                        ) +
                        "h"
            )

            println(
                "  Total:       " +
                        formatHours(
                            result
                                .dailyAccumulationAfter
                                .accumulatedSeconds
                        ) +
                        "h"
            )
        }

        println()

        println(
            "Weekly Before:"
        )

        println(
            "  Worked:      " +
                    formatHours(
                        result
                            .weeklyAccumulationBefore
                            .workedSeconds
                    ) +
                    "h"
        )

        println(
            "  Projected:   " +
                    formatHours(
                        result
                            .weeklyAccumulationBefore
                            .projectedSeconds
                    ) +
                    "h"
        )

        println(
            "  Total:       " +
                    formatHours(
                        result
                            .weeklyAccumulationBefore
                            .accumulatedSeconds
                    ) +
                    "h"
        )

        println()

        println(
            "Weekly After:"
        )

        println(
            "  Worked:      " +
                    formatHours(
                        result
                            .weeklyAccumulationAfter
                            .workedSeconds
                    ) +
                    "h"
        )

        println(
            "  Projected:   " +
                    formatHours(
                        result
                            .weeklyAccumulationAfter
                            .projectedSeconds
                    ) +
                    "h"
        )

        println(
            "  Total:       " +
                    formatHours(
                        result
                            .weeklyAccumulationAfter
                            .accumulatedSeconds
                    ) +
                    "h"
        )
    }

    /**
     * Prints aggregate totals by classification.
     *
     * Imprime los totales agregados por clasificación.
     */
    private fun logTotals(
        result: ShiftHoursCalculationResult,
    ) {

        println(
            "TOTALS"
        )

        println(
            "------------------------------------------------------------"
        )

        println(
            "Regular:          " +
                    formatHours(
                        result.regularSeconds
                    ) +
                    "h"
        )

        println(
            "Daily OT:         " +
                    formatHours(
                        result.dailyOvertimeSeconds
                    ) +
                    "h"
        )

        println(
            "Daily Double OT:  " +
                    formatHours(
                        result.dailyDoubleOvertimeSeconds
                    ) +
                    "h"
        )

        println(
            "Weekly OT:        " +
                    formatHours(
                        result.weeklyOvertimeSeconds
                    ) +
                    "h"
        )

        println(
            "Weekly Double OT: " +
                    formatHours(
                        result.weeklyDoubleOvertimeSeconds
                    ) +
                    "h"
        )

        println(
            "Seventh Day OT:   " +
                    formatHours(
                        result.seventhDayOvertimeSeconds
                    ) +
                    "h"
        )

        println(
            "7th Day Double:   " +
                    formatHours(
                        result.seventhDayDoubleOvertimeSeconds
                    ) +
                    "h"
        )

        println(
            "Total:            " +
                    formatHours(
                        result.totalSeconds
                    ) +
                    "h"
        )
    }

    /**
     * Converts seconds to a readable decimal hour representation.
     *
     * Convierte segundos a una representación legible de horas
     * decimales.
     *
     * Examples / Ejemplos:
     *
     * 3600  -> 1
     * 5400  -> 1.5
     * 28800 -> 8
     */
    private fun formatHours(
        seconds: Long,
    ): String {

        if (
            seconds == 0L
        ) {
            return "0"
        }

        return BigDecimal
            .valueOf(
                seconds
            )
            .divide(
                BigDecimal.valueOf(
                    3600L
                ),
                4,
                RoundingMode.HALF_UP,
            )
            .stripTrailingZeros()
            .toPlainString()
    }
}