import 'package:flutter/material.dart';

import '../../../../shared/theme/gc_colors.dart';
import '../../../../shared/theme/gc_tokens.dart';
import '../../../../shared/widgets/gc_badge.dart';
import '../../../../shared/widgets/gc_card.dart';
import '../../../schedule/models/employee_shift.dart';
import '../../../schedule/state/schedule_controller.dart';

/// Read-only final checklist shown from a completed Shift.
class ShiftTasksHistoryCard extends StatefulWidget {
  const ShiftTasksHistoryCard({
    required this.shift,
    required this.controller,
    super.key,
  });

  final EmployeeShift shift;
  final ScheduleController controller;

  @override
  State<ShiftTasksHistoryCard> createState() =>
      _ShiftTasksHistoryCardState();
}

class _ShiftTasksHistoryCardState
    extends State<ShiftTasksHistoryCard> {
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
                          'Shift Tasks',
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
                          'Read-only checklist history',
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
                          '$completed/${tasks.length} completed',
                      tone:
                          completed == tasks.length
                              ? GcBadgeTone.success
                              : GcBadgeTone.warning,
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
                Text(
                  error,
                  style: const TextStyle(
                    color:
                        GcColors.errorPrimary,
                    fontSize: 13,
                  ),
                )
              else if (tasks.isEmpty)
                const Text(
                  'No tasks were assigned to this shift.',
                  style: TextStyle(
                    color:
                        GcColors.textTertiary,
                    fontSize: 13,
                  ),
                )
              else
                for (
                  var index = 0;
                  index < tasks.length;
                  index++
                ) ...[
                  Row(
                    crossAxisAlignment:
                        CrossAxisAlignment.start,
                    children: [
                      Icon(
                        tasks[index].isCompleted
                            ? Icons
                                .check_circle
                            : Icons
                                .radio_button_unchecked,
                        size: 21,
                        color: tasks[index]
                                .isCompleted
                            ? GcColors
                                .textSecondary
                            : GcColors
                                .textTertiary,
                      ),
                      const SizedBox(
                        width:
                            GcTokens.spaceMd,
                      ),
                      Expanded(
                        child: Column(
                          crossAxisAlignment:
                              CrossAxisAlignment
                                  .start,
                          children: [
                            Text(
                              tasks[index].title,
                              style:
                                  const TextStyle(
                                color: GcColors
                                    .textPrimary,
                                fontSize: 14,
                                fontWeight:
                                    FontWeight.w600,
                              ),
                            ),
                            if (
                              tasks[index]
                                      .instructions !=
                                  null
                            ) ...[
                              const SizedBox(
                                height: GcTokens
                                    .spaceXs,
                              ),
                              Text(
                                tasks[index]
                                    .instructions!,
                                style:
                                    const TextStyle(
                                  color: GcColors
                                      .textSecondary,
                                  fontSize: 12,
                                  height: 1.4,
                                ),
                              ),
                            ],
                            const SizedBox(
                              height:
                                  GcTokens.spaceXs,
                            ),
                            Text(
                              tasks[index]
                                      .isCompleted
                                  ? 'Completed'
                                  : 'Not completed',
                              style:
                                  const TextStyle(
                                color: GcColors
                                    .textTertiary,
                                fontSize: 11,
                              ),
                            ),
                            if (tasks[index].completionNote?.trim().isNotEmpty ?? false) ...[
                              const SizedBox(height: GcTokens.spaceXs),
                              Text(
                                'Note: ${tasks[index].completionNote}',
                                style: const TextStyle(
                                  color: GcColors.textSecondary,
                                  fontSize: 11,
                                ),
                              ),
                            ],
                            if (tasks[index].hasCompletionGps) ...[
                              const SizedBox(height: GcTokens.spaceXs),
                              Text(
                                'GPS: ${tasks[index].completionLatitude!.toStringAsFixed(6)}, '
                                '${tasks[index].completionLongitude!.toStringAsFixed(6)}',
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
            ],
          ),
        );
      },
    );
  }
}
