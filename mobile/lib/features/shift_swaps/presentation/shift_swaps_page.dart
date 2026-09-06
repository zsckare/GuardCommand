import 'package:flutter/material.dart';

import '../../../shared/widgets/gc_card.dart';
import '../../../shared/widgets/gc_empty_state.dart';
import '../../../shared/widgets/gc_page_header.dart';
import '../../schedule/models/employee_shift.dart';
import '../../schedule/state/schedule_controller.dart';
import '../../self_service/data/mobile_self_service_repository.dart';
import '../../self_service/models/mobile_self_service_models.dart';

/// Complete employee Shift Swap workflow.
///
/// This feature is intentionally online-only. Requesting, accepting and
/// cancelling a Swap all change shared scheduling workflow state and require
/// immediate backend confirmation.
class ShiftSwapsPage extends StatefulWidget {
  const ShiftSwapsPage({
    required this.repository,
    required this.scheduleController,
    super.key,
  });

  final MobileSelfServiceRepository repository;
  final ScheduleController scheduleController;

  @override
  State<ShiftSwapsPage> createState() => _ShiftSwapsPageState();
}

class _ShiftSwapsPageState extends State<ShiftSwapsPage> {
  List<ShiftSwapItem> _items = const [];
  bool _loading = true;
  String? _error;
  String? _workingId;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() {
      _loading = true;
      _error = null;
    });

    try {
      final items = await widget.repository.getShiftSwaps();

      if (!mounted) return;

      setState(() {
        _items = items;
      });
    } catch (error) {
      if (mounted) {
        setState(() {
          _error = error.toString();
        });
      }
    } finally {
      if (mounted) {
        setState(() {
          _loading = false;
        });
      }
    }
  }

  Future<void> _create() async {
    final upcoming = widget.scheduleController.shifts
        .where((shift) => shift.startLocalDateTime.isAfter(DateTime.now()))
        .toList()
      ..sort(
        (left, right) =>
            left.startLocalDateTime.compareTo(right.startLocalDateTime),
      );

    if (upcoming.isEmpty) {
      _showMessage('You have no upcoming shifts to swap.');
      return;
    }

    final request = await showDialog<_NewSwapRequest>(
      context: context,
      builder: (context) => _NewSwapDialog(
        repository: widget.repository,
        shifts: upcoming,
      ),
    );

    if (request == null) return;

    try {
      await widget.repository.createShiftSwap(
        shiftId: request.shift.id,
        proposedEmployeeId: request.proposedEmployeeId,
        note: request.note,
      );

      await _load();

      if (mounted) {
        _showMessage('Shift Swap requested.');
      }
    } catch (error) {
      if (mounted) {
        _showMessage(error.toString());
      }
    }
  }

  Future<void> _accept(ShiftSwapItem item) async {
    final accepted = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Accept this Shift Swap?'),
        content: Text(
          'You are accepting ${item.requestedByEmployeeName}\'s shift on '
          '${_formatShiftDate(item.startLocalDateTime)} '
          '${_formatShiftTimes(item.startLocalDateTime, item.endLocalDateTime)} '
          'at ${item.locationName}. A supervisor must still approve the final change.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: const Text('Not now'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(context, true),
            child: const Text('Accept Swap'),
          ),
        ],
      ),
    );

    if (accepted != true) return;

    await _performAction(
      item.id,
      () => widget.repository.acceptShiftSwap(item.id),
      successMessage: 'Swap accepted. Waiting for supervisor approval.',
    );
  }

  Future<void> _cancel(ShiftSwapItem item) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: const Text('Cancel Shift Swap?'),
        content: const Text(
          'This removes the active Swap request. Your current Shift assignment remains unchanged.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: const Text('Keep Request'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(context, true),
            child: const Text('Cancel Swap'),
          ),
        ],
      ),
    );

    if (confirmed != true) return;

    await _performAction(
      item.id,
      () => widget.repository.cancelShiftSwap(item.id),
      successMessage: 'Shift Swap cancelled.',
    );
  }

  Future<void> _performAction(
    String id,
    Future<void> Function() action, {
    required String successMessage,
  }) async {
    setState(() {
      _workingId = id;
    });

    try {
      await action();
      await _load();

      if (mounted) {
        _showMessage(successMessage);
      }
    } catch (error) {
      if (mounted) {
        _showMessage(error.toString());
      }
    } finally {
      if (mounted) {
        setState(() {
          _workingId = null;
        });
      }
    }
  }

  void _showMessage(String message) {
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(
        content: Text(message),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final actionItems = _items
        .where((item) => item.canAccept || item.canCancel)
        .toList();

    final historyItems = _items
        .where((item) => !item.canAccept && !item.canCancel)
        .toList();

    return Scaffold(
      appBar: AppBar(
        title: const Text('Shift Swaps'),
      ),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: _workingId == null ? _create : null,
        icon: const Icon(Icons.swap_horiz),
        label: const Text('Request swap'),
      ),
      body: RefreshIndicator(
        onRefresh: _load,
        child: ListView(
          padding: const EdgeInsets.all(20),
          children: [
            const GcPageHeader(
              title: 'Shift Swaps',
              subtitle:
                  'Request a replacement, accept an eligible coworker\'s shift, and follow supervisor approval.',
            ),
            const SizedBox(height: 16),
            if (_loading)
              const Center(
                child: CircularProgressIndicator(),
              )
            else if (_error != null)
              GcEmptyState(
                icon: Icons.error_outline,
                title: 'Unable to load swaps',
                message: _error!,
              )
            else if (_items.isEmpty)
              const GcEmptyState(
                icon: Icons.error_outline,
                title: 'No Shift Swaps',
                message:
                    'There are no Swap requests available to you right now.',
              )
            else ...[
              if (actionItems.isNotEmpty) ...[
                Text(
                  'Needs your attention',
                  style: Theme.of(context).textTheme.titleMedium,
                ),
                const SizedBox(height: 10),
                ...actionItems.map(
                  (item) => _SwapCard(
                    item: item,
                    working: _workingId == item.id,
                    onAccept: item.canAccept ? () => _accept(item) : null,
                    onCancel: item.canCancel ? () => _cancel(item) : null,
                  ),
                ),
                const SizedBox(height: 12),
              ],
              if (historyItems.isNotEmpty) ...[
                Text(
                  'History',
                  style: Theme.of(context).textTheme.titleMedium,
                ),
                const SizedBox(height: 10),
                ...historyItems.map(
                  (item) => _SwapCard(
                    item: item,
                    working: false,
                  ),
                ),
              ],
            ],
            const SizedBox(height: 72),
          ],
        ),
      ),
    );
  }
}

