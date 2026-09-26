import 'package:file_picker/file_picker.dart';
import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:image_picker/image_picker.dart';

import '../../../shared/theme/gc_colors.dart';
import '../../../shared/theme/gc_tokens.dart';
import '../../../shared/widgets/gc_button.dart';
import '../../schedule/models/employee_shift.dart';
import '../../schedule/state/schedule_controller.dart';
import '../models/dar_entry.dart';

/// Create/edit screen for one DAR entry.
///
/// The entry itself is saved first, then any locally-selected evidence is
/// uploaded one-by-one. This makes failed file uploads individually retryable.
class DarEntryPage extends StatefulWidget {
  const DarEntryPage({
    required this.shift,
    required this.controller,
    this.entry,
    super.key,
  });

  final EmployeeShift shift;
  final ScheduleController controller;
  final DarEntry? entry;

  bool get isEditing => entry != null;

  @override
  State<DarEntryPage> createState() => _DarEntryPageState();
}

class _DarEntryPageState extends State<DarEntryPage> {
  final _formKey = GlobalKey<FormState>();

  final _notesController = TextEditingController();

  final _imagePicker = ImagePicker();

  late DarActivityType _activityType;
  late DarPriority _priority;
  late DateTime _occurredAt;

  final List<DarPendingAttachment> _pendingAttachments = [];

  late List<DarAttachment> _existingAttachments;

  bool _saving = false;
  String? _localError;

  @override
  void initState() {
    super.initState();

    final entry = widget.entry;

    _activityType = entry?.activityType ?? DarActivityType.general;

    _priority = entry?.priority ?? DarPriority.normal;

    _occurredAt = entry?.occurredAt.toLocal() ?? DateTime.now();

    _notesController.text = entry?.notes ?? '';

    _existingAttachments = [...?entry?.attachments];
  }

