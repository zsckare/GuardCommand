import 'package:flutter/material.dart';

import '../../../../shared/theme/gc_colors.dart';
import '../../../../shared/theme/gc_tokens.dart';
import '../../../../shared/widgets/gc_badge.dart';
import '../../../../shared/widgets/gc_button.dart';
import '../../../../shared/widgets/gc_card.dart';
import '../../../schedule/models/employee_post_order.dart';
import '../../../schedule/models/employee_shift.dart';
import '../../../schedule/state/schedule_controller.dart';

/// Operational Post Orders for one clocked-in Shift.
///
/// This widget loads itself when it enters the active-duty UI. It deliberately
/// does not exist before Clock In, matching the operational lifecycle rules.
class PostOrdersCard extends StatefulWidget {
  const PostOrdersCard({
    required this.shift,
    required this.controller,
    super.key,
  });

  final EmployeeShift shift;
  final ScheduleController controller;

  @override
  State<PostOrdersCard> createState() =>
      _PostOrdersCardState();
}

class _PostOrdersCardState
    extends State<PostOrdersCard> {
  @override
  void initState() {
    super.initState();

    /*
     * Defer the controller mutation until after the first frame. This avoids
     * notifying listeners while MyShift itself is still building.
     */
    WidgetsBinding.instance
        .addPostFrameCallback(
      (_) {
        if (!mounted) {
          return;
        }

        widget.controller.loadPostOrders(
          widget.shift,
        );
      },
    );
  }

  @override
  void didUpdateWidget(
    covariant PostOrdersCard oldWidget,
  ) {
    super.didUpdateWidget(oldWidget);

    if (
      oldWidget.shift.id !=
      widget.shift.id
    ) {
      WidgetsBinding.instance
          .addPostFrameCallback(
        (_) {
          if (mounted) {
            widget.controller
                .loadPostOrders(
              widget.shift,
            );
          }
        },
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    final controller =
        widget.controller;

    final shift =
        widget.shift;

    final postOrders =
        controller.postOrdersFor(
      shift.id,
    );

    final isLoading =
        controller.isPostOrdersLoading(
      shift.id,
    );

    final error =
        controller.postOrdersError(
      shift.id,
    );

    return GcCard(
      child: Column(
        crossAxisAlignment:
            CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              const Expanded(
                child: Text(
                  'Post Orders',
                  style: TextStyle(
                    color:
                        GcColors.textPrimary,
                    fontSize: 16,
                    fontWeight:
                        FontWeight.w600,
                  ),
                ),
              ),
              if (postOrders.isNotEmpty)
                GcBadge(
                  label:
                      '${postOrders.where((item) => item.isAcknowledged).length}/${postOrders.length} acknowledged',
                  tone: postOrders.every(
                    (item) =>
                        item.isAcknowledged,
                  )
                      ? GcBadgeTone.success
                      : GcBadgeTone.neutral,
                ),
            ],
          ),
          const SizedBox(
            height: GcTokens.spaceXs,
          ),
          const Text(
            'Read the current procedures for this location and acknowledge each document.',
            style: TextStyle(
              color:
                  GcColors.textTertiary,
              fontSize: 13,
              height: 1.4,
            ),
          ),
          const SizedBox(
            height: GcTokens.spaceLg,
          ),
          if (isLoading &&
              postOrders.isEmpty)
            const Center(
              child:
                  CircularProgressIndicator(),
            )
          else if (error != null &&
              postOrders.isEmpty)
            _ErrorState(
              message: error,
              onRetry: () =>
                  controller.loadPostOrders(
                shift,
                force: true,
              ),
            )
          else if (postOrders.isEmpty)
            const _EmptyState()
          else
            ...[
              for (
                var index = 0;
                index < postOrders.length;
                index++
              ) ...[
                _PostOrderItem(
                  shift: shift,
                  postOrder:
                      postOrders[index],
                  controller:
                      controller,
                ),
                if (
                  index <
                  postOrders.length - 1
                )
                  const Padding(
                    padding:
                        EdgeInsets.symmetric(
                      vertical:
                          GcTokens.spaceLg,
                    ),
                    child: Divider(
                      height: 1,
                    ),
                  ),
              ],
            ],
          if (error != null &&
              postOrders.isNotEmpty) ...[
            const SizedBox(
              height: GcTokens.spaceMd,
            ),
            Text(
              error,
              style: const TextStyle(
                color:
                    GcColors.errorPrimary,
                fontSize: 12,
                fontWeight:
                    FontWeight.w500,
              ),
            ),
          ],
        ],
      ),
    );
  }
}

