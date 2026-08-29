import 'package:flutter/material.dart';

import '../../../shared/theme/gc_colors.dart';
import '../../../shared/theme/gc_tokens.dart';
import '../../../shared/widgets/gc_badge.dart';
import '../../../shared/widgets/gc_card.dart';
import '../../dar/presentation/widgets/dar_history_card.dart';
import '../../patrols/presentation/widgets/shift_patrols_history_card.dart';
import '../../tasks/presentation/widgets/shift_tasks_history_card.dart';
import '../models/employee_shift.dart';
import '../state/schedule_controller.dart';

/// Read-only employee view of one scheduled Shift.
///
/// Completed Shifts expose historical operational records such as the final
/// checklist and DAR, but never expose mutation actions.
class ShiftDetailsPage extends StatelessWidget {
  const ShiftDetailsPage({
    required this.shift,
    required this.controller,
    super.key,
  });

  final EmployeeShift shift;
  final ScheduleController controller;

  @override
  Widget build(BuildContext context) {
    final isCompleted =
        shift.employeeClockOutUtc != null;

    return Scaffold(
      appBar: AppBar(
        backgroundColor:
            GcColors.backgroundSecondary,
        surfaceTintColor:
            Colors.transparent,
        title:
            const Text('Shift details'),
      ),
      body: ListView(
        padding:
            const EdgeInsets.fromLTRB(
          GcTokens.spaceXl,
          GcTokens.spaceLg,
          GcTokens.spaceXl,
          GcTokens.space3xl,
        ),
        children: [
          GcCard(
            child: Column(
              crossAxisAlignment:
                  CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Expanded(
                      child: Text(
                        shift.client.name,
                        style: Theme.of(
                          context,
                        ).textTheme.titleLarge,
                      ),
                    ),
                    GcBadge(
                      label:
                          _statusLabel(shift),
                      tone: shift.isClockedIn
                          ? GcBadgeTone.success
                          : GcBadgeTone.neutral,
                    ),
                  ],
                ),
                const SizedBox(
                  height: GcTokens.spaceXs,
                ),
                Text(
                  shift.site?.name ??
                      shift.location.name,
                  style: Theme.of(context)
                      .textTheme
                      .bodyMedium
                      ?.copyWith(
                        color: GcColors
                            .textTertiary,
                      ),
                ),
                const SizedBox(
                  height: GcTokens.spaceXl,
                ),
                _DetailRow(
                  icon: Icons
                      .calendar_today_outlined,
                  label: 'Date',
                  value: _formatFullDate(
                    shift
                        .startLocalDateTime,
                  ),
                ),
                const SizedBox(
                  height: GcTokens.spaceLg,
                ),
                _DetailRow(
                  icon:
                      Icons.schedule_outlined,
                  label: 'Time',
                  value:
                      '${_formatTime(context, shift.startLocalDateTime)} – '
                      '${_formatTime(context, shift.endLocalDateTime)}',
                ),
                const SizedBox(
                  height: GcTokens.spaceLg,
                ),
                _DetailRow(
                  icon: Icons
                      .location_on_outlined,
                  label: 'Location',
                  value:
                      shift.location.name,
                ),
                if (
                  shift.location
                          .formattedAddress !=
                      null
                ) ...[
                  const SizedBox(
                    height:
                        GcTokens.spaceLg,
                  ),
                  _DetailRow(
                    icon:
                        Icons.map_outlined,
                    label: 'Address',
                    value: shift
                        .location
                        .formattedAddress!,
                  ),
                ],
                if (shift.site != null) ...[
                  const SizedBox(
                    height:
                        GcTokens.spaceLg,
                  ),
                  _DetailRow(
                    icon: Icons
                        .shield_outlined,
                    label: 'Site',
                    value:
                        shift.site!.name,
                  ),
                ],
                if (
                  shift.employeeClockInUtc !=
                  null
                ) ...[
                  const SizedBox(
                    height:
                        GcTokens.spaceLg,
                  ),
                  _DetailRow(
                    icon:
                        Icons.login_outlined,
                    label: 'Clock In',
                    value: _formatDateTime(
                      context,
                      shift
                          .employeeClockInUtc!,
                    ),
                  ),
                ],
                if (
                  shift.employeeClockOutUtc !=
                  null
                ) ...[
                  const SizedBox(
                    height:
                        GcTokens.spaceLg,
                  ),
                  _DetailRow(
                    icon:
                        Icons.logout_outlined,
                    label: 'Clock Out',
                    value: _formatDateTime(
                      context,
                      shift
                          .employeeClockOutUtc!,
                    ),
                  ),
                ],
              ],
            ),
          ),

          if (shift.breaks.isNotEmpty) ...[
            const SizedBox(
              height: GcTokens.spaceLg,
            ),
            GcCard(
              child: _DetailRow(
                icon:
                    Icons.coffee_outlined,
                label: 'Breaks',
                value:
                    shift.breaks.length == 1
                        ? '${shift.totalBreakMinutes} minutes'
                        : '${shift.breaks.length} breaks · '
                            '${shift.totalBreakMinutes} minutes total',
              ),
            ),
          ],

          if (
            shift.notes != null &&
            shift.notes!
                .trim()
                .isNotEmpty
          ) ...[
            const SizedBox(
              height: GcTokens.spaceLg,
            ),
            GcCard(
              child: Column(
                crossAxisAlignment:
                    CrossAxisAlignment.start,
                children: [
                  Text(
                    'Shift notes',
                    style:
                        Theme.of(context)
                            .textTheme
                            .titleMedium,
                  ),
                  const SizedBox(
                    height:
                        GcTokens.spaceSm,
                  ),
                  Text(
                    shift.notes!,
                    style:
                        Theme.of(context)
                            .textTheme
                            .bodyMedium,
                  ),
                ],
              ),
            ),
          ],

          /*
           * Completed Shift operational history.
           *
           * Both widgets use read endpoints only. The mobile backend continues
           * to reject task/DAR writes once Clock Out has been recorded.
           */
          if (isCompleted) ...[
            const SizedBox(
              height: GcTokens.spaceXl,
            ),
            ShiftTasksHistoryCard(
              shift: shift,
              controller: controller,
            ),
            const SizedBox(
              height: GcTokens.spaceLg,
            ),
            ShiftPatrolsHistoryCard(
              shift: shift,
              controller: controller,
            ),
            const SizedBox(
              height: GcTokens.spaceLg,
            ),
            DarHistoryCard(
              shift: shift,
              controller: controller,
            ),
          ],
        ],
      ),
    );
  }
}

