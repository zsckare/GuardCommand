import 'dart:convert';
import 'dart:typed_data';

import 'package:http/http.dart' as http;
import 'package:http_parser/http_parser.dart';

import '../config/app_config.dart';
import '../storage/secure_storage.dart';
import 'api_exception.dart';

/// Small HTTP abstraction used by GuardCommand repositories.
///
/// Responsibilities:
/// - Build the full backend URL.
/// - Add authentication.
/// - Decode object/list JSON responses.
/// - Download authenticated binary files such as Post Order PDFs.
/// - Normalize backend/network failures into [ApiException].
class ApiClient {
  ApiClient({required SecureStorage secureStorage, http.Client? httpClient})
    : _secureStorage = secureStorage,
      _httpClient = httpClient ?? http.Client();

  final SecureStorage _secureStorage;
  final http.Client _httpClient;

  /// Called when both the access token and refresh token can no longer
  /// authenticate the employee. AuthController installs this callback at startup.
  Future<void> Function()? onSessionExpired;

  /// Shared in-flight refresh. Every request that receives 401 waits for this
  /// same Future instead of consuming the single-use refresh token concurrently.
  Future<_RefreshResult>? _refreshInFlight;

  /// Guards session expiration so several concurrent 401 responses cannot clear
  /// storage and invoke AuthController repeatedly.
  Future<void>? _expireSessionInFlight;

  Future<Map<String, dynamic>> get(
    String path, {
    bool authenticated = true,
  }) async {
    final response = await _send('GET', path, authenticated: authenticated);

    return _decodeObject(response);
  }

  Future<List<dynamic>> getList(
    String path, {
    bool authenticated = true,
  }) async {
    final response = await _send('GET', path, authenticated: authenticated);

    if (response.body.isEmpty) {
      return const [];
    }

    try {
      final decoded = jsonDecode(response.body);

      if (decoded is List<dynamic>) {
        return decoded;
      }
    } on FormatException {
      // Fall through to a normalized API error below.
    }

    throw const ApiException(
      statusCode: 0,
      message: 'GuardCommand returned an invalid response.',
    );
  }

  Future<Map<String, dynamic>> post(
    String path, {
    Map<String, dynamic>? body,
    bool authenticated = true,
  }) async {
    final response = await _send(
      'POST',
      path,
      body: body,
      authenticated: authenticated,
    );
    return _decodeObject(response);
  }

  /// Sends a JSON PUT request.
  Future<Map<String, dynamic>> put(
    String path, {
    Map<String, dynamic>? body,
    bool authenticated = true,
  }) async {
    final response = await _send(
      'PUT',
      path,
      body: body,
      authenticated: authenticated,
    );

    return _decodeObject(response);
  }

  /// Sends DELETE and accepts a successful empty body.
  Future<void> delete(String path, {bool authenticated = true}) async {
    await _send('DELETE', path, authenticated: authenticated);
  }

  /// Uploads one authenticated multipart file.
  ///
  /// DAR uses a separate upload endpoint after the entry exists. That lets an
  /// individual photo/file retry without having to recreate the whole entry.
  Future<Map<String, dynamic>> uploadFile(
    String path, {
    required String filePath,
    required String fileName,
    List<int>? fileBytes,
    required String mimeType,
    String fieldName = 'file',
    Map<String, String>? fields,
  }) async {
    Future<http.Response> sendUpload() async {
      final accessToken = await _secureStorage.getAccessToken();
      final uri = Uri.parse('${AppConfig.apiBaseUrl}$path');
      final request = http.MultipartRequest('POST', uri);

      request.headers['Accept'] = 'application/json';

      if (fields != null) {
        request.fields.addAll(fields);
      }

      if (accessToken != null) {
        request.headers['Authorization'] = 'Bearer $accessToken';
      }

      final parts = mimeType.split('/');
      final contentType =
          parts.length == 2 ? MediaType(parts[0], parts[1]) : null;

      if (fileBytes != null) {
        request.files.add(
          http.MultipartFile.fromBytes(
            fieldName,
            fileBytes,
            filename: fileName,
            contentType: contentType,
          ),
        );
      } else {
        request.files.add(
          await http.MultipartFile.fromPath(
            fieldName,
            filePath,
            filename: fileName,
            contentType: contentType,
          ),
        );
      }

      try {
        final streamed = await _httpClient.send(request);
        return http.Response.fromStream(streamed);
      } on Exception {
        throw const ApiException(
          statusCode: 0,
          message:
              'Unable to connect to GuardCommand. Check your connection and try again.',
        );
      }
    }

    var response = await sendUpload();

    // Multipart requests cannot be resent as the same request object, so rebuild
    // the upload after a successful token refresh.
    if (response.statusCode == 401) {
      final refreshResult = await _refreshAccessToken();

      if (refreshResult == _RefreshResult.refreshed) {
        response = await sendUpload();
      } else if (refreshResult == _RefreshResult.transientFailure) {
        throw const ApiException(
          statusCode: 0,
          message:
              'Unable to refresh the session right now. Check your connection and try again.',
        );
      } else {
        await _expireSession();
      }
    }

    if (response.statusCode < 200 || response.statusCode >= 300) {
      if (response.statusCode == 401) {
        await _expireSession();
      }
      throw _decodeError(response);
    }

    return _decodeObject(response);
  }

