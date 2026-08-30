import 'package:flutter/material.dart';

import '../../../shared/theme/gc_colors.dart';
import '../../../shared/theme/gc_tokens.dart';
import '../../../shared/widgets/gc_badge.dart';
import '../../../shared/widgets/gc_button.dart';
import '../../../shared/widgets/gc_card.dart';
import '../../../shared/widgets/gc_page_header.dart';
import '../../dar/presentation/widgets/dar_card.dart';
import '../../incidents/presentation/widgets/incident_reports_card.dart';
import '../../tasks/presentation/widgets/shift_tasks_card.dart';
import '../../patrols/presentation/widgets/shift_patrols_card.dart';
import '../../schedule/models/employee_shift.dart';
import '../../schedule/presentation/shift_details_page.dart';
import '../../schedule/state/schedule_controller.dart';
import 'widgets/post_orders_card.dart';
import 'widgets/shift_operational_overview_card.dart';

/// Operational screen centered around the employee's real attendance state.
///
/// A scheduled time never changes the Shift to "In progress" by itself.
/// Operational state comes only from the server-backed Clock In / Clock Out
/// timestamps contained in [EmployeeShift].
class MyShiftPage extends StatelessWidget {
  const MyShiftPage({
    required this.scheduleController,
    super.key,
  });

  final ScheduleController scheduleController;

  @override
  Widget build(BuildContext context) {
    return SafeArea(
      child: RefreshIndicator(
        onRefresh: scheduleController.refresh,
        child: ListView(
          physics: const AlwaysScrollableScrollPhysics(),
          padding: const EdgeInsets.fromLTRB(
            GcTokens.spaceXl,
            GcTokens.space2xl,
            GcTokens.spaceXl,
            GcTokens.space3xl,
          ),
          children: [
            const GcPageHeader(
              title: 'My Shift',
              subtitle: 'Everything you need for your current assignment.',
            ),
            const SizedBox(height: GcTokens.space2xl),
            ListenableBuilder(
              listenable: scheduleController,
              builder: (context, _) {
                if (scheduleController.isLoading &&
                    !scheduleController.hasLoaded) {
                  return const _LoadingCard();
                }

                final activeShift = _findClockedInShift(
                  scheduleController.shifts,
                );

                if (activeShift != null) {
                  return _ClockedInShiftView(
                    shift: activeShift,
                    controller: scheduleController,
                  );
                }

                final scheduledShift = _findRelevantScheduledShift(
                  scheduleController.shifts,
                );

                if (scheduledShift != null) {
                  return _ScheduledShiftView(
                    shift: scheduledShift,
                    controller: scheduleController,
                  );
                }

                return _NoShiftView(
                  message: scheduleController.errorMessage,
                );
              },
            ),
          ],
        ),
      ),
    );
  }

  /// A Shift is active only when Clock In exists and Clock Out does not.
  EmployeeShift? _findClockedInShift(
    List<EmployeeShift> shifts,
  ) {
    final clockedIn = shifts
        .where((shift) => shift.isClockedIn)
        .toList()
      ..sort(
        (a, b) => a.startLocalDateTime.compareTo(
          b.startLocalDateTime,
        ),
      );

    return clockedIn.isEmpty ? null : clockedIn.first;
  }

  /// Finds the next Shift that has not been clocked in or clocked out.
  ///
  /// A Shift whose start time already arrived remains Scheduled until Clock In.
  EmployeeShift? _findRelevantScheduledShift(
    List<EmployeeShift> shifts,
  ) {
    final now = DateTime.now();

    final relevant = shifts
        .where(
          (shift) =>
              shift.employeeClockInUtc == null &&
              shift.employeeClockOutUtc == null &&
              shift.endLocalDateTime.isAfter(now),
        )
        .toList()
      ..sort(
        (a, b) => a.startLocalDateTime.compareTo(
          b.startLocalDateTime,
        ),
      );

    return relevant.isEmpty ? null : relevant.first;
  }
}

