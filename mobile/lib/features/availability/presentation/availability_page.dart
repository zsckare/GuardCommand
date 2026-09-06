import 'package:flutter/material.dart';

import '../../../shared/widgets/gc_card.dart';
import '../../../shared/widgets/gc_page_header.dart';
import '../../self_service/data/mobile_self_service_repository.dart';
import '../../self_service/models/mobile_self_service_models.dart';

/// Employee Availability editor.
///
/// Recurring rules are the normal weekly pattern. Date exceptions always win
/// over the recurring schedule for their date, matching the backend
/// EmployeeAvailabilityService used by Schedule Eligibility.
class AvailabilityPage extends StatefulWidget {
  const AvailabilityPage({
    required this.repository,
    super.key,
  });

  final MobileSelfServiceRepository repository;

  @override
  State<AvailabilityPage> createState() =>
      _AvailabilityPageState();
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
  List<AvailabilityExceptionItem> _exceptions = const [];

  bool _loading = true;
  bool _savingRecurring = false;
  String? _workingExceptionDate;
  String? _error;

  @override
  void initState() {
    super.initState();
    _load();
  }

  /// Loads both recurring availability and the next 90 days of overrides.
  ///
  /// A bounded exception range keeps the mobile payload predictable while
  /// covering the scheduling horizon normally used by guards.
  Future<void> _load() async {
    setState(() {
      _loading = true;
      _error = null;
    });

    final now = DateTime.now();
    final from = DateTime(now.year, now.month, now.day);
    final to = from.add(const Duration(days: 90));

    try {
      final results = await Future.wait<dynamic>([
        widget.repository.getAvailability(),
        widget.repository.getAvailabilityExceptions(
          from: from,
          to: to,
        ),
      ]);

      if (!mounted) return;

      final rules = results[0] as List<AvailabilityRuleItem>;
      final exceptions =
          results[1] as List<AvailabilityExceptionItem>;

      setState(() {
        _rules
          ..clear()
          ..addEntries(
            rules.map(
              (rule) => MapEntry(rule.dayOfWeek, rule),
            ),
          );

        _exceptions = [...exceptions]
          ..sort((left, right) => left.date.compareTo(right.date));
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

  Future<void> _saveRecurring() async {
    setState(() {
      _savingRecurring = true;
    });

    try {
      final saved = await widget.repository.replaceAvailability(
        _days
            .where(_rules.containsKey)
            .map((day) => _rules[day]!)
            .toList(),
      );

      if (!mounted) return;

      setState(() {
        _rules
          ..clear()
          ..addEntries(
            saved.map(
              (rule) => MapEntry(rule.dayOfWeek, rule),
            ),
          );
      });

      _showMessage('Recurring availability saved.');
    } catch (error) {
      if (mounted) {
        _showMessage(error.toString());
      }
    } finally {
      if (mounted) {
        setState(() {
          _savingRecurring = false;
        });
      }
    }
  }

  void _setEnabled(
    String day,
    bool enabled,
  ) {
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

  Future<void> _pickRecurringTime(
    String day,
    bool start,
  ) async {
    final rule = _rules[day];

    if (rule == null) return;

    final picked = await showTimePicker(
      context: context,
      initialTime: _parseTime(
        start ? rule.startTime : rule.endTime,
      ),
    );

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

  Future<void> _addException() async {
    final draft = await showDialog<_AvailabilityExceptionDraft>(
      context: context,
      builder: (_) => const _AvailabilityExceptionDialog(),
    );

    if (draft == null) return;

    await _saveException(draft);
  }

  Future<void> _editException(
    AvailabilityExceptionItem item,
  ) async {
    final draft = await showDialog<_AvailabilityExceptionDraft>(
      context: context,
      builder: (_) => _AvailabilityExceptionDialog(
        existing: item,
      ),
    );

    if (draft == null) return;

    await _saveException(draft);
  }

  Future<void> _saveException(
    _AvailabilityExceptionDraft draft,
  ) async {
    final dateKey = _date(draft.date);

    setState(() {
      _workingExceptionDate = dateKey;
    });

    try {
      await widget.repository.replaceAvailabilityException(
        date: draft.date,
        available: draft.available,
        windows: draft.windows,
      );

      await _reloadExceptions();

      if (mounted) {
        _showMessage('Availability exception saved.');
      }
    } catch (error) {
      if (mounted) {
        _showMessage(error.toString());
      }
    } finally {
      if (mounted) {
        setState(() {
          _workingExceptionDate = null;
        });
      }
    }
  }

  Future<void> _deleteException(
    AvailabilityExceptionItem item,
  ) async {
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (_) => AlertDialog(
        title: const Text('Remove date exception?'),
        content: Text(
          'GuardCommand will return ${_displayDate(item.date)} to your normal recurring availability.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(context, false),
            child: const Text('Keep Exception'),
          ),
          FilledButton(
            onPressed: () => Navigator.pop(context, true),
            child: const Text('Remove'),
          ),
        ],
      ),
    );

    if (confirmed != true) return;

    setState(() {
      _workingExceptionDate = item.date;
    });

    try {
      final parsed = DateTime.parse(item.date);

      await widget.repository.deleteAvailabilityException(parsed);
      await _reloadExceptions();

      if (mounted) {
        _showMessage('Availability exception removed.');
      }
    } catch (error) {
      if (mounted) {
        _showMessage(error.toString());
      }
    } finally {
      if (mounted) {
        setState(() {
          _workingExceptionDate = null;
        });
      }
    }
  }

  Future<void> _reloadExceptions() async {
    final now = DateTime.now();
    final from = DateTime(now.year, now.month, now.day);
    final to = from.add(const Duration(days: 90));

    final exceptions =
        await widget.repository.getAvailabilityExceptions(
      from: from,
      to: to,
    );

    if (!mounted) return;

    setState(() {
      _exceptions = [...exceptions]
        ..sort((left, right) => left.date.compareTo(right.date));
    });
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
    return Scaffold(
      appBar: AppBar(
        title: const Text('Availability'),
      ),
      body: RefreshIndicator(
        onRefresh: _load,
        child: ListView(
          physics: const AlwaysScrollableScrollPhysics(),
          padding: const EdgeInsets.all(20),
          children: [
            const GcPageHeader(
              title: 'Availability',
              subtitle:
                  'Set your normal weekly schedule and date-specific overrides used by scheduling eligibility.',
            ),
            const SizedBox(height: 16),
            if (_loading)
              const Center(
                child: Padding(
                  padding: EdgeInsets.all(32),
                  child: CircularProgressIndicator(),
                ),
              )
            else if (_error != null)
              GcCard(
                child: Text(
                  _error!,
                  style: TextStyle(
                    color: Theme.of(context).colorScheme.error,
                  ),
                ),
              )
            else ...[
              _RecurringSection(
                days: _days,
                rules: _rules,
                saving: _savingRecurring,
                onEnabledChanged: _setEnabled,
                onPickTime: _pickRecurringTime,
                onSave: _saveRecurring,
              ),
              const SizedBox(height: 24),
              _ExceptionsSection(
                exceptions: _exceptions,
                workingDate: _workingExceptionDate,
                onAdd: _addException,
                onEdit: _editException,
                onDelete: _deleteException,
              ),
              const SizedBox(height: 32),
            ],
          ],
        ),
      ),
    );
  }

  TimeOfDay _parseTime(String value) {
    final parts = value.split(':');

    return TimeOfDay(
      hour: int.tryParse(parts.first) ?? 9,
      minute:
          parts.length > 1 ? int.tryParse(parts[1]) ?? 0 : 0,
    );
  }

  String _formatTime(TimeOfDay value) =>
      '${value.hour.toString().padLeft(2, '0')}:'
      '${value.minute.toString().padLeft(2, '0')}';
}

class _RecurringSection extends StatelessWidget {
  const _RecurringSection({
    required this.days,
    required this.rules,
    required this.saving,
    required this.onEnabledChanged,
    required this.onPickTime,
    required this.onSave,
  });

  final List<String> days;
  final Map<String, AvailabilityRuleItem> rules;
  final bool saving;
  final void Function(String day, bool enabled) onEnabledChanged;
  final Future<void> Function(String day, bool start) onPickTime;
  final VoidCallback onSave;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          'Weekly Availability',
          style: Theme.of(context).textTheme.titleMedium,
        ),
        const SizedBox(height: 4),
        Text(
          'If no weekly rules are configured, GuardCommand treats you as available by default unless a date exception says otherwise.',
          style: Theme.of(context).textTheme.bodySmall,
        ),
        const SizedBox(height: 12),
        GcCard(
          child: Column(
            children: days.map((day) {
              final rule = rules[day];

              return Column(
                children: [
                  SwitchListTile(
                    contentPadding: EdgeInsets.zero,
                    title: Text(_dayLabel(day)),
                    value: rule != null,
                    onChanged: (enabled) =>
                        onEnabledChanged(day, enabled),
                  ),
                  if (rule != null)
                    Padding(
                      padding: const EdgeInsets.only(bottom: 12),
                      child: Row(
                        children: [
                          Expanded(
                            child: OutlinedButton(
                              onPressed: () => onPickTime(day, true),
                              child: Text('From ${rule.startTime}'),
                            ),
                          ),
                          const SizedBox(width: 8),
                          Expanded(
                            child: OutlinedButton(
                              onPressed: () => onPickTime(day, false),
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
        const SizedBox(height: 12),
        SizedBox(
          width: double.infinity,
          child: FilledButton.icon(
            onPressed: saving ? null : onSave,
            icon: saving
                ? const SizedBox.square(
                    dimension: 18,
                    child: CircularProgressIndicator(
                      strokeWidth: 2,
                    ),
                  )
                : const Icon(Icons.save_outlined),
            label: const Text('Save weekly availability'),
          ),
        ),
      ],
    );
  }
}

class _ExceptionsSection extends StatelessWidget {
  const _ExceptionsSection({
    required this.exceptions,
    required this.workingDate,
    required this.onAdd,
    required this.onEdit,
    required this.onDelete,
  });

  final List<AvailabilityExceptionItem> exceptions;
  final String? workingDate;
  final VoidCallback onAdd;
  final Future<void> Function(AvailabilityExceptionItem item)
      onEdit;
  final Future<void> Function(AvailabilityExceptionItem item)
      onDelete;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(
          children: [
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'Date Exceptions',
                    style: Theme.of(context).textTheme.titleMedium,
                  ),
                  const SizedBox(height: 4),
                  Text(
                    'Exceptions override the weekly schedule for one date.',
                    style: Theme.of(context).textTheme.bodySmall,
                  ),
                ],
              ),
            ),
            FilledButton.tonalIcon(
              onPressed: onAdd,
              icon: const Icon(Icons.add),
              label: const Text('Add'),
            ),
          ],
        ),
        const SizedBox(height: 12),
        if (exceptions.isEmpty)
          const GcCard(
            child: Text(
              'No date exceptions in the next 90 days.',
            ),
          )
        else
          ...exceptions.map(
            (item) => Padding(
              padding: const EdgeInsets.only(bottom: 10),
              child: GcCard(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Expanded(
                          child: Column(
                            crossAxisAlignment:
                                CrossAxisAlignment.start,
                            children: [
                              Text(
                                _displayDate(item.date),
                                style: Theme.of(context)
                                    .textTheme
                                    .titleSmall,
                              ),
                              const SizedBox(height: 4),
                              Text(
                                _exceptionDescription(item),
                                style: Theme.of(context)
                                    .textTheme
                                    .bodySmall,
                              ),
                            ],
                          ),
                        ),
                        _ExceptionStatusChip(
                          available: item.available,
                        ),
                      ],
                    ),
                    const SizedBox(height: 12),
                    Row(
                      mainAxisAlignment: MainAxisAlignment.end,
                      children: [
                        TextButton(
                          onPressed: workingDate == item.date
                              ? null
                              : () => onEdit(item),
                          child: const Text('Edit'),
                        ),
                        const SizedBox(width: 8),
                        TextButton(
                          onPressed: workingDate == item.date
                              ? null
                              : () => onDelete(item),
                          child: workingDate == item.date
                              ? const SizedBox.square(
                                  dimension: 16,
                                  child: CircularProgressIndicator(
                                    strokeWidth: 2,
                                  ),
                                )
                              : const Text('Remove'),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
            ),
          ),
      ],
    );
  }
}

class _ExceptionStatusChip extends StatelessWidget {
  const _ExceptionStatusChip({
    required this.available,
  });

  final bool available;

  @override
  Widget build(BuildContext context) {
    final color = available
        ? Theme.of(context).colorScheme.primary
        : Theme.of(context).colorScheme.error;

    return Container(
      decoration: BoxDecoration(
        color: color.withOpacity(0.1),
        borderRadius: BorderRadius.circular(999),
      ),
      padding: const EdgeInsets.symmetric(
        horizontal: 10,
        vertical: 5,
      ),
      child: Text(
        available ? 'Custom hours' : 'Unavailable',
        style: TextStyle(
          color: color,
          fontSize: 12,
          fontWeight: FontWeight.w600,
        ),
      ),
    );
  }
}

class _AvailabilityExceptionDialog extends StatefulWidget {
  const _AvailabilityExceptionDialog({
    this.existing,
  });

  final AvailabilityExceptionItem? existing;

  @override
  State<_AvailabilityExceptionDialog> createState() =>
      _AvailabilityExceptionDialogState();
}

class _AvailabilityExceptionDialogState
    extends State<_AvailabilityExceptionDialog> {
  late DateTime _date;
  late bool _available;
  late TimeOfDay _start;
  late TimeOfDay _end;

  @override
  void initState() {
    super.initState();

    final existing = widget.existing;
    _date = existing == null
        ? DateTime.now().add(const Duration(days: 1))
        : DateTime.parse(existing.date);

    _available = existing?.available ?? false;

    final window = existing?.windows.isNotEmpty == true
        ? existing!.windows.first
        : null;

    _start = _parseTime(window?.startTime ?? '09:00');
    _end = _parseTime(window?.endTime ?? '17:00');
  }

  @override
  Widget build(BuildContext context) {
    return AlertDialog(
      title: Text(
        widget.existing == null
            ? 'Add Availability Exception'
            : 'Edit Availability Exception',
      ),
      content: SizedBox(
        width: 480,
        child: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              ListTile(
                contentPadding: EdgeInsets.zero,
                title: const Text('Date'),
                subtitle: Text(
                  _dateLabel(_date),
                ),
                trailing: const Icon(
                  Icons.calendar_today_outlined,
                ),
                onTap: widget.existing != null
                    ? null
                    : _pickDate,
              ),
              const Divider(),
              RadioListTile<bool>(
                contentPadding: EdgeInsets.zero,
                value: false,
                groupValue: _available,
                onChanged: (value) {
                  if (value == null) return;
                  setState(() => _available = value);
                },
                title: const Text('Unavailable all day'),
                subtitle: const Text(
                  'Blocks scheduling for this complete date.',
                ),
              ),
              RadioListTile<bool>(
                contentPadding: EdgeInsets.zero,
                value: true,
                groupValue: _available,
                onChanged: (value) {
                  if (value == null) return;
                  setState(() => _available = value);
                },
                title: const Text('Available during custom hours'),
                subtitle: const Text(
                  'Replaces the weekly rule for this date.',
                ),
              ),
              if (_available) ...[
                const SizedBox(height: 8),
                Row(
                  children: [
                    Expanded(
                      child: OutlinedButton(
                        onPressed: () => _pickTime(true),
                        child: Text(
                          'From ${_formatTime(_start)}',
                        ),
                      ),
                    ),
                    const SizedBox(width: 8),
                    Expanded(
                      child: OutlinedButton(
                        onPressed: () => _pickTime(false),
                        child: Text(
                          'To ${_formatTime(_end)}',
                        ),
                      ),
                    ),
                  ],
                ),
                const SizedBox(height: 8),
                Text(
                  'Overnight windows are supported when the end time is earlier than the start time.',
                  style: Theme.of(context).textTheme.bodySmall,
                ),
              ],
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
          onPressed: _submit,
          child: const Text('Save Exception'),
        ),
      ],
    );
  }

  Future<void> _pickDate() async {
    final today = DateTime.now();
    final firstDate = DateTime(
      today.year,
      today.month,
      today.day,
    );

    final picked = await showDatePicker(
      context: context,
      initialDate: _date.isBefore(firstDate) ? firstDate : _date,
      firstDate: firstDate,
      lastDate: firstDate.add(const Duration(days: 365)),
    );

    if (picked != null) {
      setState(() {
        _date = picked;
      });
    }
  }

  Future<void> _pickTime(bool start) async {
    final picked = await showTimePicker(
      context: context,
      initialTime: start ? _start : _end,
    );

    if (picked == null) return;

    setState(() {
      if (start) {
        _start = picked;
      } else {
        _end = picked;
      }
    });
  }

  void _submit() {
    if (_available && _start == _end) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text(
            'Start and end time must be different.',
          ),
        ),
      );
      return;
    }

    Navigator.pop(
      context,
      _AvailabilityExceptionDraft(
        date: _date,
        available: _available,
        windows: _available
            ? [
                AvailabilityExceptionWindowItem(
                  startTime: _formatTime(_start),
                  endTime: _formatTime(_end),
                ),
              ]
            : const [],
      ),
    );
  }

  TimeOfDay _parseTime(String value) {
    final parts = value.split(':');

    return TimeOfDay(
      hour: int.tryParse(parts.first) ?? 9,
      minute:
          parts.length > 1 ? int.tryParse(parts[1]) ?? 0 : 0,
    );
  }
}

class _AvailabilityExceptionDraft {
  const _AvailabilityExceptionDraft({
    required this.date,
    required this.available,
    required this.windows,
  });

  final DateTime date;
  final bool available;
  final List<AvailabilityExceptionWindowItem> windows;
}

String _dayLabel(String value) =>
    value.substring(0, 1) + value.substring(1).toLowerCase();

String _date(DateTime value) =>
    '${value.year.toString().padLeft(4, '0')}-'
    '${value.month.toString().padLeft(2, '0')}-'
    '${value.day.toString().padLeft(2, '0')}';

String _displayDate(String value) {
  final parsed = DateTime.tryParse(value);
  return parsed == null ? value : _dateLabel(parsed);
}

String _dateLabel(DateTime value) {
  const months = [
    'Jan',
    'Feb',
    'Mar',
    'Apr',
    'May',
    'Jun',
    'Jul',
    'Aug',
    'Sep',
    'Oct',
    'Nov',
    'Dec',
  ];

  return '${months[value.month - 1]} ${value.day}, ${value.year}';
}

String _exceptionDescription(
  AvailabilityExceptionItem item,
) {
  if (!item.available) {
    return 'Unavailable for the complete date.';
  }

  if (item.windows.isEmpty) {
    return 'Custom availability.';
  }

  return item.windows
      .map(
        (window) => '${window.startTime} – ${window.endTime}',
      )
      .join(', ');
}

String _formatTime(TimeOfDay value) =>
    '${value.hour.toString().padLeft(2, '0')}:'
    '${value.minute.toString().padLeft(2, '0')}';