  /// Downloads authenticated binary content.
  ///
  /// Post Order PDFs use this instead of a public URL so the Bearer token is
  /// still enforced by the backend.
  Future<Uint8List> getBytes(
    String path, {
    bool authenticated = true,
    String accept = 'application/pdf',
  }) async {
    final response = await _send(
      'GET',
      path,
      authenticated: authenticated,
      accept: accept,
    );

    return response.bodyBytes;
  }

  Future<http.Response> _send(
    String method,
    String path, {
    Map<String, dynamic>? body,
    required bool authenticated,
    String accept = 'application/json',
    bool allowRefresh = true,
  }) async {
    // Remember which token this request used. If another concurrent request
    // already refreshed it before this 401 is handled, we only need to retry.
    final accessTokenBeforeRequest =
        authenticated ? await _secureStorage.getAccessToken() : null;

    final response = await _performRequest(
      method,
      path,
      body: body,
      authenticated: authenticated,
      accept: accept,
      accessToken: accessTokenBeforeRequest,
    );

    if (authenticated && response.statusCode == 401 && allowRefresh) {
      final currentAccessToken = await _secureStorage.getAccessToken();
      final tokenWasAlreadyRefreshed =
          accessTokenBeforeRequest != null &&
          currentAccessToken != null &&
          currentAccessToken != accessTokenBeforeRequest;

      final refreshResult = tokenWasAlreadyRefreshed
          ? _RefreshResult.refreshed
          : await _refreshAccessToken();

      if (refreshResult == _RefreshResult.refreshed) {
        // Retry the original request exactly once using the new access token.
        return _send(
          method,
          path,
          body: body,
          authenticated: authenticated,
          accept: accept,
          allowRefresh: false,
        );
      }

      if (refreshResult == _RefreshResult.transientFailure) {
        /*
         * A network outage or backend 5xx does NOT prove the refresh token is
         * invalid. Preserve both tokens and keep AuthController authenticated so
         * the app can continue serving its scoped offline cache.
         */
        throw const ApiException(
          statusCode: 0,
          message:
              'Unable to refresh the session right now. Check your connection and try again.',
        );
      }

      await _expireSession();
    }

    if (response.statusCode < 200 || response.statusCode >= 300) {
      if (authenticated && response.statusCode == 401) {
        await _expireSession();
      }
      throw _decodeError(response);
    }

    return response;
  }

  /// Performs one HTTP request without any authentication retry behavior.
  Future<http.Response> _performRequest(
    String method,
    String path, {
    Map<String, dynamic>? body,
    required bool authenticated,
    String accept = 'application/json',
    String? accessToken,
  }) async {
    final headers = <String, String>{
      'Accept': accept,
      'Content-Type': 'application/json',
    };

    if (authenticated) {
      final token = accessToken ?? await _secureStorage.getAccessToken();
      if (token != null) {
        headers['Authorization'] = 'Bearer $token';
      }
    }

    final uri = Uri.parse('${AppConfig.apiBaseUrl}$path');

    try {
      switch (method) {
        case 'GET':
          return await _httpClient.get(uri, headers: headers);
        case 'POST':
          return await _httpClient.post(
            uri,
            headers: headers,
            body: body == null ? null : jsonEncode(body),
          );
        case 'PUT':
          return await _httpClient.put(
            uri,
            headers: headers,
            body: body == null ? null : jsonEncode(body),
          );
        case 'DELETE':
          return await _httpClient.delete(uri, headers: headers);
        default:
          throw UnsupportedError('Unsupported HTTP method: $method');
      }
    } on ApiException {
      rethrow;
    } on Exception {
      throw const ApiException(
        statusCode: 0,
        message:
            'Unable to connect to GuardCommand. Check your connection and try again.',
      );
    }
  }