/// Active-duty experience. Operational modules are visible only in this state.
class _ClockedInShiftView extends StatelessWidget {
  const _ClockedInShiftView({
    required this.shift,
    required this.controller,
  });

  final EmployeeShift shift;
  final ScheduleController controller;

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        GcCard(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Row(
                children: [
                  Expanded(
                    child: Text(
                      'Current shift',
                      style: TextStyle(
                        color: GcColors.textPrimary,
                        fontSize: 16,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                  ),
                  GcBadge(
                    label: 'Clocked in',
                    tone: GcBadgeTone.success,
                  ),
                ],
              ),
              const SizedBox(height: GcTokens.spaceLg),
              _AssignmentHeader(shift: shift),
              const SizedBox(height: GcTokens.spaceLg),
              _ShiftTiming(shift: shift),
              if (shift.employeeClockInUtc != null) ...[
                const SizedBox(height: GcTokens.spaceSm),
                _InfoRow(
                  icon: Icons.login_outlined,
                  text:
                      'Clocked in at ${_formatClockTimestamp(shift.employeeClockInUtc!)}',
                ),
              ],
              const SizedBox(height: GcTokens.spaceLg),
              _OpenDetailsButton(
                shift: shift,
                controller: controller,
              ),
            ],
          ),
        ),
        const SizedBox(height: GcTokens.spaceLg),

        ShiftOperationalOverviewCard(
          shift: shift,
          controller: controller,
        ),
        const SizedBox(height: GcTokens.spaceLg),

        if (shift.breaks.isNotEmpty) ...[
          _ScheduledBreaksCard(
            shift: shift,
            controller: controller,
          ),
          const SizedBox(height: GcTokens.spaceLg),
        ],

        // Post Orders are operational data and appear only after Clock In.
        PostOrdersCard(
          shift: shift,
          controller: controller,
        ),
        const SizedBox(height: GcTokens.spaceLg),
        ShiftTasksCard(
          shift: shift,
          controller: controller,
        ),
        const SizedBox(height: GcTokens.spaceLg),
        ShiftPatrolsCard(
          shift: shift,
          controller: controller,
        ),
        const SizedBox(height: GcTokens.spaceLg),
        DarCard(
          shift: shift,
          controller: controller,
        ),
        const SizedBox(height: GcTokens.spaceLg),
        IncidentReportsCard(
          shift: shift,
          controller: controller,
        ),
        const SizedBox(height: GcTokens.spaceXl),

        if (controller.clockActionErrorMessage != null) ...[
          _ActionError(
            message: controller.clockActionErrorMessage!,
          ),
          const SizedBox(height: GcTokens.spaceMd),
        ],

        GcButton(
          label: 'Clock Out',
          icon: Icons.logout,
          isLoading: controller.isClockActionLoading,
          onPressed: () => _confirmClockOut(
            context,
          ),
        ),
      ],
    );
  }

  Future<void> _confirmClockOut(
    BuildContext context,
  ) async {
    final shouldClockOut = await showDialog<bool>(
          context: context,
          builder: (dialogContext) {
            return AlertDialog(
              title: const Text('Clock out?'),
              content: const Text(
                'This will end your active shift attendance.',
              ),
              actions: [
                TextButton(
                  onPressed: () {
                    Navigator.of(dialogContext).pop(false);
                  },
                  child: const Text('Cancel'),
                ),
                FilledButton(
                  onPressed: () {
                    Navigator.of(dialogContext).pop(true);
                  },
                  child: const Text('Clock Out'),
                ),
              ],
            );
          },
        ) ??
        false;

    if (!shouldClockOut || !context.mounted) {
      return;
    }

    final success = await controller.clockOut(shift);

    if (!context.mounted) {
      return;
    }

    if (success) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Clock Out recorded.'),
        ),
      );
    }
  }
}

