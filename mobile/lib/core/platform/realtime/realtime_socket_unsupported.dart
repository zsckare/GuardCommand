abstract class RealtimeSocket {
  Stream<dynamic> get messages;
  void send(String value);
  Future<void> close();
}

Future<RealtimeSocket> connectRealtimeSocket(Uri uri) {
  throw UnsupportedError('Realtime sockets are not supported here.');
}
