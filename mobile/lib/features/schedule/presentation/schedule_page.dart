import 'package:flutter/material.dart';
import '../../../shared/theme/gc_colors.dart';
import '../../../shared/theme/gc_tokens.dart';
import '../../../shared/widgets/gc_badge.dart';
import '../../../shared/widgets/gc_card.dart';
import '../../../shared/widgets/gc_empty_state.dart';
import '../../../shared/widgets/gc_page_header.dart';
import '../models/employee_shift.dart';
import '../state/schedule_controller.dart';
import 'shift_details_page.dart';
import 'widgets/shift_confirmation_action.dart';
/// Employee Schedule screen connected to the real mobile API.*
class SchedulePage extends StatefulWidget {
  const SchedulePage({
    required this.scheduleController,
super.key,
  });
  final ScheduleController scheduleController;
  @override
  State<SchedulePage> createState() => _SchedulePageState();
}
class _SchedulePageState extends State<SchedulePage> {
  bool _showUpcoming = true;
  @override
  void initState() {
super.initState();
// IndexedStack creates this tab when MainShell starts, so the schedule is*
// ready by the time the employee opens it.*
    if (!widget.scheduleController.hasLoaded) {
      widget.scheduleController.load();
    }
  }
  @override
  Widget build(BuildContext context) {
    return SafeArea(
      child: ListenableBuilder(
        listenable: widget.scheduleController,
        builder: (context, _) {
          final controller = widget.scheduleController;
          final shifts = _showUpcoming
              ? controller.upcomingShifts
              : controller.previousShifts;
          return RefreshIndicator(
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
                  title: 'Schedule',
                  subtitle: 'Your assigned shifts.',
                ),
                const SizedBox(height: GcTokens.spaceXl),
                _ScheduleFilter(
                  showUpcoming: _showUpcoming,
                  onChanged: (value) {
                    setState(() {
                      _showUpcoming = value;
                    });
                  },
                ),
                const SizedBox(height: GcTokens.spaceXl),
                if (controller.isLoading &&
                    !controller.hasLoaded)
                  const _ScheduleLoading()
                else if (controller.errorMessage != null &&
                    !controller.hasLoaded)
                  GcEmptyState(
                    icon: Icons.cloud_off_outlined,
                    title: 'Unable to load schedule',
                    message: controller.errorMessage!,
                  )
                else if (shifts.isEmpty)
                  GcEmptyState(
                    icon: Icons.calendar_month_outlined,
                    title: _showUpcoming
                        ? 'No upcoming shifts'
                        : 'No previous shifts',
                    message: _showUpcoming
                        ? 'New published shifts will appear here.'
                        : 'Your recent completed shifts will appear here.',
                  )
                else
                  ..._buildShiftCards(context, shifts),
              ],
            ),
          );
        },
      ),
    );
  }
  List<Widget> _buildShiftCards(
    BuildContext context,
    List<EmployeeShift> shifts,
  ) {
    final widgets = <Widget>[];
    DateTime? previousDate;
    for (final shift in shifts) {
      final date = DateTime(
        shift.startLocalDateTime.year,
        shift.startLocalDateTime.month,
        shift.startLocalDateTime.day,
      );
      if (previousDate == null || date != previousDate) {
        if (widgets.isNotEmpty) {
          widgets.add(
            const SizedBox(height: GcTokens.spaceXl),
          );
        }
        widgets.add(_DateHeader(date: date));
        widgets.add(
          const SizedBox(height: GcTokens.spaceMd),
        );
        previousDate = date;
      } else {
        widgets.add(
          const SizedBox(height: GcTokens.spaceMd),
        );
      }
      widgets.add(
        _ShiftCard(
          shift: shift,
          controller: widget.scheduleController,
          onTap: () {
            Navigator.of(context).push(
              MaterialPageRoute<void>(
                builder: (_) => ShiftDetailsPage(
                  shift: shift,
                  controller:
                      widget.scheduleController,
                ),
              ),
            );
          },
        ),
      );
    }
    return widgets;
  }
}
class _ScheduleFilter extends StatelessWidget {
  const _ScheduleFilter({
    required this.showUpcoming,
    required this.onChanged,
  });
  final bool showUpcoming;
  final ValueChanged<bool> onChanged;
  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(4),
      decoration: BoxDecoration(
        color: GcColors.backgroundTertiary,
        borderRadius: BorderRadius.circular(
          GcTokens.radiusLg,
        ),
      ),
      child: Row(
        children: [
          Expanded(
            child: _FilterOption(
              label: 'Upcoming',
              selected: showUpcoming,
              onTap: () => onChanged(true),
            ),
          ),
          Expanded(
            child: _FilterOption(
              label: 'Previous',
              selected: !showUpcoming,
              onTap: () => onChanged(false),
            ),
          ),
        ],
      ),
    );
  }
}
class _FilterOption extends StatelessWidget {
  const _FilterOption({
    required this.label,
    required this.selected,
    required this.onTap,
  });
  final String label;
  final bool selected;
  final VoidCallback onTap;
  @override
  Widget build(BuildContext context) {
    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(
        GcTokens.radiusMd,
      ),
      child: Container(
        height: 36,
        alignment: Alignment.center,
        decoration: BoxDecoration(
          color: selected
              ? GcColors.backgroundPrimary
              : Colors.transparent,
          borderRadius: BorderRadius.circular(
            GcTokens.radiusMd,
          ),
          boxShadow: selected
              ? const [
                  BoxShadow(
                    color: Color(0x0D000000),
                    blurRadius: 2,
                    offset: Offset(0, 1),
                  ),
                ]
              : null,
        ),
        child: Text(
          label,
          style: TextStyle(
            color: selected
                ? GcColors.textPrimary
                : GcColors.textTertiary,
            fontSize: 14,
            fontWeight: FontWeight.w600,
          ),
        ),
      ),
    );
  }
}
class _DateHeader extends StatelessWidget {
  const _DateHeader({required this.date});
  final DateTime date;
  @override
  Widget build(BuildContext context) {
    final now = DateTime.now();
    final today = DateTime(now.year, now.month, now.day);
    final tomorrow = today.add(const Duration(days: 1));
    String prefix;
    if (date == today) {
      prefix = 'Today';
    } else if (date == tomorrow) {
      prefix = 'Tomorrow';
    } else {
      prefix = _weekdayName(date.weekday);
    }
    return Text(
      '$prefix · ${_shortDate(date)}',
      style: const TextStyle(
        color: GcColors.textSecondary,
        fontSize: 13,
        fontWeight: FontWeight.w600,
      ),
    );
  }
}
class _ShiftCard extends StatelessWidget {
  const _ShiftCard({
    required this.shift,
    required this.controller,
    required this.onTap,
  });

