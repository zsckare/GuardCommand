import 'package:flutter/material.dart';

import '../../../shared/theme/gc_colors.dart';
import '../../../shared/theme/gc_tokens.dart';
import '../database/app_database.dart';
import 'sync_engine.dart';

/// Bottom sheet used to review durable mutations rejected by the backend.
///
/// FAILED entries are intentionally kept until a future reconciliation/removal
/// workflow exists. Retry is explicit so GuardCommand never silently discards
/// an employee's offline work.
class SyncFailuresSheet extends StatefulWidget {
  const SyncFailuresSheet({
    required this.syncEngine,
    super.key,
  });

  final SyncEngine syncEngine;

  @override
  State<SyncFailuresSheet> createState() => _SyncFailuresSheetState();
}

class _SyncFailuresSheetState extends State<SyncFailuresSheet> {
  late Future<List<SyncQueueEntry>> _failures;
  String? _retryingId;

  @override
  void initState() {
    super.initState();
    _reload();
  }

  void _reload() {
    _failures = widget.syncEngine.getFailedOperations();
  }

  Future<void> _retry(SyncQueueEntry entry) async {
    if (_retryingId != null) return;

    setState(() {
      _retryingId = entry.id;
    });

    await widget.syncEngine.retryFailedOperation(entry.id);

    if (!mounted) return;

    setState(() {
      _retryingId = null;
      _reload();
    });
  }

  @override
  Widget build(BuildContext context) {
    return SafeArea(
      top: false,
      child: Padding(
        padding: EdgeInsets.only(
          left: GcTokens.spaceLg,
          right: GcTokens.spaceLg,
          top: GcTokens.spaceMd,
          bottom: GcTokens.spaceLg + MediaQuery.viewInsetsOf(context).bottom,
        ),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Container(
              width: 40,
              height: 4,
              decoration: BoxDecoration(
                color: GcColors.borderSecondary,
                borderRadius: BorderRadius.circular(GcTokens.radiusSm),
              ),
            ),
            const SizedBox(height: GcTokens.spaceLg),
            const Row(
              children: [
                Icon(
                  Icons.error_outline,
                  color: GcColors.errorPrimary,
                ),
                SizedBox(width: GcTokens.spaceSm),
                Expanded(
                  child: Text(
                    'Changes that need attention',
                    style: TextStyle(
                      color: GcColors.textPrimary,
                      fontSize: 18,
                      fontWeight: FontWeight.w700,
                    ),
                  ),
                ),
              ],
            ),
            const SizedBox(height: GcTokens.spaceSm),
            const Align(
              alignment: Alignment.centerLeft,
              child: Text(
                'These offline changes were rejected by the server. Review the reason before retrying.',
                style: TextStyle(
                  color: GcColors.textSecondary,
                  fontSize: 13,
                ),
              ),
            ),
            const SizedBox(height: GcTokens.spaceLg),
            Flexible(
              child: FutureBuilder<List<SyncQueueEntry>>(
                future: _failures,
                builder: (context, snapshot) {
                  if (snapshot.connectionState == ConnectionState.waiting) {
                    return const Padding(
                      padding: EdgeInsets.all(GcTokens.space2xl),
                      child: CircularProgressIndicator(),
                    );
                  }

                  final failures = snapshot.data ?? const <SyncQueueEntry>[];

                  if (failures.isEmpty) {
                    return const Padding(
                      padding: EdgeInsets.all(GcTokens.space2xl),
                      child: Text(
                        'No failed changes remain.',
                        style: TextStyle(color: GcColors.textSecondary),
                      ),
                    );
                  }

                  return ListView.separated(
                    shrinkWrap: true,
                    itemCount: failures.length,
                    separatorBuilder: (_, __) =>
                        const SizedBox(height: GcTokens.spaceMd),
                    itemBuilder: (context, index) {
                      final entry = failures[index];
                      return _FailureCard(
                        entry: entry,
                        isRetrying: _retryingId == entry.id,
                        onRetry: () => _retry(entry),
                      );
                    },
                  );
                },
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _FailureCard extends StatelessWidget {
  const _FailureCard({
    required this.entry,
    required this.isRetrying,
    required this.onRetry,
  });

  final SyncQueueEntry entry;
  final bool isRetrying;
  final VoidCallback onRetry;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(GcTokens.spaceLg),
      decoration: BoxDecoration(
        color: GcColors.backgroundPrimary,
        border: Border.all(color: GcColors.borderPrimary),
        borderRadius: BorderRadius.circular(GcTokens.radiusXl),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            _operationLabel(entry.operationType),
            style: const TextStyle(
              color: GcColors.textPrimary,
              fontSize: 14,
              fontWeight: FontWeight.w700,
            ),
          ),
          const SizedBox(height: GcTokens.spaceXs),
          Text(
            'Shift ${entry.shiftId}',
            style: const TextStyle(
              color: GcColors.textTertiary,
              fontSize: 12,
            ),
          ),
          const SizedBox(height: GcTokens.spaceMd),
          Text(
            entry.lastError?.trim().isNotEmpty == true
                ? entry.lastError!
                : 'The server rejected this change.',
            style: const TextStyle(
              color: GcColors.errorPrimary,
              fontSize: 13,
            ),
          ),
          const SizedBox(height: GcTokens.spaceSm),
          Text(
            'Queued ${_formatDateTime(entry.createdAt)} · Attempts ${entry.attemptCount}',
            style: const TextStyle(
              color: GcColors.textTertiary,
              fontSize: 12,
            ),
          ),
          const SizedBox(height: GcTokens.spaceMd),
          Align(
            alignment: Alignment.centerRight,
            child: TextButton.icon(
              onPressed: isRetrying ? null : onRetry,
              icon: isRetrying
                  ? const SizedBox(
                      width: 14,
                      height: 14,
                      child: CircularProgressIndicator(strokeWidth: 2),
                    )
                  : const Icon(Icons.refresh, size: 18),
              label: Text(isRetrying ? 'Retrying…' : 'Retry'),
            ),
          ),
        ],
      ),
    );
  }

  String _operationLabel(String value) {
    const labels = <String, String>{
      'acknowledgePostOrder': 'Post order acknowledgment',
      'completeTask': 'Complete task',
      'reopenTask': 'Reopen task',
      'startPatrol': 'Start patrol',
      'completePatrolCheckpoint': 'Complete patrol checkpoint',
      'completePatrol': 'Complete patrol',
      'createDar': 'Create DAR entry',
      'updateDar': 'Update DAR entry',
      'createIncidentDraft': 'Create incident draft',
      'updateIncidentDraft': 'Update incident draft',
    };

    return labels[value] ?? value;
  }

  String _formatDateTime(DateTime value) {
    final local = value.toLocal();
    final month = local.month.toString().padLeft(2, '0');
    final day = local.day.toString().padLeft(2, '0');
    final hour = local.hour.toString().padLeft(2, '0');
    final minute = local.minute.toString().padLeft(2, '0');
    return '${local.year}-$month-$day $hour:$minute';
  }
}