  /// Refreshes the token once even when several API requests receive 401 at the
  /// same time. GuardCommand refresh tokens rotate and may only be consumed once.
  ///
  /// Unlike a bool, [_RefreshResult] distinguishes an invalid session from a
  /// temporary inability to reach the backend. Only the former logs the user out.
  Future<_RefreshResult> _refreshAccessToken() {
    final current = _refreshInFlight;
    if (current != null) return current;

    final future = _performRefresh();
    _refreshInFlight = future;

    return future.whenComplete(() {
      if (identical(_refreshInFlight, future)) {
        _refreshInFlight = null;
      }
    });
  }

  Future<_RefreshResult> _performRefresh() async {
    final refreshToken = await _secureStorage.getRefreshToken();

    if (refreshToken == null || refreshToken.isEmpty) {
      return _RefreshResult.sessionExpired;
    }

    try {
      final response = await _performRequest(
        'POST',
        '/api/v1/auth/refresh',
        body: {'refreshToken': refreshToken},
        authenticated: false,
      );

      if (response.statusCode >= 200 && response.statusCode < 300) {
        final json = _decodeObject(response);
        final accessToken = json['accessToken'] as String?;
        final newRefreshToken = json['refreshToken'] as String?;

        // A successful refresh without both rotated tokens is unusable. Treat it
        // as a transient server/protocol failure rather than deleting valid local
        // credentials.
        if (accessToken == null ||
            accessToken.isEmpty ||
            newRefreshToken == null ||
            newRefreshToken.isEmpty) {
          return _RefreshResult.transientFailure;
        }

        await _secureStorage.setTokens(
          accessToken: accessToken,
          refreshToken: newRefreshToken,
        );

        return _RefreshResult.refreshed;
      }

      // 401/403 from the refresh endpoint is authoritative: the refresh token is
      // no longer accepted and the employee must authenticate again.
      if (response.statusCode == 401 || response.statusCode == 403) {
        return _RefreshResult.sessionExpired;
      }

      // 5xx and other unexpected statuses do not prove token invalidity.
      return _RefreshResult.transientFailure;
    } on ApiException catch (error) {
      // statusCode 0 is the normalized transport/network failure.
      if (error.statusCode == 0 || error.statusCode >= 500) {
        return _RefreshResult.transientFailure;
      }

      if (error.statusCode == 401 || error.statusCode == 403) {
        return _RefreshResult.sessionExpired;
      }

      return _RefreshResult.transientFailure;
    }
  }

  /// Clears the session exactly once even if several requests discover the same
  /// expired credentials concurrently.
  Future<void> _expireSession() {
    final current = _expireSessionInFlight;
    if (current != null) return current;

    final future = _performExpireSession();
    _expireSessionInFlight = future;

    return future.whenComplete(() {
      if (identical(_expireSessionInFlight, future)) {
        _expireSessionInFlight = null;
      }
    });
  }

  Future<void> _performExpireSession() async {
    await _secureStorage.clearTokens();
    await onSessionExpired?.call();
  }

  Map<String, dynamic> _decodeObject(http.Response response) {
    if (response.body.isEmpty) {
      return {};
    }

    try {
      final decoded = jsonDecode(response.body);

      if (decoded is Map<String, dynamic>) {
        return decoded;
      }
    } on FormatException {
      // Fall through.
    }

    throw const ApiException(
      statusCode: 0,
      message: 'GuardCommand returned an invalid response.',
    );
  }

  ApiException _decodeError(http.Response response) {
    try {
      final decoded = jsonDecode(response.body);

      if (decoded is Map<String, dynamic>) {
        final error = decoded['error'];

        if (error is Map<String, dynamic>) {
          return ApiException(
            statusCode: response.statusCode,
            code: error['code'] as String?,
            message:
                error['message'] as String? ??
                'Unable to complete the request.',
          );
        }
      }
    } on FormatException {
      // Binary/non-JSON failures use the generic message.
    }

    return ApiException(
      statusCode: response.statusCode,
      message: 'Unable to complete the request.',
    );
  }
}

/// Outcome of one refresh attempt.
///
/// transientFailure deliberately preserves the local session because network
/// reachability and backend availability are not authentication decisions.
enum _RefreshResult {
  refreshed,
  sessionExpired,
  transientFailure,
}
