import 'package:file_picker/file_picker.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';

import '../../../shared/theme/gc_colors.dart';
import '../../../shared/theme/gc_tokens.dart';
import '../../../shared/widgets/gc_badge.dart';
import '../../../shared/widgets/gc_button.dart';
import '../../schedule/models/employee_shift.dart';
import '../../schedule/state/schedule_controller.dart';
import '../models/incident_report.dart';

/// Creates, edits, submits, or displays one Incident Report.
///
/// Lifecycle:
/// - New reports are persisted as DRAFT first.
/// - Evidence is uploaded after the report has an id.
/// - DRAFT reports remain editable while the Shift is clocked in.
/// - SUBMITTED reports are rendered read-only and cannot change evidence.
class IncidentReportPage extends StatefulWidget {
  const IncidentReportPage({
    required this.shift,
    required this.controller,
    this.report,
    super.key,
  });

  final EmployeeShift shift;
  final ScheduleController controller;
  final IncidentReport? report;

  @override
  State<IncidentReportPage> createState() => _IncidentReportPageState();
}

class _IncidentReportPageState extends State<IncidentReportPage> {
  final _formKey = GlobalKey<FormState>();

  final _locationController = TextEditingController();

  final _personsController = TextEditingController();

  final _descriptionController = TextEditingController();

  final _actionTakenController = TextEditingController();

  final _imagePicker = ImagePicker();

  late IncidentType _incidentType;
  late IncidentSeverity _severity;
  late DateTime _occurredAt;

  IncidentReport? _currentReport;

  final List<IncidentPendingAttachment> _pendingAttachments = [];

  bool _saving = false;
  String? _localError;

  bool get _isSubmitted =>
      _currentReport?.status == IncidentReportStatus.submitted;

  @override
  void initState() {
    super.initState();

    _currentReport = widget.report;

    final report = _currentReport;

    _incidentType = report?.incidentType ?? IncidentType.security;

    _severity = report?.severity ?? IncidentSeverity.medium;

    _occurredAt = report?.occurredAt.toLocal() ?? DateTime.now();

    _locationController.text = report?.locationDetails ?? '';

    _personsController.text = report?.personsInvolved ?? '';

    _descriptionController.text = report?.description ?? '';

    _actionTakenController.text = report?.actionTaken ?? '';
  }

