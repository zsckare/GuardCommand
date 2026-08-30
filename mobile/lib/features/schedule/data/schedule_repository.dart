import '../../../core/api/api_client.dart';
import '../../../core/api/api_exception.dart';
import '../../../core/offline/connectivity/connectivity_controller.dart';
import '../../../core/offline/database/app_database.dart';
import '../../../core/offline/sync/offline_mutation_queue.dart';
import '../../../core/offline/sync/sync_operation.dart';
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
    required AppDatabase database,
    required ConnectivityController connectivityController,
    required OfflineMutationQueue mutationQueue,
  })  : _apiClient = apiClient,
        _database = database,
        _connectivityController = connectivityController,
        _mutationQueue = mutationQueue;

  final ApiClient _apiClient;
  final AppDatabase _database;
  final ConnectivityController _connectivityController;
  final OfflineMutationQueue _mutationQueue;

  static const _postOrdersResource = 'post_orders';
  static const _tasksResource = 'tasks';
  static const _patrolsResource = 'patrols';
  static const _darResource = 'dar';
  static const _incidentReportsResource = 'incident_reports';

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

    try {
      final response = await _apiClient.getList(
        '/api/v1/mobile/me/shifts?$query',
      );

      final payloads = response
          .map((item) => item as Map<String, dynamic>)
          .toList(growable: false);

      // Cache only after a successful server response. A backend validation or
      // authentication error must never be disguised as offline data.
      await _database.cacheShifts(
        from: from,
        to: to,
        payloads: payloads,
      );

      return payloads
          .map(EmployeeShift.fromJson)
          .toList(growable: false);
    } on ApiException catch (error) {
      if (error.statusCode != 0) {
        rethrow;
      }

      // statusCode 0 is ApiClient's normalized transport/network failure.
      // In that one case we can safely fall back to the last server snapshot.
      final cached = await _database.getCachedShifts(
        from: from,
        to: to,
      );

      if (cached.isEmpty) {
        rethrow;
      }

      return cached
          .map(EmployeeShift.fromJson)
          .toList(growable: false);
    }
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
    final payloads = await _getCachedShiftResource(
      shiftId: shiftId,
      resourceType: _postOrdersResource,
      path: '/api/v1/mobile/me/shifts/$shiftId/post-orders',
    );

    return payloads
        .map(EmployeePostOrder.fromJson)
        .toList(growable: false);
  }

  /// Acknowledges a Post Order online, or queues it after a transport failure.
  Future<EmployeePostOrder> acknowledgePostOrder({
    required String shiftId,
    required EmployeePostOrder postOrder,
  }) async {
    final path =
        '/api/v1/mobile/me/shifts/$shiftId/post-orders/${postOrder.versionId}/acknowledge';

    if (_connectivityController.isOffline) {
      await _mutationQueue.enqueue(
        type: SyncOperationType.acknowledgePostOrder,
        shiftId: shiftId,
        entityId: postOrder.versionId,
        method: 'POST',
        path: path,
      );

      final optimistic = _optimisticAcknowledgedPostOrder(postOrder);
      await _cachePostOrder(shiftId, optimistic);
      return optimistic;
    }

    try {
      final response = await _apiClient.post(path);
      final updated = EmployeePostOrder.fromJson(response);
      await _cachePostOrder(shiftId, updated);
      return updated;
    } on ApiException catch (error) {
      if (error.statusCode != 0) rethrow;

      await _mutationQueue.enqueue(
        type: SyncOperationType.acknowledgePostOrder,
        shiftId: shiftId,
        entityId: postOrder.versionId,
        method: 'POST',
        path: path,
      );

      final optimistic = _optimisticAcknowledgedPostOrder(postOrder);
      await _cachePostOrder(shiftId, optimistic);
      return optimistic;
    }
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
    final payloads = await _getCachedShiftResource(
      shiftId: shiftId,
      resourceType: _darResource,
      path: '/api/v1/mobile/me/shifts/$shiftId/dar',
    );

    return payloads
        .map(DarEntry.fromJson)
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
    final payloads = await _getCachedShiftResource(
      shiftId: shiftId,
      resourceType: _incidentReportsResource,
      path: '/api/v1/mobile/me/shifts/$shiftId/incident-reports',
    );

    return payloads
        .map(IncidentReport.fromJson)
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
    final payloads = await _getCachedShiftResource(
      shiftId: shiftId,
      resourceType: _tasksResource,
      path: '/api/v1/mobile/me/shifts/$shiftId/tasks',
    );

    return payloads
        .map(ShiftTask.fromJson)
        .toList(growable: false);
  }

  /// Completes/reopens a Task online, with a durable offline fallback.
  Future<ShiftTask> setShiftTaskCompleted({
    required String shiftId,
    required ShiftTask task,
    required bool completed,
  }) async {
    final action = completed ? 'complete' : 'reopen';
    final path =
        '/api/v1/mobile/me/shifts/$shiftId/tasks/${task.id}/$action';

    if (_connectivityController.isOffline) {
      await _mutationQueue.enqueue(
        type: completed
            ? SyncOperationType.completeTask
            : SyncOperationType.reopenTask,
        shiftId: shiftId,
        entityId: task.id,
        method: 'POST',
        path: path,
      );

      final optimistic = _optimisticTask(task, completed: completed);
      await _cacheTask(shiftId, optimistic);
      return optimistic;
    }

    try {
      final response = await _apiClient.post(path);
      final updated = ShiftTask.fromJson(response);
      await _cacheTask(shiftId, updated);
      return updated;
    } on ApiException catch (error) {
      if (error.statusCode != 0) rethrow;

      await _mutationQueue.enqueue(
        type: completed
            ? SyncOperationType.completeTask
            : SyncOperationType.reopenTask,
        shiftId: shiftId,
        entityId: task.id,
        method: 'POST',
        path: path,
      );

      final optimistic = _optimisticTask(task, completed: completed);
      await _cacheTask(shiftId, optimistic);
      return optimistic;
    }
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

  /// Executes one operational GET with a last-known-good SQLite fallback.
  ///
  /// Only transport failures (ApiException statusCode == 0) may use the cache.
  /// Authentication, authorization, validation and server errors still surface.
  Future<List<Map<String, dynamic>>> _getCachedShiftResource({
    required String shiftId,
    required String resourceType,
    required String path,
  }) async {
    try {
      final response = await _apiClient.getList(path);
      final payloads = response
          .map((item) => item as Map<String, dynamic>)
          .toList(growable: false);

      await _database.cacheShiftResource(
        shiftId: shiftId,
        resourceType: resourceType,
        payloads: payloads,
      );

      return payloads;
    } on ApiException catch (error) {
      if (error.statusCode != 0) {
        rethrow;
      }

      final cached = await _database.getCachedShiftResource(
        shiftId: shiftId,
        resourceType: resourceType,
      );

      if (cached == null) {
        rethrow;
      }

      return cached;
    }
  }

  /// LocalDateTime on the backend intentionally has no timezone suffix.
  String _toBackendLocalDateTime(DateTime value) {
    final local = value.toLocal();
    return local.toIso8601String();
  }
  /// Loads Patrol snapshots assigned to one employee-owned Shift.
  Future<List<ShiftPatrol>> getShiftPatrols(String shiftId) async {
    final payloads = await _getCachedShiftResource(
      shiftId: shiftId,
      resourceType: _patrolsResource,
      path: '/api/v1/mobile/me/shifts/$shiftId/patrols',
    );

    return payloads
        .map(ShiftPatrol.fromJson)
        .toList(growable: false);
  }

  /// Starts a Patrol. The local timestamp is only optimistic; after replay
  /// the server response replaces it with the authoritative timestamp.
  Future<ShiftPatrol> startShiftPatrol({
    required String shiftId,
    required ShiftPatrol patrol,
  }) {
    return _runQueueablePatrolMutation(
      shiftId: shiftId,
      patrol: patrol,
      type: SyncOperationType.startPatrol,
      entityId: patrol.id,
      path: '/api/v1/mobile/me/shifts/$shiftId/patrols/${patrol.id}/start',
      optimistic: () => _optimisticStartedPatrol(patrol),
    );
  }

  Future<ShiftPatrol> completeShiftPatrolCheckpoint({
    required String shiftId,
    required ShiftPatrol patrol,
    required ShiftPatrolCheckpoint checkpoint,
  }) {
    return _runQueueablePatrolMutation(
      shiftId: shiftId,
      patrol: patrol,
      type: SyncOperationType.completePatrolCheckpoint,
      entityId: checkpoint.id,
      path:
          '/api/v1/mobile/me/shifts/$shiftId/patrols/${patrol.id}/checkpoints/${checkpoint.id}/complete',
      optimistic: () => _optimisticCompletedCheckpoint(
        patrol,
        checkpoint.id,
      ),
    );
  }

  Future<ShiftPatrol> completeShiftPatrol({
    required String shiftId,
    required ShiftPatrol patrol,
  }) {
    return _runQueueablePatrolMutation(
      shiftId: shiftId,
      patrol: patrol,
      type: SyncOperationType.completePatrol,
      entityId: patrol.id,
      path: '/api/v1/mobile/me/shifts/$shiftId/patrols/${patrol.id}/complete',
      optimistic: () => _optimisticCompletedPatrol(patrol),
    );
  }

  Future<ShiftPatrol> _runQueueablePatrolMutation({
    required String shiftId,
    required ShiftPatrol patrol,
    required SyncOperationType type,
    required String entityId,
    required String path,
    required ShiftPatrol Function() optimistic,
  }) async {
    if (_connectivityController.isOffline) {
      await _mutationQueue.enqueue(
        type: type,
        shiftId: shiftId,
        entityId: entityId,
        method: 'POST',
        path: path,
      );

      final updated = optimistic();
      await _cachePatrol(shiftId, updated);
      return updated;
    }

    try {
      final response = await _apiClient.post(path);
      final updated = ShiftPatrol.fromJson(response);
      await _cachePatrol(shiftId, updated);
      return updated;
    } on ApiException catch (error) {
      if (error.statusCode != 0) rethrow;

      await _mutationQueue.enqueue(
        type: type,
        shiftId: shiftId,
        entityId: entityId,
        method: 'POST',
        path: path,
      );

      final updated = optimistic();
      await _cachePatrol(shiftId, updated);
      return updated;
    }
  }

  /// Keeps the read cache aligned with optimistic/server mutation results.
  ///
  /// This is important across app restarts: the queue survives in SQLite, so
  /// the cached UI snapshot must reflect the same pending mutation.
  Future<void> _replaceCachedResourceItem({
    required String shiftId,
    required String resourceType,
    required bool Function(Map<String, dynamic>) matches,
    required Map<String, dynamic> replacement,
  }) async {
    final cached = await _database.getCachedShiftResource(
      shiftId: shiftId,
      resourceType: resourceType,
    );

    if (cached == null) return;

    var replaced = false;
    final next = cached.map((item) {
      if (!matches(item)) return item;
      replaced = true;
      return replacement;
    }).toList(growable: true);

    if (!replaced) {
      next.add(replacement);
    }

    await _database.cacheShiftResource(
      shiftId: shiftId,
      resourceType: resourceType,
      payloads: next,
    );
  }

  Future<void> _cachePostOrder(
    String shiftId,
    EmployeePostOrder value,
  ) {
    return _replaceCachedResourceItem(
      shiftId: shiftId,
      resourceType: _postOrdersResource,
      matches: (item) => item['versionId'] == value.versionId,
      replacement: _postOrderToJson(value),
    );
  }

  Future<void> _cacheTask(
    String shiftId,
    ShiftTask value,
  ) {
    return _replaceCachedResourceItem(
      shiftId: shiftId,
      resourceType: _tasksResource,
      matches: (item) => item['id'] == value.id,
      replacement: _taskToJson(value),
    );
  }

  Future<void> _cachePatrol(
    String shiftId,
    ShiftPatrol value,
  ) {
    return _replaceCachedResourceItem(
      shiftId: shiftId,
      resourceType: _patrolsResource,
      matches: (item) => item['id'] == value.id,
      replacement: _patrolToJson(value),
    );
  }

  Map<String, dynamic> _postOrderToJson(EmployeePostOrder value) => {
        'id': value.id,
        'title': value.title,
        'versionId': value.versionId,
        'versionNumber': value.versionNumber,
        'originalFileName': value.originalFileName,
        'fileSizeBytes': value.fileSizeBytes,
        'publishedAt': value.publishedAt.toIso8601String(),
        'notes': value.notes,
        'acknowledgedAt': value.acknowledgedAt?.toIso8601String(),
      };

  Map<String, dynamic> _taskToJson(ShiftTask value) => {
        'id': value.id,
        'shiftId': value.shiftId,
        'title': value.title,
        'instructions': value.instructions,
        'sortOrder': value.sortOrder,
        'dueAt': value.dueAt?.toIso8601String(),
        'status': value.status.isCompleted ? 'COMPLETED' : 'PENDING',
        'completedAt': value.completedAt?.toIso8601String(),
        'completedByEmployeeId': value.completedByEmployeeId,
        'createdAt': value.createdAt.toIso8601String(),
        'updatedAt': value.updatedAt.toIso8601String(),
      };

  Map<String, dynamic> _patrolToJson(ShiftPatrol value) => {
        'id': value.id,
        'shiftId': value.shiftId,
        'sourcePatrolTemplateId': value.sourcePatrolTemplateId,
        'name': value.name,
        'description': value.description,
        'scheduledAt': value.scheduledAt?.toIso8601String(),
        'status': value.status.isCompleted
            ? 'COMPLETED'
            : value.status.isInProgress
                ? 'IN_PROGRESS'
                : 'PENDING',
        'startedAt': value.startedAt?.toIso8601String(),
        'completedAt': value.completedAt?.toIso8601String(),
        'checkpoints': value.checkpoints
            .map(
              (checkpoint) => {
                'id': checkpoint.id,
                'name': checkpoint.name,
                'instructions': checkpoint.instructions,
                'sortOrder': checkpoint.sortOrder,
                'required': checkpoint.required,
                'status':
                    checkpoint.isCompleted ? 'COMPLETED' : 'PENDING',
                'completedAt': checkpoint.completedAt?.toIso8601String(),
              },
            )
            .toList(growable: false),
        'assignedAt': value.assignedAt.toIso8601String(),
      };

  EmployeePostOrder _optimisticAcknowledgedPostOrder(
    EmployeePostOrder value,
  ) {
    return EmployeePostOrder(
      id: value.id,
      title: value.title,
      versionId: value.versionId,
      versionNumber: value.versionNumber,
      originalFileName: value.originalFileName,
      fileSizeBytes: value.fileSizeBytes,
      publishedAt: value.publishedAt,
      notes: value.notes,
      acknowledgedAt: DateTime.now(),
    );
  }

  ShiftTask _optimisticTask(
    ShiftTask value, {
    required bool completed,
  }) {
    final now = DateTime.now();

    return ShiftTask(
      id: value.id,
      shiftId: value.shiftId,
      title: value.title,
      instructions: value.instructions,
      sortOrder: value.sortOrder,
      dueAt: value.dueAt,
      status: completed ? ShiftTaskStatus.completed : ShiftTaskStatus.pending,
      completedAt: completed ? now : null,
      completedByEmployeeId:
          completed ? value.completedByEmployeeId : null,
      createdAt: value.createdAt,
      updatedAt: now,
    );
  }

  ShiftPatrol _optimisticStartedPatrol(ShiftPatrol value) {
    return ShiftPatrol(
      id: value.id,
      shiftId: value.shiftId,
      sourcePatrolTemplateId: value.sourcePatrolTemplateId,
      name: value.name,
      description: value.description,
      scheduledAt: value.scheduledAt,
      status: ShiftPatrolStatus.inProgress,
      startedAt: value.startedAt ?? DateTime.now(),
      completedAt: value.completedAt,
      checkpoints: value.checkpoints,
      assignedAt: value.assignedAt,
    );
  }

  ShiftPatrol _optimisticCompletedCheckpoint(
    ShiftPatrol value,
    String checkpointId,
  ) {
    final now = DateTime.now();

    final checkpoints = value.checkpoints.map((checkpoint) {
      if (checkpoint.id != checkpointId) return checkpoint;

      return ShiftPatrolCheckpoint(
        id: checkpoint.id,
        name: checkpoint.name,
        instructions: checkpoint.instructions,
        sortOrder: checkpoint.sortOrder,
        required: checkpoint.required,
        status: ShiftPatrolCheckpointStatus.completed,
        completedAt: now,
      );
    }).toList(growable: false);

    return ShiftPatrol(
      id: value.id,
      shiftId: value.shiftId,
      sourcePatrolTemplateId: value.sourcePatrolTemplateId,
      name: value.name,
      description: value.description,
      scheduledAt: value.scheduledAt,
      status: value.status,
      startedAt: value.startedAt,
      completedAt: value.completedAt,
      checkpoints: checkpoints,
      assignedAt: value.assignedAt,
    );
  }

  ShiftPatrol _optimisticCompletedPatrol(ShiftPatrol value) {
    return ShiftPatrol(
      id: value.id,
      shiftId: value.shiftId,
      sourcePatrolTemplateId: value.sourcePatrolTemplateId,
      name: value.name,
      description: value.description,
      scheduledAt: value.scheduledAt,
      status: ShiftPatrolStatus.completed,
      startedAt: value.startedAt,
      completedAt: DateTime.now(),
      checkpoints: value.checkpoints,
      assignedAt: value.assignedAt,
    );
  }

}