class _PostOrderItem
    extends StatelessWidget {
  const _PostOrderItem({
    required this.shift,
    required this.postOrder,
    required this.controller,
  });

  final EmployeeShift shift;
  final EmployeePostOrder postOrder;
  final ScheduleController controller;

  @override
  Widget build(BuildContext context) {
    final isLoading =
        controller
            .isPostOrderActionLoading(
      postOrder.versionId,
    );

    return Column(
      crossAxisAlignment:
          CrossAxisAlignment.start,
      children: [
        Row(
          crossAxisAlignment:
              CrossAxisAlignment.start,
          children: [
            const Icon(
              Icons.picture_as_pdf_outlined,
              size: 22,
              color:
                  GcColors.textSecondary,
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
                    postOrder.title,
                    style: const TextStyle(
                      color:
                          GcColors.textPrimary,
                      fontSize: 14,
                      fontWeight:
                          FontWeight.w600,
                    ),
                  ),
                  const SizedBox(
                    height:
                        GcTokens.spaceXs,
                  ),
                  Text(
                    'Version ${postOrder.versionNumber} · ${_formatBytes(postOrder.fileSizeBytes)}',
                    style: const TextStyle(
                      color:
                          GcColors.textTertiary,
                      fontSize: 12,
                    ),
                  ),
                ],
              ),
            ),
            GcBadge(
              label:
                  postOrder.isAcknowledged
                      ? 'Acknowledged'
                      : 'Pending',
              tone:
                  postOrder.isAcknowledged
                      ? GcBadgeTone.success
                      : GcBadgeTone.neutral,
            ),
          ],
        ),
        if (postOrder.notes != null) ...[
          const SizedBox(
            height: GcTokens.spaceSm,
          ),
          Text(
            postOrder.notes!,
            style: const TextStyle(
              color:
                  GcColors.textSecondary,
              fontSize: 13,
              height: 1.4,
            ),
          ),
        ],
        if (postOrder.acknowledgedAt !=
            null) ...[
          const SizedBox(
            height: GcTokens.spaceSm,
          ),
          Text(
            'Acknowledged ${_formatTimestamp(context, postOrder.acknowledgedAt!)}',
            style: const TextStyle(
              color:
                  GcColors.successPrimary,
              fontSize: 12,
              fontWeight:
                  FontWeight.w500,
            ),
          ),
        ],
        const SizedBox(
          height: GcTokens.spaceMd,
        ),
        Row(
          children: [
            Expanded(
              child: GcButton(
                label: 'View PDF',
                icon:
                    Icons.visibility_outlined,
                variant:
                    GcButtonVariant.secondary,
                isLoading: isLoading,
                onPressed: () =>
                    controller
                        .openPostOrderPdf(
                  shift: shift,
                  postOrder: postOrder,
                ),
              ),
            ),
            if (!postOrder
                .isAcknowledged) ...[
              const SizedBox(
                width: GcTokens.spaceSm,
              ),
              Expanded(
                child: GcButton(
                  label: 'Acknowledge',
                  icon:
                      Icons.check_circle_outline,
                  isLoading: isLoading,
                  onPressed: () =>
                      _acknowledge(
                    context,
                  ),
                ),
              ),
            ],
          ],
        ),
      ],
    );
  }

  Future<void> _acknowledge(
    BuildContext context,
  ) async {
    final confirmed =
        await showDialog<bool>(
              context: context,
              builder:
                  (dialogContext) =>
                      AlertDialog(
                title: const Text(
                  'Acknowledge Post Order?',
                ),
                content: Text(
                  'Confirm that you have read and understand "${postOrder.title}".',
                ),
                actions: [
                  TextButton(
                    onPressed: () =>
                        Navigator.of(
                          dialogContext,
                        ).pop(false),
                    child: const Text(
                      'Cancel',
                    ),
                  ),
                  FilledButton(
                    onPressed: () =>
                        Navigator.of(
                          dialogContext,
                        ).pop(true),
                    child: const Text(
                      'Acknowledge',
                    ),
                  ),
                ],
              ),
            ) ??
            false;

    if (!confirmed ||
        !context.mounted) {
      return;
    }

    final success =
        await controller
            .acknowledgePostOrder(
      shift: shift,
      postOrder: postOrder,
    );

    if (
      context.mounted &&
      success
    ) {
      ScaffoldMessenger.of(context)
          .showSnackBar(
        const SnackBar(
          content: Text(
            'Post Order acknowledged.',
          ),
        ),
      );
    }
  }
}

class _EmptyState extends StatelessWidget {
  const _EmptyState();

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
            Icons.menu_book_outlined,
            color:
                GcColors.textTertiary,
          ),
          SizedBox(
            width: GcTokens.spaceMd,
          ),
          Expanded(
            child: Text(
              'No active Post Orders are assigned to this location.',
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

class _ErrorState extends StatelessWidget {
  const _ErrorState({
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
        const SizedBox(
          height: GcTokens.spaceSm,
        ),
        TextButton(
          onPressed: onRetry,
          child: const Text(
            'Try again',
          ),
        ),
      ],
    );
  }
}

String _formatBytes(
  int bytes,
) {
  if (bytes < 1024) {
    return '$bytes B';
  }

  if (bytes < 1024 * 1024) {
    return '${(bytes / 1024).toStringAsFixed(1)} KB';
  }

  return '${(bytes / (1024 * 1024)).toStringAsFixed(1)} MB';
}

String _formatTimestamp(
  BuildContext context,
  DateTime value,
) {
  final local =
      value.toLocal();

  final date =
      MaterialLocalizations.of(context)
          .formatShortDate(local);

  final time =
      MaterialLocalizations.of(context)
          .formatTimeOfDay(
    TimeOfDay.fromDateTime(
      local,
    ),
  );

  return '$date at $time';
}
