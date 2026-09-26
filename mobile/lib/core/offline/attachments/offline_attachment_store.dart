export 'offline_attachment_store_unsupported.dart'
    if (dart.library.io) 'offline_attachment_store_native.dart'
    if (dart.library.js) 'offline_attachment_store_web.dart';
