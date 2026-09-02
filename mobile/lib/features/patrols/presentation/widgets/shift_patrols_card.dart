import 'package:flutter/material.dart';

import '../../../../shared/theme/gc_colors.dart';
import '../../../../shared/theme/gc_tokens.dart';
import '../../../../shared/widgets/gc_badge.dart';
import '../../../../shared/widgets/gc_button.dart';
import '../../../../shared/widgets/gc_card.dart';
import '../../../../shared/widgets/execution_evidence_dialog.dart';
import '../../../schedule/models/employee_shift.dart';
import '../../../schedule/state/schedule_controller.dart';
import '../../models/shift_patrol.dart';

/// Patrol / Guard Tour execution surface for the active Shift.
class ShiftPatrolsCard extends StatefulWidget {
  const ShiftPatrolsCard({
    required this.shift,
    required this.controller,
    super.key,
  });

  final EmployeeShift shift;
  final ScheduleController controller;

  @override
  State<ShiftPatrolsCard> createState() => _ShiftPatrolsCardState();
}

class _ShiftPatrolsCardState extends State<ShiftPatrolsCard> {
  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted) widget.controller.loadShiftPatrols(widget.shift);
    });
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: widget.controller,
      builder: (context, _) {
        final patrols = widget.controller.shiftPatrolsFor(widget.shift.id);
        final loading =
            widget.controller.isShiftPatrolsLoading(widget.shift.id);
        final error = widget.controller.shiftPatrolsError(widget.shift.id);
        final completed =
            patrols.where((p) => p.status.isCompleted).length;

        return GcCard(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(children: [
                const Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('Patrols', style: TextStyle(
                        color: GcColors.textPrimary,
                        fontSize: 16,
                        fontWeight: FontWeight.w600,
                      )),
                      SizedBox(height: GcTokens.spaceXs),
                      Text('Guard tours', style: TextStyle(
                        color: GcColors.textTertiary, fontSize: 12,
                      )),
                    ],
                  ),
                ),
                if (patrols.isNotEmpty)
                  GcBadge(
                    label: '$completed/${patrols.length}',
                    tone: completed == patrols.length
                        ? GcBadgeTone.success
                        : GcBadgeTone.neutral,
                  ),
              ]),
              const SizedBox(height: GcTokens.spaceLg),
              if (loading && patrols.isEmpty)
                const Center(child: CircularProgressIndicator())
              else if (error != null && patrols.isEmpty)
                _PatrolError(
                  message: error,
                  onRetry: () => widget.controller.loadShiftPatrols(
                    widget.shift, force: true,
                  ),
                )
              else if (patrols.isEmpty)
                const _PatrolEmpty()
              else
                for (var i = 0; i < patrols.length; i++) ...[
                  _PatrolSection(
                    shift: widget.shift,
                    patrol: patrols[i],
                    controller: widget.controller,
                  ),
                  if (i < patrols.length - 1)
                    const Divider(height: GcTokens.spaceXl),
                ],
              if (error != null && patrols.isNotEmpty) ...[
                const SizedBox(height: GcTokens.spaceMd),
                Text(error, style: const TextStyle(
                  color: GcColors.errorPrimary, fontSize: 12,
                )),
              ],
            ],
          ),
        );
      },
    );
  }
}

class _PatrolSection extends StatelessWidget {
  const _PatrolSection({
    required this.shift,
    required this.patrol,
    required this.controller,
  });

  final EmployeeShift shift;
  final ShiftPatrol patrol;
  final ScheduleController controller;