/// Pre-clock-in experience.
///
/// Post Orders, Tasks, Activity and Clock Out are intentionally absent.
class _ScheduledShiftView extends StatelessWidget {
  const _ScheduledShiftView({
    required this.shift,
    required this.controller,
  });

  final EmployeeShift shift;
  final ScheduleController controller;

  @override
  Widget build(BuildContext context) {
    final now = DateTime.now();
    final hasStarted = !now.isBefore(
      shift.startLocalDateTime,
    );

    return Column(
      children: [
        GcCard(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  const Expanded(
                    child: Text(
                      'Scheduled shift',
                      style: TextStyle(
                        color: GcColors.textPrimary,
                        fontSize: 16,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                  ),
                  GcBadge(
                    label: hasStarted ? 'Scheduled' : 'Upcoming',
                    tone: GcBadgeTone.neutral,
                  ),
                ],
              ),
              const SizedBox(height: GcTokens.spaceLg),
              _AssignmentHeader(shift: shift),
              const SizedBox(height: GcTokens.spaceLg),
              _ShiftTiming(shift: shift),
              const SizedBox(height: GcTokens.spaceLg),
              _OpenDetailsButton(
                shift: shift,
                controller: controller,
              ),
            ],
          ),
        ),
        const SizedBox(height: GcTokens.spaceXl),

        if (controller.clockActionErrorMessage != null) ...[
          _ActionError(
            message: controller.clockActionErrorMessage!,
          ),
          const SizedBox(height: GcTokens.spaceMd),
        ],

        GcButton(
          label: 'Clock In',
          icon: Icons.login,
          isLoading: controller.isClockActionLoading,
          // V1 enables Clock In at the scheduled start time. Later this can be
          // replaced by a configurable early-clock-in/geofence policy.
          onPressed: hasStarted
              ? () => _clockIn(context)
              : null,
        ),
        if (!hasStarted) ...[
          const SizedBox(height: GcTokens.spaceSm),
          Text(
            'Clock In becomes available at your scheduled start time.',
            textAlign: TextAlign.center,
            style: Theme.of(context).textTheme.bodySmall?.copyWith(
                  color: GcColors.textTertiary,
                ),
          ),
        ],
      ],
    );
  }

  Future<void> _clockIn(
    BuildContext context,
  ) async {
    final success = await controller.clockIn(shift);

    if (!context.mounted) {
      return;
    }

    if (success) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Clock In recorded.'),
        ),
      );
    }
  }
}

class _AssignmentHeader extends StatelessWidget {
  const _AssignmentHeader({
    required this.shift,
  });

  final EmployeeShift shift;

  @override
  Widget build(BuildContext context) {
    final title = shift.site?.name ?? shift.location.name;
    final subtitle = shift.site == null
        ? shift.client.name
        : '${shift.location.name} · ${shift.client.name}';

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          title,
          style: Theme.of(context).textTheme.titleLarge,
        ),
        const SizedBox(height: GcTokens.spaceXs),
        Text(
          subtitle,
          style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                color: GcColors.textTertiary,
              ),
        ),
      ],
    );
  }
}

class _ShiftTiming extends StatelessWidget {
  const _ShiftTiming({
    required this.shift,
  });

  final EmployeeShift shift;

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        _InfoRow(
          icon: Icons.calendar_today_outlined,
          text: _formatDate(shift.startLocalDateTime),
        ),
        const SizedBox(height: GcTokens.spaceSm),
        _InfoRow(
          icon: Icons.schedule_outlined,
          text:
              '${_formatTime(shift.startLocalDateTime)} – ${_formatTime(shift.endLocalDateTime)}',
        ),
        if (shift.totalBreakMinutes > 0) ...[
          const SizedBox(height: GcTokens.spaceSm),
          _InfoRow(
            icon: Icons.coffee_outlined,
            text: '${shift.totalBreakMinutes} min scheduled break',
          ),
        ],
      ],
    );
  }
}

