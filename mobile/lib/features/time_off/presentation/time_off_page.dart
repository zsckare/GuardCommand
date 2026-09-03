import 'package:flutter/material.dart';

import '../../../shared/theme/gc_colors.dart';
import '../../../shared/theme/gc_tokens.dart';
import '../../../shared/widgets/gc_card.dart';
import '../../../shared/widgets/gc_empty_state.dart';
import '../../../shared/widgets/gc_page_header.dart';
import '../models/time_off_request.dart';
import '../state/time_off_controller.dart';

class TimeOffPage extends StatefulWidget {
  const TimeOffPage({required this.controller, super.key});

  final TimeOffController controller;

  @override
  State<TimeOffPage> createState() => _TimeOffPageState();
}

class _TimeOffPageState extends State<TimeOffPage> {
  @override
  void initState() {
    super.initState();
    widget.controller.load();
  }

  Future<void> _openCreate() async {
    final created = await showModalBottomSheet<bool>(
      context: context,
      isScrollControlled: true,
      useSafeArea: true,
      builder: (_) => _CreateTimeOffSheet(controller: widget.controller),
    );
    if (created == true && mounted) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Time Off request submitted.')),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: GcColors.backgroundSecondary,
      appBar: AppBar(title: const Text('Time Off')),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: _openCreate,
        icon: const Icon(Icons.add),
        label: const Text('Request'),
      ),
      body: SafeArea(
        child: ListenableBuilder(
          listenable: widget.controller,
          builder: (context, _) {
            final controller = widget.controller;
            if (controller.isLoading && controller.requests.isEmpty) {
              return const Center(child: CircularProgressIndicator());
            }
            return RefreshIndicator(
              onRefresh: controller.load,
              child: ListView(
                padding: const EdgeInsets.fromLTRB(
                  GcTokens.spaceXl,
                  GcTokens.spaceXl,
                  GcTokens.spaceXl,
                  100,
                ),
                children: [
                  const GcPageHeader(
                    title: 'My Time Off',
                    subtitle: 'Submit requests and track manager decisions.',
                  ),
                  if (controller.errorMessage != null) ...[
                    const SizedBox(height: GcTokens.spaceLg),
                    GcCard(
                      child: Text(
                        controller.errorMessage!,
                        style: const TextStyle(color: Colors.red),
                      ),
                    ),
                  ],
                  const SizedBox(height: GcTokens.spaceXl),
                  if (controller.requests.isEmpty)
                    const GcEmptyState(
                      icon: Icons.event_busy_outlined,
                      title: 'No Time Off requests',
                      message: 'Your submitted requests will appear here.',
                    )
                  else
                    ...controller.requests.map(
                      (request) => Padding(
                        padding: const EdgeInsets.only(bottom: GcTokens.spaceLg),
                        child: _TimeOffCard(
                          request: request,
                          controller: controller,
                        ),
                      ),
                    ),
                ],
              ),
            );
          },
        ),
      ),
    );
  }
}

class _TimeOffCard extends StatelessWidget {
  const _TimeOffCard({required this.request, required this.controller});

  final TimeOffRequest request;
  final TimeOffController controller;

  @override
  Widget build(BuildContext context) {
    return GcCard(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Text(
                  request.type.label,
                  style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w700),
                ),
              ),
              _StatusChip(status: request.status),
            ],
          ),
          const SizedBox(height: GcTokens.spaceMd),
          Text('${_format(request.startAt)}  →  ${_format(request.endAt)}'),
          if (request.reason?.isNotEmpty == true) ...[
            const SizedBox(height: GcTokens.spaceMd),
            Text(request.reason!, style: const TextStyle(color: GcColors.textSecondary)),
          ],
          if (request.reviewNote?.isNotEmpty == true) ...[
            const SizedBox(height: GcTokens.spaceMd),
            Text('Manager note: ${request.reviewNote!}', style: const TextStyle(color: GcColors.textSecondary)),
          ],
          if (request.conflicts.isNotEmpty) ...[
            const SizedBox(height: GcTokens.spaceLg),
            Container(
              width: double.infinity,
              padding: const EdgeInsets.all(GcTokens.spaceMd),
              decoration: BoxDecoration(
                color: Colors.amber.shade50,
                borderRadius: BorderRadius.circular(10),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    '${request.conflicts.length} existing shift conflict${request.conflicts.length == 1 ? '' : 's'}',
                    style: const TextStyle(fontWeight: FontWeight.w700),
                  ),
                  const SizedBox(height: 4),
                  const Text(
                    'Your existing schedule is not changed automatically.',
                    style: TextStyle(fontSize: 12),
                  ),
                ],
              ),
            ),
          ],
          if (request.canCancel) ...[
            const SizedBox(height: GcTokens.spaceLg),
            Align(
              alignment: Alignment.centerRight,
              child: TextButton(
                onPressed: controller.isSubmitting
                    ? null
                    : () async {
                        final confirmed = await showDialog<bool>(
                          context: context,
                          builder: (dialogContext) => AlertDialog(
                            title: const Text('Cancel Time Off?'),
                            content: const Text('This request will be marked as cancelled.'),
                            actions: [
                              TextButton(onPressed: () => Navigator.pop(dialogContext, false), child: const Text('Keep')),
                              FilledButton(onPressed: () => Navigator.pop(dialogContext, true), child: const Text('Cancel request')),
                            ],
                          ),
                        );
                        if (confirmed == true) {
                          await controller.cancel(request);
                        }
                      },
                child: const Text('Cancel request'),
              ),
            ),
          ],
        ],
      ),
    );
  }
}

