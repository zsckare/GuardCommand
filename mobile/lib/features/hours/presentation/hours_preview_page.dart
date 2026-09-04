import 'package:flutter/material.dart';

import '../../../shared/widgets/gc_card.dart';
import '../../../shared/widgets/gc_page_header.dart';
import '../../self_service/data/mobile_self_service_repository.dart';
import '../../self_service/models/mobile_self_service_models.dart';

/// Employee-facing preview of persisted payroll-classified hours.
///
/// The status returned by the backend is shown prominently so provisional
/// hours are never presented as finalized Payroll.
class HoursPreviewPage extends StatefulWidget {
  const HoursPreviewPage({required this.repository, super.key});

  final MobileSelfServiceRepository repository;

  @override
  State<HoursPreviewPage> createState() => _HoursPreviewPageState();
}

class _HoursPreviewPageState extends State<HoursPreviewPage> {
  HoursPreview? _preview;
  bool _loading = true;
  String? _error;
  late DateTime _from;
  late DateTime _to;

  @override
  void initState() {
    super.initState();
    final now = DateTime.now();
    _from = DateTime(now.year, now.month, now.day).subtract(Duration(days: now.weekday - 1));
    _to = _from.add(const Duration(days: 6));
    _load();
  }

  Future<void> _load() async {
    setState(() { _loading = true; _error = null; });
    try {
      final preview = await widget.repository.getHoursPreview(from: _from, to: _to);
      if (mounted) setState(() => _preview = preview);
    } catch (error) {
      if (mounted) setState(() => _error = error.toString());
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Hours Preview')),
      body: ListView(
        padding: const EdgeInsets.all(20),
        children: [
          const GcPageHeader(
            title: 'Hours Preview',
            subtitle: 'Payroll-classified hours for the selected period.',
          ),
          const SizedBox(height: 16),
          Row(children: [
            Expanded(child: OutlinedButton(onPressed: () => _pick(true), child: Text(_date(_from)))),
            const SizedBox(width: 8),
            Expanded(child: OutlinedButton(onPressed: () => _pick(false), child: Text(_date(_to)))),
          ]),
          const SizedBox(height: 16),
          if (_loading) const Center(child: CircularProgressIndicator())
          else if (_error != null) Text(_error!, style: TextStyle(color: Theme.of(context).colorScheme.error))
          else if (_preview != null) ...[
            GcCard(child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Text(
                _preview!.status == 'APPROVED_PROCESSED'
                    ? 'APPROVED / PROCESSED'
                    : 'ESTIMATED / IN PROGRESS',
                style: Theme.of(context).textTheme.titleSmall,
              ),
              const SizedBox(height: 12),
              _row('Regular', _preview!.regularHours),
              _row('Overtime', _preview!.overtimeHours),
              _row('Double Time', _preview!.doubleTimeHours),
              _row('Holiday', _preview!.holidayHours),
            ])),
          ],
        ],
      ),
    );
  }

  Widget _row(String label, String hours) => Padding(
        padding: const EdgeInsets.symmetric(vertical: 6),
        child: Row(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [
          Text(label),
          Text('$hours h', style: const TextStyle(fontWeight: FontWeight.w600)),
        ]),
      );

  Future<void> _pick(bool isFrom) async {
    final current = isFrom ? _from : _to;
    final picked = await showDatePicker(
      context: context,
      firstDate: DateTime(2020),
      lastDate: DateTime(2100),
      initialDate: current,
    );
    if (picked == null) return;
    setState(() {
      if (isFrom) _from = picked; else _to = picked;
    });
    await _load();
  }

  String _date(DateTime value) => '${value.year}-${value.month.toString().padLeft(2, '0')}-${value.day.toString().padLeft(2, '0')}';
}