  @override
  void dispose() {
    _notesController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final existing = widget.entry;

    return Scaffold(
      appBar: AppBar(
        title: Text(widget.isEditing ? 'Edit Activity' : 'Add Activity'),
      ),
      body: SafeArea(
        child: Form(
          key: _formKey,
          child: ListView(
            padding: const EdgeInsets.all(GcTokens.spaceXl),
            children: [
              _FieldLabel(text: 'Type'),
              const SizedBox(height: GcTokens.spaceSm),
              DropdownButtonFormField<DarActivityType>(
                initialValue: _activityType,
                items: DarActivityType.values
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
                            _activityType = value;
                          });
                        }
                      },
              ),
              const SizedBox(height: GcTokens.spaceLg),
              _FieldLabel(text: 'Priority'),
              const SizedBox(height: GcTokens.spaceSm),
              SegmentedButton<DarPriority>(
                segments: const [
                  ButtonSegment(
                    value: DarPriority.normal,
                    label: Text('Normal'),
                  ),
                  ButtonSegment(
                    value: DarPriority.important,
                    label: Text('Important'),
                    icon: Icon(Icons.priority_high),
                  ),
                ],
                selected: {_priority},
                onSelectionChanged: _saving
                    ? null
                    : (value) {
                        setState(() {
                          _priority = value.first;
                        });
                      },
              ),
              const SizedBox(height: GcTokens.spaceLg),
              _FieldLabel(text: 'Occurred at'),
              const SizedBox(height: GcTokens.spaceSm),
              _DateTimeField(
                value: _occurredAt,
                enabled: !_saving,
                onChanged: (value) {
                  setState(() {
                    _occurredAt = value;
                  });
                },
              ),
              const SizedBox(height: GcTokens.spaceLg),
              _FieldLabel(text: 'Notes'),
              const SizedBox(height: GcTokens.spaceSm),
              TextFormField(
                controller: _notesController,
                enabled: !_saving,
                minLines: 5,
                maxLines: 10,
                maxLength: 4000,
                textCapitalization: TextCapitalization.sentences,
                decoration: const InputDecoration(
                  hintText: 'Describe what happened...',
                  alignLabelWithHint: true,
                ),
                validator: (value) {
                  if (value == null || value.trim().isEmpty) {
                    return 'Notes are required.';
                  }

                  return null;
                },
              ),
              const SizedBox(height: GcTokens.spaceXl),
              _EvidenceSection(
                enabled: !_saving,
                existingAttachments: _existingAttachments,
                pendingAttachments: _pendingAttachments,
                onTakePhoto: _takePhoto,
                onChoosePhoto: _choosePhoto,
                onChooseFile: _chooseFile,
                onRemovePending: _removePending,
                onOpenExisting: existing == null
                    ? null
                    : (attachment) => widget.controller.openDarAttachment(
                        shift: widget.shift,
                        entry: existing,
                        attachment: attachment,
                      ),
                onDeleteExisting: existing == null
                    ? null
                    : (attachment) => _deleteExisting(existing, attachment),
              ),
              if (_localError != null) ...[
                const SizedBox(height: GcTokens.spaceLg),
                _ErrorBox(message: _localError!),
              ],
              const SizedBox(height: GcTokens.space2xl),
              GcButton(
                label: widget.isEditing ? 'Save Changes' : 'Add Activity',
                icon: Icons.check,
                isLoading: _saving,
                onPressed: _saving ? null : _save,
              ),
            ],
          ),
        ),
      ),
    );
  }

  Future<void> _takePhoto() async {
    final result = await _imagePicker.pickImage(
      source: ImageSource.camera,
      imageQuality: 85,
    );

    if (result == null) {
      return;
    }

    _addPending(
      DarPendingAttachment(
        path: result.path,
        fileName: result.name,
        mimeType:
            result.mimeType ??
            _mimeFromName(result.name, fallback: 'image/jpeg'),
        bytes: kIsWeb ? await result.readAsBytes() : null,
      ),
    );
  }

  Future<void> _choosePhoto() async {
    final result = await _imagePicker.pickImage(
      source: ImageSource.gallery,
      imageQuality: 90,
    );

    if (result == null) {
      return;
    }

    _addPending(
      DarPendingAttachment(
        path: result.path,
        fileName: result.name,
        mimeType:
            result.mimeType ??
            _mimeFromName(result.name, fallback: 'image/jpeg'),
        bytes: kIsWeb ? await result.readAsBytes() : null,
      ),
    );
  }

  Future<void> _chooseFile() async {
    final result = await FilePicker.pickFiles(
      type: FileType.custom,
      allowedExtensions: const ['pdf', 'jpg', 'jpeg', 'png', 'webp'],
      allowMultiple: false,
      withData: kIsWeb,
    );

    final file = result?.files.single;

    if (file == null || (!kIsWeb && file.path == null)) {
      return;
    }

    _addPending(
      DarPendingAttachment(
        path: file.path ?? '',
        fileName: file.name,
        mimeType: _mimeFromName(file.name),
        bytes: kIsWeb ? file.bytes?.toList(growable: false) : null,
      ),
    );
  }

  void _addPending(DarPendingAttachment attachment) {
    final existingCount = _existingAttachments.length;

    if (existingCount + _pendingAttachments.length >= 10) {
      setState(() {
        _localError = 'A DAR entry can contain at most 10 attachments.';
      });
      return;
    }

    setState(() {
      _localError = null;
      _pendingAttachments.add(attachment);
    });
  }

  void _removePending(DarPendingAttachment attachment) {
    setState(() {
      _pendingAttachments.remove(attachment);
    });
  }

  Future<void> _deleteExisting(DarEntry entry, DarAttachment attachment) async {
    final confirmed =
        await showDialog<bool>(
          context: context,
          builder: (dialogContext) => AlertDialog(
            title: const Text('Remove attachment?'),
            content: Text(
              'Remove "${attachment.originalFileName}" from this DAR entry?',
            ),
            actions: [
              TextButton(
                onPressed: () => Navigator.of(dialogContext).pop(false),
                child: const Text('Cancel'),
              ),
              FilledButton(
                onPressed: () => Navigator.of(dialogContext).pop(true),
                child: const Text('Remove'),
              ),
            ],
          ),
        ) ??
        false;

    if (!confirmed) {
      return;
    }

    /*
     * Always use the controller's newest copy. Attachments may have changed
     * since this form was opened (for example after another delete/upload).
     */
    final currentEntry = widget.controller
        .darEntriesFor(widget.shift.id)
        .firstWhere((item) => item.id == entry.id, orElse: () => entry);

    final success = await widget.controller.deleteDarAttachment(
      shift: widget.shift,
      entry: currentEntry,
      attachment: attachment,
    );

    if (!mounted) {
      return;
    }

    if (!success) {
      setState(() {
        _localError =
            widget.controller.darError(widget.shift.id) ??
            'Unable to remove attachment.';
      });
    } else {
      setState(() {
        _existingAttachments.removeWhere((item) => item.id == attachment.id);
      });
    }
  }

  Future<void> _save() async {
    if (!_formKey.currentState!.validate()) {
      return;
    }

    setState(() {
      _saving = true;
      _localError = null;
    });

    final saved = await widget.controller.saveDarEntry(
      shift: widget.shift,
      existing: widget.entry,
      activityType: _activityType,
      priority: _priority,
      occurredAt: _occurredAt,
      notes: _notesController.text,
    );

    if (saved == null || !mounted) {
      setState(() {
        _saving = false;
        _localError =
            widget.controller.darError(widget.shift.id) ??
            'Unable to save activity.';
      });
      return;
    }

    /*
     * Upload evidence sequentially. This keeps memory/network behavior simple
     * and lets the controller immediately attach each successful server result.
     */
    for (final attachment in List<DarPendingAttachment>.from(
      _pendingAttachments,
    )) {
      final latest = widget.controller
          .darEntriesFor(widget.shift.id)
          .firstWhere((item) => item.id == saved.id, orElse: () => saved);

      final success = await widget.controller.uploadDarAttachment(
        shift: widget.shift,
        entry: latest,
        attachment: attachment,
      );

      if (!success) {
        if (!mounted) {
          return;
        }

        setState(() {
          _saving = false;
          _localError =
              widget.controller.darError(widget.shift.id) ??
              'The activity was saved, but one attachment could not be uploaded.';
        });
        return;
      }
    }

    if (!mounted) {
      return;
    }

    Navigator.of(context).pop(true);
  }
}

