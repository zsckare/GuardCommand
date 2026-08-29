import 'package:flutter/material.dart';

import '../../../../shared/theme/gc_colors.dart';
import '../../../../shared/theme/gc_tokens.dart';
import '../../../../shared/widgets/gc_badge.dart';
import '../../../../shared/widgets/gc_card.dart';
import '../../../schedule/models/employee_shift.dart';
import '../../../schedule/state/schedule_controller.dart';
import '../../models/dar_entry.dart';

/// Read-only DAR timeline intended for historical/completed Shift Details.
///
/// The backend already permits DAR reads after Clock Out, while all writes stay
/// protected by the active-attendance boundary. This widget therefore exposes
/// only viewing and authenticated evidence opening.
class DarHistoryCard extends StatefulWidget {
  const DarHistoryCard({
    required this.shift,
    required this.controller,
    super.key,
  });

  final EmployeeShift shift;
  final ScheduleController controller;

  @override
  State<DarHistoryCard> createState() =>
      _DarHistoryCardState();
}

class _DarHistoryCardState
    extends State<DarHistoryCard> {
  @override
  void initState() {
    super.initState();

    WidgetsBinding.instance.addPostFrameCallback(
      (_) {
        if (mounted) {
          widget.controller.loadDar(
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
        final entries =
            widget.controller.darEntriesFor(
          widget.shift.id,
        );

        final isLoading =
            widget.controller.isDarLoading(
          widget.shift.id,
        );

        final error =
            widget.controller.darError(
          widget.shift.id,
        );

        return GcCard(
          child: Column(
            crossAxisAlignment:
                CrossAxisAlignment.start,
            children: [
              const Row(
                children: [
                  Expanded(
                    child: Column(
                      crossAxisAlignment:
                          CrossAxisAlignment.start,
                      children: [
                        Text(
                          'Daily Activity Report',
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
                          'Read-only shift history',
                          style: TextStyle(
                            color:
                                GcColors.textTertiary,
                            fontSize: 12,
                          ),
                        ),
                      ],
                    ),
                  ),
                  GcBadge(
                    label: 'Read only',
                    tone:
                        GcBadgeTone.neutral,
                  ),
                ],
              ),
              const SizedBox(
                height: GcTokens.spaceLg,
              ),
              if (
                isLoading &&
                entries.isEmpty
              )
                const Center(
                  child:
                      CircularProgressIndicator(),
                )
              else if (
                error != null &&
                entries.isEmpty
              )
                _HistoryError(
                  message: error,
                  onRetry: () =>
                      widget.controller
                          .loadDar(
                    widget.shift,
                    force: true,
                  ),
                )
              else if (entries.isEmpty)
                const _HistoryEmpty()
              else
                for (
                  var index = 0;
                  index < entries.length;
                  index++
                ) ...[
                  _HistoryEntry(
                    shift: widget.shift,
                    entry: entries[index],
                    controller:
                        widget.controller,
                  ),
                  if (
                    index <
                    entries.length - 1
                  )
                    const Padding(
                      padding:
                          EdgeInsets.symmetric(
                        vertical:
                            GcTokens.spaceMd,
                      ),
                      child: Divider(
                        height: 1,
                      ),
                    ),
                ],
              if (
                error != null &&
                entries.isNotEmpty
              ) ...[
                const SizedBox(
                  height:
                      GcTokens.spaceMd,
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
}

class _HistoryEntry extends StatelessWidget {
  const _HistoryEntry({
    required this.shift,
    required this.entry,
    required this.controller,
  });

  final EmployeeShift shift;
  final DarEntry entry;
  final ScheduleController controller;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment:
          CrossAxisAlignment.start,
      children: [
        Row(
          children: [
            Text(
              _formatTime(
                context,
                entry.occurredAt,
              ),
              style: const TextStyle(
                color:
                    GcColors.textPrimary,
                fontSize: 14,
                fontWeight:
                    FontWeight.w600,
              ),
            ),
            const SizedBox(
              width: GcTokens.spaceSm,
            ),
            Flexible(
              child: GcBadge(
                label:
                    entry.activityType.label,
                tone:
                    GcBadgeTone.neutral,
              ),
            ),
            if (
              entry.priority ==
              DarPriority.important
            ) ...[
              const SizedBox(
                width:
                    GcTokens.spaceXs,
              ),
              const GcBadge(
                label: 'Important',
                tone:
                    GcBadgeTone.warning,
              ),
            ],
          ],
        ),
        if (
          entry.notes.trim().isNotEmpty
        ) ...[
          const SizedBox(
            height: GcTokens.spaceSm,
          ),
          Text(
            entry.notes,
            style: const TextStyle(
              color:
                  GcColors.textSecondary,
              fontSize: 13,
              height: 1.45,
            ),
          ),
        ],
        if (
          entry.attachments.isNotEmpty
        ) ...[
          const SizedBox(
            height: GcTokens.spaceMd,
          ),
          for (
            final attachment
                in entry.attachments
          )
            _AttachmentRow(
              attachment: attachment,
              onOpen: () =>
                  controller
                      .openDarAttachment(
                shift: shift,
                entry: entry,
                attachment:
                    attachment,
              ),
            ),
        ],
      ],
    );
  }
}

class _AttachmentRow extends StatelessWidget {
  const _AttachmentRow({
    required this.attachment,
    required this.onOpen,
  });

  final DarAttachment attachment;
  final VoidCallback onOpen;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      onTap: onOpen,
      borderRadius:
          BorderRadius.circular(
        GcTokens.radiusLg,
      ),
      child: Padding(
        padding:
            const EdgeInsets.symmetric(
          vertical: GcTokens.spaceSm,
        ),
        child: Row(
          children: [
            Icon(
              attachment.isPhoto
                  ? Icons.photo_outlined
                  : Icons.picture_as_pdf_outlined,
              size: 20,
              color:
                  GcColors.textTertiary,
            ),
            const SizedBox(
              width: GcTokens.spaceMd,
            ),
            Expanded(
              child: Column(
                crossAxisAlignment:
                    CrossAxisAlignment.start,
                children: [
                  Text(
                    attachment
                        .originalFileName,
                    maxLines: 1,
                    overflow:
                        TextOverflow.ellipsis,
                    style:
                        const TextStyle(
                      color: GcColors
                          .textPrimary,
                      fontSize: 13,
                      fontWeight:
                          FontWeight.w500,
                    ),
                  ),
                  const SizedBox(
                    height:
                        GcTokens.spaceXs,
                  ),
                  Text(
                    _formatFileSize(
                      attachment
                          .fileSizeBytes,
                    ),
                    style:
                        const TextStyle(
                      color: GcColors
                          .textTertiary,
                      fontSize: 11,
                    ),
                  ),
                ],
              ),
            ),
            const Icon(
              Icons.open_in_new,
              size: 17,
              color:
                  GcColors.textPlaceholder,
            ),
          ],
        ),
      ),
    );
  }
}

class _HistoryEmpty extends StatelessWidget {
  const _HistoryEmpty();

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
            Icons.history_edu_outlined,
            color:
                GcColors.textTertiary,
          ),
          SizedBox(
            width: GcTokens.spaceMd,
          ),
          Expanded(
            child: Text(
              'No activity was recorded during this shift.',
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

String _formatTime(
  BuildContext context,
  DateTime value,
) {
  return MaterialLocalizations.of(context)
      .formatTimeOfDay(
    TimeOfDay.fromDateTime(
      value.toLocal(),
    ),
  );
}

String _formatFileSize(
  int bytes,
) {
  if (bytes < 1024) {
    return '$bytes B';
  }

  final kb = bytes / 1024;

  if (kb < 1024) {
    return '${kb.toStringAsFixed(1)} KB';
  }

  final mb = kb / 1024;

  return '${mb.toStringAsFixed(1)} MB';
}
