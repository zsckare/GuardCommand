import 'package:flutter/material.dart';

import '../../../shared/widgets/gc_card.dart';
import '../../../shared/widgets/gc_empty_state.dart';
import '../../../shared/widgets/gc_page_header.dart';
import '../../schedule/models/employee_shift.dart';
import '../../schedule/state/schedule_controller.dart';
import '../../self_service/data/mobile_self_service_repository.dart';
import '../../self_service/models/mobile_self_service_models.dart';

/// Employee workflow for requesting, accepting and cancelling shift swaps.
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
      if (mounted) setState(() => _items = items);
    } catch (error) {
      if (mounted) setState(() => _error = error.toString());
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _create() async {
    final upcoming = widget.scheduleController.shifts
        .where((shift) => shift.startLocalDateTime.isAfter(DateTime.now()))
        .toList();
    if (upcoming.isEmpty) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('You have no upcoming shifts to swap.')),
      );
      return;
    }

    EmployeeShift selected = upcoming.first;
    final noteController = TextEditingController();
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (context) => StatefulBuilder(
        builder: (context, setDialogState) => AlertDialog(
          title: const Text('Request shift swap'),
          content: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              DropdownButtonFormField<EmployeeShift>(
                value: selected,
                isExpanded: true,
                items: upcoming
                    .map((shift) => DropdownMenuItem(
                          value: shift,
                          child: Text(
                            '${_dateTime(shift.startLocalDateTime)} • ${shift.location.name}',
                            overflow: TextOverflow.ellipsis,
                          ),
                        ))
                    .toList(),
                onChanged: (value) {
                  if (value != null) setDialogState(() => selected = value);
                },
                decoration: const InputDecoration(labelText: 'Shift'),
              ),
              const SizedBox(height: 12),
              TextField(
                controller: noteController,
                maxLines: 3,
                decoration: const InputDecoration(
                  labelText: 'Note (optional)',
                  border: OutlineInputBorder(),
                ),
              ),
            ],
          ),
          actions: [
            TextButton(onPressed: () => Navigator.pop(context, false), child: const Text('Cancel')),
            FilledButton(onPressed: () => Navigator.pop(context, true), child: const Text('Request')),
          ],
        ),
      ),
    );
    if (confirmed != true) return;

    try {
      await widget.repository.createShiftSwap(
        shiftId: selected.id,
        note: noteController.text,
      );
      await _load();
    } catch (error) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(error.toString())));
    } finally {
      noteController.dispose();
    }
  }

  Future<void> _action(ShiftSwapItem item, bool accept) async {
    setState(() => _workingId = item.id);
    try {
      if (accept) {
        await widget.repository.acceptShiftSwap(item.id);
      } else {
        await widget.repository.cancelShiftSwap(item.id);
      }
      await _load();
    } catch (error) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(error.toString())));
      }
    } finally {
      if (mounted) setState(() => _workingId = null);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Shift Swaps')),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: _create,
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
              subtitle: 'Swap requests remain pending until the required approvals are complete.',
            ),
            const SizedBox(height: 16),
            if (_loading)
              const Center(child: CircularProgressIndicator())
            else if (_error != null)
              GcEmptyState(  icon: Icons.error_outline,title: 'Unable to load swaps', message: _error!)
            else if (_items.isEmpty)
              const GcEmptyState(  icon: Icons.error_outline,title: 'No shift swaps', message: 'You have no active or previous swap requests.')
            else
              ..._items.map((item) => Padding(
                    padding: const EdgeInsets.only(bottom: 12),
                    child: GcCard(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text('Status: ${item.status}', style: Theme.of(context).textTheme.titleSmall),
                          const SizedBox(height: 6),
                          Text('Requested by ${item.requestedByEmployeeName}'),
                          if (item.employeeNote != null) Text(item.employeeNote!),
                          if (item.supervisorNote != null) Text('Supervisor: ${item.supervisorNote}'),
                          if (item.canCancel || item.canAccept) ...[
                            const SizedBox(height: 10),
                            Row(
                              mainAxisAlignment: MainAxisAlignment.end,
                              children: [
                                if (item.canCancel)
                                  TextButton(
                                    onPressed: _workingId == null ? () => _action(item, false) : null,
                                    child: const Text('Cancel'),
                                  ),
                                if (item.canCancel && item.canAccept) const SizedBox(width: 8),
                                if (item.canAccept)
                                  OutlinedButton(
                                    onPressed: _workingId == null ? () => _action(item, true) : null,
                                    child: const Text('Accept'),
                                  ),
                              ],
                            ),
                          ],
                        ],
                      ),
                    ),
                  )),
            const SizedBox(height: 72),
          ],
        ),
      ),
    );
  }

  String _dateTime(DateTime value) =>
      '${value.month}/${value.day} ${value.hour.toString().padLeft(2, '0')}:${value.minute.toString().padLeft(2, '0')}';
}
