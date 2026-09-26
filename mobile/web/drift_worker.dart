import 'package:drift/wasm.dart';

/// EN:
/// Entry point for the Drift Web worker.
///
/// The worker runs SQLite operations outside Flutter's main UI thread.
///
/// ES:
/// Punto de entrada del worker de Drift para Web.
///
/// El worker ejecuta las operaciones de SQLite fuera del hilo principal
/// de la interfaz de Flutter.
void main() {
  WasmDatabase.workerMainForOpen();
}