class _NewSwapDialog extends StatefulWidget {
  const _NewSwapDialog({
    required this.repository,
    required this.shifts,
  });

  final MobileSelfServiceRepository repository;
  final List<EmployeeShift> shifts;

  @override
  State<_NewSwapDialog> createState() => _NewSwapDialogState();
}

class _NewSwapDialogState extends State<_NewSwapDialog> {
  late EmployeeShift _selectedShift;
  final TextEditingController _noteController = TextEditingController();

  List<ShiftSwapCandidateItem> _candidates = const [];
  String? _proposedEmployeeId;
  bool _loadingCandidates = false;
  String? _candidateError;

  @override
  void initState() {
    super.initState();
    _selectedShift = widget.shifts.first;
    _loadCandidates();
  }

  @override
  void dispose() {
    _noteController.dispose();
    super.dispose();
  }

  Future<void> _loadCandidates() async {
    setState(() {
      _loadingCandidates = true;
      _candidateError = null;
      _proposedEmployeeId = null;
    });

    try {
      final candidates =
          await widget.repository.getShiftSwapCandidates(_selectedShift.id);

      if (!mounted) return;

      setState(() {
        _candidates = candidates;
      });
    } catch (error) {
      if (!mounted) return;

      setState(() {
        _candidates = const [];
        _candidateError = error.toString();
      });
    } finally {
      if (mounted) {
        setState(() {
          _loadingCandidates = false;
        });
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    return AlertDialog(
      title: const Text('Request Shift Swap'),
      content: SizedBox(
        width: 520,
        child: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              DropdownButtonFormField<EmployeeShift>(
                initialValue: _selectedShift,
                isExpanded: true,
                items: widget.shifts
                    .map(
                      (shift) => DropdownMenuItem(
                        value: shift,
                        child: Text(
                          '${_formatShiftDate(shift.startLocalDateTime.toIso8601String())} '
                          '• ${shift.location.name}',
                          overflow: TextOverflow.ellipsis,
                        ),
                      ),
                    )
                    .toList(),
                onChanged: (value) {
                  if (value == null) return;

                  setState(() {
                    _selectedShift = value;
                  });

                  _loadCandidates();
                },
                decoration: const InputDecoration(
                  labelText: 'Your Shift',
                ),
              ),
              const SizedBox(height: 16),
              if (_loadingCandidates)
                const LinearProgressIndicator()
              else ...[
                DropdownButtonFormField<String>(
                  initialValue: _proposedEmployeeId ?? '',
                  isExpanded: true,
                  items: [
                    const DropdownMenuItem<String>(
                      value: '',
                      child: Text('Open to any eligible coworker'),
                    ),
                    ..._candidates.map(
                      (candidate) => DropdownMenuItem<String>(
                        value: candidate.employeeId,
                        child: Text(
                          _candidateLabel(candidate),
                          overflow: TextOverflow.ellipsis,
                        ),
                      ),
                    ),
                  ],
                  onChanged: (value) {
                    setState(() {
                      _proposedEmployeeId =
                          value == null || value.isEmpty ? null : value;
                    });
                  },
                  decoration: const InputDecoration(
                    labelText: 'Preferred replacement',
                  ),
                ),
                if (_candidateError != null) ...[
                  const SizedBox(height: 8),
                  Text(
                    _candidateError!,
                    style: TextStyle(
                      color: Theme.of(context).colorScheme.error,
                      fontSize: 12,
                    ),
                  ),
                ],
                const SizedBox(height: 8),
                Text(
                  '${_candidates.length} currently eligible coworker'
                  '${_candidates.length == 1 ? '' : 's'} found. '
                  'Leaving this open allows any eligible coworker to accept.',
                  style: Theme.of(context).textTheme.bodySmall,
                ),
              ],
              const SizedBox(height: 16),
              TextField(
                controller: _noteController,
                maxLines: 3,
                maxLength: 500,
                decoration: const InputDecoration(
                  labelText: 'Reason / note (optional)',
                  border: OutlineInputBorder(),
                ),
              ),
            ],
          ),
        ),
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.pop(context),
          child: const Text('Cancel'),
        ),
        FilledButton(
          onPressed: _loadingCandidates
              ? null
              : () => Navigator.pop(
                    context,
                    _NewSwapRequest(
                      shift: _selectedShift,
                      proposedEmployeeId: _proposedEmployeeId,
                      note: _noteController.text.trim(),
                    ),
                  ),
          child: const Text('Request Swap'),
        ),
      ],
    );
  }

  String _candidateLabel(ShiftSwapCandidateItem candidate) {
    final hours = candidate.eligibility.projectedWeeklyHours;

    if (hours == null) {
      return candidate.employeeName;
    }

    final overtimeWarning = candidate.eligibility.reasons.any(
      (reason) => reason.code == 'PROJECTED_OVERTIME',
    );

    return overtimeWarning
        ? '${candidate.employeeName} • ${hours}h projected ⚠'
        : '${candidate.employeeName} • ${hours}h projected';
  }
}

