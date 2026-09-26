export 'realtime_socket_unsupported.dart'
    if (dart.library.io) 'realtime_socket_native.dart'
    if (dart.library.html) 'realtime_socket_web.dart';
