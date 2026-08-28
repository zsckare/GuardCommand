import '../../../core/api/api_client.dart';
import '../models/employee_shift.dart';

/// Repository responsible for employee schedule and attendance data.
///
/// Kotlin analogy: this sits between a ViewModel and a Retrofit/Ktor API layer.
/// Swift analogy: a service/repository consumed by an ObservableObject.
class ScheduleRepository {
  const ScheduleRepository({
    required ApiClient apiClient,
  }) : _apiClient = apiClient;

  final ApiClient _apiClient;

  /// Loads only the signed-in employee's published shifts.
  ///
  /// employeeId is deliberately NOT sent. The backend derives identity from
  /// the Bearer token so one employee cannot request another person's schedule.
  Future<List<EmployeeShift>> getMyShifts({
    required DateTime from,
    required DateTime to,
  }) async {
    final query = Uri(
      queryParameters: {
        'from': _toBackendLocalDateTime(from),
        'to': _toBackendLocalDateTime(to),
      },
    ).query;

    final response = await _apiClient.getList(
      '/api/v1/mobile/me/shifts?$query',
    );

    return response
        .map(
          (item) => EmployeeShift.fromJson(
            item as Map<String, dynamic>,
          ),
        )
        .toList(growable: false);
  }

  Future<EmployeeShift> getMyShiftById(
    String shiftId,
  ) async {
    final response = await _apiClient.get(
      '/api/v1/mobile/me/shifts/$shiftId',
    );

    return EmployeeShift.fromJson(response);
  }

  /// Confirms the exact currently-published Shift revision.
  Future<EmployeeShift> confirmShift(
    String shiftId,
  ) async {
    final response = await _apiClient.post(
      '/api/v1/mobile/me/shifts/$shiftId/confirm',
    );

    return EmployeeShift.fromJson(response);
  }

  /// Records Clock In using the authoritative server time.
  Future<EmployeeShift> clockIn(
    String shiftId,
  ) async {
    final response = await _apiClient.post(
      '/api/v1/mobile/me/shifts/$shiftId/clock-in',
    );

    return EmployeeShift.fromJson(response);
  }

  /// Starts one scheduled break using authoritative server time.
  Future<EmployeeShift> clockInBreak({
    required String shiftId,
    required String breakId,
  }) async {
    final response = await _apiClient.post(
      '/api/v1/mobile/me/shifts/$shiftId/breaks/$breakId/clock-in',
    );

    return EmployeeShift.fromJson(response);
  }

  /// Ends one active break using authoritative server time.
  Future<EmployeeShift> clockOutBreak({
    required String shiftId,
    required String breakId,
  }) async {
    final response = await _apiClient.post(
      '/api/v1/mobile/me/shifts/$shiftId/breaks/$breakId/clock-out',
    );

    return EmployeeShift.fromJson(response);
  }

  /// Records Clock Out using the authoritative server time.
  Future<EmployeeShift> clockOut(
    String shiftId,
  ) async {
    final response = await _apiClient.post(
      '/api/v1/mobile/me/shifts/$shiftId/clock-out',
    );

    return EmployeeShift.fromJson(response);
  }

  /// LocalDateTime on the backend intentionally has no timezone suffix.
  String _toBackendLocalDateTime(DateTime value) {
    final local = value.toLocal();
    return local.toIso8601String();
  }
}
