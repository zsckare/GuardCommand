import '../../../core/api/api_client.dart';
import '../models/mobile_self_service_models.dart';

/// Network-only repository for employee self-service.
///
/// These workflows intentionally bypass the offline mutation queue. Requests
/// for open shifts and swaps require server-side eligibility/concurrency checks,
/// while availability changes must be confirmed by the backend before the UI
/// reports success.
class MobileSelfServiceRepository {
  MobileSelfServiceRepository({required ApiClient apiClient})
      : _apiClient = apiClient;

  final ApiClient _apiClient;

  Future<List<OpenShiftItem>> getOpenShifts() async {
    final rows = await _apiClient.getList('/api/v1/mobile/me/open-shifts');
    return rows
        .whereType<Map<String, dynamic>>()
        .map(OpenShiftItem.fromJson)
        .toList();
  }

  Future<void> requestOpenShift(String shiftId) async {
    await _apiClient.post('/api/v1/mobile/me/open-shifts/$shiftId/request');
  }

  Future<List<ShiftSwapItem>> getShiftSwaps() async {
    final rows = await _apiClient.getList('/api/v1/mobile/me/shift-swaps');
    return rows
        .whereType<Map<String, dynamic>>()
        .map(ShiftSwapItem.fromJson)
        .toList();
  }

  /// Returns employees who are currently eligible to replace the requester
  /// on the selected Shift. The backend uses the shared Eligibility Engine.
  Future<List<ShiftSwapCandidateItem>> getShiftSwapCandidates(
    String shiftId,
  ) async {
    final rows = await _apiClient.getList(
      '/api/v1/mobile/me/shift-swaps/candidates?shiftId=$shiftId',
    );

    return rows
        .whereType<Map<String, dynamic>>()
        .map(ShiftSwapCandidateItem.fromJson)
        .toList();
  }

  Future<void> createShiftSwap({
    required String shiftId,
    String? proposedEmployeeId,
    String? note,
  }) async {
    await _apiClient.post(
      '/api/v1/mobile/me/shift-swaps',
      body: {
        'shiftId': shiftId,
        if (proposedEmployeeId != null && proposedEmployeeId.isNotEmpty)
          'proposedEmployeeId': proposedEmployeeId,
        if (note != null && note.trim().isNotEmpty) 'note': note.trim(),
      },
    );
  }

  Future<void> acceptShiftSwap(String swapId) async {
    await _apiClient.post('/api/v1/mobile/me/shift-swaps/$swapId/accept');
  }

  Future<void> cancelShiftSwap(String swapId) async {
    await _apiClient.post('/api/v1/mobile/me/shift-swaps/$swapId/cancel');
  }

  Future<List<AvailabilityRuleItem>> getAvailability() async {
    final response = await _apiClient.get('/api/v1/mobile/me/availability');
    final rows = response['rules'] as List<dynamic>? ?? const [];
    return rows
        .whereType<Map<String, dynamic>>()
        .map(AvailabilityRuleItem.fromJson)
        .toList();
  }

  Future<List<AvailabilityRuleItem>> replaceAvailability(
    List<AvailabilityRuleItem> rules,
  ) async {
    final response = await _apiClient.put(
      '/api/v1/mobile/me/availability',
      body: {'rules': rules.map((rule) => rule.toJson()).toList()},
    );
    final rows = response['rules'] as List<dynamic>? ?? const [];
    return rows
        .whereType<Map<String, dynamic>>()
        .map(AvailabilityRuleItem.fromJson)
        .toList();
  }

  Future<HoursPreview> getHoursPreview({
    required DateTime from,
    required DateTime to,
  }) async {
    final path = '/api/v1/mobile/me/hours?from=${_date(from)}&to=${_date(to)}';
    return HoursPreview.fromJson(await _apiClient.get(path));
  }

  Future<List<EmployeeCredentialItem>> getCredentials() async {
    final rows = await _apiClient.getList('/api/v1/mobile/me/credentials');
    return rows
        .whereType<Map<String, dynamic>>()
        .map(EmployeeCredentialItem.fromJson)
        .toList();
  }

  String _date(DateTime value) =>
      '${value.year.toString().padLeft(4, '0')}-'
      '${value.month.toString().padLeft(2, '0')}-'
      '${value.day.toString().padLeft(2, '0')}';
}
