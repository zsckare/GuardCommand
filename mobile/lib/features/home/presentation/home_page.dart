import 'package:flutter/material.dart';

import '../../../shared/theme/gc_colors.dart';
import '../../../shared/theme/gc_tokens.dart';
import '../../../shared/widgets/gc_badge.dart';
import '../../../shared/widgets/gc_card.dart';
import '../../../shared/widgets/gc_page_header.dart';
import '../../schedule/models/employee_shift.dart';
import '../../schedule/presentation/shift_details_page.dart';
import '../../schedule/state/schedule_controller.dart';

/// Lightweight employee landing dashboard.
///
/// Home answers "What is happening today?" and routes the employee to the
/// deeper Schedule/My Shift tabs. Actual operational work stays in My Shift.
class HomePage extends StatefulWidget {
  const HomePage({
    required this.scheduleController,
    required this.onOpenSchedule,
    required this.onOpenMyShift,
    super.key,
  });

  final ScheduleController scheduleController;
  final VoidCallback onOpenSchedule;
  final VoidCallback onOpenMyShift;

  @override
  State<HomePage> createState() => _HomePageState();
}

/// Shift-centered employee landing dashboard.
///
/// Home intentionally remains a read/navigation surface. Clock In / Clock Out
/// stay in My Shift, where they continue to be online-only and require direct
/// backend confirmation.
class _HomePageState extends State<HomePage> {
  String? _loadedOperationalShiftId;

  @override
  void initState() {
    super.initState();
    widget.scheduleController.addListener(_handleScheduleChange);
    WidgetsBinding.instance.addPostFrameCallback((_) {
      _handleScheduleChange();
    });
  }

  @override
  void didUpdateWidget(covariant HomePage oldWidget) {
    super.didUpdateWidget(oldWidget);

    if (oldWidget.scheduleController != widget.scheduleController) {
      oldWidget.scheduleController.removeListener(_handleScheduleChange);
      widget.scheduleController.addListener(_handleScheduleChange);
      _loadedOperationalShiftId = null;

      WidgetsBinding.instance.addPostFrameCallback((_) {
        _handleScheduleChange();
      });
    }
  }

  @override
  void dispose() {
    widget.scheduleController.removeListener(_handleScheduleChange);
    super.dispose();
  }

  /// Loads the active Shift's lightweight operational collections once.
  ///
  /// The controller caches each collection by Shift, so opening My Shift later
  /// reuses the same data rather than issuing duplicate requests.
  void _handleScheduleChange() {
    final active = _findActiveShift(widget.scheduleController.shifts);

    if (active == null || _loadedOperationalShiftId == active.id) {
      return;
    }

    _loadedOperationalShiftId = active.id;

    Future.wait<void>([
      widget.scheduleController.loadShiftTasks(active),
      widget.scheduleController.loadShiftPatrols(active),
      widget.scheduleController.loadDar(active),
      widget.scheduleController.loadIncidentReports(active),
      widget.scheduleController.loadPostOrders(active),
    ]);
  }

  @override
  Widget build(BuildContext context) {
    final controller = widget.scheduleController;

    return SafeArea(
      child: RefreshIndicator(
        onRefresh: controller.refresh,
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
              title: 'Today',
              subtitle:
                  'Your current assignment and the work that needs attention.',
            ),
            const SizedBox(height: GcTokens.space2xl),
            ListenableBuilder(
              listenable: controller,
              builder: (context, _) {
                if (controller.isLoading && !controller.hasLoaded) {
                  return const _DashboardLoading();
                }

                final activeShift = _findActiveShift(controller.shifts);
                final nextShift = _nextScheduledShift(controller.shifts);

                return Column(
                  children: [
                    _CurrentStatusCard(
                      activeShift: activeShift,
                      nextShift: nextShift,
                      controller: controller,
                      onOpenMyShift: widget.onOpenMyShift,
                    ),
                    const SizedBox(height: GcTokens.spaceLg),
                    _NextShiftSection(
                      controller: controller,
                    ),
                  ],
                );
              },
            ),
            const SizedBox(height: GcTokens.spaceLg),
            _QuickActionsCard(
              onOpenMyShift: widget.onOpenMyShift,
              onOpenSchedule: widget.onOpenSchedule,
            ),
          ],
        ),
      ),
    );
  }

  EmployeeShift? _findActiveShift(
    List<EmployeeShift> shifts,
  ) {
    final active = shifts.where((shift) => shift.isClockedIn).toList()
      ..sort(
        (left, right) => left.startLocalDateTime.compareTo(
          right.startLocalDateTime,
        ),
      );

    return active.isEmpty ? null : active.first;
  }

  EmployeeShift? _nextScheduledShift(
    List<EmployeeShift> shifts,
  ) {
    final now = DateTime.now();

    final candidates = shifts
        .where(
          (shift) =>
              !shift.isClockedIn &&
              shift.employeeClockOutUtc == null &&
              shift.endLocalDateTime.isAfter(now),
        )
        .toList()
      ..sort(
        (left, right) => left.startLocalDateTime.compareTo(
          right.startLocalDateTime,
        ),
      );

    return candidates.isEmpty ? null : candidates.first;
  }
}

