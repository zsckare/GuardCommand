import 'dart:math';

import '../../../core/api/api_client.dart';
import '../../../core/api/api_exception.dart';
import '../../../core/offline/attachments/offline_attachment_store.dart';
import '../../../core/platform/files/local_file_size.dart';
import '../../../core/offline/connectivity/connectivity_controller.dart';
import '../../../core/offline/database/app_database.dart';
import '../../../core/offline/scope/offline_scope_provider.dart';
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
    required OfflineScopeProvider scopeProvider,
    required OfflineAttachmentStore attachmentStore,
  })  : _apiClient = apiClient,
        _database = database,
        _connectivityController = connectivityController,
        _mutationQueue = mutationQueue,
        _scopeProvider = scopeProvider,
        _attachmentStore = attachmentStore;

  final ApiClient _apiClient;
  final AppDatabase _database;
  final ConnectivityController _connectivityController;
  final OfflineMutationQueue _mutationQueue;
  final OfflineScopeProvider _scopeProvider;
  final OfflineAttachmentStore _attachmentStore;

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
      final scopeKey = _scopeProvider.currentScopeKey;
      if (scopeKey != null) {
        await _database.cacheShifts(
          scopeKey: scopeKey,
          from: from,
          to: to,
          payloads: payloads,
        );
      }

      return payloads
          .map(EmployeeShift.fromJson)
          .toList(growable: false);
    } on ApiException catch (error) {
      if (error.statusCode != 0) {
        rethrow;
      }

      // statusCode 0 is ApiClient's normalized transport/network failure.
      // In that one case we can safely fall back to the last server snapshot.
      final scopeKey = _scopeProvider.currentScopeKey;
      if (scopeKey == null) rethrow;

      final cached = await _database.getCachedShifts(
        scopeKey: scopeKey,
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

  /// Creates a DAR entry online or durably queues it when transport is absent.
  ///
  /// The UUID is generated before the POST and sent as clientGeneratedId.
  /// The backend uses that UUID as the resource primary key, making replay
  /// idempotent after a lost response or an offline restart.
  Future<DarEntry> createDarEntry({
    required String shiftId,
    required DarActivityType activityType,
    required DarPriority priority,
    required DateTime occurredAt,
    required String notes,
  }) async {
    final entryId = _newUuidV4();
    final path = '/api/v1/mobile/me/shifts/$shiftId/dar';
    final body = {
      'clientGeneratedId': entryId,
      'activityType': activityType.apiValue,
      'priority': priority.apiValue,
      'occurredAt': occurredAt.toUtc().toIso8601String(),
      'notes': notes.trim(),
    };

    if (_connectivityController.isOffline) {
      await _mutationQueue.enqueue(
        type: SyncOperationType.createDar, shiftId: shiftId, entityId: entryId,
        method: 'POST', path: path, body: body,
      );
      final optimistic = _optimisticDarCreate(id: entryId, activityType: activityType, priority: priority, occurredAt: occurredAt, notes: notes);
      await _cacheDarEntry(shiftId, optimistic);
      return optimistic;
    }

    try {
      final response = await _apiClient.post(path, body: body);
      final created = DarEntry.fromJson(response);
      await _cacheDarEntry(shiftId, created);
      return created;
    } on ApiException catch (error) {
      if (error.statusCode != 0) rethrow;
      await _mutationQueue.enqueue(
        type: SyncOperationType.createDar, shiftId: shiftId, entityId: entryId,
        method: 'POST', path: path, body: body,
      );
      final optimistic = _optimisticDarCreate(id: entryId, activityType: activityType, priority: priority, occurredAt: occurredAt, notes: notes);
      await _cacheDarEntry(shiftId, optimistic);
      return optimistic;
    }
  }

  /// Updates an existing DAR entry online or queues the PUT when transport is
  /// unavailable. Creation remains online-only until backend idempotency exists.
  Future<DarEntry> updateDarEntry({
    required String shiftId,
    required DarEntry existing,
    required DarActivityType activityType,
    required DarPriority priority,
    required DateTime occurredAt,
    required String notes,
  }) async {
    final path =
        '/api/v1/mobile/me/shifts/$shiftId/dar/${existing.id}';
    final body = {
      'activityType': activityType.apiValue,
      'priority': priority.apiValue,
      'occurredAt': occurredAt.toUtc().toIso8601String(),
      'notes': notes.trim(),
    };

    if (_connectivityController.isOffline) {
      await _mutationQueue.enqueue(
        type: SyncOperationType.updateDar,
        shiftId: shiftId,
        entityId: existing.id,
        method: 'PUT',
        path: path,
        body: body,
      );

      final optimistic = _optimisticDarUpdate(
        existing: existing,
        activityType: activityType,
        priority: priority,
        occurredAt: occurredAt,
        notes: notes,
      );
      await _cacheDarEntry(shiftId, optimistic);
      return optimistic;
    }

    try {
      final response = await _apiClient.put(path, body: body);
      final updated = DarEntry.fromJson(response);
      await _cacheDarEntry(shiftId, updated);
      return updated;
    } on ApiException catch (error) {
      if (error.statusCode != 0) rethrow;

      await _mutationQueue.enqueue(
        type: SyncOperationType.updateDar,
        shiftId: shiftId,
        entityId: existing.id,
        method: 'PUT',
        path: path,
        body: body,
      );

      final optimistic = _optimisticDarUpdate(
        existing: existing,
        activityType: activityType,
        priority: priority,
        occurredAt: occurredAt,
        notes: notes,
      );
      await _cacheDarEntry(shiftId, optimistic);
      return optimistic;
    }
  }

  /// Uploads DAR evidence online or queues a durable multipart replay.
  Future<DarAttachment> uploadDarAttachment({
    required String shiftId,
    required String entryId,
    required DarPendingAttachment attachment,
  }) async {
    final attachmentId = _newUuidV4();
    final path =
        '/api/v1/mobile/me/shifts/$shiftId/dar/$entryId/attachments';

    Future<DarAttachment> queueOffline() async {
      if (attachment.bytes != null || attachment.path.isEmpty) {
        throw const ApiException(
          statusCode: 0,
          message: 'This demo requires an internet connection to upload files.',
        );
      }

      final durablePath = await _attachmentStore.persist(
        sourcePath: attachment.path,
        attachmentId: attachmentId,
        originalFileName: attachment.fileName,
      );

      await _mutationQueue.enqueueAttachmentUpload(
        type: SyncOperationType.uploadDarAttachment,
        shiftId: shiftId,
        entityId: entryId,
        path: path,
        attachmentId: attachmentId,
        filePath: durablePath,
        fileName: attachment.fileName,
        mimeType: attachment.mimeType,
      );

      return DarAttachment.fromJson({
        'id': attachmentId,
        'attachmentType':
            attachment.mimeType.startsWith('image/') ? 'PHOTO' : 'FILE',
        'originalFileName': attachment.fileName,
        'mimeType': attachment.mimeType,
        'fileSizeBytes': await localFileSize(durablePath),
        'createdAt': DateTime.now().toUtc().toIso8601String(),
      });
    }

    if (_connectivityController.isOffline) {
      return queueOffline();
    }

    try {
      final response = await _apiClient.uploadFile(
        path,
        filePath: attachment.path,
        fileName: attachment.fileName,
        fileBytes: attachment.bytes,
        mimeType: attachment.mimeType,
        fields: {'clientGeneratedId': attachmentId},
      );
      return DarAttachment.fromJson(response);
    } on ApiException catch (error) {
      if (error.statusCode != 0) rethrow;
      return queueOffline();
    }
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

  /// Creates an Incident DRAFT online or queues it durably while offline.
  /// The local UUID becomes the real server resource ID, so later queued PUTs
  /// can safely reference the DRAFT before the POST has reached the server.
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
    final reportId = _newUuidV4();
    final path = '/api/v1/mobile/me/shifts/$shiftId/incident-reports';
    final body = {
      'clientGeneratedId': reportId,
      'incidentType': incidentType.apiValue,
      'severity': severity.apiValue,
      'occurredAt': occurredAt.toUtc().toIso8601String(),
      'locationDetails': locationDetails?.trim(),
      'personsInvolved': personsInvolved?.trim(),
      'description': description.trim(),
      'actionTaken': actionTaken?.trim(),
    };

    if (_connectivityController.isOffline) {
      await _mutationQueue.enqueue(
        type: SyncOperationType.createIncidentDraft, shiftId: shiftId, entityId: reportId,
        method: 'POST', path: path, body: body,
      );
      final optimistic = _optimisticIncidentCreate(id: reportId, incidentType: incidentType, severity: severity, occurredAt: occurredAt, locationDetails: locationDetails, personsInvolved: personsInvolved, description: description, actionTaken: actionTaken);
      await _cacheIncidentReport(shiftId, optimistic);
      return optimistic;
    }

    try {
      final response = await _apiClient.post(path, body: body);
      final created = IncidentReport.fromJson(response);
      await _cacheIncidentReport(shiftId, created);
      return created;
    } on ApiException catch (error) {
      if (error.statusCode != 0) rethrow;
      await _mutationQueue.enqueue(
        type: SyncOperationType.createIncidentDraft, shiftId: shiftId, entityId: reportId,
        method: 'POST', path: path, body: body,
      );
      final optimistic = _optimisticIncidentCreate(id: reportId, incidentType: incidentType, severity: severity, occurredAt: occurredAt, locationDetails: locationDetails, personsInvolved: personsInvolved, description: description, actionTaken: actionTaken);
      await _cacheIncidentReport(shiftId, optimistic);
      return optimistic;
    }
  }

  /// Updates an existing DRAFT online or queues the PUT during a transport
  /// outage. Creating a new report and submitting remain online-only.
  Future<IncidentReport> updateIncidentReport({
    required String shiftId,
    required IncidentReport existing,
    required IncidentType incidentType,
    required IncidentSeverity severity,
    required DateTime occurredAt,
    required String? locationDetails,
    required String? personsInvolved,
    required String description,
    required String? actionTaken,
  }) async {
    final path =
        '/api/v1/mobile/me/shifts/$shiftId/incident-reports/${existing.id}';
    final body = {
      'incidentType': incidentType.apiValue,
      'severity': severity.apiValue,
      'occurredAt': occurredAt.toUtc().toIso8601String(),
      'locationDetails': locationDetails?.trim(),
      'personsInvolved': personsInvolved?.trim(),
      'description': description.trim(),
      'actionTaken': actionTaken?.trim(),
    };

    if (_connectivityController.isOffline) {
      await _mutationQueue.enqueue(
        type: SyncOperationType.updateIncidentDraft,
        shiftId: shiftId,
        entityId: existing.id,
        method: 'PUT',
        path: path,
        body: body,
      );

      final optimistic = _optimisticIncidentUpdate(
        existing: existing,
        incidentType: incidentType,
        severity: severity,
        occurredAt: occurredAt,
        locationDetails: locationDetails,
        personsInvolved: personsInvolved,
        description: description,
        actionTaken: actionTaken,
      );
      await _cacheIncidentReport(shiftId, optimistic);
      return optimistic;
    }

    try {
      final response = await _apiClient.put(path, body: body);
      final updated = IncidentReport.fromJson(response);
      await _cacheIncidentReport(shiftId, updated);
      return updated;
    } on ApiException catch (error) {
      if (error.statusCode != 0) rethrow;

      await _mutationQueue.enqueue(
        type: SyncOperationType.updateIncidentDraft,
        shiftId: shiftId,
        entityId: existing.id,
        method: 'PUT',
        path: path,
        body: body,
      );

      final optimistic = _optimisticIncidentUpdate(
        existing: existing,
        incidentType: incidentType,
        severity: severity,
        occurredAt: occurredAt,
        locationDetails: locationDetails,
        personsInvolved: personsInvolved,
        description: description,
        actionTaken: actionTaken,
      );
      await _cacheIncidentReport(shiftId, optimistic);
      return optimistic;
    }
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

  /// Uploads Incident evidence online or queues a durable multipart replay.
  Future<IncidentAttachment> uploadIncidentAttachment({
    required String shiftId,
    required String reportId,
    required IncidentPendingAttachment attachment,
  }) async {
    final attachmentId = _newUuidV4();
    final path =
        '/api/v1/mobile/me/shifts/$shiftId/incident-reports/$reportId/attachments';

    Future<IncidentAttachment> queueOffline() async {
      if (attachment.bytes != null || attachment.path.isEmpty) {
        throw const ApiException(
          statusCode: 0,
          message: 'This demo requires an internet connection to upload files.',
        );
      }

      final durablePath = await _attachmentStore.persist(
        sourcePath: attachment.path,
        attachmentId: attachmentId,
        originalFileName: attachment.fileName,
      );

      await _mutationQueue.enqueueAttachmentUpload(
        type: SyncOperationType.uploadIncidentAttachment,
        shiftId: shiftId,
        entityId: reportId,
        path: path,
        attachmentId: attachmentId,
        filePath: durablePath,
        fileName: attachment.fileName,
        mimeType: attachment.mimeType,
      );

      return IncidentAttachment.fromJson({
        'id': attachmentId,
        'attachmentType':
            attachment.mimeType.startsWith('image/') ? 'PHOTO' : 'FILE',
        'originalFileName': attachment.fileName,
        'mimeType': attachment.mimeType,
        'fileSizeBytes': await localFileSize(durablePath),
        'createdAt': DateTime.now().toUtc().toIso8601String(),
      });
    }

    if (_connectivityController.isOffline) {
      return queueOffline();
    }

    try {
      final response = await _apiClient.uploadFile(
        path,
        filePath: attachment.path,
        fileName: attachment.fileName,
        fileBytes: attachment.bytes,
        mimeType: attachment.mimeType,
        fields: {'clientGeneratedId': attachmentId},
      );
      return IncidentAttachment.fromJson(response);
    } on ApiException catch (error) {
      if (error.statusCode != 0) rethrow;
      return queueOffline();
    }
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

  /// Completes/reopens a Task.
  ///
  /// Tasks with execution requirements are intentionally online-only because
  /// photo evidence and server-side validation must remain atomic/authoritative.
  /// Plain legacy Tasks keep the existing durable offline fallback.
  Future<ShiftTask> setShiftTaskCompleted({
    required String shiftId,
    required ShiftTask task,
    required bool completed,
    String? note,
    double? latitude,
    double? longitude,
  }) async {
    final action = completed ? 'complete' : 'reopen';
    final path =
        '/api/v1/mobile/me/shifts/$shiftId/tasks/${task.id}/$action';
    final requiresOnline = completed && task.hasExecutionRequirements;

    Map<String, dynamic>? body;
    if (completed) {
      body = {
        if (note?.trim().isNotEmpty ?? false) 'note': note!.trim(),
        if (latitude != null) 'latitude': latitude,
        if (longitude != null) 'longitude': longitude,
      };
    }

    if (_connectivityController.isOffline && requiresOnline) {
      throw const ApiException(
        statusCode: 0,
        message:
            'This Task requires execution evidence and must be completed online.',
      );
    }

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
      final response = await _apiClient.post(path, body: body);
      final updated = ShiftTask.fromJson(response);
      await _cacheTask(shiftId, updated);
      return updated;
    } on ApiException catch (error) {
      if (error.statusCode != 0 || requiresOnline) rethrow;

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

  /// Uploads Task photo evidence. Evidence uploads are online-only.
  Future<ShiftTaskAttachment> uploadShiftTaskPhoto({
    required String shiftId,
    required String taskId,
    required String filePath,
    required String fileName,
    required String mimeType,
  }) async {
    if (_connectivityController.isOffline) {
      throw const ApiException(
        statusCode: 0,
        message: 'Photo evidence must be uploaded while online.',
      );
    }

    final response = await _apiClient.uploadFile(
      '/api/v1/mobile/me/shifts/$shiftId/tasks/$taskId/attachments',
      filePath: filePath,
      fileName: fileName,
      mimeType: mimeType,
    );
    return ShiftTaskAttachment.fromJson(response);
  }

  Future<List<ShiftTaskAttachment>> getShiftTaskPhotos({
    required String shiftId,
    required String taskId,
  }) async {
    final response = await _apiClient.getList(
      '/api/v1/mobile/me/shifts/$shiftId/tasks/$taskId/attachments',
    );
    return response
        .map((item) => ShiftTaskAttachment.fromJson(
              item as Map<String, dynamic>,
            ))
        .toList(growable: false);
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

      final scopeKey = _scopeProvider.currentScopeKey;
      if (scopeKey != null) {
        await _database.cacheShiftResource(
          scopeKey: scopeKey,
          shiftId: shiftId,
          resourceType: resourceType,
          payloads: payloads,
        );
      }

      return payloads;
    } on ApiException catch (error) {
      if (error.statusCode != 0) {
        rethrow;
      }

      final scopeKey = _scopeProvider.currentScopeKey;
      if (scopeKey == null) rethrow;

      final cached = await _database.getCachedShiftResource(
        scopeKey: scopeKey,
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
    String? note,
    double? latitude,
    double? longitude,
  }) async {
    final path =
        '/api/v1/mobile/me/shifts/$shiftId/patrols/${patrol.id}/checkpoints/${checkpoint.id}/complete';

    if (checkpoint.hasExecutionRequirements && _connectivityController.isOffline) {
      throw const ApiException(
        statusCode: 0,
        message:
            'This checkpoint requires execution evidence and must be completed online.',
      );
    }

    if (!checkpoint.hasExecutionRequirements) {
      return _runQueueablePatrolMutation(
        shiftId: shiftId,
        patrol: patrol,
        type: SyncOperationType.completePatrolCheckpoint,
        entityId: checkpoint.id,
        path: path,
        optimistic: () => _optimisticCompletedCheckpoint(
          patrol,
          checkpoint.id,
        ),
      );
    }

    final response = await _apiClient.post(
      path,
      body: {
        if (note?.trim().isNotEmpty ?? false) 'note': note!.trim(),
        if (latitude != null) 'latitude': latitude,
        if (longitude != null) 'longitude': longitude,
      },
    );
    final updated = ShiftPatrol.fromJson(response);
    await _cachePatrol(shiftId, updated);
    return updated;
  }

  /// Skips one checkpoint. Required checkpoints need a reason on the server.
  Future<ShiftPatrol> skipShiftPatrolCheckpoint({
    required String shiftId,
    required ShiftPatrol patrol,
    required ShiftPatrolCheckpoint checkpoint,
    String? note,
    double? latitude,
    double? longitude,
  }) async {
    if (_connectivityController.isOffline) {
      throw const ApiException(
        statusCode: 0,
        message: 'Skipping a Patrol checkpoint must be done online.',
      );
    }

    final response = await _apiClient.post(
      '/api/v1/mobile/me/shifts/$shiftId/patrols/${patrol.id}/checkpoints/${checkpoint.id}/skip',
      body: {
        if (note?.trim().isNotEmpty ?? false) 'note': note!.trim(),
        if (latitude != null) 'latitude': latitude,
        if (longitude != null) 'longitude': longitude,
      },
    );
    final updated = ShiftPatrol.fromJson(response);
    await _cachePatrol(shiftId, updated);
    return updated;
  }

  Future<ShiftPatrolCheckpointAttachment> uploadShiftPatrolCheckpointPhoto({
    required String shiftId,
    required String patrolId,
    required String checkpointId,
    required String filePath,
    required String fileName,
    required String mimeType,
  }) async {
    if (_connectivityController.isOffline) {
      throw const ApiException(
        statusCode: 0,
        message: 'Photo evidence must be uploaded while online.',
      );
    }

    final response = await _apiClient.uploadFile(
      '/api/v1/mobile/me/shifts/$shiftId/patrols/$patrolId/checkpoints/$checkpointId/attachments',
      filePath: filePath,
      fileName: fileName,
      mimeType: mimeType,
    );
    return ShiftPatrolCheckpointAttachment.fromJson(response);
  }

  Future<List<ShiftPatrolCheckpointAttachment>>
      getShiftPatrolCheckpointPhotos({
    required String shiftId,
    required String patrolId,
    required String checkpointId,
  }) async {
    final response = await _apiClient.getList(
      '/api/v1/mobile/me/shifts/$shiftId/patrols/$patrolId/checkpoints/$checkpointId/attachments',
    );
    return response
        .map((item) => ShiftPatrolCheckpointAttachment.fromJson(
              item as Map<String, dynamic>,
            ))
        .toList(growable: false);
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
    final scopeKey = _scopeProvider.currentScopeKey;
    if (scopeKey == null) return;

    final cached = await _database.getCachedShiftResource(
      scopeKey: scopeKey,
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
      scopeKey: scopeKey,
      shiftId: shiftId,
      resourceType: resourceType,
      payloads: next,
    );
  }

  Future<void> _cacheDarEntry(
    String shiftId,
    DarEntry value,
  ) {
    return _replaceCachedResourceItem(
      shiftId: shiftId,
      resourceType: _darResource,
      matches: (item) => item['id'] == value.id,
      replacement: _darEntryToJson(value),
    );
  }

  Future<void> _cacheIncidentReport(
    String shiftId,
    IncidentReport value,
  ) {
    return _replaceCachedResourceItem(
      shiftId: shiftId,
      resourceType: _incidentReportsResource,
      matches: (item) => item['id'] == value.id,
      replacement: _incidentReportToJson(value),
    );
  }

  Map<String, dynamic> _darEntryToJson(DarEntry value) => {
        'id': value.id,
        'activityType': value.activityType.apiValue,
        'priority': value.priority.apiValue,
        'occurredAt': value.occurredAt.toUtc().toIso8601String(),
        'notes': value.notes,
        'createdAt': value.createdAt.toUtc().toIso8601String(),
        'updatedAt': value.updatedAt.toUtc().toIso8601String(),
        'attachments': value.attachments
            .map(
              (attachment) => {
                'id': attachment.id,
                'attachmentType':
                    attachment.isPhoto ? 'PHOTO' : 'FILE',
                'originalFileName': attachment.originalFileName,
                'mimeType': attachment.mimeType,
                'fileSizeBytes': attachment.fileSizeBytes,
                'createdAt':
                    attachment.createdAt.toUtc().toIso8601String(),
              },
            )
            .toList(growable: false),
      };

  Map<String, dynamic> _incidentReportToJson(
    IncidentReport value,
  ) =>
      {
        'id': value.id,
        'incidentType': value.incidentType.apiValue,
        'severity': value.severity.apiValue,
        'status': value.status.apiValue,
        'occurredAt': value.occurredAt.toUtc().toIso8601String(),
        'locationDetails': value.locationDetails,
        'personsInvolved': value.personsInvolved,
        'description': value.description,
        'actionTaken': value.actionTaken,
        'submittedAt': value.submittedAt?.toUtc().toIso8601String(),
        'createdAt': value.createdAt.toUtc().toIso8601String(),
        'updatedAt': value.updatedAt.toUtc().toIso8601String(),
        'attachments': value.attachments
            .map(
              (attachment) => {
                'id': attachment.id,
                'attachmentType':
                    attachment.attachmentType ==
                            IncidentAttachmentType.photo
                        ? 'PHOTO'
                        : 'FILE',
                'originalFileName': attachment.originalFileName,
                'mimeType': attachment.mimeType,
                'fileSizeBytes': attachment.fileSizeBytes,
                'createdAt':
                    attachment.createdAt.toUtc().toIso8601String(),
              },
            )
            .toList(growable: false),
      };

  DarEntry _optimisticDarCreate({
    required String id, required DarActivityType activityType, required DarPriority priority,
    required DateTime occurredAt, required String notes,
  }) {
    final now = DateTime.now();
    return DarEntry(id: id, activityType: activityType, priority: priority, occurredAt: occurredAt, notes: notes.trim(), createdAt: now, updatedAt: now, attachments: const []);
  }

  IncidentReport _optimisticIncidentCreate({
    required String id, required IncidentType incidentType, required IncidentSeverity severity,
    required DateTime occurredAt, required String? locationDetails, required String? personsInvolved,
    required String description, required String? actionTaken,
  }) {
    final now = DateTime.now();
    return IncidentReport(id: id, incidentType: incidentType, severity: severity, status: IncidentReportStatus.draft, occurredAt: occurredAt, locationDetails: locationDetails?.trim(), personsInvolved: personsInvolved?.trim(), description: description.trim(), actionTaken: actionTaken?.trim(), submittedAt: null, createdAt: now, updatedAt: now, attachments: const []);
  }

  DarEntry _optimisticDarUpdate({
    required DarEntry existing,
    required DarActivityType activityType,
    required DarPriority priority,
    required DateTime occurredAt,
    required String notes,
  }) {
    return DarEntry(
      id: existing.id,
      activityType: activityType,
      priority: priority,
      occurredAt: occurredAt,
      notes: notes.trim(),
      createdAt: existing.createdAt,
      // Provisional only. SyncCoordinator replaces it with server updatedAt.
      updatedAt: DateTime.now(),
      attachments: existing.attachments,
    );
  }

  IncidentReport _optimisticIncidentUpdate({
    required IncidentReport existing,
    required IncidentType incidentType,
    required IncidentSeverity severity,
    required DateTime occurredAt,
    required String? locationDetails,
    required String? personsInvolved,
    required String description,
    required String? actionTaken,
  }) {
    return IncidentReport(
      id: existing.id,
      incidentType: incidentType,
      severity: severity,
      status: existing.status,
      occurredAt: occurredAt,
      locationDetails: locationDetails?.trim(),
      personsInvolved: personsInvolved?.trim(),
      description: description.trim(),
      actionTaken: actionTaken?.trim(),
      submittedAt: existing.submittedAt,
      createdAt: existing.createdAt,
      // Provisional only. The backend remains authoritative after replay.
      updatedAt: DateTime.now(),
      attachments: existing.attachments,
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
      required: value.required,
      requireNote: value.requireNote,
      requirePhoto: value.requirePhoto,
      requireGps: value.requireGps,
      status: completed ? ShiftTaskStatus.completed : ShiftTaskStatus.pending,
      completedAt: completed ? now : null,
      completedByEmployeeId:
          completed ? value.completedByEmployeeId : null,
      completionNote: completed ? value.completionNote : null,
      completionLatitude: completed ? value.completionLatitude : null,
      completionLongitude: completed ? value.completionLongitude : null,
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
        requireNote: checkpoint.requireNote,
        requirePhoto: checkpoint.requirePhoto,
        requireGps: checkpoint.requireGps,
        status: ShiftPatrolCheckpointStatus.completed,
        completedAt: now,
        completionNote: checkpoint.completionNote,
        completionLatitude: checkpoint.completionLatitude,
        completionLongitude: checkpoint.completionLongitude,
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

  /// Generates an RFC 4122 version-4 UUID for an offline resource identity.
  String _newUuidV4() {
    final random = Random.secure();
    final bytes = List<int>.generate(16, (_) => random.nextInt(256), growable: false);
    bytes[6] = (bytes[6] & 0x0f) | 0x40;
    bytes[8] = (bytes[8] & 0x3f) | 0x80;
    String hex(int value) => value.toRadixString(16).padLeft(2, '0');
    return '${bytes.sublist(0, 4).map(hex).join()}-'
        '${bytes.sublist(4, 6).map(hex).join()}-'
        '${bytes.sublist(6, 8).map(hex).join()}-'
        '${bytes.sublist(8, 10).map(hex).join()}-'
        '${bytes.sublist(10, 16).map(hex).join()}';
  }

}