  @override
  void dispose() {
    _locationController.dispose();
    _personsController.dispose();
    _descriptionController.dispose();
    _actionTakenController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    if (_isSubmitted) {
      return _buildSubmittedView(context);
    }

    return Scaffold(
      appBar: AppBar(
        title: Text(
          _currentReport == null
              ? 'New Incident Report'
              : 'Edit Incident Report',
        ),
      ),
      body: SafeArea(
        child: Form(
          key: _formKey,
          child: ListView(
            padding: const EdgeInsets.all(GcTokens.spaceXl),
            children: [
              const _SectionTitle(
                title: 'Incident',
                subtitle: 'Document what happened as accurately as possible.',
              ),
              const SizedBox(height: GcTokens.spaceLg),
              const _FieldLabel(text: 'Type'),
              const SizedBox(height: GcTokens.spaceSm),
              DropdownButtonFormField<IncidentType>(
                initialValue: _incidentType,
                items: IncidentType.values
                    .map(
                      (type) => DropdownMenuItem(
                        value: type,
                        child: Text(type.label),
                      ),
                    )
                    .toList(growable: false),
                onChanged: _saving
                    ? null
                    : (value) {
                        if (value != null) {
                          setState(() {
                            _incidentType = value;
                          });
                        }
                      },
              ),
              const SizedBox(height: GcTokens.spaceLg),
              const _FieldLabel(text: 'Severity'),
              const SizedBox(height: GcTokens.spaceSm),
              DropdownButtonFormField<IncidentSeverity>(
                initialValue: _severity,
                items: IncidentSeverity.values
                    .map(
                      (severity) => DropdownMenuItem(
                        value: severity,
                        child: Text(severity.label),
                      ),
                    )
                    .toList(growable: false),
                onChanged: _saving
                    ? null
                    : (value) {
                        if (value != null) {
                          setState(() {
                            _severity = value;
                          });
                        }
                      },
              ),
              const SizedBox(height: GcTokens.spaceLg),
              const _FieldLabel(text: 'Occurred at'),
              const SizedBox(height: GcTokens.spaceSm),
              _DateTimeField(
                value: _occurredAt,
                enabled: !_saving,
                onTap: _pickOccurredAt,
              ),
              const SizedBox(height: GcTokens.spaceLg),
              const _FieldLabel(text: 'Location details', optional: true),
              const SizedBox(height: GcTokens.spaceSm),
              TextFormField(
                controller: _locationController,
                enabled: !_saving,
                maxLength: 500,
                decoration: const InputDecoration(
                  hintText: 'Example: East entrance, parking level 2...',
                ),
              ),
              const SizedBox(height: GcTokens.spaceMd),
              const _FieldLabel(text: 'Persons involved', optional: true),
              const SizedBox(height: GcTokens.spaceSm),
              TextFormField(
                controller: _personsController,
                enabled: !_saving,
                minLines: 2,
                maxLines: 4,
                decoration: const InputDecoration(
                  hintText: 'Names, descriptions, witnesses, responders...',
                ),
              ),
              const SizedBox(height: GcTokens.spaceLg),
              const _FieldLabel(text: 'Description'),
              const SizedBox(height: GcTokens.spaceSm),
              TextFormField(
                controller: _descriptionController,
                enabled: !_saving,
                minLines: 5,
                maxLines: 10,
                decoration: const InputDecoration(
                  hintText:
                      'Describe what happened, what you observed, and the sequence of events.',
                ),
                validator: (value) {
                  if (value == null || value.trim().isEmpty) {
                    return 'Description is required.';
                  }

                  return null;
                },
              ),
              const SizedBox(height: GcTokens.spaceLg),
              const _FieldLabel(text: 'Action taken', optional: true),
              const SizedBox(height: GcTokens.spaceSm),
              TextFormField(
                controller: _actionTakenController,
                enabled: !_saving,
                minLines: 3,
                maxLines: 7,
                decoration: const InputDecoration(
                  hintText:
                      'Describe notifications, de-escalation, emergency response, access restrictions, etc.',
                ),
              ),
              const SizedBox(height: GcTokens.space2xl),
              const _SectionTitle(
                title: 'Evidence',
                subtitle: 'Attach photos or PDFs before submitting the report.',
              ),
              const SizedBox(height: GcTokens.spaceLg),
              _EvidenceActions(
                enabled: !_saving,
                onCamera: () => _pickImage(ImageSource.camera),
                onGallery: () => _pickImage(ImageSource.gallery),
                onFile: _pickFile,
              ),
              if (_currentReport?.attachments.isNotEmpty == true) ...[
                const SizedBox(height: GcTokens.spaceLg),
                for (final attachment in _currentReport!.attachments)
                  _StoredAttachmentRow(
                    attachment: attachment,
                    canDelete: true,
                    onOpen: () => _openAttachment(attachment),
                    onDelete: () => _deleteAttachment(attachment),
                  ),
              ],
              if (_pendingAttachments.isNotEmpty) ...[
                const SizedBox(height: GcTokens.spaceLg),
                for (final attachment in _pendingAttachments)
                  _PendingAttachmentRow(
                    attachment: attachment,
                    onRemove: () {
                      setState(() {
                        _pendingAttachments.remove(attachment);
                      });
                    },
                  ),
              ],
              if (_localError != null) ...[
                const SizedBox(height: GcTokens.spaceLg),
                _ErrorMessage(message: _localError!),
              ],
              if (widget.controller.incidentReportsError(widget.shift.id) !=
                  null) ...[
                const SizedBox(height: GcTokens.spaceLg),
                _ErrorMessage(
                  message: widget.controller.incidentReportsError(
                    widget.shift.id,
                  )!,
                ),
              ],
              const SizedBox(height: GcTokens.space2xl),
              GcButton(
                label: 'Save Draft',
                variant: GcButtonVariant.secondary,
                icon: Icons.save_outlined,
                isLoading: _saving,
                onPressed: _saving ? null : () => _save(submit: false),
              ),
              const SizedBox(height: GcTokens.spaceMd),
              GcButton(
                label: 'Submit Report',
                icon: Icons.send_outlined,
                isLoading: _saving,
                onPressed: _saving ? null : () => _confirmSubmit(context),
              ),
              const SizedBox(height: GcTokens.space2xl),
            ],
          ),
        ),
      ),
    );
  }