class _OpenDetailsButton extends StatelessWidget {
  const _OpenDetailsButton({
    required this.shift,
    required this.controller,
  });

  final EmployeeShift shift;
  final ScheduleController controller;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      borderRadius: BorderRadius.circular(
        GcTokens.radiusLg,
      ),
      onTap: () {
        Navigator.of(context).push(
          MaterialPageRoute<void>(
            builder: (_) => ShiftDetailsPage(
              shift: shift,
              controller: controller,
            ),
          ),
        );
      },
      child: const Padding(
        padding: EdgeInsets.symmetric(
          vertical: GcTokens.spaceSm,
        ),
        child: Row(
          mainAxisAlignment: MainAxisAlignment.end,
          children: [
            Text(
              'View shift details',
              style: TextStyle(
                color: GcColors.textSecondary,
                fontSize: 14,
                fontWeight: FontWeight.w600,
              ),
            ),
            SizedBox(width: GcTokens.spaceXs),
            Icon(
              Icons.chevron_right,
              size: 20,
              color: GcColors.textTertiary,
            ),
          ],
        ),
      ),
    );
  }
}


/// Shows the breaks that were scheduled for the active Shift.
///
/// At this point the mobile API exposes timing and duration, but not the
/// Break Type display name. Until that DTO is enriched, the UI labels them
/// sequentially as Break 1, Break 2, etc.
class _ScheduledBreaksCard extends StatelessWidget {
  const _ScheduledBreaksCard({
    required this.shift,
    required this.controller,
  });

  final EmployeeShift shift;
  final ScheduleController controller;

  @override
  Widget build(BuildContext context) {
    final breaks = shift.breaks;

    return GcCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                width: 40,
                height: 40,
                decoration: BoxDecoration(
                  color: GcColors.backgroundTertiary,
                  borderRadius: BorderRadius.circular(
                    GcTokens.radiusLg,
                  ),
                ),
                child: const Icon(
                  Icons.coffee_outlined,
                  size: 20,
                  color: GcColors.textSecondary,
                ),
              ),
              const SizedBox(width: GcTokens.spaceMd),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'Breaks',
                      style: Theme.of(context).textTheme.titleMedium,
                    ),
                    const SizedBox(height: GcTokens.spaceXs),
                    Text(
                      '${breaks.length} ${breaks.length == 1 ? 'break' : 'breaks'} scheduled',
                      style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                            color: GcColors.textTertiary,
                          ),
                    ),
                  ],
                ),
              ),
            ],
          ),
          const SizedBox(height: GcTokens.spaceLg),
          for (var index = 0; index < breaks.length; index++) ...[
            _ScheduledBreakRow(
              shift: shift,
              breakItem: breaks[index],
              controller: controller,
            ),
            if (index < breaks.length - 1)
              const Padding(
                padding: EdgeInsets.symmetric(
                  vertical: GcTokens.spaceMd,
                ),
                child: Divider(
                  height: 1,
                  color: GcColors.borderPrimary,
                ),
              ),
          ],
        ],
      ),
    );
  }
}

class _ScheduledBreakRow extends StatelessWidget {
  const _ScheduledBreakRow({
    required this.shift,
    required this.breakItem,
    required this.controller,
  });

  final EmployeeShift shift;
  final EmployeeShiftBreak breakItem;
  final ScheduleController controller;