class _EvidenceSection extends StatelessWidget {
  const _EvidenceSection({
    required this.enabled,
    required this.existingAttachments,
    required this.pendingAttachments,
    required this.onTakePhoto,
    required this.onChoosePhoto,
    required this.onChooseFile,
    required this.onRemovePending,
    required this.onOpenExisting,
    required this.onDeleteExisting,
  });

  final bool enabled;

  final List<DarAttachment> existingAttachments;

  final List<DarPendingAttachment> pendingAttachments;

  final VoidCallback onTakePhoto;
  final VoidCallback onChoosePhoto;
  final VoidCallback onChooseFile;

  final ValueChanged<DarPendingAttachment> onRemovePending;

  final ValueChanged<DarAttachment>? onOpenExisting;

  final ValueChanged<DarAttachment>? onDeleteExisting;

  @override
  Widget build(BuildContext context) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const _FieldLabel(text: 'Evidence'),
        const SizedBox(height: GcTokens.spaceXs),
        const Text(
          'Photos up to 10 MB. PDFs or images up to 25 MB. Maximum 10 attachments.',
          style: TextStyle(color: GcColors.textTertiary, fontSize: 12),
        ),
        const SizedBox(height: GcTokens.spaceMd),
        Wrap(
          spacing: GcTokens.spaceSm,
          runSpacing: GcTokens.spaceSm,
          children: [
            OutlinedButton.icon(
              onPressed: enabled ? onTakePhoto : null,
              icon: const Icon(Icons.photo_camera_outlined),
              label: const Text('Take photo'),
            ),
            OutlinedButton.icon(
              onPressed: enabled ? onChoosePhoto : null,
              icon: const Icon(Icons.photo_library_outlined),
              label: const Text('Gallery'),
            ),
            OutlinedButton.icon(
              onPressed: enabled ? onChooseFile : null,
              icon: const Icon(Icons.attach_file),
              label: const Text('Add file'),
            ),
          ],
        ),
        if (existingAttachments.isNotEmpty ||
            pendingAttachments.isNotEmpty) ...[
          const SizedBox(height: GcTokens.spaceLg),
          for (final attachment in existingAttachments)
            _ExistingAttachmentRow(
              attachment: attachment,
              enabled: enabled,
              onOpen: onOpenExisting,
              onDelete: onDeleteExisting,
            ),
          for (final attachment in pendingAttachments)
            _PendingAttachmentRow(
              attachment: attachment,
              onRemove: enabled ? onRemovePending : null,
            ),
        ],
      ],
    );
  }
}

class _ExistingAttachmentRow extends StatelessWidget {
  const _ExistingAttachmentRow({
    required this.attachment,
    required this.enabled,
    required this.onOpen,
    required this.onDelete,
  });

  final DarAttachment attachment;
  final bool enabled;
  final ValueChanged<DarAttachment>? onOpen;
  final ValueChanged<DarAttachment>? onDelete;