  @override
  Widget build(BuildContext context) {
    final busy = controller.isShiftPatrolActionLoading(patrol.id);

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
          Expanded(child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(patrol.name, style: const TextStyle(
                color: GcColors.textPrimary,
                fontSize: 14,
                fontWeight: FontWeight.w600,
              )),
              if (patrol.description?.trim().isNotEmpty ?? false) ...[
                const SizedBox(height: GcTokens.spaceXs),
                Text(patrol.description!, style: const TextStyle(
                  color: GcColors.textSecondary, fontSize: 12, height: 1.4,
                )),
              ],
            ],
          )),
          const SizedBox(width: GcTokens.spaceSm),
          _PatrolStatusBadge(patrol: patrol),
        ]),
        if (patrol.scheduledAt != null) ...[
          const SizedBox(height: GcTokens.spaceSm),
          Row(children: [
            const Icon(Icons.schedule_outlined,
                size: 14, color: GcColors.textTertiary),
            const SizedBox(width: GcTokens.spaceXs),
            Text(
              'Due ${_formatTimestamp(context, patrol.scheduledAt!)}',
              style: const TextStyle(
                color: GcColors.textTertiary, fontSize: 11,
              ),
            ),
          ]),
        ],
        const SizedBox(height: GcTokens.spaceMd),
        if (patrol.status.isPending)
          GcButton(
            label: 'Start Patrol',
            icon: Icons.play_arrow_outlined,
            isLoading: busy,
            onPressed: () => _start(context),
          )
        else ...[
          for (var i = 0; i < patrol.checkpoints.length; i++) ...[
            _CheckpointRow(
              checkpoint: patrol.checkpoints[i],
              enabled: patrol.status.isInProgress && !busy,
              onComplete: () => _completeCheckpoint(
                context, patrol.checkpoints[i],
              ),
              onSkip: () => _skipCheckpoint(
                context, patrol.checkpoints[i],
              ),
            ),
            if (i < patrol.checkpoints.length - 1)
              const SizedBox(height: GcTokens.spaceMd),
          ],
          if (patrol.status.isInProgress) ...[
            const SizedBox(height: GcTokens.spaceLg),
            Text(
              '${patrol.resolvedRequiredCheckpointCount}/${patrol.requiredCheckpointCount} required checkpoints resolved',
              style: const TextStyle(
                color: GcColors.textTertiary, fontSize: 12,
              ),
            ),
            const SizedBox(height: GcTokens.spaceSm),
            GcButton(
              label: 'Complete Patrol',
              icon: Icons.check_circle_outline,
              isLoading: busy,
              onPressed: patrol.canComplete
                  ? () => _complete(context)
                  : null,
            ),
          ],
          if (patrol.status.isCompleted && patrol.completedAt != null) ...[
            const SizedBox(height: GcTokens.spaceMd),
            Text(
              'Completed ${_formatTimestamp(context, patrol.completedAt!)}',
              style: const TextStyle(
                color: GcColors.textTertiary, fontSize: 11,
              ),
            ),
          ],
        ],
      ],
    );
  }

  Future<void> _start(BuildContext context) async {
    final ok = await controller.startShiftPatrol(
      shift: shift, patrol: patrol,
    );
    if (ok && context.mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Patrol started.')),
      );
    }
  }

  Future<void> _completeCheckpoint(
    BuildContext context,
    ShiftPatrolCheckpoint checkpoint,
  ) async {
    if (checkpoint.isResolved) return;

    ExecutionEvidenceResult? evidence;
    if (checkpoint.hasExecutionRequirements) {
      evidence = await showDialog<ExecutionEvidenceResult>(
        context: context,
        barrierDismissible: false,
        builder: (_) => ExecutionEvidenceDialog(
          title: 'Complete ${checkpoint.name}',
          requireNote: checkpoint.requireNote,
          requirePhoto: checkpoint.requirePhoto,
          requireGps: checkpoint.requireGps,
        ),
      );
      if (evidence == null || !context.mounted) return;

      if (evidence.photo != null) {
        try {
          final photo = evidence.photo!;
          await controller.uploadShiftPatrolCheckpointPhoto(
            shift: shift,
            patrol: patrol,
            checkpoint: checkpoint,
            filePath: photo.path,
            fileName: photo.name,
            mimeType: photo.mimeType ?? _imageMimeType(photo.name),
          );
        } catch (error) {
          if (!context.mounted) return;
          ScaffoldMessenger.of(context).showSnackBar(
            SnackBar(content: Text(_friendlyError(error))),
          );
          return;
        }
      }
    }

    final ok = await controller.completeShiftPatrolCheckpoint(
      shift: shift,
      patrol: patrol,
      checkpoint: checkpoint,
      note: evidence?.note,
      latitude: evidence?.latitude,
      longitude: evidence?.longitude,
    );
    if (ok && context.mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Checkpoint completed.')),
      );
    }
  }

  Future<void> _skipCheckpoint(
    BuildContext context,
    ShiftPatrolCheckpoint checkpoint,
  ) async {
    if (checkpoint.isResolved) return;

    final evidence = await showDialog<ExecutionEvidenceResult>(
      context: context,
      barrierDismissible: false,
      builder: (_) => ExecutionEvidenceDialog(
        title: 'Skip ${checkpoint.name}',
        requireNote: false,
        requirePhoto: false,
        requireGps: false,
        noteLabel: 'Reason',
        noteRequiredOverride: checkpoint.required,
      ),
    );
    if (evidence == null || !context.mounted) return;

    final ok = await controller.skipShiftPatrolCheckpoint(
      shift: shift,
      patrol: patrol,
      checkpoint: checkpoint,
      note: evidence.note,
      latitude: evidence.latitude,
      longitude: evidence.longitude,
    );
    if (ok && context.mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Checkpoint skipped.')),
      );
    }
  }

  Future<void> _complete(BuildContext context) async {
    final ok = await controller.completeShiftPatrol(
      shift: shift, patrol: patrol,
    );
    if (ok && context.mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Patrol completed.')),
      );
    }
  }
}

class _CheckpointRow extends StatelessWidget {
  const _CheckpointRow({
    required this.checkpoint,
    required this.enabled,
    required this.onComplete,
    required this.onSkip,
  });

  final ShiftPatrolCheckpoint checkpoint;
  final bool enabled;
  final VoidCallback onComplete;
  final VoidCallback onSkip;

