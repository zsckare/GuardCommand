import 'package:flutter/material.dart';

import '../../../shared/theme/gc_colors.dart';
import '../../../shared/theme/gc_tokens.dart';
import '../../../shared/widgets/gc_badge.dart';
import '../../../shared/widgets/gc_card.dart';
import '../../../shared/widgets/gc_page_header.dart';
import '../../schedule/models/employee_shift.dart';
import '../../schedule/presentation/shift_details_page.dart';
import '../../schedule/state/schedule_controller.dart';

/// Employee dashboard.
///
/// Home reuses the same [ScheduleController] as the Schedule tab. This avoids
/// making two independent requests for the same employee shift data.
///
/// Comparable idea:
/// - Android/Kotlin: two screens observing the same ViewModel/state holder.
/// - SwiftUI: multiple views reading the same ObservableObject.
class HomePage extends StatelessWidget {
  const HomePage({
    required this.scheduleController,
    super.key,
  });

  final ScheduleController scheduleController;

  @override
  Widget build(BuildContext context) {
    return SafeArea(
      child: RefreshIndicator(
        // Pull-to-refresh updates the shared schedule state. Schedule sees the
        // same refreshed data because both screens share this controller.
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
              title: 'Home',
              subtitle: 'Your day at a glance.',
            ),
            const SizedBox(
              height: GcTokens.space2xl,
            ),

            // Only the next-shift section rebuilds when ScheduleController
            // changes loading/data/error state.
            ListenableBuilder(
              listenable: scheduleController,
              builder: (context, _) {
                return _NextShiftSection(
                  controller: scheduleController,
                );
              },
            ),
            const SizedBox(
              height: GcTokens.spaceLg,
            ),
            const _DashboardItem(
              icon: Icons.shield_outlined,
              title: 'Current status',
              message:
                  'Clock status and active shift information will appear here.',
            ),
            const SizedBox(
              height: GcTokens.spaceLg,
            ),
            const _DashboardItem(
              icon: Icons.bolt_outlined,
              title: 'Quick actions',
              message:
                  'Open shifts, availability, and other common actions will live here.',
            ),
          ],
        ),
      ),
    );
  }
}

/// Displays loading, empty/error, or the next available shift.
class _NextShiftSection extends StatelessWidget {
  const _NextShiftSection({
    required this.controller,
  });

  final ScheduleController controller;

  @override
  Widget build(BuildContext context) {
    if (controller.isLoading && !controller.hasLoaded) {
      return const _NextShiftLoadingCard();
    }

    // ScheduleController already exposes upcomingShifts using the correct
    // EmployeeShift fields (endLocalDateTime/startLocalDateTime).
    final upcoming = controller.upcomingShifts;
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
            const SizedBox(
              height: GcTokens.spaceMd,
            ),
            Text(
              controller.errorMessage ??
                  'You have no upcoming shifts.',
              style: Theme.of(context)
                  .textTheme
                  .bodyMedium
                  ?.copyWith(
                    color: controller.errorMessage == null
                        ? GcColors.textTertiary
                        : GcColors.errorPrimary,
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
    final locationLabel = _locationLabel(shift);

    return GcCard(
      onTap: onTap,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            crossAxisAlignment: CrossAxisAlignment.start,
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
          const SizedBox(
            height: GcTokens.spaceLg,
          ),

          // Prefer the most specific assignment label available.
          Text(
            shift.site?.name ?? shift.location.name,
            style: Theme.of(context)
                .textTheme
                .titleLarge,
          ),
          const SizedBox(
            height: GcTokens.spaceXs,
          ),
          Text(
            shift.client.name,
            style: Theme.of(context)
                .textTheme
                .bodyMedium
                ?.copyWith(
                  color: GcColors.textTertiary,
                ),
          ),
          const SizedBox(
            height: GcTokens.spaceLg,
          ),
          _InfoRow(
            icon: Icons.calendar_today_outlined,
            text: _formatDate(
              shift.startLocalDateTime,
            ),
          ),
          const SizedBox(
            height: GcTokens.spaceSm,
          ),
          _InfoRow(
            icon: Icons.schedule_outlined,
            text:
                '${_formatTime(shift.startLocalDateTime)} – '
                '${_formatTime(shift.endLocalDateTime)}',
          ),
          if (locationLabel != null) ...[
            const SizedBox(
              height: GcTokens.spaceSm,
            ),
            _InfoRow(
              icon: Icons.location_on_outlined,
              text: locationLabel,
            ),
          ],
          const SizedBox(
            height: GcTokens.spaceLg,
          ),
          const Divider(),
          const SizedBox(
            height: GcTokens.spaceMd,
          ),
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
              SizedBox(
                width: GcTokens.spaceXs,
              ),
              Icon(
                Icons.chevron_right,
                size: 20,
                color: GcColors.textTertiary,
              ),
            ],
          ),
        ],
      ),
    );
  }

  /// Builds a compact site/location label without duplicating the same name.
  String? _locationLabel(EmployeeShift shift) {
    final locationName = shift.location.name;
    final siteName = shift.site?.name;

    if (siteName == null ||
        siteName.trim().isEmpty ||
        siteName == locationName) {
      return locationName;
    }

    return '$locationName · $siteName';
  }

  String _relativeDateLabel(DateTime dateTime) {
    final now = DateTime.now();
    final today = DateTime(
      now.year,
      now.month,
      now.day,
    );
    final date = DateTime(
      dateTime.year,
      dateTime.month,
      dateTime.day,
    );

    final difference = date.difference(today).inDays;

    if (difference == 0) {
      return 'Today';
    }

    if (difference == 1) {
      return 'Tomorrow';
    }

    return 'Upcoming';
  }

  GcBadgeTone _badgeTone(DateTime dateTime) {
    final now = DateTime.now();

    if (dateTime.year == now.year &&
        dateTime.month == now.month &&
        dateTime.day == now.day) {
      return GcBadgeTone.success;
    }

    return GcBadgeTone.neutral;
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
    final minute =
        dateTime.minute.toString().padLeft(2, '0');
    final suffix = hour >= 12 ? 'PM' : 'AM';
    final displayHour = hour == 0
        ? 12
        : hour > 12
            ? hour - 12
            : hour;

    return '$displayHour:$minute $suffix';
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
        const SizedBox(
          width: GcTokens.spaceSm,
        ),
        Expanded(
          child: Text(
            text,
            style: Theme.of(context)
                .textTheme
                .bodyMedium
                ?.copyWith(
                  color: GcColors.textSecondary,
                ),
          ),
        ),
      ],
    );
  }
}

class _NextShiftLoadingCard extends StatelessWidget {
  const _NextShiftLoadingCard();

  @override
  Widget build(BuildContext context) {
    return const GcCard(
      child: SizedBox(
        height: 132,
        child: Center(
          child: CircularProgressIndicator(
            strokeWidth: 2,
          ),
        ),
      ),
    );
  }
}

class _DashboardItem extends StatelessWidget {
  const _DashboardItem({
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
          const SizedBox(
            width: GcTokens.spaceMd,
          ),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: Theme.of(context)
                      .textTheme
                      .titleMedium,
                ),
                const SizedBox(
                  height: GcTokens.spaceXs,
                ),
                Text(
                  message,
                  style: Theme.of(context)
                      .textTheme
                      .bodyMedium
                      ?.copyWith(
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