class _DetailRow extends StatelessWidget {
  const _DetailRow({
    required this.icon,
    required this.label,
    required this.value,
  });

  final IconData icon;
  final String label;
  final String value;

  @override
  Widget build(BuildContext context) {
    return Row(
      crossAxisAlignment:
          CrossAxisAlignment.start,
      children: [
        Icon(
          icon,
          size: 20,
          color:
              GcColors.textTertiary,
        ),
        const SizedBox(
          width: GcTokens.spaceMd,
        ),
        Expanded(
          child: Column(
            crossAxisAlignment:
                CrossAxisAlignment.start,
            children: [
              Text(
                label,
                style:
                    const TextStyle(
                  color: GcColors
                      .textTertiary,
                  fontSize: 12,
                  fontWeight:
                      FontWeight.w500,
                ),
              ),
              const SizedBox(
                height:
                    GcTokens.spaceXs,
              ),
              Text(
                value,
                style:
                    const TextStyle(
                  color: GcColors
                      .textPrimary,
                  fontSize: 14,
                  fontWeight:
                      FontWeight.w500,
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }
}

String _statusLabel(
  EmployeeShift shift,
) {
  if (shift.isClockedIn) {
    return 'Clocked in';
  }

  if (
    shift.employeeClockOutUtc !=
    null
  ) {
    return 'Completed';
  }

  final now = DateTime.now();

  if (now.isBefore(shift.startLocalDateTime)) {
    return 'Upcoming';
  }

  /*
   * Scheduled time alone never means operationally "In progress".
   * Without an actual Clock In this remains a scheduled/missed assignment.
   */
  if (now.isAfter(shift.endLocalDateTime)) {
    return 'Missed';
  }

  return 'Scheduled';
}

String _formatTime(
  BuildContext context,
  DateTime dateTime,
) {
  return MaterialLocalizations.of(
    context,
  ).formatTimeOfDay(
    TimeOfDay.fromDateTime(
      dateTime,
    ),
  );
}

String _formatDateTime(
  BuildContext context,
  DateTime value,
) {
  final local = value.toLocal();

  final date =
      MaterialLocalizations.of(
    context,
  ).formatMediumDate(
    local,
  );

  final time =
      MaterialLocalizations.of(
    context,
  ).formatTimeOfDay(
    TimeOfDay.fromDateTime(
      local,
    ),
  );

  return '$date · $time';
}

String _formatFullDate(
  DateTime value,
) {
  const weekdays = [
    'Monday',
    'Tuesday',
    'Wednesday',
    'Thursday',
    'Friday',
    'Saturday',
    'Sunday',
  ];

  const months = [
    'January',
    'February',
    'March',
    'April',
    'May',
    'June',
    'July',
    'August',
    'September',
    'October',
    'November',
    'December',
  ];

  return '${weekdays[value.weekday - 1]}, '
      '${months[value.month - 1]} ${value.day}, ${value.year}';
}
