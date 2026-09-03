import '../../../core/api/api_client.dart';
import '../models/time_off_request.dart';

/// Online employee self-service API for Time Off.
///
/// Unlike schedule/DAR operational data, Time Off decisions are server-owned
/// workflow state and are intentionally not queued through offline sync.
class TimeOffRepository {
  const TimeOffRepository({required ApiClient apiClient}) : _apiClient = apiClient;

  final ApiClient _apiClient;

  Future<List<TimeOffRequest>> listMine() async {
    final response = await _apiClient.getList('/api/v1/mobile/me/time-off');
    return response
        .map((item) => TimeOffRequest.fromJson(item as Map<String, dynamic>))
        .toList(growable: false);
  }

  Future<TimeOffRequest> create({
    required TimeOffType type,
    required DateTime startAt,
    required DateTime endAt,
    required String? reason,
  }) async {
    final response = await _apiClient.post(
      '/api/v1/mobile/me/time-off',
      body: {
        'typeCode': type.apiValue,
        'startAt': startAt.toUtc().toIso8601String(),
        'endAt': endAt.toUtc().toIso8601String(),
        'reason': reason,
      },
    );
    return TimeOffRequest.fromJson(response);
  }

  Future<TimeOffRequest> cancel(TimeOffRequest request) async {
    final response = await _apiClient.post(
      '/api/v1/mobile/me/time-off/${request.id}/cancel',
      body: {
        'note': 'Cancelled by employee.',
        'expectedVersion': request.version,
      },
    );
    return TimeOffRequest.fromJson(response);
  }
}
