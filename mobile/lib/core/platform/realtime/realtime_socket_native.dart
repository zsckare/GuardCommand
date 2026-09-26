import 'dart:io';

abstract class RealtimeSocket {
  Stream<dynamic> get messages;
  void send(String value);
  Future<void> close();
}

class _NativeRealtimeSocket implements RealtimeSocket {
  _NativeRealtimeSocket(this._socket);

  final WebSocket _socket;

  @override
  Stream<dynamic> get messages => _socket;

  @override
  void send(String value) => _socket.add(value);

  @override
  Future<void> close() async {
    await _socket.close();
  }
}

Future<RealtimeSocket> connectRealtimeSocket(Uri uri) async {
  final socket = await WebSocket.connect(uri.toString());
  return _NativeRealtimeSocket(socket);
}