  Widget _buildSubmittedView(BuildContext context) {
    final report = _currentReport!;

    return Scaffold(
      appBar: AppBar(title: const Text('Incident Report')),
      body: SafeArea(
        child: ListView(
          padding: const EdgeInsets.all(GcTokens.spaceXl),
          children: [
            Row(
              children: [
                GcBadge(label: report.status.label, tone: GcBadgeTone.success),
                const SizedBox(width: GcTokens.spaceSm),
                GcBadge(
                  label: report.severity.label,
                  tone: _severityTone(report.severity),
                ),
              ],
            ),
            const SizedBox(height: GcTokens.space2xl),
            _ReadOnlyValue(label: 'Type', value: report.incidentType.label),
            _ReadOnlyValue(
              label: 'Occurred at',
              value: _formatDateTime(context, report.occurredAt),
            ),
            if (report.locationDetails != null)
              _ReadOnlyValue(
                label: 'Location details',
                value: report.locationDetails!,
              ),
            if (report.personsInvolved != null)
              _ReadOnlyValue(
                label: 'Persons involved',
                value: report.personsInvolved!,
              ),
            _ReadOnlyValue(label: 'Description', value: report.description),
            if (report.actionTaken != null)
              _ReadOnlyValue(label: 'Action taken', value: report.actionTaken!),
            if (report.submittedAt != null)
              _ReadOnlyValue(
                label: 'Submitted at',
                value: _formatDateTime(context, report.submittedAt!),
              ),
            if (report.attachments.isNotEmpty) ...[
              const SizedBox(height: GcTokens.spaceMd),
              const _SectionTitle(
                title: 'Evidence',
                subtitle: 'Submitted evidence is read-only.',
              ),
              const SizedBox(height: GcTokens.spaceLg),
              for (final attachment in report.attachments)
                _StoredAttachmentRow(
                  attachment: attachment,
                  canDelete: false,
                  onOpen: () => _openAttachment(attachment),
                  onDelete: null,
                ),
            ],
          ],
        ),
      ),
    );
  }

  Future<void> _confirmSubmit(BuildContext context) async {
    if (!_formKey.currentState!.validate()) {
      return;
    }

    final confirmed =
        await showDialog<bool>(
          context: context,
          builder: (dialogContext) => AlertDialog(
            title: const Text('Submit Incident Report?'),
            content: const Text(
              'After submission, the report and its evidence become read-only.',
            ),
            actions: [
              TextButton(
                onPressed: () => Navigator.of(dialogContext).pop(false),
                child: const Text('Cancel'),
              ),
              FilledButton(
                onPressed: () => Navigator.of(dialogContext).pop(true),
                child: const Text('Submit'),
              ),
            ],
          ),
        ) ??
        false;

    if (confirmed && mounted) {
      await _save(submit: true);
    }
  }