  @override
  Widget build(BuildContext context) {
    final scheduledStart = breakItem.startLocalDateTime;
    final scheduledEnd = breakItem.endLocalDateTime;

    final scheduledTimeLabel = scheduledStart == null
        ? 'Flexible time'
        : scheduledEnd == null
            ? _formatTime(scheduledStart)
            : '${_formatTime(scheduledStart)} – ${_formatTime(scheduledEnd)}';

    final statusLabel = breakItem.isCompleted
        ? 'Completed'
        : breakItem.isClockedIn
            ? 'On break'
            : 'Scheduled';

    final statusTone = breakItem.isCompleted
        ? GcBadgeTone.success
        : breakItem.isClockedIn
            ? GcBadgeTone.warning
            : GcBadgeTone.neutral;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    breakItem.breakTypeName,
                    style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                          color: GcColors.textPrimary,
                          fontWeight: FontWeight.w600,
                        ),
                  ),
                  const SizedBox(height: GcTokens.spaceXs),
                  Text(
                    '$scheduledTimeLabel · ${breakItem.durationMinutes} min',
                    style: Theme.of(context).textTheme.bodySmall?.copyWith(
                          color: GcColors.textTertiary,
                        ),
                  ),
                ],
              ),
            ),
            const SizedBox(width: GcTokens.spaceMd),
            GcBadge(
              label: statusLabel,
              tone: statusTone,
            ),
          ],
        ),
        if (breakItem.employeeClockInUtc != null) ...[
          const SizedBox(height: GcTokens.spaceSm),
          Text(
            breakItem.employeeClockOutUtc == null
                ? 'Started ${_formatClockTimestamp(breakItem.employeeClockInUtc!)}'
                : '${_formatClockTimestamp(breakItem.employeeClockInUtc!)} – '
                    '${_formatClockTimestamp(breakItem.employeeClockOutUtc!)}',
            style: Theme.of(context).textTheme.bodySmall?.copyWith(
                  color: GcColors.textSecondary,
                ),
          ),
        ],
        const SizedBox(height: GcTokens.spaceMd),
        SizedBox(
          width: double.infinity,
          child: breakItem.isCompleted
              ? OutlinedButton.icon(
                  onPressed: null,
                  icon: const Icon(Icons.check_circle_outline),
                  label: const Text('Break completed'),
                )
              : breakItem.isClockedIn
                  ? FilledButton.icon(
                      onPressed: controller.isClockActionLoading
                          ? null
                          : () => _endBreak(context),
                      icon: const Icon(Icons.play_arrow_outlined),
                      label: Text(
                        controller.isClockActionLoading
                            ? 'Saving...'
                            : 'End Break',
                      ),
                    )
                  : OutlinedButton.icon(
                      onPressed: controller.isClockActionLoading
                          ? null
                          : () => _startBreak(context),
                      icon: const Icon(Icons.coffee_outlined),
                      label: Text(
                        controller.isClockActionLoading
                            ? 'Saving...'
                            : 'Start Break',
                      ),
                    ),
        ),
      ],
    );
  }

  Future<void> _startBreak(
    BuildContext context,
  ) async {
    final success = await controller.clockInBreak(
      shift: shift,
      breakItem: breakItem,
    );

    if (!context.mounted) {
      return;
    }

    if (success) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            '${breakItem.breakTypeName} started.',
          ),
        ),
      );
    }
  }

  Future<void> _endBreak(
    BuildContext context,
  ) async {
    final success = await controller.clockOutBreak(
      shift: shift,
      breakItem: breakItem,
    );

    if (!context.mounted) {
      return;
    }

    if (success) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(
            '${breakItem.breakTypeName} completed.',
          ),
        ),
      );
    }
  }
}

class _OperationalPlaceholder extends StatelessWidget {
  const _OperationalPlaceholder({
    required this.icon,
    required this.title,
    required this.message,
  });

  final IconData icon;
  final String title;
  final String message;

