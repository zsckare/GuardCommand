import 'dart:convert';

import 'package:http/http.dart' as http;

import '../config/app_config.dart';
import '../storage/secure_storage.dart';
import 'api_exception.dart';

/// Small HTTP abstraction used by GuardCommand repositories.
///
/// The first auth phase returned only JSON objects. Schedule introduces JSON
/// arrays, so this client now exposes getList() in addition to get()/post().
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
  }) async {
    final decoded = await _request(
      'GET',
      path,
      authenticated: authenticated,
    );

    if (decoded is Map<String, dynamic>) {
      return decoded;
    }

    throw const ApiException(
      statusCode: 0,
      message: 'GuardCommand returned an unexpected response.',
    );
  }

  Future<List<dynamic>> getList(
    String path, {
    bool authenticated = true,
  }) async {
    final decoded = await _request(
      'GET',
      path,
      authenticated: authenticated,
    );

    if (decoded is List<dynamic>) {
      return decoded;
    }

    throw const ApiException(
      statusCode: 0,
      message: 'GuardCommand returned an unexpected response.',
    );
  }

  Future<Map<String, dynamic>> post(
    String path, {
    Map<String, dynamic>? body,
    bool authenticated = true,
  }) async {
    final decoded = await _request(
      'POST',
      path,
      body: body,
      authenticated: authenticated,
    );

    if (decoded is Map<String, dynamic>) {
      return decoded;
    }

    throw const ApiException(
      statusCode: 0,
      message: 'GuardCommand returned an unexpected response.',
    );
  }

  /// Central request implementation shared by object/list endpoints.
  Future<Object?> _request(
    String method,
    String path, {
    Map<String, dynamic>? body,
    required bool authenticated,
  }) async {
    final headers = <String, String>{
      'Accept': 'application/json',
      'Content-Type': 'application/json',
    };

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

    print('API request: $method $uri');
    print('Headers: $headers');
    print('Body: ${body == null ? 'null' : jsonEncode(body)}');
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
      throw const ApiException(
        statusCode: 0,
        message:
            'Unable to connect to GuardCommand. Check your connection and try again.',
      );
    }

    Object? decoded;
    if (response.body.isNotEmpty) {
      try {
        decoded = jsonDecode(response.body);
      } on FormatException {
        decoded = null;
      }
    }

    if (response.statusCode < 200 ||
        response.statusCode >= 300) {
      if (decoded is Map<String, dynamic>) {
        final error = decoded['error'];

        if (error is Map<String, dynamic>) {
          throw ApiException(
            statusCode: response.statusCode,
            code: error['code'] as String?,
            message: error['message'] as String? ??
                'Unable to complete the request.',
          );
        }
      }

      throw ApiException(
        statusCode: response.statusCode,
        message: 'Unable to complete the request.',
      );
    }

    return decoded;
  }
}
