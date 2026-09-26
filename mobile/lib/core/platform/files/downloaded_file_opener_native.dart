import 'dart:io';

import 'package:open_filex/open_filex.dart';

/// Writes downloaded bytes to the temporary directory and asks the operating
/// system to open them with the appropriate application.
Future<String?> openDownloadedFile({
  required List<int> bytes,
  required String fileName,
  required String mimeType,
  required String id,
}) async {
  final safeName = fileName.replaceAll(RegExp(r'[^A-Za-z0-9._-]'), '_');
  final safeId = id.replaceAll(RegExp(r'[^A-Za-z0-9._-]'), '_');
  final file = File('${Directory.systemTemp.path}/gc_${safeId}_$safeName');

  await file.writeAsBytes(bytes, flush: true);

  final result = await OpenFilex.open(file.path, type: mimeType);
  if (result.type == ResultType.done) {
    return null;
  }

  return result.message.isNotEmpty ? result.message : 'Unable to open the file.';
}