class _CreateTimeOffSheet extends StatefulWidget {
  const _CreateTimeOffSheet({required this.controller});
  final TimeOffController controller;

  @override
  State<_CreateTimeOffSheet> createState() => _CreateTimeOffSheetState();
}

class _CreateTimeOffSheetState extends State<_CreateTimeOffSheet> {
  TimeOffType _type = TimeOffType.vacation;
  DateTime? _start;
  DateTime? _end;
  final _reasonController = TextEditingController();
  String? _validationError;

  @override
  void dispose() {
    _reasonController.dispose();
    super.dispose();
  }

  Future<DateTime?> _pickDateTime(DateTime? initial) async {
    final now = DateTime.now();
    final base = initial ?? now.add(const Duration(days: 1));
    final date = await showDatePicker(
      context: context,
      initialDate: base,
      firstDate: DateTime(now.year - 1),
      lastDate: DateTime(now.year + 3),
    );
    if (date == null || !mounted) return null;
    final time = await showTimePicker(
      context: context,
      initialTime: TimeOfDay.fromDateTime(base),
    );
    if (time == null) return null;
    return DateTime(date.year, date.month, date.day, time.hour, time.minute);
  }

  Future<void> _submit() async {
    if (_start == null || _end == null) {
      setState(() => _validationError = 'Start and end are required.');
      return;
    }
    if (!_start!.isBefore(_end!)) {
      setState(() => _validationError = 'End must be after start.');
      return;
    }
    final ok = await widget.controller.create(
      type: _type,
      startAt: _start!,
      endAt: _end!,
      reason: _reasonController.text.trim().isEmpty ? null : _reasonController.text.trim(),
    );
    if (ok && mounted) Navigator.pop(context, true);
  }

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: EdgeInsets.fromLTRB(
        GcTokens.spaceXl,
        GcTokens.spaceXl,
        GcTokens.spaceXl,
        MediaQuery.viewInsetsOf(context).bottom + GcTokens.spaceXl,
      ),
      child: SingleChildScrollView(
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text('Request Time Off', style: TextStyle(fontSize: 20, fontWeight: FontWeight.w700)),
            const SizedBox(height: GcTokens.spaceXl),
            DropdownButtonFormField<TimeOffType>(
              value: _type,
              decoration: const InputDecoration(labelText: 'Type'),
              items: TimeOffType.values.map((type) => DropdownMenuItem(value: type, child: Text(type.label))).toList(),
              onChanged: (value) => setState(() => _type = value ?? _type),
            ),
            const SizedBox(height: GcTokens.spaceLg),
            _DateTimeField(label: 'Start', value: _start, onTap: () async {
              final value = await _pickDateTime(_start);
              if (value != null) setState(() => _start = value);
            }),
            const SizedBox(height: GcTokens.spaceMd),
            _DateTimeField(label: 'End', value: _end, onTap: () async {
              final value = await _pickDateTime(_end ?? _start);
              if (value != null) setState(() => _end = value);
            }),
            const SizedBox(height: GcTokens.spaceLg),
            TextField(
              controller: _reasonController,
              maxLines: 4,
              decoration: const InputDecoration(labelText: 'Reason (optional)', alignLabelWithHint: true),
            ),
            if (_validationError != null || widget.controller.errorMessage != null) ...[
              const SizedBox(height: GcTokens.spaceMd),
              Text(
                _validationError ?? widget.controller.errorMessage!,
                style: const TextStyle(color: Colors.red),
              ),
            ],
            const SizedBox(height: GcTokens.spaceXl),
            SizedBox(
              width: double.infinity,
              child: FilledButton(
                onPressed: widget.controller.isSubmitting ? null : _submit,
                child: Text(widget.controller.isSubmitting ? 'Submitting…' : 'Submit request'),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _DateTimeField extends StatelessWidget {
  const _DateTimeField({required this.label, required this.value, required this.onTap});
  final String label;
  final DateTime? value;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return ListTile(
      contentPadding: EdgeInsets.zero,
      title: Text(label),
      subtitle: Text(value == null ? 'Select date and time' : _format(value!)),
      trailing: const Icon(Icons.calendar_today_outlined),
      onTap: onTap,
    );
  }
}

class _StatusChip extends StatelessWidget {
  const _StatusChip({required this.status});
  final TimeOffStatus status;

  @override
  Widget build(BuildContext context) {
    final label = switch (status) {
      TimeOffStatus.pending => 'Pending',
      TimeOffStatus.approved => 'Approved',
      TimeOffStatus.denied => 'Denied',
      TimeOffStatus.cancelled => 'Cancelled',
    };
    return Chip(label: Text(label));
  }
}

String _format(DateTime value) {
  final local = value.toLocal();
  final month = local.month.toString().padLeft(2, '0');
  final day = local.day.toString().padLeft(2, '0');
  final hour = local.hour.toString().padLeft(2, '0');
  final minute = local.minute.toString().padLeft(2, '0');
  return '${local.year}-$month-$day $hour:$minute';
}
