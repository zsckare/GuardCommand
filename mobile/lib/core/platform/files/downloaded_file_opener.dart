export 'downloaded_file_opener_unsupported.dart'
    if (dart.library.io) 'downloaded_file_opener_native.dart'
    if (dart.library.html) 'downloaded_file_opener_web.dart';
