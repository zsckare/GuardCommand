import 'package:flutter/material.dart';

import '../../../../shared/theme/gc_colors.dart';
import '../../../../shared/theme/gc_tokens.dart';
import '../../../../shared/widgets/gc_badge.dart';
import '../../../../shared/widgets/gc_card.dart';
import '../../../schedule/models/employee_shift.dart';
import '../../../schedule/state/schedule_controller.dart';
import '../../models/shift_patrol.dart';

/// Read-only Patrol history for a completed Shift.
///
/// It reuses the same GET endpoint/cache as the active Patrol card, but exposes
/// no Start/Complete actions. This keeps historical Shift Details immutable.
class ShiftPatrolsHistoryCard extends StatefulWidget {
  const ShiftPatrolsHistoryCard({
    required this.shift,
    required this.controller,
    super.key,
  });

  final EmployeeShift shift;
  final ScheduleController controller;

  @override
  State<ShiftPatrolsHistoryCard> createState() =>
      _ShiftPatrolsHistoryCardState();
}

class _ShiftPatrolsHistoryCardState
    extends State<ShiftPatrolsHistoryCard> {
  @override
  void initState() {
    super.initState();

    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted) {
        widget.controller.loadShiftPatrols(widget.shift);
      }
    });
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: widget.controller,
      builder: (context, _) {
        final patrols =
            widget.controller.shiftPatrolsFor(widget.shift.id);
        final loading =
            widget.controller.isShiftPatrolsLoading(widget.shift.id);
        final error =
            widget.controller.shiftPatrolsError(widget.shift.id);

        return GcCard(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Row(
                children: [
                  Expanded(
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          'Patrols',
                          style: TextStyle(
                            color: GcColors.textPrimary,
                            fontSize: 16,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                        SizedBox(height: GcTokens.spaceXs),
                        Text(
                          'Read-only shift history',
                          style: TextStyle(
                            color: GcColors.textTertiary,
                            fontSize: 12,
                          ),
                        ),
                      ],
                    ),
                  ),
                  GcBadge(
                    label: 'Read only',
                    tone: GcBadgeTone.neutral,
                  ),
                ],
              ),
              const SizedBox(height: GcTokens.spaceLg),
              if (loading && patrols.isEmpty)
                const Center(child: CircularProgressIndicator())
              else if (error != null && patrols.isEmpty)
                _HistoryError(
                  message: error,
                  onRetry: () => widget.controller.loadShiftPatrols(
                    widget.shift,
                    force: true,
                  ),
                )
              else if (patrols.isEmpty)
                const _HistoryEmpty()
              else
                for (var index = 0;
                    index < patrols.length;
                    index++) ...[
                  _PatrolHistoryEntry(patrol: patrols[index]),
                  if (index < patrols.length - 1)
                    const Padding(
                      padding: EdgeInsets.symmetric(
                        vertical: GcTokens.spaceMd,
                      ),
                      child: Divider(height: 1),
                    ),
                ],
              if (error != null && patrols.isNotEmpty) ...[
                const SizedBox(height: GcTokens.spaceMd),
                Text(
                  error,
                  style: const TextStyle(
                    color: GcColors.errorPrimary,
                    fontSize: 12,
                  ),
                ),
              ],
            ],
          ),
        );
      },
    );
  }
}

class _PatrolHistoryEntry extends StatelessWidget {
  const _PatrolHistoryEntry({
    required this.patrol,
  });

  final ShiftPatrol patrol;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Expanded(
              child: Text(
                patrol.name,
                style: const TextStyle(
                  color: GcColors.textPrimary,
                  fontSize: 14,
                  fontWeight: FontWeight.w600,
                ),
              ),
            ),
            const SizedBox(width: GcTokens.spaceSm),
            _StatusBadge(status: patrol.status),
          ],
        ),
        if (patrol.description?.trim().isNotEmpty ?? false) ...[
          const SizedBox(height: GcTokens.spaceXs),
          Text(
            patrol.description!,
            style: const TextStyle(
              color: GcColors.textSecondary,
              fontSize: 12,
              height: 1.4,
            ),
          ),
        ],
        if (patrol.scheduledAt != null) ...[
          const SizedBox(height: GcTokens.spaceSm),
          _TimestampRow(
            icon: Icons.schedule_outlined,
            label:
                'Scheduled ${_formatTimestamp(context, patrol.scheduledAt!)}',
          ),
        ],
        if (patrol.startedAt != null) ...[
          const SizedBox(height: GcTokens.spaceXs),
          _TimestampRow(
            icon: Icons.play_arrow_outlined,
            label:
                'Started ${_formatTimestamp(context, patrol.startedAt!)}',
          ),
        ],
        if (patrol.completedAt != null) ...[
          const SizedBox(height: GcTokens.spaceXs),
          _TimestampRow(
            icon: Icons.check_circle_outline,
            label:
                'Completed ${_formatTimestamp(context, patrol.completedAt!)}',
          ),
        ],
        if (patrol.checkpoints.isNotEmpty) ...[
          const SizedBox(height: GcTokens.spaceLg),
          for (var index = 0;
              index < patrol.checkpoints.length;
              index++) ...[
            _CheckpointHistoryRow(
              checkpoint: patrol.checkpoints[index],
            ),
            if (index < patrol.checkpoints.length - 1)
              const SizedBox(height: GcTokens.spaceMd),
          ],
        ],
      ],
    );
  }
}