class _NewSwapRequest {
  const _NewSwapRequest({
    required this.shift,
    required this.proposedEmployeeId,
    required this.note,
  });

  final EmployeeShift shift;
  final String? proposedEmployeeId;
  final String note;
}

class _SwapCard extends StatelessWidget {
  const _SwapCard({
    required this.item,
    required this.working,
    this.onAccept,
    this.onCancel,
  });

  final ShiftSwapItem item;
  final bool working;
  final VoidCallback? onAccept;
  final VoidCallback? onCancel;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 12),
      child: GcCard(
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        _statusLabel(item.status),
                        style: Theme.of(context).textTheme.titleSmall,
                      ),
                      const SizedBox(height: 4),
                      Text(
                        '${_formatShiftDate(item.startLocalDateTime)} • '
                        '${_formatShiftTimes(item.startLocalDateTime, item.endLocalDateTime)}',
                      ),
                      Text(
                        [
                          item.clientName,
                          item.locationName,
                          item.siteName,
                        ].whereType<String>().where((value) => value.isNotEmpty).join(' • '),
                        style: Theme.of(context).textTheme.bodySmall,
                      ),
                    ],
                  ),
                ),
                Icon(
                  _statusIcon(item.status),
                  size: 20,
                  color: _statusColor(context, item.status),
                ),
              ],
            ),
            const SizedBox(height: 12),
            Text('Requested by ${item.requestedByEmployeeName}'),
            if (item.acceptedByEmployeeName != null)
              Text('Accepted by ${item.acceptedByEmployeeName}'),
            if (item.acceptedByEmployeeName == null &&
                item.proposedEmployeeName != null)
              Text('Proposed to ${item.proposedEmployeeName}'),
            if (item.acceptedByEmployeeName == null &&
                item.proposedEmployeeName == null)
              const Text('Open to eligible coworkers'),
            if (item.employeeNote?.trim().isNotEmpty == true) ...[
              const SizedBox(height: 8),
              Text(
                item.employeeNote!,
                style: Theme.of(context).textTheme.bodySmall,
              ),
            ],
            if (item.supervisorNote?.trim().isNotEmpty == true) ...[
              const Divider(height: 24),
              Text(
                'Supervisor: ${item.supervisorNote}',
                style: Theme.of(context).textTheme.bodySmall,
              ),
            ],
            if (item.decidedByEmployeeName != null) ...[
              const SizedBox(height: 4),
              Text(
                'Decision by ${item.decidedByEmployeeName}',
                style: Theme.of(context).textTheme.bodySmall,
              ),
            ],
            if (onAccept != null || onCancel != null) ...[
              const SizedBox(height: 12),
              Row(
                mainAxisAlignment: MainAxisAlignment.end,
                children: [
                  if (onCancel != null)
                    TextButton(
                      onPressed: working ? null : onCancel,
                      child: const Text('Cancel'),
                    ),
                  if (onCancel != null && onAccept != null)
                    const SizedBox(width: 8),
                  if (onAccept != null)
                    FilledButton(
                      onPressed: working ? null : onAccept,
                      child: working
                          ? const SizedBox.square(
                              dimension: 16,
                              child: CircularProgressIndicator(
                                strokeWidth: 2,
                              ),
                            )
                          : const Text('Accept'),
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

String _statusLabel(String status) {
  switch (status) {
    case 'REQUESTED':
      return 'Waiting for acceptance';
    case 'ACCEPTED':
      return 'Waiting for supervisor';
    case 'APPROVED':
      return 'Swap approved';
    case 'REJECTED':
      return 'Swap rejected';
    case 'CANCELLED':
      return 'Swap cancelled';
    case 'EXPIRED':
      return 'Swap expired';
    default:
      return status;
  }
}

IconData _statusIcon(String status) {
  switch (status) {
    case 'APPROVED':
      return Icons.check_circle_outline;
    case 'REJECTED':
      return Icons.cancel_outlined;
    case 'CANCELLED':
    case 'EXPIRED':
      return Icons.remove_circle_outline;
    case 'ACCEPTED':
      return Icons.hourglass_top;
    default:
      return Icons.swap_horiz;
  }
}

Color _statusColor(BuildContext context, String status) {
  switch (status) {
    case 'APPROVED':
      return Colors.green;
    case 'REJECTED':
      return Theme.of(context).colorScheme.error;
    case 'ACCEPTED':
      return Colors.orange;
    default:
      return Theme.of(context).colorScheme.primary;
  }
}

String _formatShiftDate(String value) {
  final date = DateTime.tryParse(value);

  if (date == null) return value;

  return '${date.month}/${date.day}/${date.year}';
}

String _formatShiftTimes(String startValue, String endValue) {
  final start = DateTime.tryParse(startValue);
  final end = DateTime.tryParse(endValue);

  if (start == null || end == null) {
    return '$startValue - $endValue';
  }

  return '${_time(start)} - ${_time(end)}';
}

String _time(DateTime value) {
  final hour = value.hour == 0
      ? 12
      : value.hour > 12
          ? value.hour - 12
          : value.hour;

  final suffix = value.hour >= 12 ? 'PM' : 'AM';

  return '$hour:${value.minute.toString().padLeft(2, '0')} $suffix';
}
