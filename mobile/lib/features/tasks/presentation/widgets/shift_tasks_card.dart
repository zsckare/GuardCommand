import 'package:flutter/material.dart';

import '../../../../shared/theme/gc_colors.dart';
import '../../../../shared/theme/gc_tokens.dart';
import '../../../../shared/widgets/gc_badge.dart';
import '../../../../shared/widgets/gc_card.dart';
import '../../../../shared/widgets/execution_evidence_dialog.dart';
import '../../../schedule/models/employee_shift.dart';
import '../../../schedule/state/schedule_controller.dart';
import '../../models/shift_task.dart';

/// Operational checklist for the employee's active Shift.
///
/// Tasks are assigned by operations/admin. The employee can only complete or
/// reopen them while actively clocked in; the backend enforces the same rule.
class ShiftTasksCard extends StatefulWidget {
  const ShiftTasksCard({
    required this.shift,
    required this.controller,
    super.key,
  });

  final EmployeeShift shift;
  final ScheduleController controller;

  @override
  State<ShiftTasksCard> createState() =>
      _ShiftTasksCardState();
}

class _ShiftTasksCardState
    extends State<ShiftTasksCard> {
  @override
  void initState() {
    super.initState();

    WidgetsBinding.instance.addPostFrameCallback(
      (_) {
        if (mounted) {
          widget.controller.loadShiftTasks(
            widget.shift,
          );
        }
      },
    );
  }

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: widget.controller,
      builder: (context, _) {
        final tasks =
            widget.controller.shiftTasksFor(
          widget.shift.id,
        );

        final loading =
            widget.controller.isShiftTasksLoading(
          widget.shift.id,
        );

        final error =
            widget.controller.shiftTasksError(
          widget.shift.id,
        );

        final completed =
            tasks.where(
          (task) => task.isCompleted,
        ).length;

        return GcCard(
          child: Column(
            crossAxisAlignment:
                CrossAxisAlignment.start,
            children: [
              Row(
                children: [
                  const Expanded(
                    child: Column(
                      crossAxisAlignment:
                          CrossAxisAlignment.start,
                      children: [
                        Text(
                          'Tasks',
                          style: TextStyle(
                            color:
                                GcColors.textPrimary,
                            fontSize: 16,
                            fontWeight:
                                FontWeight.w600,
                          ),
                        ),
                        SizedBox(
                          height:
                              GcTokens.spaceXs,
                        ),
                        Text(
                          'Shift checklist',
                          style: TextStyle(
                            color:
                                GcColors.textTertiary,
                            fontSize: 12,
                          ),
                        ),
                      ],
                    ),
                  ),
                  if (tasks.isNotEmpty)
                    GcBadge(
                      label:
                          '$completed/${tasks.length}',
                      tone:
                          completed == tasks.length
                              ? GcBadgeTone.success
                              : GcBadgeTone.neutral,
                    ),
                ],
              ),
              const SizedBox(
                height: GcTokens.spaceLg,
              ),
              if (
                loading &&
                tasks.isEmpty
              )
                const Center(
                  child:
                      CircularProgressIndicator(),
                )
              else if (
                error != null &&
                tasks.isEmpty
              )
                _TaskError(
                  message: error,
                  onRetry: () =>
                      widget.controller
                          .loadShiftTasks(
                    widget.shift,
                    force: true,
                  ),
                )
              else if (tasks.isEmpty)
                const _TaskEmpty()
              else
                for (
                  var index = 0;
                  index < tasks.length;
                  index++
                ) ...[
                  _TaskRow(
                    task: tasks[index],
                    busy: widget.controller
                        .isShiftTaskActionLoading(
                      tasks[index].id,
                    ),
                    onChanged: () =>
                        _toggleTask(
                      tasks[index],
                    ),
                  ),
                  if (
                    index <
                    tasks.length - 1
                  )
                    const Divider(
                      height:
                          GcTokens.spaceXl,
                    ),
                ],
              if (
                error != null &&
                tasks.isNotEmpty
              ) ...[
                const SizedBox(
                  height: GcTokens.spaceMd,
                ),
                Text(
                  error,
                  style: const TextStyle(
                    color:
                        GcColors.errorPrimary,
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

  Future<void> _toggleTask(ShiftTask task) async {
    if (task.isCompleted) {
      final success = await widget.controller.setShiftTaskCompleted(
        shift: widget.shift,
        task: task,
        completed: false,
      );
      if (success && mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Task reopened.')),
        );
      }
      return;
    }

    ExecutionEvidenceResult? evidence;
    if (task.hasExecutionRequirements) {
      evidence = await showDialog<ExecutionEvidenceResult>(
        context: context,
        barrierDismissible: false,
        builder: (_) => ExecutionEvidenceDialog(
          title: 'Complete ${task.title}',
          requireNote: task.requireNote,
          requirePhoto: task.requirePhoto,
          requireGps: task.requireGps,
        ),
      );
      if (evidence == null || !mounted) return;

      // Required photos are uploaded before completion so the backend can
      // validate requirePhoto during the final transition.
      if (evidence.photo != null) {
        try {
          final photo = evidence.photo!;
          await widget.controller.uploadShiftTaskPhoto(
            shift: widget.shift,
            task: task,
            filePath: photo.path,
            fileName: photo.name,
            mimeType: photo.mimeType ?? _imageMimeType(photo.name),
          );
        } catch (error) {
          if (!mounted) return;
          ScaffoldMessenger.of(context).showSnackBar(
            SnackBar(content: Text(_friendlyError(error))),
          );
          return;
        }
      }
    }

    final success = await widget.controller.setShiftTaskCompleted(
      shift: widget.shift,
      task: task,
      completed: true,
      note: evidence?.note,
      latitude: evidence?.latitude,
      longitude: evidence?.longitude,
    );

    if (!success || !mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      const SnackBar(content: Text('Task completed.')),
    );
  }

}

class _TaskRow extends StatelessWidget {
  const _TaskRow({
    required this.task,
    required this.busy,
    required this.onChanged,
  });

  final ShiftTask task;
  final bool busy;
  final VoidCallback onChanged;

  @override
  Widget build(BuildContext context) {
    return Row(
      crossAxisAlignment:
          CrossAxisAlignment.start,
      children: [
        if (busy)
          const SizedBox(
            width: 24,
            height: 24,
            child:
                CircularProgressIndicator(
              strokeWidth: 2,
            ),
          )
        else
          Checkbox(
            value: task.isCompleted,
            onChanged: (_) =>
                onChanged(),
          ),
        const SizedBox(
          width: GcTokens.spaceSm,
        ),
        Expanded(
          child: Padding(
            padding:
                const EdgeInsets.only(
              top: GcTokens.spaceXs,
            ),
            child: Column(
              crossAxisAlignment:
                  CrossAxisAlignment.start,
              children: [
                Text(
                  task.title,
                  style: TextStyle(
                    color:
                        GcColors.textPrimary,
                    fontSize: 14,
                    fontWeight:
                        FontWeight.w600,
                    decoration:
                        task.isCompleted
                            ? TextDecoration
                                .lineThrough
                            : null,
                  ),
                ),
                if (
                  task.instructions != null &&
                  task.instructions!
                      .trim()
                      .isNotEmpty
                ) ...[
                  const SizedBox(
                    height:
                        GcTokens.spaceXs,
                  ),
                  Text(
                    task.instructions!,
                    style: const TextStyle(
                      color:
                          GcColors.textSecondary,
                      fontSize: 12,
                      height: 1.4,
                    ),
                  ),
                ],
                if (task.dueAt != null) ...[
                  const SizedBox(
                    height:
                        GcTokens.spaceSm,
                  ),
                  Row(
                    children: [
                      const Icon(
                        Icons.schedule_outlined,
                        size: 14,
                        color:
                            GcColors.textTertiary,
                      ),
                      const SizedBox(
                        width:
                            GcTokens.spaceXs,
                      ),
                      Text(
                        'Due ${_formatDue(context, task.dueAt!)}',
                        style:
                            const TextStyle(
                          color: GcColors
                              .textTertiary,
                          fontSize: 11,
                        ),
                      ),
                    ],
                  ),
                ],
                if (
                  task.isCompleted &&
                  task.completedAt != null
                ) ...[
                  const SizedBox(
                    height:
                        GcTokens.spaceSm,
                  ),
                  Text(
                    'Completed ${_formatDue(context, task.completedAt!)}',
                    style:
                        const TextStyle(
                      color:
                          GcColors.textTertiary,
                      fontSize: 11,
                    ),
                  ),
                ],
              ],
            ),
          ),
        ),
      ],
    );
  }
}

class _TaskEmpty extends StatelessWidget {
  const _TaskEmpty();

  @override
  Widget build(BuildContext context) {
    return const Padding(
      padding:
          EdgeInsets.symmetric(
        vertical: GcTokens.spaceMd,
      ),
      child: Row(
        children: [
          Icon(
            Icons.fact_check_outlined,
            color:
                GcColors.textTertiary,
          ),
          SizedBox(
            width: GcTokens.spaceMd,
          ),
          Expanded(
            child: Text(
              'No tasks are assigned to this shift.',
              style: TextStyle(
                color:
                    GcColors.textTertiary,
                fontSize: 13,
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _TaskError extends StatelessWidget {
  const _TaskError({
    required this.message,
    required this.onRetry,
  });

  final String message;
  final VoidCallback onRetry;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment:
          CrossAxisAlignment.start,
      children: [
        Text(
          message,
          style: const TextStyle(
            color:
                GcColors.errorPrimary,
            fontSize: 13,
          ),
        ),
        TextButton(
          onPressed: onRetry,
          child:
              const Text('Try again'),
        ),
      ],
    );
  }
}

String _formatDue(
  BuildContext context,
  DateTime value,
) {
  final local =
      value.toLocal();

  final date =
      MaterialLocalizations.of(context)
          .formatMediumDate(
    local,
  );

  final time =
      MaterialLocalizations.of(context)
          .formatTimeOfDay(
    TimeOfDay.fromDateTime(
      local,
    ),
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