  /// Persists the report first because evidence endpoints require reportId.
  ///
  /// When [submit] is true we upload all pending evidence before sending the
  /// final submit request, so a submitted report never depends on local files.
  Future<void> _save({required bool submit}) async {
    FocusScope.of(context).unfocus();

    if (!_formKey.currentState!.validate()) {
      return;
    }

    setState(() {
      _saving = true;
      _localError = null;
    });

    try {
      final savedReport = await widget.controller.saveIncidentReport(
        shift: widget.shift,
        existing: _currentReport,
        incidentType: _incidentType,
        severity: _severity,
        occurredAt: _occurredAt,
        locationDetails: _nullableText(_locationController.text),
        personsInvolved: _nullableText(_personsController.text),
        description: _descriptionController.text,
        actionTaken: _nullableText(_actionTakenController.text),
      );

      if (savedReport == null) {
        return;
      }

      /*
 * A partir de aquí working es IncidentReport, no IncidentReport?.
 * Esto permite pasarlo a métodos que requieren un reporte no-null.
 */
      IncidentReport working = savedReport;

      _currentReport = working;

      /*
       * Upload sequentially. This keeps the local report copy current so every
       * subsequent upload starts from the newest attachment list.
       */
      for (final pending in List<IncidentPendingAttachment>.from(
        _pendingAttachments,
      )) {
        final uploaded = await widget.controller.uploadIncidentAttachment(
          shift: widget.shift,
          report: working,
          attachment: pending,
        );

        if (uploaded == null) {
          setState(() {
            _localError =
                'The report was saved, but ${pending.fileName} could not be uploaded.';
          });
          return;
        }

        working = working.copyWith(
          attachments: [...working.attachments, uploaded],
        );

        _currentReport = working;

        _pendingAttachments.remove(pending);
      }

      if (submit) {
        final submitted = await widget.controller.submitIncidentReport(
          shift: widget.shift,
          report: working,
        );

        if (submitted == null) {
          return;
        }

        _currentReport = submitted;
      }

      if (submit) {
        final submitted = await widget.controller.submitIncidentReport(
          shift: widget.shift,
          report: working,
        );

        if (submitted == null) {
          return;
        }

        _currentReport = submitted;
      }

      if (!mounted) {
        return;
      }

      if (submit) {
        setState(() {});
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Incident Report submitted.')),
        );
      } else {
        ScaffoldMessenger.of(
          context,
        ).showSnackBar(const SnackBar(content: Text('Draft saved.')));

        Navigator.of(context).pop(true);
      }
    } finally {
      if (mounted) {
        setState(() {
          _saving = false;
        });
      }
    }
  }

  Future<void> _pickOccurredAt() async {
    final date = await showDatePicker(
      context: context,
      initialDate: _occurredAt,
      firstDate: widget.shift.startLocalDateTime.subtract(
        const Duration(days: 1),
      ),
      lastDate: DateTime.now(),
    );

    if (date == null || !mounted) {
      return;
    }

    final time = await showTimePicker(
      context: context,
      initialTime: TimeOfDay.fromDateTime(_occurredAt),
    );

    if (time == null) {
      return;
    }

    setState(() {
      _occurredAt = DateTime(
        date.year,
        date.month,
        date.day,
        time.hour,
        time.minute,
      );
    });
  }

  Future<void> _pickImage(ImageSource source) async {
    final file = await _imagePicker.pickImage(source: source, imageQuality: 88);

    if (file == null || !mounted) {
      return;
    }

    _addPending(
      IncidentPendingAttachment(
        path: file.path,
        fileName: file.name,
        mimeType: _mimeFromName(file.name),
        bytes: kIsWeb ? await file.readAsBytes() : null,
      ),
    );
  }

  Future<void> _pickFile() async {
    final result = await FilePicker.pickFiles(
      type: FileType.custom,
      allowedExtensions: const ['pdf', 'jpg', 'jpeg', 'png', 'webp'],
      allowMultiple: false,
      withData: kIsWeb,
    );

    final file = result?.files.single;

    if (file == null || (!kIsWeb && file.path == null) || !mounted) {
      return;
    }

    _addPending(
      IncidentPendingAttachment(
        path: file.path ?? '',
        fileName: file.name,
        mimeType: _mimeFromName(file.name),
        bytes: kIsWeb ? file.bytes?.toList(growable: false) : null,
      ),
    );
  }

  void _addPending(IncidentPendingAttachment attachment) {
    final total =
        (_currentReport?.attachments.length ?? 0) + _pendingAttachments.length;

    if (total >= 15) {
      setState(() {
        _localError = 'A report can contain at most 15 attachments.';
      });
      return;
    }

    setState(() {
      _localError = null;
      _pendingAttachments.add(attachment);
    });
  }

  Future<void> _openAttachment(IncidentAttachment attachment) async {
    final report = _currentReport;

    if (report == null) {
      return;
    }

    await widget.controller.openIncidentAttachment(
      shift: widget.shift,
      report: report,
      attachment: attachment,
    );

    if (mounted) {
      setState(() {});
    }
  }

  Future<void> _deleteAttachment(IncidentAttachment attachment) async {
    final report = _currentReport;

    if (report == null || !report.isDraft) {
      return;
    }

    final success = await widget.controller.deleteIncidentAttachment(
      shift: widget.shift,
      report: report,
      attachment: attachment,
    );

    if (success && mounted) {
      setState(() {
        _currentReport = report.copyWith(
          attachments: report.attachments
              .where((item) => item.id != attachment.id)
              .toList(growable: false),
        );
      });
    }
  }
}

