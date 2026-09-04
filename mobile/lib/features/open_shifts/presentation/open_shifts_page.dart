import 'package:flutter/material.dart';

import '../../../shared/widgets/gc_card.dart';
import '../../../shared/widgets/gc_empty_state.dart';
import '../../../shared/widgets/gc_page_header.dart';
import '../../self_service/data/mobile_self_service_repository.dart';
import '../../self_service/models/mobile_self_service_models.dart';

/// Marketplace of currently unassigned shifts for the authenticated employee.
class OpenShiftsPage extends StatefulWidget {
  const OpenShiftsPage({required this.repository, super.key});

  final MobileSelfServiceRepository repository;

  @override
  State<OpenShiftsPage> createState() => _OpenShiftsPageState();
}

class _OpenShiftsPageState extends State<OpenShiftsPage> {
  List<OpenShiftItem> _items = const [];
  bool _loading = true;
  String? _error;
  String? _workingShiftId;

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
      final items = await widget.repository.getOpenShifts();
      if (!mounted) return;
      setState(() => _items = items);
    } catch (error) {
      if (!mounted) return;
      setState(() => _error = error.toString());
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _request(OpenShiftItem item) async {
    setState(() => _workingShiftId = item.id);
    try {
      await widget.repository.requestOpenShift(item.id);
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Shift request submitted.')),
      );
      await _load();
    } catch (error) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(error.toString())),
      );
    } finally {
      if (mounted) setState(() => _workingShiftId = null);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Open Shifts')),
      body: RefreshIndicator(
        onRefresh: _load,
        child: ListView(
          padding: const EdgeInsets.all(20),
          children: [
            const GcPageHeader(
              title: 'Open Shifts',
              subtitle: 'Available shifts are checked against your eligibility.',
            ),
            const SizedBox(height: 16),
            if (_loading)
              const Center(child: Padding(
                padding: EdgeInsets.all(32),
                child: CircularProgressIndicator(),
              ))
            else if (_error != null)
              GcEmptyState(  icon: Icons.error_outline,title: 'Unable to load open shifts', message: _error!)
            else if (_items.isEmpty)
              const GcEmptyState(
                icon: Icons.error_outline,
                title: 'No open shifts',
                message: 'There are no eligible marketplace shifts right now.',
              )
            else
              ..._items.map((item) => Padding(
                    padding: const EdgeInsets.only(bottom: 12),
                    child: GcCard(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(item.locationName,
                              style: Theme.of(context).textTheme.titleMedium),
                          const SizedBox(height: 4),
                          Text('${item.clientName}${item.siteName == null ? '' : ' • ${item.siteName}'}'),
                          const SizedBox(height: 8),
                          Text('${_pretty(item.startLocalDateTime)} → ${_pretty(item.endLocalDateTime)}'),
                          Text('${item.durationHours} hours'),
                          const SizedBox(height: 10),
                          if (item.eligibility.reasons.isNotEmpty)
                            ...item.eligibility.reasons.map((reason) => Padding(
                                  padding: const EdgeInsets.only(bottom: 4),
                                  child: Text(
                                    '• ${reason.message}',
                                    style: TextStyle(
                                      color: reason.blocking
                                          ? Theme.of(context).colorScheme.error
                                          : Theme.of(context).colorScheme.onSurfaceVariant,
                                    ),
                                  ),
                                )),
                          if (item.requestStatus != null)
                            Text('Request: ${item.requestStatus}')
                          else
                            Align(
                              alignment: Alignment.centerRight,
                              child: FilledButton(
                                onPressed: item.eligibility.eligible && _workingShiftId == null
                                    ? () => _request(item)
                                    : null,
                                child: _workingShiftId == item.id
                                    ? const SizedBox.square(
                                        dimension: 18,
                                        child: CircularProgressIndicator(strokeWidth: 2),
                                      )
                                    : const Text('Request shift'),
                              ),
                            ),
                        ],
                      ),
                    ),
                  )),
          ],
        ),
      ),
    );
  }

  String _pretty(String value) => value.replaceFirst('T', ' ');
}