class _CurrentStatusCard extends StatelessWidget {
  const _CurrentStatusCard({
    required this.activeShift,
    required this.nextShift,
    required this.controller,
    required this.onOpenMyShift,
  });

  final EmployeeShift? activeShift;
  final EmployeeShift? nextShift;
  final ScheduleController controller;
  final VoidCallback onOpenMyShift;

  @override
  Widget build(BuildContext context) {
    final active = activeShift;

    if (active != null) {
      return GcCard(
        onTap: onOpenMyShift,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Row(
              children: [
                Expanded(
                  child: Text(
                    'Current status',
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
            Text(
              active.site?.name ?? active.location.name,
              style: Theme.of(context).textTheme.titleLarge,
            ),
            const SizedBox(height: GcTokens.spaceXs),
            Text(
              active.client.name,
              style: Theme.of(context)
                  .textTheme
                  .bodyMedium
                  ?.copyWith(
                    color: GcColors.textTertiary,
                  ),
            ),
            const SizedBox(height: GcTokens.spaceMd),
            _InfoRow(
              icon: Icons.schedule_outlined,
              text:
                  '${_formatTime(active.startLocalDateTime)} – '
                  '${_formatTime(active.endLocalDateTime)}'
                  ' • ${_elapsedLabel(active)}',
            ),
            const SizedBox(height: GcTokens.spaceSm),
            _InfoRow(
              icon: Icons.login_outlined,
              text: active.employeeClockInUtc == null
                  ? 'Active shift'
                  : 'Clocked in ${_formatTime(active.employeeClockInUtc!.toLocal())}',
            ),
            const SizedBox(height: GcTokens.spaceLg),
            _OperationalProgress(
              shift: active,
              controller: controller,
            ),
            const SizedBox(height: GcTokens.spaceLg),
            const Row(
              mainAxisAlignment: MainAxisAlignment.end,
              children: [
                Text(
                  'Open My Shift',
                  style: TextStyle(
                    color: GcColors.textSecondary,
                    fontSize: 14,
                    fontWeight: FontWeight.w600,
                  ),
                ),
                SizedBox(width: GcTokens.spaceXs),
                Icon(
                  Icons.arrow_forward,
                  size: 18,
                  color: GcColors.textSecondary,
                ),
              ],
            ),
          ],
        ),
      );
    }

    return GcCard(
      onTap: nextShift == null ? null : onOpenMyShift,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Row(
            children: [
              Expanded(
                child: Text(
                  'Current status',
                  style: TextStyle(
                    color: GcColors.textPrimary,
                    fontSize: 16,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ),
              GcBadge(
                label: 'Off duty',
                tone: GcBadgeTone.neutral,
              ),
            ],
          ),
          const SizedBox(height: GcTokens.spaceMd),
          Text(
            nextShift == null
                ? 'You do not have an active shift.'
                : 'Your next assignment is ${_relativeDateLabel(nextShift!.startLocalDateTime).toLowerCase()}.',
            style: const TextStyle(
              color: GcColors.textSecondary,
              fontSize: 13,
            ),
          ),
        ],
      ),
    );
  }
}

class _OperationalProgress extends StatelessWidget {
  const _OperationalProgress({
    required this.shift,
    required this.controller,
  });

  final EmployeeShift shift;
  final ScheduleController controller;

  @override
  Widget build(BuildContext context) {
    final tasks = controller.shiftTasksFor(shift.id);
    final patrols = controller.shiftPatrolsFor(shift.id);
    final dar = controller.darEntriesFor(shift.id);
    final incidents = controller.incidentReportsFor(shift.id);

    final completedTasks =
        tasks.where((task) => task.isCompleted).length;
    final completedPatrols =
        patrols.where((patrol) => patrol.status.isCompleted).length;

    return Container(
      decoration: BoxDecoration(
        color: GcColors.backgroundSecondary,
        borderRadius: BorderRadius.circular(
          GcTokens.radiusLg,
        ),
      ),
      padding: const EdgeInsets.all(GcTokens.spaceMd),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text(
            'Shift progress',
            style: TextStyle(
              color: GcColors.textPrimary,
              fontSize: 13,
              fontWeight: FontWeight.w600,
            ),
          ),
          const SizedBox(height: GcTokens.spaceMd),
          Wrap(
            spacing: GcTokens.spaceMd,
            runSpacing: GcTokens.spaceMd,
            children: [
              _ProgressMetric(
                icon: Icons.checklist_outlined,
                label: 'Tasks',
                value: tasks.isEmpty
                    ? '—'
                    : '$completedTasks/${tasks.length}',
              ),
              _ProgressMetric(
                icon: Icons.route_outlined,
                label: 'Patrols',
                value: patrols.isEmpty
                    ? '—'
                    : '$completedPatrols/${patrols.length}',
              ),
              _ProgressMetric(
                icon: Icons.notes_outlined,
                label: 'DAR',
                value: dar.length.toString(),
              ),
              _ProgressMetric(
                icon: Icons.report_outlined,
                label: 'Incidents',
                value: incidents.length.toString(),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _ProgressMetric extends StatelessWidget {
  const _ProgressMetric({
    required this.icon,
    required this.label,
    required this.value,
  });

  final IconData icon;
  final String label;
  final String value;

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      width: 116,
      child: Row(
        children: [
          Icon(
            icon,
            size: 18,
            color: GcColors.textTertiary,
          ),
          const SizedBox(width: GcTokens.spaceSm),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  label,
                  style: const TextStyle(
                    color: GcColors.textTertiary,
                    fontSize: 11,
                  ),
                ),
                Text(
                  value,
                  style: const TextStyle(
                    color: GcColors.textPrimary,
                    fontSize: 14,
                    fontWeight: FontWeight.w600,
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

/// Displays loading, empty/error, or the next available scheduled shift.
class _NextShiftSection extends StatelessWidget {
  const _NextShiftSection({
    required this.controller,
  });

  final ScheduleController controller;

  @override
  Widget build(BuildContext context) {
    final now = DateTime.now();

    final upcoming = controller.shifts
        .where(
          (shift) =>
              !shift.isClockedIn &&
              shift.employeeClockOutUtc == null &&
              shift.endLocalDateTime.isAfter(now),
        )
        .toList()
      ..sort(
        (a, b) => a.startLocalDateTime.compareTo(
          b.startLocalDateTime,
        ),
      );

    final nextShift =
        upcoming.isEmpty ? null : upcoming.first;

    if (nextShift == null) {
      return GcCard(
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text(
              'Next shift',
              style: TextStyle(
                color: GcColors.textPrimary,
                fontSize: 16,
                fontWeight: FontWeight.w600,
              ),
            ),
            const SizedBox(height: GcTokens.spaceMd),
            Text(
              controller.errorMessage ??
                  'You have no upcoming shifts.',
              style: TextStyle(
                color: controller.errorMessage == null
                    ? GcColors.textTertiary
                    : GcColors.errorPrimary,
                fontSize: 13,
              ),
            ),
          ],
        ),
      );
    }

    return _NextShiftCard(
      shift: nextShift,
      onTap: () {
        Navigator.of(context).push(
          MaterialPageRoute<void>(
            builder: (_) => ShiftDetailsPage(
              shift: nextShift,
              controller: controller,
            ),
          ),
        );
      },
    );
  }
}

class _NextShiftCard extends StatelessWidget {
  const _NextShiftCard({
    required this.shift,
    required this.onTap,
  });

  final EmployeeShift shift;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return GcCard(
      onTap: onTap,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              const Expanded(
                child: Text(
                  'Next shift',
                  style: TextStyle(
                    color: GcColors.textPrimary,
                    fontSize: 16,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ),
              GcBadge(
                label: _relativeDateLabel(
                  shift.startLocalDateTime,
                ),
                tone: _badgeTone(
                  shift.startLocalDateTime,
                ),
              ),
            ],
          ),
          const SizedBox(height: GcTokens.spaceLg),
          Text(
            shift.site?.name ?? shift.location.name,
            style: Theme.of(context).textTheme.titleLarge,
          ),
          const SizedBox(height: GcTokens.spaceXs),
          Text(
            shift.client.name,
            style: Theme.of(context)
                .textTheme
                .bodyMedium
                ?.copyWith(
                  color: GcColors.textTertiary,
                ),
          ),
          const SizedBox(height: GcTokens.spaceLg),
          _InfoRow(
            icon: Icons.calendar_today_outlined,
            text: _formatDate(
              shift.startLocalDateTime,
            ),
          ),
          const SizedBox(height: GcTokens.spaceSm),
          _InfoRow(
            icon: Icons.schedule_outlined,
            text:
                '${_formatTime(shift.startLocalDateTime)} – '
                '${_formatTime(shift.endLocalDateTime)}',
          ),
          if (shift.location.formattedAddress != null) ...[
            const SizedBox(height: GcTokens.spaceSm),
            _InfoRow(
              icon: Icons.location_on_outlined,
              text: shift.location.formattedAddress!,
            ),
          ],
          const SizedBox(height: GcTokens.spaceLg),
          const Divider(),
          const SizedBox(height: GcTokens.spaceMd),
          const Row(
            mainAxisAlignment: MainAxisAlignment.end,
            children: [
              Text(
                'View shift',
                style: TextStyle(
                  color: GcColors.textSecondary,
                  fontSize: 14,
                  fontWeight: FontWeight.w600,
                ),
              ),
              SizedBox(width: GcTokens.spaceXs),
              Icon(
                Icons.arrow_forward,
                size: 18,
                color: GcColors.textSecondary,
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _QuickActionsCard extends StatelessWidget {
  const _QuickActionsCard({
    required this.onOpenMyShift,
    required this.onOpenSchedule,
  });

  final VoidCallback onOpenMyShift;
  final VoidCallback onOpenSchedule;

  @override
  Widget build(BuildContext context) {
    return GcCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text(
            'Quick actions',
            style: TextStyle(
              color: GcColors.textPrimary,
              fontSize: 16,
              fontWeight: FontWeight.w600,
            ),
          ),
          const SizedBox(height: GcTokens.spaceMd),
          Row(
            children: [
              Expanded(
                child: OutlinedButton.icon(
                  onPressed: onOpenMyShift,
                  icon: const Icon(
                    Icons.shield_outlined,
                  ),
                  label: const Text('My Shift'),
                ),
              ),
              const SizedBox(width: GcTokens.spaceMd),
              Expanded(
                child: OutlinedButton.icon(
                  onPressed: onOpenSchedule,
                  icon: const Icon(
                    Icons.calendar_month_outlined,
                  ),
                  label: const Text('Schedule'),
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }
}

class _DashboardLoading extends StatelessWidget {
  const _DashboardLoading();

  @override
  Widget build(BuildContext context) {
    return const GcCard(
      child: Padding(
        padding: EdgeInsets.symmetric(
          vertical: GcTokens.spaceLg,
        ),
        child: Center(
          child: CircularProgressIndicator(),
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
            style: const TextStyle(
              color: GcColors.textSecondary,
              fontSize: 13,
            ),
          ),
        ),
      ],
    );
  }
}

String _elapsedLabel(EmployeeShift shift) {
  final clockIn = shift.employeeClockInUtc;

  if (clockIn == null) {
    return 'Not clocked in';
  }

  final elapsed = DateTime.now().difference(clockIn.toLocal());
  final hours = elapsed.inHours;
  final minutes = elapsed.inMinutes.remainder(60);

  if (hours <= 0) {
    return '${minutes}m active';
  }

  return '${hours}h ${minutes}m active';
}

String _relativeDateLabel(DateTime value) {
  final now = DateTime.now();
  final today = DateTime(now.year, now.month, now.day);
  final date = DateTime(value.year, value.month, value.day);
  final difference = date.difference(today).inDays;

  if (difference == 0) {
    return 'Today';
  }

  if (difference == 1) {
    return 'Tomorrow';
  }

  return _formatDate(value);
}

GcBadgeTone _badgeTone(DateTime value) {
  final now = DateTime.now();

  if (value.year == now.year &&
      value.month == now.month &&
      value.day == now.day) {
    return GcBadgeTone.warning;
  }

  return GcBadgeTone.neutral;
}

String _formatDate(DateTime value) {
  const months = [
    'Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun',
    'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec',
  ];

  return '${months[value.month - 1]} ${value.day}, ${value.year}';
}

String _formatTime(DateTime value) {
  final hour = value.hour == 0
      ? 12
      : value.hour > 12
          ? value.hour - 12
          : value.hour;

  final minute =
      value.minute.toString().padLeft(2, '0');
  final period =
      value.hour >= 12 ? 'PM' : 'AM';

  return '$hour:$minute $period';
}