class _SectionTitle extends StatelessWidget {
  const _SectionTitle({required this.title, required this.subtitle});

  final String title;
  final String subtitle;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          title,
          style: const TextStyle(
            color: GcColors.textPrimary,
            fontSize: 16,
            fontWeight: FontWeight.w600,
          ),
        ),
        const SizedBox(height: GcTokens.spaceXs),
        Text(
          subtitle,
          style: const TextStyle(color: GcColors.textTertiary, fontSize: 12),
        ),
      ],
    );
  }
}

class _FieldLabel extends StatelessWidget {
  const _FieldLabel({required this.text, this.optional = false});

  final String text;
  final bool optional;

  @override
  Widget build(BuildContext context) {
    return Text(
      optional ? '$text (optional)' : text,
      style: const TextStyle(
        color: GcColors.textSecondary,
        fontSize: 13,
        fontWeight: FontWeight.w600,
      ),
    );
  }
}

class _DateTimeField extends StatelessWidget {
  const _DateTimeField({
    required this.value,
    required this.enabled,
    required this.onTap,
  });

  final DateTime value;
  final bool enabled;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      onTap: enabled ? onTap : null,
      borderRadius: BorderRadius.circular(GcTokens.radiusLg),
      child: InputDecorator(
        decoration: const InputDecoration(
          suffixIcon: Icon(Icons.calendar_today_outlined, size: 18),
        ),
        child: Text(_formatDateTime(context, value)),
      ),
    );
  }
}

class _EvidenceActions extends StatelessWidget {
  const _EvidenceActions({
    required this.enabled,
    required this.onCamera,
    required this.onGallery,
    required this.onFile,
  });

  final bool enabled;
  final VoidCallback onCamera;
  final VoidCallback onGallery;
  final VoidCallback onFile;

  @override
  Widget build(BuildContext context) {
    return Wrap(
      spacing: GcTokens.spaceSm,
      runSpacing: GcTokens.spaceSm,
      children: [
        OutlinedButton.icon(
          onPressed: enabled ? onCamera : null,
          icon: const Icon(Icons.camera_alt_outlined, size: 18),
          label: const Text('Camera'),
        ),
        OutlinedButton.icon(
          onPressed: enabled ? onGallery : null,
          icon: const Icon(Icons.photo_library_outlined, size: 18),
          label: const Text('Gallery'),
        ),
        OutlinedButton.icon(
          onPressed: enabled ? onFile : null,
          icon: const Icon(Icons.attach_file, size: 18),
          label: const Text('File'),
        ),
      ],
    );
  }
}

class _StoredAttachmentRow extends StatelessWidget {
  const _StoredAttachmentRow({
    required this.attachment,
    required this.canDelete,
    required this.onOpen,
    required this.onDelete,
  });

