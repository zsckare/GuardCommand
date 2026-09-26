// ignore_for_file: deprecated_member_use

import 'dart:html' as html;
import 'dart:typed_data';

/// Opens downloaded bytes in a browser tab without requiring a native
/// filesystem. The temporary object URL is revoked after the browser receives
/// it, preventing demo sessions from leaking memory over time.
Future<String?> openDownloadedFile({
  required List<int> bytes,
  required String fileName,
  required String mimeType,
  required String id,
}) async {
  final blob = html.Blob(<dynamic>[Uint8List.fromList(bytes)], mimeType);
  final url = html.Url.createObjectUrlFromBlob(blob);

  try {
    final opened = html.window.open(url, '_blank');
    if (opened == null) {
      return 'The browser blocked the file window. Allow pop-ups and try again.';
    }
    return null;
  } finally {
    Future<void>.delayed(const Duration(seconds: 30), () {
      html.Url.revokeObjectUrl(url);
    });
  }
}