  @override
  Widget build(BuildContext context) {
    return GcCard(
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Container(
            width: 40,
            height: 40,
            decoration: BoxDecoration(
              color: GcColors.backgroundTertiary,
              borderRadius: BorderRadius.circular(
                GcTokens.radiusLg,
              ),
            ),
            child: Icon(
              icon,
              size: 20,
              color: GcColors.textSecondary,
            ),
          ),
          const SizedBox(width: GcTokens.spaceMd),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: Theme.of(context).textTheme.titleMedium,
                ),
                const SizedBox(height: GcTokens.spaceXs),
                Text(
                  message,
                  style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                        color: GcColors.textTertiary,
                      ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

class _ActionError extends StatelessWidget {
  const _ActionError({
    required this.message,
  });

  final String message;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(
        GcTokens.spaceMd,
      ),
      decoration: BoxDecoration(
        color: GcColors.errorSoft,
        borderRadius: BorderRadius.circular(
          GcTokens.radiusLg,
        ),
      ),
      child: Text(
        message,
        style: Theme.of(context).textTheme.bodyMedium?.copyWith(
              color: GcColors.errorPrimary,
            ),
      ),
    );
  }
}

class _InfoRow extends StatelessWidget {
  const _InfoRow({
    required this.icon,
    required this.text,
  });

  final IconData icon;
  final String text;

  @override
  Widget build(BuildContext context) {
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Icon(
          icon,
          size: 18,
          color: GcColors.textTertiary,
        ),
        const SizedBox(width: GcTokens.spaceSm),
        Expanded(
          child: Text(
            text,
            style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                  color: GcColors.textSecondary,
                ),
          ),
        ),
      ],
    );
  }
}

class _NoShiftView extends StatelessWidget {
  const _NoShiftView({
    this.message,
  });

  final String? message;

  @override
  Widget build(BuildContext context) {
    return GcCard(
      child: Padding(
        padding: const EdgeInsets.symmetric(
          vertical: GcTokens.spaceXl,
        ),
        child: Column(
          children: [
            Container(
              width: 48,
              height: 48,
              decoration: BoxDecoration(
                color: GcColors.backgroundTertiary,
                borderRadius: BorderRadius.circular(
                  GcTokens.radiusXl,
                ),
              ),
              child: const Icon(
                Icons.shield_outlined,
                color: GcColors.textSecondary,
              ),
            ),
            const SizedBox(height: GcTokens.spaceMd),
            const Text(
              'No shift right now',
              style: TextStyle(
                color: GcColors.textPrimary,
                fontSize: 16,
                fontWeight: FontWeight.w600,
              ),
            ),
            const SizedBox(height: GcTokens.spaceXs),
            Text(
              message ??
                  'Your next scheduled assignment will appear here.',
              textAlign: TextAlign.center,
              style: Theme.of(context).textTheme.bodyMedium?.copyWith(
                    color: GcColors.textTertiary,
                  ),
            ),
          ],
        ),
      ),
    );
  }
}

class _LoadingCard extends StatelessWidget {
  const _LoadingCard();

  @override
  Widget build(BuildContext context) {
    return const GcCard(
      child: SizedBox(
        height: 180,
        child: Center(
          child: CircularProgressIndicator(
            strokeWidth: 2,
          ),
        ),
      ),
    );
  }
}

String _formatDate(DateTime dateTime) {
  const months = [
    'Jan',
    'Feb',
    'Mar',
    'Apr',
    'May',
    'Jun',
    'Jul',
    'Aug',
    'Sep',
    'Oct',
    'Nov',
    'Dec',
  ];

  const weekdays = [
    'Mon',
    'Tue',
    'Wed',
    'Thu',
    'Fri',
    'Sat',
    'Sun',
  ];

  return '${weekdays[dateTime.weekday - 1]}, '
      '${months[dateTime.month - 1]} ${dateTime.day}';
}

String _formatTime(DateTime dateTime) {
  final hour = dateTime.hour;
  final minute = dateTime.minute.toString().padLeft(2, '0');
  final suffix = hour >= 12 ? 'PM' : 'AM';
  final displayHour = hour == 0
      ? 12
      : hour > 12
          ? hour - 12
          : hour;

  return '$displayHour:$minute $suffix';
}

/// UTC timestamps returned by the API are converted to device local time only
/// for presentation.
String _formatClockTimestamp(
  DateTime dateTime,
) {
  return _formatTime(
    dateTime.toLocal(),
  );
}