  @override
  Widget build(BuildContext context) {
    return ListTile(
      contentPadding: EdgeInsets.zero,
      leading: Icon(
        attachment.isPhoto
            ? Icons.image_outlined
            : Icons.picture_as_pdf_outlined,
      ),
      title: Text(
        attachment.originalFileName,
        maxLines: 1,
        overflow: TextOverflow.ellipsis,
      ),
      subtitle: Text(_formatBytes(attachment.fileSizeBytes)),
      onTap: onOpen == null ? null : () => onOpen!(attachment),
      trailing: enabled && onDelete != null
          ? IconButton(
              tooltip: 'Remove',
              onPressed: () => onDelete!(attachment),
              icon: const Icon(Icons.delete_outline),
            )
          : null,
    );
  }
}

class _PendingAttachmentRow extends StatelessWidget {
  const _PendingAttachmentRow({
    required this.attachment,
    required this.onRemove,
  });

  final DarPendingAttachment attachment;
  final ValueChanged<DarPendingAttachment>? onRemove;

  @override
  Widget build(BuildContext context) {
    return ListTile(
      contentPadding: EdgeInsets.zero,
      leading: Icon(
        attachment.isPhoto
            ? Icons.image_outlined
            : Icons.picture_as_pdf_outlined,
      ),
      title: Text(
        attachment.fileName,
        maxLines: 1,
        overflow: TextOverflow.ellipsis,
      ),
      subtitle: const Text('Pending upload'),
      trailing: onRemove == null
          ? null
          : IconButton(
              tooltip: 'Remove',
              onPressed: () => onRemove!(attachment),
              icon: const Icon(Icons.close),
            ),
    );
  }
}

class _DateTimeField extends StatelessWidget {
  const _DateTimeField({
    required this.value,
    required this.enabled,
    required this.onChanged,
  });

  final DateTime value;
  final bool enabled;
  final ValueChanged<DateTime> onChanged;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      onTap: !enabled
          ? null
          : () async {
              final date = await showDatePicker(
                context: context,
                initialDate: value,
                firstDate: DateTime.now().subtract(const Duration(days: 30)),
                lastDate: DateTime.now().add(const Duration(days: 1)),
              );

              if (date == null || !context.mounted) {
                return;
              }

              final time = await showTimePicker(
                context: context,
                initialTime: TimeOfDay.fromDateTime(value),
              );

              if (time == null) {
                return;
              }

              onChanged(
                DateTime(
                  date.year,
                  date.month,
                  date.day,
                  time.hour,
                  time.minute,
                ),
              );
            },
      borderRadius: BorderRadius.circular(GcTokens.radiusLg),
      child: InputDecorator(
        decoration: const InputDecoration(),
        child: Row(
          children: [
            const Icon(
              Icons.schedule_outlined,
              size: 20,
              color: GcColors.textTertiary,
            ),
            const SizedBox(width: GcTokens.spaceSm),
            Text(_formatDateTime(context, value)),
          ],
        ),
      ),
    );
  }
}

class _FieldLabel extends StatelessWidget {
  const _FieldLabel({required this.text});

  final String text;

  @override
  Widget build(BuildContext context) {
    return Text(
      text,
      style: const TextStyle(
        color: GcColors.textSecondary,
        fontSize: 13,
        fontWeight: FontWeight.w600,
      ),
    );
  }
}

class _ErrorBox extends StatelessWidget {
  const _ErrorBox({required this.message});

  final String message;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(GcTokens.spaceMd),
      decoration: BoxDecoration(
        color: GcColors.errorSoft,
        borderRadius: BorderRadius.circular(GcTokens.radiusLg),
      ),
      child: Text(
        message,
        style: const TextStyle(color: GcColors.errorPrimary, fontSize: 13),
      ),
    );
  }
}

String _mimeFromName(String fileName, {String fallback = 'application/pdf'}) {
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

  if (lower.endsWith('.pdf')) {
    return 'application/pdf';
  }

  return fallback;
}

String _formatBytes(int bytes) {
  if (bytes < 1024) {
    return '$bytes B';
  }

  if (bytes < 1024 * 1024) {
    return '${(bytes / 1024).toStringAsFixed(1)} KB';
  }

  return '${(bytes / (1024 * 1024)).toStringAsFixed(1)} MB';
}

String _formatDateTime(BuildContext context, DateTime value) {
  final local = value.toLocal();

  final date = MaterialLocalizations.of(context).formatShortDate(local);

  final time = MaterialLocalizations.of(
    context,
  ).formatTimeOfDay(TimeOfDay.fromDateTime(local));

  return '$date · $time';
}