  @override
  Widget build(BuildContext context) {
    return Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
      Checkbox(
        value: checkpoint.isResolved,
        tristate: false,
        onChanged: checkpoint.isResolved || !enabled
            ? null
            : (_) => onComplete(),
      ),
      const SizedBox(width: GcTokens.spaceSm),
      Expanded(child: Padding(
        padding: const EdgeInsets.only(top: GcTokens.spaceXs),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(checkpoint.name, style: TextStyle(
              color: GcColors.textPrimary,
              fontSize: 13,
              fontWeight: FontWeight.w600,
              decoration: checkpoint.isCompleted
                  ? TextDecoration.lineThrough : null,
            )),
            if (!checkpoint.required)
              const Padding(
                padding: EdgeInsets.only(top: GcTokens.spaceXs),
                child: Text('Optional', style: TextStyle(
                  color: GcColors.textTertiary,
                  fontSize: 11,
                  fontWeight: FontWeight.w600,
                )),
              ),
            if (checkpoint.instructions?.trim().isNotEmpty ?? false)
              Padding(
                padding: const EdgeInsets.only(top: GcTokens.spaceXs),
                child: Text(checkpoint.instructions!, style: const TextStyle(
                  color: GcColors.textSecondary, fontSize: 12, height: 1.4,
                )),
              ),
            if (checkpoint.hasExecutionRequirements) ...[
              const SizedBox(height: GcTokens.spaceXs),
              Wrap(
                spacing: GcTokens.spaceSm,
                children: [
                  if (checkpoint.requireNote)
                    const Text('Note required', style: TextStyle(
                      color: GcColors.textTertiary, fontSize: 11,
                    )),
                  if (checkpoint.requirePhoto)
                    const Text('Photo required', style: TextStyle(
                      color: GcColors.textTertiary, fontSize: 11,
                    )),
                  if (checkpoint.requireGps)
                    const Text('GPS required', style: TextStyle(
                      color: GcColors.textTertiary, fontSize: 11,
                    )),
                ],
              ),
            ],
            if (checkpoint.isSkipped) ...[
              const SizedBox(height: GcTokens.spaceXs),
              Text(
                'Skipped${checkpoint.completionNote == null ? '' : ': ${checkpoint.completionNote}'}',
                style: const TextStyle(
                  color: GcColors.warningPrimary,
                  fontSize: 11,
                  fontWeight: FontWeight.w600,
                ),
              ),
            ],
            if (enabled && !checkpoint.isResolved) ...[
              const SizedBox(height: GcTokens.spaceSm),
              TextButton.icon(
                onPressed: onSkip,
                icon: const Icon(Icons.skip_next_outlined, size: 16),
                label: const Text('Skip checkpoint'),
              ),
            ],
          ],
        ),
      )),
    ]);
  }
}

class _PatrolStatusBadge extends StatelessWidget {
  const _PatrolStatusBadge({required this.patrol});
  final ShiftPatrol patrol;

  @override
  Widget build(BuildContext context) => switch (patrol.status) {
    ShiftPatrolStatus.pending =>
      const GcBadge(label: 'Not Started'),
    ShiftPatrolStatus.inProgress =>
      const GcBadge(label: 'In Progress', tone: GcBadgeTone.warning),
    ShiftPatrolStatus.completed =>
      const GcBadge(label: 'Completed', tone: GcBadgeTone.success),
  };
}

class _PatrolEmpty extends StatelessWidget {
  const _PatrolEmpty();

  @override
  Widget build(BuildContext context) => const Padding(
    padding: EdgeInsets.symmetric(vertical: GcTokens.spaceMd),
    child: Row(children: [
      Icon(Icons.route_outlined, color: GcColors.textTertiary),
      SizedBox(width: GcTokens.spaceMd),
      Expanded(child: Text(
        'No patrols are assigned to this shift.',
        style: TextStyle(color: GcColors.textTertiary, fontSize: 13),
      )),
    ]),
  );
}

class _PatrolError extends StatelessWidget {
  const _PatrolError({required this.message, required this.onRetry});
  final String message;
  final VoidCallback onRetry;

  @override
  Widget build(BuildContext context) => Column(
    crossAxisAlignment: CrossAxisAlignment.start,
    children: [
      Text(message, style: const TextStyle(
        color: GcColors.errorPrimary, fontSize: 13,
      )),
      TextButton(onPressed: onRetry, child: const Text('Try again')),
    ],
  );
}

String _formatTimestamp(BuildContext context, DateTime value) {
  final local = value.toLocal();
  final date =
      MaterialLocalizations.of(context).formatMediumDate(local);
  final time = MaterialLocalizations.of(context).formatTimeOfDay(
    TimeOfDay.fromDateTime(local),
  );
  return '$date · $time';
}


String _imageMimeType(String fileName) {
  final lower = fileName.toLowerCase();
  if (lower.endsWith('.png')) return 'image/png';
  if (lower.endsWith('.webp')) return 'image/webp';
  return 'image/jpeg';
}

String _friendlyError(Object error) {
  final text = error.toString();
  return text.startsWith('ApiException: ')
      ? text.substring('ApiException: '.length)
      : text;
}
