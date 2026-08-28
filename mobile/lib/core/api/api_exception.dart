/// Error returned by our API layer.
///
/// Instead of exposing raw HTTP errors to widgets, ApiClient converts them
/// into this application-specific exception.
class ApiException implements Exception {
  const ApiException({
    required this.statusCode,
    required this.message,
    this.code,
  });

  final int statusCode;
  final String message;
  final String? code;

  @override
  String toString() => message;
}
