import '../scope/offline_scope_provider.dart';

/// Web is intentionally an online-only demo target.
///
/// Evidence selected in the browser is uploaded directly from memory. It is
/// never copied into GuardCommand's native offline attachment queue.
class OfflineAttachmentStore {
  OfflineAttachmentStore({required OfflineScopeProvider scopeProvider});

  Future<String> persist({
    required String sourcePath,
    required String attachmentId,
    required String originalFileName,
  }) {
    throw StateError(
      'Offline attachment persistence is unavailable in the Web demo.',
    );
  }

  Future<void> deleteIfExists(String filePath) async {
    // Nothing to clean up: browser demo uploads are memory-backed.
  }
}