  final IncidentAttachment attachment;
  final bool canDelete;
  final VoidCallback onOpen;
  final VoidCallback? onDelete;

  @override
  Widget build(BuildContext context) {
    return ListTile(
      contentPadding: EdgeInsets.zero,
      leading: Icon(
        attachment.attachmentType == IncidentAttachmentType.photo
            ? Icons.photo_outlined
            : Icons.picture_as_pdf_outlined,
        color: GcColors.textTertiary,
      ),
      title: Text(
        attachment.originalFileName,
        maxLines: 1,
        overflow: TextOverflow.ellipsis,
      ),
      subtitle: Text(_formatFileSize(attachment.fileSizeBytes)),
      onTap: onOpen,
      trailing: canDelete
          ? IconButton(
              onPressed: onDelete,
              icon: const Icon(Icons.delete_outline),
            )
          : const Icon(Icons.open_in_new, size: 18),
    );
  }
}

class _PendingAttachmentRow extends StatelessWidget {
  const _PendingAttachmentRow({
    required this.attachment,
    required this.onRemove,
  });

  final IncidentPendingAttachment attachment;
  final VoidCallback onRemove;

  @override
  Widget build(BuildContext context) {
    return ListTile(
      contentPadding: EdgeInsets.zero,
      leading: Icon(
        attachment.isPhoto
            ? Icons.photo_outlined
            : Icons.picture_as_pdf_outlined,
        color: GcColors.textTertiary,
      ),
      title: Text(
        attachment.fileName,
        maxLines: 1,
        overflow: TextOverflow.ellipsis,
      ),
      subtitle: const Text('Pending upload'),
      trailing: IconButton(onPressed: onRemove, icon: const Icon(Icons.close)),
    );
  }
}

class _ReadOnlyValue extends StatelessWidget {
  const _ReadOnlyValue({required this.label, required this.value});

  final String label;
  final String value;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(bottom: GcTokens.spaceXl),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          _FieldLabel(text: label),
          const SizedBox(height: GcTokens.spaceSm),
          SelectableText(
            value,
            style: const TextStyle(
              color: GcColors.textPrimary,
              fontSize: 14,
              height: 1.5,
            ),
          ),
        ],
      ),
    );
  }
}

class _ErrorMessage extends StatelessWidget {
  const _ErrorMessage({required this.message});

  final String message;

  @override
  Widget build(BuildContext context) {
    return Text(
      message,
      style: const TextStyle(color: GcColors.errorPrimary, fontSize: 13),
    );
  }
}

GcBadgeTone _severityTone(IncidentSeverity severity) {
  switch (severity) {
    case IncidentSeverity.low:
      return GcBadgeTone.neutral;
    case IncidentSeverity.medium:
      return GcBadgeTone.warning;
    case IncidentSeverity.high:
    case IncidentSeverity.critical:
      return GcBadgeTone.error;
  }
}

String _formatDateTime(BuildContext context, DateTime value) {
  final local = value.toLocal();

  final date = MaterialLocalizations.of(context).formatMediumDate(local);

  final time = MaterialLocalizations.of(
    context,
  ).formatTimeOfDay(TimeOfDay.fromDateTime(local));

  return '$date • $time';
}

String? _nullableText(String value) {
  final trimmed = value.trim();

  return trimmed.isEmpty ? null : trimmed;
}

String _mimeFromName(String fileName) {
  final lower = fileName.toLowerCase();

  if (lower.endsWith('.jpg') || lower.endsWith('.jpeg')) {
    return 'image/jpeg';
  }

  if (lower.endsWith('.png')) {
    return 'image/png';
  }

  if (lower.endsWith('.webp')) {
    return 'image/webp';
  }

  return 'application/pdf';
}

String _formatFileSize(int bytes) {
  if (bytes < 1024) {
    return '$bytes B';
  }

  final kb = bytes / 1024;

  if (kb < 1024) {
    return '${kb.toStringAsFixed(1)} KB';
  }

  final mb = kb / 1024;

  return '${mb.toStringAsFixed(1)} MB';
}
