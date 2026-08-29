import '../../../core/api/api_client.dart';
import '../../dar/models/dar_entry.dart';
import '../../incidents/models/incident_report.dart';
import '../../patrols/models/shift_patrol.dart';
import '../../tasks/models/shift_task.dart';
import '../models/employee_post_order.dart';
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

  /// Loads the current ACTIVE Post Orders for this owned active Shift.
  Future<List<EmployeePostOrder>> getPostOrders(
    String shiftId,
  ) async {
    final response = await _apiClient.getList(
      '/api/v1/mobile/me/shifts/$shiftId/post-orders',
    );

    return response
        .map(
          (item) => EmployeePostOrder.fromJson(
            item as Map<String, dynamic>,
          ),
        )
        .toList(growable: false);
  }

  /// Records acknowledgement against one exact immutable Post Order version.
  Future<EmployeePostOrder> acknowledgePostOrder({
    required String shiftId,
    required String versionId,
  }) async {
    final response = await _apiClient.post(
      '/api/v1/mobile/me/shifts/$shiftId/post-orders/$versionId/acknowledge',
    );

    return EmployeePostOrder.fromJson(
      response,
    );
  }

  /// Downloads the PDF through the authenticated mobile endpoint.
  Future<List<int>> downloadPostOrderPdf({
    required String shiftId,
    required String versionId,
  }) async {
    return _apiClient.getBytes(
      '/api/v1/mobile/me/shifts/$shiftId/post-orders/$versionId/file',
    );
  }

  /// Loads the complete DAR history for one owned Shift.
  Future<List<DarEntry>> getDarEntries(
    String shiftId,
  ) async {
    final response = await _apiClient.getList(
      '/api/v1/mobile/me/shifts/$shiftId/dar',
    );

    return response
        .map(
          (item) => DarEntry.fromJson(
            item as Map<String, dynamic>,
          ),
        )
        .toList(growable: false);
  }

  Future<DarEntry> createDarEntry({
    required String shiftId,
    required DarActivityType activityType,
    required DarPriority priority,
    required DateTime occurredAt,
    required String notes,
  }) async {
    final response = await _apiClient.post(
      '/api/v1/mobile/me/shifts/$shiftId/dar',
      body: {
        'activityType': activityType.apiValue,
        'priority': priority.apiValue,
        'occurredAt':
            occurredAt.toUtc().toIso8601String(),
        'notes': notes.trim(),
      },
    );

    return DarEntry.fromJson(response);
  }

  Future<DarEntry> updateDarEntry({
    required String shiftId,
    required String entryId,
    required DarActivityType activityType,
    required DarPriority priority,
    required DateTime occurredAt,
    required String notes,
  }) async {
    final response = await _apiClient.put(
      '/api/v1/mobile/me/shifts/$shiftId/dar/$entryId',
      body: {
        'activityType': activityType.apiValue,
        'priority': priority.apiValue,
        'occurredAt':
            occurredAt.toUtc().toIso8601String(),
        'notes': notes.trim(),
      },
    );

    return DarEntry.fromJson(response);
  }

  Future<DarAttachment> uploadDarAttachment({
    required String shiftId,
    required String entryId,
    required DarPendingAttachment attachment,
  }) async {
    final response = await _apiClient.uploadFile(
      '/api/v1/mobile/me/shifts/$shiftId/dar/$entryId/attachments',
      filePath: attachment.path,
      fileName: attachment.fileName,
      mimeType: attachment.mimeType,
    );

    return DarAttachment.fromJson(
      response,
    );
  }

  Future<void> deleteDarAttachment({
    required String shiftId,
    required String entryId,
    required String attachmentId,
  }) {
    return _apiClient.delete(
      '/api/v1/mobile/me/shifts/$shiftId/dar/$entryId/attachments/$attachmentId',
    );
  }

  Future<List<int>> downloadDarAttachment({
    required String shiftId,
    required String entryId,
    required String attachmentId,
  }) {
    return _apiClient.getBytes(
      '/api/v1/mobile/me/shifts/$shiftId/dar/$entryId/attachments/$attachmentId/file',
      accept: '*/*',
    );
  }


  /// Loads Incident Reports for one owned Shift.
  Future<List<IncidentReport>> getIncidentReports(
    String shiftId,
  ) async {
    final response = await _apiClient.getList(
      '/api/v1/mobile/me/shifts/$shiftId/incident-reports',
    );

    return response
        .map(
          (item) => IncidentReport.fromJson(
            item as Map<String, dynamic>,
          ),
        )
        .toList(growable: false);
  }

  Future<IncidentReport> createIncidentReport({
    required String shiftId,
    required IncidentType incidentType,
    required IncidentSeverity severity,
    required DateTime occurredAt,
    required String? locationDetails,
    required String? personsInvolved,
    required String description,
    required String? actionTaken,
  }) async {
    final response = await _apiClient.post(
      '/api/v1/mobile/me/shifts/$shiftId/incident-reports',
      body: {
        'incidentType': incidentType.apiValue,
        'severity': severity.apiValue,
        'occurredAt':
            occurredAt.toUtc().toIso8601String(),
        'locationDetails':
            locationDetails?.trim(),
        'personsInvolved':
            personsInvolved?.trim(),
        'description': description.trim(),
        'actionTaken':
            actionTaken?.trim(),
      },
    );

    return IncidentReport.fromJson(response);
  }

  Future<IncidentReport> updateIncidentReport({
    required String shiftId,
    required String reportId,
    required IncidentType incidentType,
    required IncidentSeverity severity,
    required DateTime occurredAt,
    required String? locationDetails,
    required String? personsInvolved,
    required String description,
    required String? actionTaken,
  }) async {
    final response = await _apiClient.put(
      '/api/v1/mobile/me/shifts/$shiftId/incident-reports/$reportId',
      body: {
        'incidentType': incidentType.apiValue,
        'severity': severity.apiValue,
        'occurredAt':
            occurredAt.toUtc().toIso8601String(),
        'locationDetails':
            locationDetails?.trim(),
        'personsInvolved':
            personsInvolved?.trim(),
        'description': description.trim(),
        'actionTaken':
            actionTaken?.trim(),
      },
    );

    return IncidentReport.fromJson(response);
  }

  Future<IncidentReport> submitIncidentReport({
    required String shiftId,
    required String reportId,
  }) async {
    final response = await _apiClient.post(
      '/api/v1/mobile/me/shifts/$shiftId/incident-reports/$reportId/submit',
    );

    return IncidentReport.fromJson(response);
  }

  Future<IncidentAttachment> uploadIncidentAttachment({
    required String shiftId,
    required String reportId,
    required IncidentPendingAttachment attachment,
  }) async {
    final response = await _apiClient.uploadFile(
      '/api/v1/mobile/me/shifts/$shiftId/incident-reports/$reportId/attachments',
      filePath: attachment.path,
      fileName: attachment.fileName,
      mimeType: attachment.mimeType,
    );

    return IncidentAttachment.fromJson(
      response,
    );
  }

  Future<void> deleteIncidentAttachment({
    required String shiftId,
    required String reportId,
    required String attachmentId,
  }) {
    return _apiClient.delete(
      '/api/v1/mobile/me/shifts/$shiftId/incident-reports/$reportId/attachments/$attachmentId',
    );
  }

  Future<List<int>> downloadIncidentAttachment({
    required String shiftId,
    required String reportId,
    required String attachmentId,
  }) {
    return _apiClient.getBytes(
      '/api/v1/mobile/me/shifts/$shiftId/incident-reports/$reportId/attachments/$attachmentId/file',
      accept: '*/*',
    );
  }


  /// Loads tasks assigned to one employee-owned Shift.
  Future<List<ShiftTask>> getShiftTasks(
    String shiftId,
  ) async {
    final response = await _apiClient.getList(
      '/api/v1/mobile/me/shifts/$shiftId/tasks',
    );

    return response
        .map(
          (item) => ShiftTask.fromJson(
            item as Map<String, dynamic>,
          ),
        )
        .toList(growable: false);
  }

  /// Marks one Shift task completed or reopens it.
  Future<ShiftTask> setShiftTaskCompleted({
    required String shiftId,
    required String taskId,
    required bool completed,
  }) async {
    final action =
        completed
            ? 'complete'
            : 'reopen';

    final response =
        await _apiClient.post(
      '/api/v1/mobile/me/shifts/$shiftId/tasks/$taskId/$action',
    );

    return ShiftTask.fromJson(
      response,
    );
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
  /// Loads Patrol snapshots assigned to one employee-owned Shift.
  Future<List<ShiftPatrol>> getShiftPatrols(String shiftId) async {
    final response = await _apiClient.getList(
      '/api/v1/mobile/me/shifts/$shiftId/patrols',
    );
    return response.map((item) => ShiftPatrol.fromJson(
      item as Map<String, dynamic>,
    )).toList(growable: false);
  }

  /// Starts a Patrol. startedAt is generated by the backend.
  Future<ShiftPatrol> startShiftPatrol({
    required String shiftId,
    required String patrolId,
  }) async {
    final response = await _apiClient.post(
      '/api/v1/mobile/me/shifts/$shiftId/patrols/$patrolId/start',
    );
    return ShiftPatrol.fromJson(response);
  }

  /// Completes one checkpoint. completedAt is generated by the backend.
  Future<ShiftPatrol> completeShiftPatrolCheckpoint({
    required String shiftId,
    required String patrolId,
    required String checkpointId,
  }) async {
    final response = await _apiClient.post(
      '/api/v1/mobile/me/shifts/$shiftId/patrols/$patrolId/checkpoints/$checkpointId/complete',
    );
    return ShiftPatrol.fromJson(response);
  }

  Future<ShiftPatrol> completeShiftPatrol({
    required String shiftId,
    required String patrolId,
  }) async {
    final response = await _apiClient.post(
      '/api/v1/mobile/me/shifts/$shiftId/patrols/$patrolId/complete',
    );
    return ShiftPatrol.fromJson(response);
  }

}
