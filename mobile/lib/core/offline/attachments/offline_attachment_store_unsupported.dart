import '../scope/offline_scope_provider.dart';

class OfflineAttachmentStore {
  OfflineAttachmentStore({required OfflineScopeProvider scopeProvider});

  Future<String> persist({
    required String sourcePath,
    required String attachmentId,
    required String originalFileName,
  }) {
    throw UnsupportedError('Offline attachments are not supported here.');
  }

  Future<void> deleteIfExists(String filePath) async {}
}
