export 'local_file_size_unsupported.dart'
    if (dart.library.io) 'local_file_size_native.dart'
    if (dart.library.js) 'local_file_size_web.dart';
