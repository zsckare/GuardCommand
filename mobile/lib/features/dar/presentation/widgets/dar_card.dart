import 'package:flutter/material.dart';

import '../../../../shared/theme/gc_colors.dart';
import '../../../../shared/theme/gc_tokens.dart';
import '../../../../shared/widgets/gc_badge.dart';
import '../../../../shared/widgets/gc_button.dart';
import '../../../../shared/widgets/gc_card.dart';
import '../../../schedule/models/employee_shift.dart';
import '../../../schedule/state/schedule_controller.dart';
import '../../models/dar_entry.dart';
import '../dar_entry_page.dart';

/// Compact Daily Activity Report timeline shown directly inside My Shift.
class DarCard extends StatefulWidget {
  const DarCard({required this.shift, required this.controller, super.key});

  final EmployeeShift shift;
  final ScheduleController controller;

  @override
  State<DarCard> createState() => _DarCardState();
}

class _DarCardState extends State<DarCard> {
  @override
  void initState() {
    super.initState();

    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted) {
        widget.controller.loadDar(widget.shift);
      }
    });
  }

  @override
  Widget build(BuildContext context) {
    final entries = widget.controller.darEntriesFor(widget.shift.id);

    final isLoading = widget.controller.isDarLoading(widget.shift.id);

    final error = widget.controller.darError(widget.shift.id);

    return GcCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              const Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      'Activity',
                      style: TextStyle(
                        color: GcColors.textPrimary,
                        fontSize: 16,
                        fontWeight: FontWeight.w600,
                      ),
                    ),
                    SizedBox(height: GcTokens.spaceXs),
                    Text(
                      'Daily Activity Report',
                      style: TextStyle(
                        color: GcColors.textTertiary,
                        fontSize: 12,
                      ),
                    ),
                  ],
                ),
              ),
              SizedBox(
                width: 152,
                child: GcButton(
                  label: 'Add Activity',
                  icon: Icons.add,
                  onPressed: _openCreate,
                ),
              ),
            ],
          ),
          const SizedBox(height: GcTokens.spaceLg),
          if (isLoading && entries.isEmpty)
            const Center(child: CircularProgressIndicator())
          else if (error != null && entries.isEmpty)
            _DarError(
              message: error,
              onRetry: () =>
                  widget.controller.loadDar(widget.shift, force: true),
            )
          else if (entries.isEmpty)
            const _DarEmpty()
          else
            for (var index = 0; index < entries.length; index++) ...[
              _DarTimelineItem(
                entry: entries[index],
                shift: widget.shift,
                controller: widget.controller,
                onEdit: () => _openEdit(entries[index]),
              ),
              if (index < entries.length - 1)
                const Padding(
                  padding: EdgeInsets.symmetric(vertical: GcTokens.spaceMd),
                  child: Divider(height: 1),
                ),
            ],
          if (error != null && entries.isNotEmpty) ...[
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
  }

  Future<void> _openCreate() async {
    await Navigator.of(context).push<bool>(
      MaterialPageRoute(
        builder: (_) =>
            DarEntryPage(shift: widget.shift, controller: widget.controller),
      ),
    );
  }

  Future<void> _openEdit(DarEntry entry) async {
    await Navigator.of(context).push<bool>(
      MaterialPageRoute(
        builder: (_) => DarEntryPage(
          shift: widget.shift,
          controller: widget.controller,
          entry: entry,
        ),
      ),
    );
  }
}

class _DarTimelineItem extends StatelessWidget {
  const _DarTimelineItem({
    required this.entry,
    required this.shift,
    required this.controller,
    required this.onEdit,
  });

  final DarEntry entry;
  final EmployeeShift shift;
  final ScheduleController controller;
  final VoidCallback onEdit;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      onTap: onEdit,
      borderRadius: BorderRadius.circular(GcTokens.radiusLg),
      child: Padding(
        padding: const EdgeInsets.symmetric(vertical: GcTokens.spaceXs),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Text(
                  _formatTime(context, entry.occurredAt),
                  style: const TextStyle(
                    color: GcColors.textPrimary,
                    fontSize: 14,
                    fontWeight: FontWeight.w600,
                  ),
                ),
                const SizedBox(width: GcTokens.spaceSm),
                GcBadge(
                  label: entry.activityType.label,
                  tone: GcBadgeTone.neutral,
                ),
                if (entry.priority == DarPriority.important) ...[
                  const SizedBox(width: GcTokens.spaceXs),
                  const GcBadge(label: 'Important', tone: GcBadgeTone.warning),
                ],
                const Spacer(),
                const Icon(
                  Icons.chevron_right,
                  size: 20,
                  color: GcColors.textPlaceholder,
                ),
              ],
            ),
            const SizedBox(height: GcTokens.spaceSm),
            Text(
              entry.notes,
              maxLines: 3,
              overflow: TextOverflow.ellipsis,
              style: const TextStyle(
                color: GcColors.textSecondary,
                fontSize: 13,
                height: 1.4,
              ),
            ),
            if (entry.attachments.isNotEmpty) ...[
              const SizedBox(height: GcTokens.spaceSm),
              Wrap(
                spacing: GcTokens.spaceMd,
                children: [
                  if (entry.photoCount > 0)
                    _AttachmentCount(
                      icon: Icons.photo_outlined,
                      label:
                          '${entry.photoCount} ${entry.photoCount == 1 ? 'photo' : 'photos'}',
                    ),
                  if (entry.fileCount > 0)
                    _AttachmentCount(
                      icon: Icons.attach_file,
                      label:
                          '${entry.fileCount} ${entry.fileCount == 1 ? 'file' : 'files'}',
                    ),
                ],
              ),
            ],
          ],
        ),
      ),
    );
  }
}

class _AttachmentCount extends StatelessWidget {
  const _AttachmentCount({required this.icon, required this.label});

  final IconData icon;
  final String label;

  @override
  Widget build(BuildContext context) {
    return Row(
      mainAxisSize: MainAxisSize.min,
      children: [
        Icon(icon, size: 15, color: GcColors.textTertiary),
        const SizedBox(width: GcTokens.spaceXs),
        Text(
          label,
          style: const TextStyle(color: GcColors.textTertiary, fontSize: 12),
        ),
      ],
    );
  }
}

class _DarEmpty extends StatelessWidget {
  const _DarEmpty();

  @override
  Widget build(BuildContext context) {
    return const Padding(
      padding: EdgeInsets.symmetric(vertical: GcTokens.spaceMd),
      child: Row(
        children: [
          Icon(Icons.history_edu_outlined, color: GcColors.textTertiary),
          SizedBox(width: GcTokens.spaceMd),
          Expanded(
            child: Text(
              'No activity has been recorded for this shift yet.',
              style: TextStyle(color: GcColors.textTertiary, fontSize: 13),
            ),
          ),
        ],
      ),
    );
  }
}

class _DarError extends StatelessWidget {
  const _DarError({required this.message, required this.onRetry});

  final String message;
  final VoidCallback onRetry;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          message,
          style: const TextStyle(color: GcColors.errorPrimary, fontSize: 13),
        ),
        TextButton(onPressed: onRetry, child: const Text('Try again')),
      ],
    );
  }
}

String _formatTime(BuildContext context, DateTime value) {
  return MaterialLocalizations.of(
    context,
  ).formatTimeOfDay(TimeOfDay.fromDateTime(value.toLocal()));
}
