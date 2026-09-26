import 'dart:io';

import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';

import '../scope/offline_scope_provider.dart';

/// Owns durable copies of evidence files waiting to be synchronized.
///
/// Picker/camera paths can point at temporary locations. Before an upload is
/// queued, GuardCommand copies the file into its application-support directory
/// so the bytes survive screen changes and app restarts.
class OfflineAttachmentStore {
  OfflineAttachmentStore({
    required OfflineScopeProvider scopeProvider,
  }) : _scopeProvider = scopeProvider;

  final OfflineScopeProvider _scopeProvider;

  /// Copies [sourcePath] into GuardCommand-owned durable storage.
  ///
  /// The returned path is safe to persist in the sync queue. The authenticated
  /// scope is part of the directory name so one employee never shares queued
  /// evidence files with another employee.
  Future<String> persist({
    required String sourcePath,
    required String attachmentId,
    required String originalFileName,
  }) async {
    final scopeKey = _scopeProvider.currentScopeKey;
    if (scopeKey == null) {
      throw StateError(
        'Cannot persist an offline attachment without an authenticated scope.',
      );
    }

    final source = File(sourcePath);
    if (!await source.exists()) {
      throw StateError('The selected attachment file no longer exists.');
    }

    final root = await getApplicationSupportDirectory();
    final scopeDirectory = Directory(
      p.join(
        root.path,
        'offline_attachments',
        _safeSegment(scopeKey),
      ),
    );
    await scopeDirectory.create(recursive: true);

    final extension = p.extension(originalFileName);
    final destination = File(
      p.join(
        scopeDirectory.path,
        '$attachmentId$extension',
      ),
    );

    // copy() replaces the destination on supported Flutter platforms. A stable
    // attachment UUID therefore also gives us a stable local durable path.
    await source.copy(destination.path);
    return destination.path;
  }

  /// Removes a durable queue-owned file after the server accepted the upload.
  ///
  /// Cleanup is best-effort: a missing file already represents the desired
  /// final state and must not turn a successful server upload into a sync error.
  Future<void> deleteIfExists(String filePath) async {
    try {
      final file = File(filePath);
      if (await file.exists()) {
        await file.delete();
      }
    } on FileSystemException {
      // Orphan cleanup can be retried later; server synchronization succeeded.
    }
  }

  String _safeSegment(String value) {
    return value.replaceAll(
      RegExp(r'[^A-Za-z0-9._-]'),
      '_',
    );
  }
}
