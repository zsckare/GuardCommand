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
    final response = await _send(
      'GET',
      path,
      authenticated: authenticated,
    );

    return _decodeObject(response);
  }

  Future<List<dynamic>> getList(
    String path, {
    bool authenticated = true,
  }) async {
    final response = await _send(
      'GET',
      path,
      authenticated: authenticated,
    );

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
  Future<void> delete(
    String path, {
    bool authenticated = true,
  }) async {
    await _send(
      'DELETE',
      path,
      authenticated: authenticated,
    );
  }

  /// Uploads one authenticated multipart file.
  ///
  /// DAR uses a separate upload endpoint after the entry exists. That lets an
  /// individual photo/file retry without having to recreate the whole entry.
  Future<Map<String, dynamic>> uploadFile(
    String path, {
    required String filePath,
    required String fileName,
    required String mimeType,
    String fieldName = 'file',
  }) async {
    final accessToken =
        await _secureStorage.getAccessToken();

    final uri = Uri.parse(
      '${AppConfig.apiBaseUrl}$path',
    );

    final request = http.MultipartRequest(
      'POST',
      uri,
    );

    request.headers['Accept'] =
        'application/json';

    if (accessToken != null) {
      request.headers['Authorization'] =
          'Bearer $accessToken';
    }

    final parts = mimeType.split('/');

    request.files.add(
      await http.MultipartFile.fromPath(
        fieldName,
        filePath,
        filename: fileName,
        contentType: parts.length == 2
            ? MediaType(
                parts[0],
                parts[1],
              )
            : null,
      ),
    );

    http.StreamedResponse streamed;

    try {
      streamed = await _httpClient.send(
        request,
      );
    } on Exception {
      throw const ApiException(
        statusCode: 0,
        message:
            'Unable to connect to GuardCommand. Check your connection and try again.',
      );
    }

    final response =
        await http.Response.fromStream(
      streamed,
    );

    if (response.statusCode < 200 ||
        response.statusCode >= 300) {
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
  }) async {
    final headers = <String, String>{
      'Accept': accept,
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
        case 'PUT':
          response = await _httpClient.put(
            uri,
            headers: headers,
            body: body == null
                ? null
                : jsonEncode(body),
          );
        case 'DELETE':
          response = await _httpClient.delete(
            uri,
            headers: headers,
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

    if (response.statusCode < 200 ||
        response.statusCode >= 300) {
      throw _decodeError(response);
    }

    return response;
  }

  Map<String, dynamic> _decodeObject(
    http.Response response,
  ) {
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

  ApiException _decodeError(
    http.Response response,
  ) {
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