  final EmployeeShift shift;
  final ScheduleController controller;
  final VoidCallback onTap;
  @override
  Widget build(BuildContext context) {
    return GcCard(
      onTap: onTap,
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Container(
            width: 44,
            height: 44,
            decoration: BoxDecoration(
              color: GcColors.backgroundTertiary,
              borderRadius: BorderRadius.circular(
                GcTokens.radiusLg,
              ),
            ),
            child: const Icon(
              Icons.shield_outlined,
              color: GcColors.textSecondary,
              size: 21,
            ),
          ),
          const SizedBox(width: GcTokens.spaceMd),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Expanded(
                      child: Text(
                        shift.site?.name ??
                            shift.location.name,
                        style: Theme.of(context)
                            .textTheme
                            .titleMedium,
                      ),
                    ),
                    if (_isToday(shift.startLocalDateTime))
                      const GcBadge(
                        label: 'Today',
                        tone: GcBadgeTone.success,
                      ),
                  ],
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
                const SizedBox(height: GcTokens.spaceMd),
                Row(
                  children: [
                    const Icon(
                      Icons.schedule_outlined,
                      size: 17,
                      color: GcColors.textTertiary,
                    ),
                    const SizedBox(width: GcTokens.spaceSm),
                    Expanded(
                      child: Text(
                        '${_time(context, shift.startLocalDateTime)} – '
                        '${_time(context, shift.endLocalDateTime)}',
                        style: const TextStyle(
                          color: GcColors.textSecondary,
                          fontSize: 14,
                          fontWeight: FontWeight.w500,
                        ),
                      ),
                    ),
                    const Icon(
                      Icons.chevron_right,
                      size: 20,
                      color: GcColors.textPlaceholder,
                    ),
                  ],
                ),
                if (shift.lifecycleStatus == 'ACTIVE') ...[
                  const SizedBox(height: GcTokens.spaceMd),
                  const Divider(height: 1),
                  const SizedBox(height: GcTokens.spaceMd),
                  ShiftConfirmationAction(
                    shift: shift,
                    controller: controller,
                  ),
                ],
              ],
            ),
          ),
        ],
      ),
    );
  }
}
class _ScheduleLoading extends StatelessWidget {
  const _ScheduleLoading();
  @override
  Widget build(BuildContext context) {
    return const Padding(
      padding: EdgeInsets.symmetric(vertical: 48),
      child: Center(
        child: CircularProgressIndicator(),
      ),
    );
  }
}
bool _isToday(DateTime value) {
  final now = DateTime.now();
  return value.year == now.year &&
      value.month == now.month &&
      value.day == now.day;
}
String _time(BuildContext context, DateTime value) {
  return MaterialLocalizations.of(context).formatTimeOfDay(
    TimeOfDay.fromDateTime(value),
  );
}
String _weekdayName(int weekday) {
  const names = [
    'Monday',
    'Tuesday',
    'Wednesday',
    'Thursday',
    'Friday',
    'Saturday',
    'Sunday',
  ];
  return names[weekday - 1];
}
String _shortDate(DateTime date) {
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
  return '${months[date.month - 1]} ${date.day}';
}