import 'package:flutter/material.dart';

import '../../../../shared/theme/gc_colors.dart';
import '../../../../shared/theme/gc_tokens.dart';
import '../../../../shared/widgets/gc_badge.dart';
import '../../../../shared/widgets/gc_card.dart';
import '../../../schedule/models/employee_shift.dart';
import '../../../schedule/state/schedule_controller.dart';

/// Compact command-center summary for the active Shift.
///
/// Individual modules remain below this card. This widget answers the faster
/// operational question first: "What still needs my attention right now?"
///
/// Android/Kotlin analogy: this behaves like a dashboard composable observing
/// several slices from the same shared ViewModel.
/// SwiftUI analogy: one summary View reading multiple published collections
/// from the same ObservableObject.
class ShiftOperationalOverviewCard extends StatefulWidget {
  const ShiftOperationalOverviewCard({
    required this.shift,
    required this.controller,
    super.key,
  });

  final EmployeeShift shift;
  final ScheduleController controller;

  @override
  State<ShiftOperationalOverviewCard> createState() =>
      _ShiftOperationalOverviewCardState();
}

class _ShiftOperationalOverviewCardState
    extends State<ShiftOperationalOverviewCard> {
  @override
  void initState() {
    super.initState();

    /*
     * Load every lightweight operational collection once. The controller
     * already deduplicates requests by Shift, so the detailed cards below can
     * safely call their own load methods without producing duplicate traffic.
     */
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!mounted) {
        return;
      }

      final controller = widget.controller;
      final shift = widget.shift;

      controller.loadPostOrders(shift);
      controller.loadShiftTasks(shift);
      controller.loadShiftPatrols(shift);
      controller.loadDar(shift);
      controller.loadIncidentReports(shift);
    });
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: widget.controller,
      builder: (context, _) {
        final shiftId = widget.shift.id;

        final postOrders =
            widget.controller.postOrdersFor(shiftId);
        final tasks =
            widget.controller.shiftTasksFor(shiftId);
        final patrols =
            widget.controller.shiftPatrolsFor(shiftId);
        final darEntries =
            widget.controller.darEntriesFor(shiftId);
        final incidents =
            widget.controller.incidentReportsFor(shiftId);

        final acknowledgedPostOrders = postOrders
            .where((item) => item.isAcknowledged)
            .length;
        final completedTasks =
            tasks.where((item) => item.isCompleted).length;
        final completedPatrols = patrols
            .where((item) => item.status.isCompleted)
            .length;
        final draftIncidents =
            incidents.where((item) => item.isDraft).length;

        final pendingAttention =
            (postOrders.length - acknowledgedPostOrders) +
            (tasks.length - completedTasks) +
            (patrols.length - completedPatrols) +
            draftIncidents;

        final isLoading =
            widget.controller.isPostOrdersLoading(shiftId) ||
            widget.controller.isShiftTasksLoading(shiftId) ||
            widget.controller.isShiftPatrolsLoading(shiftId) ||
            widget.controller.isDarLoading(shiftId) ||
            widget.controller.isIncidentReportsLoading(shiftId);

        return GcCard(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  const Expanded(
                    child: Column(
                      crossAxisAlignment:
                          CrossAxisAlignment.start,
                      children: [
                        Text(
                          'Shift overview',
                          style: TextStyle(
                            color: GcColors.textPrimary,
                            fontSize: 16,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                        SizedBox(height: GcTokens.spaceXs),
                        Text(
                          'Your operational progress at a glance',
                          style: TextStyle(
                            color: GcColors.textTertiary,
                            fontSize: 12,
                          ),
                        ),
                      ],
                    ),
                  ),
                  if (pendingAttention > 0)
                    GcBadge(
                      label: '$pendingAttention pending',
                      tone: GcBadgeTone.warning,
                    )
                  else if (!isLoading)
                    const GcBadge(
                      label: 'All clear',
                      tone: GcBadgeTone.success,
                    ),
                ],
              ),
              if (isLoading) ...[
                const SizedBox(height: GcTokens.spaceMd),
                const LinearProgressIndicator(),
              ],
              const SizedBox(height: GcTokens.spaceLg),
              _OverviewRow(
                icon: Icons.menu_book_outlined,
                label: 'Post orders',
                value: postOrders.isEmpty
                    ? 'None assigned'
                    : '$acknowledgedPostOrders/${postOrders.length} acknowledged',
                attention:
                    acknowledgedPostOrders < postOrders.length,
              ),
              const SizedBox(height: GcTokens.spaceMd),
              _OverviewRow(
                icon: Icons.fact_check_outlined,
                label: 'Tasks',
                value: tasks.isEmpty
                    ? 'None assigned'
                    : '$completedTasks/${tasks.length} completed',
                attention: completedTasks < tasks.length,
              ),
              const SizedBox(height: GcTokens.spaceMd),
              _OverviewRow(
                icon: Icons.route_outlined,
                label: 'Patrols',
                value: patrols.isEmpty
                    ? 'None assigned'
                    : '$completedPatrols/${patrols.length} completed',
                attention: completedPatrols < patrols.length,
              ),
              const SizedBox(height: GcTokens.spaceMd),
              _OverviewRow(
                icon: Icons.history_edu_outlined,
                label: 'DAR',
                value: darEntries.length == 1
                    ? '1 activity entry'
                    : '${darEntries.length} activity entries',
              ),
              const SizedBox(height: GcTokens.spaceMd),
              _OverviewRow(
                icon: Icons.report_outlined,
                label: 'Incidents',
                value: incidents.isEmpty
                    ? 'No reports'
                    : draftIncidents > 0
                        ? '${incidents.length} reports · $draftIncidents draft'
                        : '${incidents.length} reports',
                attention: draftIncidents > 0,
              ),
            ],
          ),
        );
      },
    );
  }
}

class _OverviewRow extends StatelessWidget {
  const _OverviewRow({
    required this.icon,
    required this.label,
    required this.value,
    this.attention = false,
  });

  final IconData icon;
  final String label;
  final String value;
  final bool attention;

  @override
  Widget build(BuildContext context) {
    return Row(
      children: [
        Container(
          width: 36,
          height: 36,
          alignment: Alignment.center,
          decoration: BoxDecoration(
            color: GcColors.backgroundTertiary,
            borderRadius: BorderRadius.circular(
              GcTokens.radiusLg,
            ),
          ),
          child: Icon(
            icon,
            size: 19,
            color: attention
                ? GcColors.warningPrimary
                : GcColors.textSecondary,
          ),
        ),
        const SizedBox(width: GcTokens.spaceMd),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                label,
                style: const TextStyle(
                  color: GcColors.textPrimary,
                  fontSize: 13,
                  fontWeight: FontWeight.w600,
                ),
              ),
              const SizedBox(height: GcTokens.spaceXs),
              Text(
                value,
                style: TextStyle(
                  color: attention
                      ? GcColors.warningPrimary
                      : GcColors.textTertiary,
                  fontSize: 12,
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }
}
