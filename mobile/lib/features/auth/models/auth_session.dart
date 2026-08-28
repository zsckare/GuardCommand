/// Authentication tokens returned by the employee login endpoint.
///
/// This is a plain data model, similar to a Kotlin data class or Swift struct.
class AuthSession {
  const AuthSession({
    required this.accessToken,
    required this.refreshToken,
    required this.tokenType,
    required this.expiresIn,
  });

  final String accessToken;
  final String refreshToken;
  final String tokenType;
  final int expiresIn;

  /// Creates an AuthSession from backend JSON.
  factory AuthSession.fromJson(
    Map<String, dynamic> json,
  ) {
    return AuthSession(
      accessToken: json['accessToken'] as String,
      refreshToken: json['refreshToken'] as String,
      tokenType:
          json['tokenType'] as String? ?? 'Bearer',
      expiresIn: json['expiresIn'] as int,
    );
  }
}
