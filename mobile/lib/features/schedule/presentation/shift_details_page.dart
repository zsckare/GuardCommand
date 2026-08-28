import 'package:flutter/material.dart';

import '../../../shared/theme/gc_colors.dart';
import '../../../shared/theme/gc_tokens.dart';
import '../../../shared/widgets/gc_badge.dart';
import '../../../shared/widgets/gc_card.dart';
import '../models/employee_shift.dart';

/// Read-only employee view of one scheduled Shift.
///
/// Clock actions and Post Orders will be attached here/My Shift later. For this
/// phase the screen focuses on giving the guard clear assignment information.
class ShiftDetailsPage extends StatelessWidget {
  const ShiftDetailsPage({
    required this.shift,
    super.key,
  });

  final EmployeeShift shift;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        backgroundColor: GcColors.backgroundSecondary,
        surfaceTintColor: Colors.transparent,
        title: const Text('Shift details'),
      ),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(
          GcTokens.spaceXl,
          GcTokens.spaceLg,
          GcTokens.spaceXl,
          GcTokens.space3xl,
        ),
        children: [
          GcCard(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Expanded(
                      child: Text(
                        shift.client.name,
                        style: Theme.of(context)
                            .textTheme
                            .titleLarge,
                      ),
                    ),
                    GcBadge(
                      label: _statusLabel(shift),
                      tone: shift.isClockedIn
                          ? GcBadgeTone.success
                          : GcBadgeTone.neutral,
                    ),
                  ],
                ),
                const SizedBox(height: GcTokens.spaceXs),
                Text(
                  shift.site?.name ?? shift.location.name,
                  style: Theme.of(context)
                      .textTheme
                      .bodyMedium
                      ?.copyWith(
                        color: GcColors.textTertiary,
                      ),
                ),
                const SizedBox(height: GcTokens.spaceXl),
                _DetailRow(
                  icon: Icons.calendar_today_outlined,
                  label: 'Date',
                  value: _formatFullDate(
                    shift.startLocalDateTime,
                  ),
                ),
                const SizedBox(height: GcTokens.spaceLg),
                _DetailRow(
                  icon: Icons.schedule_outlined,
                  label: 'Time',
                  value:
                      '${_formatTime(context, shift.startLocalDateTime)} – '
                      '${_formatTime(context, shift.endLocalDateTime)}',
                ),
                const SizedBox(height: GcTokens.spaceLg),
                _DetailRow(
                  icon: Icons.location_on_outlined,
                  label: 'Location',
                  value: shift.location.name,
                ),
                if (shift.location.formattedAddress != null) ...[
                  const SizedBox(height: GcTokens.spaceLg),
                  _DetailRow(
                    icon: Icons.map_outlined,
                    label: 'Address',
                    value: shift.location.formattedAddress!,
                  ),
                ],
                if (shift.site != null) ...[
                  const SizedBox(height: GcTokens.spaceLg),
                  _DetailRow(
                    icon: Icons.shield_outlined,
                    label: 'Site',
                    value: shift.site!.name,
                  ),
                ],
              ],
            ),
          ),
          if (shift.breaks.isNotEmpty) ...[
            const SizedBox(height: GcTokens.spaceLg),
            GcCard(
              child: _DetailRow(
                icon: Icons.coffee_outlined,
                label: 'Breaks',
                value: shift.breaks.length == 1
                    ? '${shift.totalBreakMinutes} minutes'
                    : '${shift.breaks.length} breaks · '
                        '${shift.totalBreakMinutes} minutes total',
              ),
            ),
          ],
          if (shift.notes != null &&
              shift.notes!.trim().isNotEmpty) ...[
            const SizedBox(height: GcTokens.spaceLg),
            GcCard(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'Shift notes',
                    style: Theme.of(context)
                        .textTheme
                        .titleMedium,
                  ),
                  const SizedBox(height: GcTokens.spaceSm),
                  Text(
                    shift.notes!,
                    style: Theme.of(context)
                        .textTheme
                        .bodyMedium,
                  ),
                ],
              ),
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
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Icon(
          icon,
          size: 20,
          color: GcColors.textTertiary,
        ),
        const SizedBox(width: GcTokens.spaceMd),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                label,
                style: const TextStyle(
                  color: GcColors.textTertiary,
                  fontSize: 12,
                  fontWeight: FontWeight.w500,
                ),
              ),
              const SizedBox(height: GcTokens.spaceXs),
              Text(
                value,
                style: const TextStyle(
                  color: GcColors.textPrimary,
                  fontSize: 14,
                  fontWeight: FontWeight.w500,
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }
}

String _statusLabel(EmployeeShift shift) {
  if (shift.isClockedIn) return 'Clocked in';

  final now = DateTime.now();
  if (now.isAfter(shift.startLocalDateTime) &&
      now.isBefore(shift.endLocalDateTime)) {
    return 'In progress';
  }

  if (shift.endLocalDateTime.isBefore(now)) {
    return 'Completed';
  }

  return 'Upcoming';
}

String _formatTime(BuildContext context, DateTime dateTime) {
  return MaterialLocalizations.of(context).formatTimeOfDay(
    TimeOfDay.fromDateTime(dateTime),
  );
}

String _formatFullDate(DateTime value) {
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
