import 'package:flutter/material.dart';
import 'package:geolocator/geolocator.dart';
import 'package:image_picker/image_picker.dart';

import '../theme/gc_colors.dart';
import '../theme/gc_tokens.dart';

class ExecutionEvidenceResult {
  const ExecutionEvidenceResult({
    this.note,
    this.latitude,
    this.longitude,
    this.photo,
  });

  final String? note;
  final double? latitude;
  final double? longitude;
  final XFile? photo;
}

/// Collects execution evidence before the final server transition.
/// Recopila evidencia antes de ejecutar la transición final en el servidor.
class ExecutionEvidenceDialog extends StatefulWidget {
  const ExecutionEvidenceDialog({
    required this.title,
    required this.requireNote,
    required this.requirePhoto,
    required this.requireGps,
    this.noteLabel = 'Note',
    this.noteRequiredOverride = false,
    super.key,
  });

  final String title;
  final bool requireNote;
  final bool requirePhoto;
  final bool requireGps;
  final String noteLabel;
  final bool noteRequiredOverride;

  @override
  State<ExecutionEvidenceDialog> createState() =>
      _ExecutionEvidenceDialogState();
}

class _ExecutionEvidenceDialogState extends State<ExecutionEvidenceDialog> {
  final _noteController = TextEditingController();
  final _picker = ImagePicker();
  XFile? _photo;
  Position? _position;
  bool _gettingLocation = false;
  String? _error;

  bool get _noteRequired => widget.requireNote || widget.noteRequiredOverride;

  @override
  void dispose() {
    _noteController.dispose();
    super.dispose();
  }

  Future<void> _pickPhoto() async {
    final photo = await _picker.pickImage(
      source: ImageSource.camera,
      imageQuality: 85,
      maxWidth: 2200,
    );
    if (photo != null && mounted) setState(() => _photo = photo);
  }

  Future<void> _captureGps() async {
    setState(() {
      _gettingLocation = true;
      _error = null;
    });
    try {
      var permission = await Geolocator.checkPermission();
      if (permission == LocationPermission.denied) {
        permission = await Geolocator.requestPermission();
      }
      if (permission == LocationPermission.denied ||
          permission == LocationPermission.deniedForever) {
        throw Exception('Location permission is required.');
      }
      final enabled = await Geolocator.isLocationServiceEnabled();
      if (!enabled) throw Exception('Location services are disabled.');
      final position = await Geolocator.getCurrentPosition(
        locationSettings: const LocationSettings(
          accuracy: LocationAccuracy.high,
          timeLimit: Duration(seconds: 15),
        ),
      );
      if (mounted) setState(() => _position = position);
    } catch (error) {
      if (mounted) {
        setState(() => _error = error.toString().replaceFirst('Exception: ', ''));
      }
    } finally {
      if (mounted) setState(() => _gettingLocation = false);
    }
  }

  void _submit() {
    final note = _noteController.text.trim();
    if (_noteRequired && note.isEmpty) {
      setState(() => _error = '${widget.noteLabel} is required.');
      return;
    }
    if (widget.requirePhoto && _photo == null) {
      setState(() => _error = 'A photo is required.');
      return;
    }
    if (widget.requireGps && _position == null) {
      setState(() => _error = 'GPS location is required.');
      return;
    }

    Navigator.of(context).pop(
      ExecutionEvidenceResult(
        note: note.isEmpty ? null : note,
        latitude: _position?.latitude,
        longitude: _position?.longitude,
        photo: _photo,
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return AlertDialog(
      title: Text(widget.title),
      content: SingleChildScrollView(
        child: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            TextField(
              controller: _noteController,
              maxLines: 4,
              maxLength: 4000,
              decoration: InputDecoration(
                labelText: '${widget.noteLabel}${_noteRequired ? ' *' : ''}',
                alignLabelWithHint: true,
              ),
            ),
            const SizedBox(height: GcTokens.spaceMd),
            if (widget.requirePhoto) ...[
              ListTile(
                contentPadding: EdgeInsets.zero,
                leading: const Icon(Icons.photo_camera_outlined),
                title: Text(_photo == null ? 'Take required photo' : 'Photo ready'),
                subtitle: _photo == null ? null : Text(_photo!.name),
                trailing: _photo == null
                    ? null
                    : const Icon(Icons.check_circle, color: GcColors.successPrimary),
                onTap: _pickPhoto,
              ),
            ],
            if (widget.requireGps) ...[
              ListTile(
                contentPadding: EdgeInsets.zero,
                leading: const Icon(Icons.location_on_outlined),
                title: Text(_position == null ? 'Capture required GPS' : 'GPS captured'),
                subtitle: _position == null
                    ? null
                    : Text(
                        '${_position!.latitude.toStringAsFixed(6)}, '
                        '${_position!.longitude.toStringAsFixed(6)}',
                      ),
                trailing: _gettingLocation
                    ? const SizedBox(
                        width: 20,
                        height: 20,
                        child: CircularProgressIndicator(strokeWidth: 2),
                      )
                    : _position == null
                        ? null
                        : const Icon(Icons.check_circle, color: GcColors.successPrimary),
                onTap: _gettingLocation ? null : _captureGps,
              ),
            ],
            if (_error != null) ...[
              const SizedBox(height: GcTokens.spaceSm),
              Text(
                _error!,
                style: const TextStyle(color: GcColors.errorPrimary, fontSize: 12),
              ),
            ],
          ],
        ),
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.of(context).pop(),
          child: const Text('Cancel'),
        ),
        FilledButton(onPressed: _submit, child: const Text('Continue')),
      ],
    );
  }
}