class _CheckpointHistoryRow extends StatelessWidget {
  const _CheckpointHistoryRow({
    required this.checkpoint,
  });

  final ShiftPatrolCheckpoint checkpoint;

  @override
  Widget build(BuildContext context) {
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Icon(
          checkpoint.isCompleted
              ? Icons.check_circle
              : checkpoint.isSkipped
                  ? Icons.skip_next
                  : Icons.radio_button_unchecked,
          size: 20,
          color: checkpoint.isCompleted
              ? GcColors.successPrimary
              : checkpoint.isSkipped
                  ? GcColors.warningPrimary
                  : GcColors.textPlaceholder,
        ),
        const SizedBox(width: GcTokens.spaceSm),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  Expanded(
                    child: Text(
                      checkpoint.name,
                      style: const TextStyle(
                        color: GcColors.textPrimary,
                        fontSize: 13,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                  ),
                  if (!checkpoint.required)
                    const GcBadge(
                      label: 'Optional',
                      tone: GcBadgeTone.neutral,
                    ),
                ],
              ),
              if (checkpoint.instructions?.trim().isNotEmpty ?? false) ...[
                const SizedBox(height: GcTokens.spaceXs),
                Text(
                  checkpoint.instructions!,
                  style: const TextStyle(
                    color: GcColors.textSecondary,
                    fontSize: 12,
                    height: 1.4,
                  ),
                ),
              ],
              if (checkpoint.completedAt != null) ...[
                const SizedBox(height: GcTokens.spaceXs),
                Text(
                  '${checkpoint.isSkipped ? 'Skipped' : 'Completed'} ${_formatTimestamp(context, checkpoint.completedAt!)}',
                  style: const TextStyle(
                    color: GcColors.textTertiary,
                    fontSize: 11,
                  ),
                ),
              ],
              if (checkpoint.completionNote?.trim().isNotEmpty ?? false) ...[
                const SizedBox(height: GcTokens.spaceXs),
                Text(
                  '${checkpoint.isSkipped ? 'Reason' : 'Note'}: ${checkpoint.completionNote}',
                  style: const TextStyle(
                    color: GcColors.textSecondary,
                    fontSize: 11,
                  ),
                ),
              ],
              if (checkpoint.hasCompletionGps) ...[
                const SizedBox(height: GcTokens.spaceXs),
                Text(
                  'GPS: ${checkpoint.completionLatitude!.toStringAsFixed(6)}, '
                  '${checkpoint.completionLongitude!.toStringAsFixed(6)}',
                  style: const TextStyle(
                    color: GcColors.textTertiary,
                    fontSize: 11,
                  ),
                ),
              ],
            ],
          ),
        ),
      ],
    );
  }
}

class _StatusBadge extends StatelessWidget {
  const _StatusBadge({
    required this.status,
  });

  final ShiftPatrolStatus status;

  @override
  Widget build(BuildContext context) {
    return switch (status) {
      ShiftPatrolStatus.pending => const GcBadge(
          label: 'Not Started',
          tone: GcBadgeTone.neutral,
        ),
      ShiftPatrolStatus.inProgress => const GcBadge(
          label: 'Incomplete',
          tone: GcBadgeTone.warning,
        ),
      ShiftPatrolStatus.completed => const GcBadge(
          label: 'Completed',
          tone: GcBadgeTone.success,
        ),
    };
  }
}

class _TimestampRow extends StatelessWidget {
  const _TimestampRow({
    required this.icon,
    required this.label,
  });

  final IconData icon;
  final String label;

  @override
  Widget build(BuildContext context) {
    return Row(
      children: [
        Icon(
          icon,
          size: 14,
          color: GcColors.textTertiary,
        ),
        const SizedBox(width: GcTokens.spaceXs),
        Expanded(
          child: Text(
            label,
            style: const TextStyle(
              color: GcColors.textTertiary,
              fontSize: 11,
            ),
          ),
        ),
      ],
    );
  }
}

class _HistoryEmpty extends StatelessWidget {
  const _HistoryEmpty();

  @override
  Widget build(BuildContext context) {
    return const Padding(
      padding: EdgeInsets.symmetric(
        vertical: GcTokens.spaceMd,
      ),
      child: Row(
        children: [
          Icon(
            Icons.route_outlined,
            color: GcColors.textTertiary,
          ),
          SizedBox(width: GcTokens.spaceMd),
          Expanded(
            child: Text(
              'No patrols were assigned to this shift.',
              style: TextStyle(
                color: GcColors.textTertiary,
                fontSize: 13,
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _HistoryError extends StatelessWidget {
  const _HistoryError({
    required this.message,
    required this.onRetry,
  });

  final String message;
  final VoidCallback onRetry;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          message,
          style: const TextStyle(
            color: GcColors.errorPrimary,
            fontSize: 13,
          ),
        ),
        TextButton(
          onPressed: onRetry,
          child: const Text('Try again'),
        ),
      ],
    );
  }
}

String _formatTimestamp(
  BuildContext context,
  DateTime value,
) {
  final local = value.toLocal();
  final date =
      MaterialLocalizations.of(context).formatMediumDate(local);
  final time =
      MaterialLocalizations.of(context).formatTimeOfDay(
    TimeOfDay.fromDateTime(local),
  );

  return '$date · $time';
}
