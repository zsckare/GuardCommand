import 'dart:convert';

import 'package:http/http.dart' as http;

import '../config/app_config.dart';
import '../storage/secure_storage.dart';
import 'api_exception.dart';

/// Small HTTP abstraction used by GuardCommand repositories.
///
/// Responsibilities:
/// - Build the full backend URL.
/// - Add common JSON headers.
/// - Add the Bearer token for authenticated requests.
/// - Decode JSON responses.
/// - Convert backend failures into ApiException.
///
/// This plays a role similar to a small Retrofit/Ktor client wrapper in Kotlin
/// or a URLSession service layer in Swift.
class ApiClient {
  ApiClient({
    required SecureStorage secureStorage,
    http.Client? httpClient,
  })  : _secureStorage = secureStorage,
        _httpClient = httpClient ?? http.Client();

  final SecureStorage _secureStorage;
  final http.Client _httpClient;

  Future<Map<String, dynamic>> get(
    String path, {
    bool authenticated = true,
  }) {
    return _request(
      'GET',
      path,
      authenticated: authenticated,
    );
  }

  Future<Map<String, dynamic>> post(
    String path, {
    Map<String, dynamic>? body,
    bool authenticated = true,
  }) {
    return _request(
      'POST',
      path,
      body: body,
      authenticated: authenticated,
    );
  }

  /// Central request implementation shared by GET/POST.
  Future<Map<String, dynamic>> _request(
    String method,
    String path, {
    Map<String, dynamic>? body,
    required bool authenticated,
  }) async {
    final headers = <String, String>{
      'Accept': 'application/json',
      'Content-Type': 'application/json',
    };

    // Public endpoints such as login pass authenticated: false.
    if (authenticated) {
      final accessToken =
          await _secureStorage.getAccessToken();

      if (accessToken != null) {
        headers['Authorization'] =
            'Bearer $accessToken';
      }
    }

    final uri = Uri.parse(
      '${AppConfig.apiBaseUrl}$path',
    );

    late http.Response response;

    try {
      switch (method) {
        case 'GET':
          response = await _httpClient.get(
            uri,
            headers: headers,
          );
        case 'POST':
          response = await _httpClient.post(
            uri,
            headers: headers,
            body: body == null
                ? null
                : jsonEncode(body),
          );
        default:
          throw UnsupportedError(
            'Unsupported HTTP method: $method',
          );
      }
    } on Exception {
      // Network failures are normalized so presentation code gets a
      // user-friendly message instead of low-level SocketException details.
      throw const ApiException(
        statusCode: 0,
        message:
            'Unable to connect to GuardCommand. Check your connection and try again.',
      );
    }

    Map<String, dynamic> payload = {};

    if (response.body.isNotEmpty) {
      try {
        final decoded = jsonDecode(response.body);

        if (decoded is Map<String, dynamic>) {
          payload = decoded;
        }
      } on FormatException {
        // Some endpoints may return an empty/non-JSON body.
        // The HTTP status code still determines whether the request failed.
      }
    }

    if (response.statusCode < 200 ||
        response.statusCode >= 300) {
      final error = payload['error'];

      if (error is Map<String, dynamic>) {
        throw ApiException(
          statusCode: response.statusCode,
          code: error['code'] as String?,
          message:
              error['message'] as String? ??
              'Unable to complete the request.',
        );
      }

      throw ApiException(
        statusCode: response.statusCode,
        message: 'Unable to complete the request.',
      );
    }

    return payload;
  }
}
