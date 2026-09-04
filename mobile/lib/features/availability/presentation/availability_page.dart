import 'package:flutter/material.dart';

import '../../../shared/widgets/gc_card.dart';
import '../../../shared/widgets/gc_page_header.dart';
import '../../self_service/data/mobile_self_service_repository.dart';
import '../../self_service/models/mobile_self_service_models.dart';

/// Simple recurring weekly availability editor.
///
/// Empty recurring rules preserve the existing backend behavior: the employee
/// is considered available by default unless a date-specific exception exists.
class AvailabilityPage extends StatefulWidget {
  const AvailabilityPage({required this.repository, super.key});

  final MobileSelfServiceRepository repository;

  @override
  State<AvailabilityPage> createState() => _AvailabilityPageState();
}

class _AvailabilityPageState extends State<AvailabilityPage> {
  static const _days = <String>[
    'MONDAY',
    'TUESDAY',
    'WEDNESDAY',
    'THURSDAY',
    'FRIDAY',
    'SATURDAY',
    'SUNDAY',
  ];

  final Map<String, AvailabilityRuleItem> _rules = {};
  bool _loading = true;
  bool _saving = false;
  String? _error;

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
      final rules = await widget.repository.getAvailability();
      if (!mounted) return;
      setState(() {
        _rules
          ..clear()
          ..addEntries(rules.map((rule) => MapEntry(rule.dayOfWeek, rule)));
      });
    } catch (error) {
      if (mounted) setState(() => _error = error.toString());
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  Future<void> _save() async {
    setState(() => _saving = true);
    try {
      final saved = await widget.repository.replaceAvailability(
        _days.where(_rules.containsKey).map((day) => _rules[day]!).toList(),
      );
      if (!mounted) return;
      setState(() {
        _rules
          ..clear()
          ..addEntries(saved.map((rule) => MapEntry(rule.dayOfWeek, rule)));
      });
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Availability saved.')),
      );
    } catch (error) {
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text(error.toString())),
      );
    } finally {
      if (mounted) setState(() => _saving = false);
    }
  }

  void _setEnabled(String day, bool enabled) {
    setState(() {
      if (enabled) {
        _rules[day] = AvailabilityRuleItem(
          dayOfWeek: day,
          startTime: '09:00',
          endTime: '17:00',
        );
      } else {
        _rules.remove(day);
      }
    });
  }

  Future<void> _pickTime(String day, bool start) async {
    final rule = _rules[day];
    if (rule == null) return;
    final current = _parseTime(start ? rule.startTime : rule.endTime);
    final picked = await showTimePicker(context: context, initialTime: current);
    if (picked == null) return;
    final value = _formatTime(picked);
    setState(() {
      _rules[day] = AvailabilityRuleItem(
        dayOfWeek: day,
        startTime: start ? value : rule.startTime,
        endTime: start ? rule.endTime : value,
      );
    });
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Availability')),
      body: ListView(
        padding: const EdgeInsets.all(20),
        children: [
          const GcPageHeader(
            title: 'Weekly Availability',
            subtitle: 'Set the recurring windows when you can be scheduled.',
          ),
          const SizedBox(height: 16),
          if (_loading)
            const Center(child: CircularProgressIndicator())
          else if (_error != null)
            Text(_error!, style: TextStyle(color: Theme.of(context).colorScheme.error))
          else ...[
            GcCard(
              child: Column(
                children: _days.map((day) {
                  final rule = _rules[day];
                  return Column(
                    children: [
                      SwitchListTile(
                        contentPadding: EdgeInsets.zero,
                        title: Text(_label(day)),
                        value: rule != null,
                        onChanged: (enabled) => _setEnabled(day, enabled),
                      ),
                      if (rule != null)
                        Padding(
                          padding: const EdgeInsets.only(bottom: 12),
                          child: Row(
                            children: [
                              Expanded(
                                child: OutlinedButton(
                                  onPressed: () => _pickTime(day, true),
                                  child: Text('From ${rule.startTime}'),
                                ),
                              ),
                              const SizedBox(width: 8),
                              Expanded(
                                child: OutlinedButton(
                                  onPressed: () => _pickTime(day, false),
                                  child: Text('To ${rule.endTime}'),
                                ),
                              ),
                            ],
                          ),
                        ),
                    ],
                  );
                }).toList(),
              ),
            ),
            const SizedBox(height: 16),
            FilledButton.icon(
              onPressed: _saving ? null : _save,
              icon: _saving
                  ? const SizedBox.square(
                      dimension: 18,
                      child: CircularProgressIndicator(strokeWidth: 2),
                    )
                  : const Icon(Icons.save_outlined),
              label: const Text('Save availability'),
            ),
          ],
        ],
      ),
    );
  }

  String _label(String value) =>
      value.substring(0, 1) + value.substring(1).toLowerCase();

  TimeOfDay _parseTime(String value) {
    final parts = value.split(':');
    return TimeOfDay(
      hour: int.tryParse(parts.first) ?? 9,
      minute: parts.length > 1 ? int.tryParse(parts[1]) ?? 0 : 0,
    );
  }

  String _formatTime(TimeOfDay value) =>
      '${value.hour.toString().padLeft(2, '0')}:${value.minute.toString().padLeft(2, '0')}';
}
