import 'dart:io';

import 'package:flutter/foundation.dart';
import 'package:open_filex/open_filex.dart';

import '../../../core/api/api_exception.dart';
import '../../dar/models/dar_entry.dart';
import '../../incidents/models/incident_report.dart';
import '../../patrols/models/shift_patrol.dart';
import '../../tasks/models/shift_task.dart';
import '../data/schedule_repository.dart';
import '../models/employee_post_order.dart';
import '../models/employee_shift.dart';

/// Observable state shared by Home, Schedule and My Shift.
///
/// Comparable concepts:
/// - Android/Kotlin: a shared ViewModel.
/// - SwiftUI: an ObservableObject shared by several screens.
class ScheduleController extends ChangeNotifier {
  ScheduleController({
    required ScheduleRepository scheduleRepository,
  }) : _scheduleRepository = scheduleRepository;

  final ScheduleRepository _scheduleRepository;

  bool _isLoading = false;
  bool _hasLoaded = false;
  String? _errorMessage;
  List<EmployeeShift> _shifts = const [];

  bool _isClockActionLoading = false;
  String? _clockActionErrorMessage;

  bool _isConfirmationLoading = false;
  String? _confirmationErrorMessage;

  /*
   * Post Orders are cached per Shift. They are deliberately not embedded in
   * EmployeeShift because they are operational data loaded only after Clock In.
   */
  final Map<String, List<EmployeePostOrder>>
      _postOrdersByShift = {};

  final Set<String> _postOrdersLoading =
      <String>{};

  final Set<String> _postOrderActionsLoading =
      <String>{};

  final Map<String, String>
      _postOrdersErrors = {};


  /*
   * DAR is cached per Shift just like Post Orders. It stays separate from the
   * Shift DTO because it is a potentially large operational timeline.
   */
  final Map<String, List<DarEntry>>
      _darEntriesByShift = {};

  final Set<String> _darLoading =
      <String>{};

  final Set<String> _darActionsLoading =
      <String>{};

  final Map<String, String>
      _darErrors = {};

  /*
   * Incident Reports have their own Shift-scoped cache.
   *
   * Keeping this separate from EmployeeShift prevents a potentially large
   * report/evidence history from bloating every schedule refresh.
   */
  final Map<String, List<IncidentReport>>
      _incidentReportsByShift = {};

  final Set<String> _incidentReportsLoading =
      <String>{};

  final Set<String> _incidentReportActionsLoading =
      <String>{};

  final Map<String, String>
      _incidentReportErrors = {};

  /*
   * Shift Tasks are cached per Shift. Their completion state is operational
   * data and is updated independently from the Shift DTO/version.
   */
  final Map<String, List<ShiftTask>>
      _shiftTasksByShift = {};

  final Set<String> _shiftTasksLoading =
      <String>{};

  final Set<String> _shiftTaskActionsLoading =
      <String>{};

  final Map<String, String>
      _shiftTaskErrors = {};

  /// Shift-scoped Patrol execution state, kept separate from EmployeeShift.
  final Map<String, List<ShiftPatrol>> _shiftPatrolsByShift = {};
  final Set<String> _shiftPatrolsLoading = <String>{};
  final Set<String> _shiftPatrolActionsLoading = <String>{};
  final Map<String, String> _shiftPatrolErrors = {};

  bool get isLoading => _isLoading;
  bool get hasLoaded => _hasLoaded;
  String? get errorMessage => _errorMessage;
  List<EmployeeShift> get shifts => _shifts;

  bool get isClockActionLoading => _isClockActionLoading;
  String? get clockActionErrorMessage => _clockActionErrorMessage;

  bool get isConfirmationLoading =>
      _isConfirmationLoading;

  String? get confirmationErrorMessage =>
      _confirmationErrorMessage;

  List<ShiftPatrol> shiftPatrolsFor(String shiftId) =>
      _shiftPatrolsByShift[shiftId] ?? const [];

  bool isShiftPatrolsLoading(String shiftId) =>
      _shiftPatrolsLoading.contains(shiftId);

  bool isShiftPatrolActionLoading(String patrolId) =>
      _shiftPatrolActionsLoading.contains(patrolId);

  String? shiftPatrolsError(String shiftId) =>
      _shiftPatrolErrors[shiftId];

  List<EmployeePostOrder> postOrdersFor(
    String shiftId,
  ) =>
      _postOrdersByShift[shiftId] ??
      const [];

  bool isPostOrdersLoading(
    String shiftId,
  ) =>
      _postOrdersLoading.contains(
        shiftId,
      );

  bool isPostOrderActionLoading(
    String versionId,
  ) =>
      _postOrderActionsLoading.contains(
        versionId,
      );

  String? postOrdersError(
    String shiftId,
  ) =>
      _postOrdersErrors[shiftId];


  List<DarEntry> darEntriesFor(
    String shiftId,
  ) =>
      _darEntriesByShift[shiftId] ??
      const [];

  bool isDarLoading(
    String shiftId,
  ) =>
      _darLoading.contains(
        shiftId,
      );

  bool isDarActionLoading(
    String key,
  ) =>
      _darActionsLoading.contains(
        key,
      );

  String? darError(
    String shiftId,
  ) =>
      _darErrors[shiftId];

  List<IncidentReport> incidentReportsFor(
    String shiftId,
  ) =>
      _incidentReportsByShift[shiftId] ??
      const [];

  bool isIncidentReportsLoading(
    String shiftId,
  ) =>
      _incidentReportsLoading.contains(
        shiftId,
      );

  bool isIncidentReportActionLoading(
    String key,
  ) =>
      _incidentReportActionsLoading.contains(
        key,
      );

  String? incidentReportsError(
    String shiftId,
  ) =>
      _incidentReportErrors[shiftId];

  List<ShiftTask> shiftTasksFor(
    String shiftId,
  ) =>
      _shiftTasksByShift[shiftId] ??
      const [];

  bool isShiftTasksLoading(
    String shiftId,
  ) =>
      _shiftTasksLoading.contains(
        shiftId,
      );

  bool isShiftTaskActionLoading(
    String taskId,
  ) =>
      _shiftTaskActionsLoading.contains(
        taskId,
      );

  String? shiftTasksError(
    String shiftId,
  ) =>
      _shiftTaskErrors[shiftId];

  /// Loads the previous 14 days plus the next 60 days.
  Future<void> load() async {
    _isLoading = true;
    _errorMessage = null;
    notifyListeners();

    final now = DateTime.now();
    final from = DateTime(
      now.year,
      now.month,
      now.day,
    ).subtract(const Duration(days: 14));
    final to = DateTime(
      now.year,
      now.month,
      now.day,
    ).add(const Duration(days: 61));

    try {
      final result = await _scheduleRepository.getMyShifts(
        from: from,
        to: to,
      );

      _shifts = [...result]
        ..sort(
          (a, b) => a.startLocalDateTime.compareTo(
            b.startLocalDateTime,
          ),
        );

      _hasLoaded = true;
    } on ApiException catch (error) {
      _errorMessage = error.message;
    } catch (_) {
      _errorMessage =
          'Unable to load your schedule. Please try again.';
    } finally {
      _isLoading = false;
      notifyListeners();
    }
  }

  Future<void> refresh() => load();

  /// Confirms the exact current Shift revision.
  Future<bool> confirmShift(
    EmployeeShift shift,
  ) async {
    if (_isConfirmationLoading || shift.isConfirmed) {
      return false;
    }

    _isConfirmationLoading = true;
    _confirmationErrorMessage = null;
    notifyListeners();

    try {
      final updatedShift =
          await _scheduleRepository.confirmShift(
        shift.id,
      );

      _replaceShift(updatedShift);
      return true;
    } on ApiException catch (error) {
      _confirmationErrorMessage = error.message;
      return false;
    } catch (_) {
      _confirmationErrorMessage =
          'Unable to confirm this shift. Please try again.';
      return false;
    } finally {
      _isConfirmationLoading = false;
      notifyListeners();
    }
  }

  /// Loads current Post Orders for an active Shift.
  Future<void> loadPostOrders(
    EmployeeShift shift, {
    bool force = false,
  }) async {
    if (
      _postOrdersLoading.contains(shift.id) ||
      (!force &&
          _postOrdersByShift.containsKey(
            shift.id,
          ))
    ) {
      return;
    }

    _postOrdersLoading.add(
      shift.id,
    );
    _postOrdersErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      _postOrdersByShift[shift.id] =
          await _scheduleRepository.getPostOrders(
        shift.id,
      );
    } on ApiException catch (error) {
      _postOrdersErrors[shift.id] =
          error.message;
    } catch (_) {
      _postOrdersErrors[shift.id] =
          'Unable to load Post Orders.';
    } finally {
      _postOrdersLoading.remove(
        shift.id,
      );
      notifyListeners();
    }
  }

  /// Acknowledges the exact version currently shown to the employee.
  Future<bool> acknowledgePostOrder({
    required EmployeeShift shift,
    required EmployeePostOrder postOrder,
  }) async {
    if (
      postOrder.isAcknowledged ||
      _postOrderActionsLoading.contains(
        postOrder.versionId,
      )
    ) {
      return false;
    }

    _postOrderActionsLoading.add(
      postOrder.versionId,
    );
    _postOrdersErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      final updated =
          await _scheduleRepository
              .acknowledgePostOrder(
        shiftId: shift.id,
        postOrder: postOrder,
      );

      final current =
          postOrdersFor(
            shift.id,
          );

      _postOrdersByShift[shift.id] =
          current
              .map(
                (item) =>
                    item.versionId ==
                            updated.versionId
                        ? updated
                        : item,
              )
              .toList(
                growable: false,
              );

      return true;
    } on ApiException catch (error) {
      _postOrdersErrors[shift.id] =
          error.message;
      return false;
    } catch (_) {
      _postOrdersErrors[shift.id] =
          'Unable to acknowledge this Post Order.';
      return false;
    } finally {
      _postOrderActionsLoading.remove(
        postOrder.versionId,
      );
      notifyListeners();
    }
  }

  /// Downloads the authenticated PDF to a temporary file and opens the
  /// platform's normal PDF viewer.
  Future<bool> openPostOrderPdf({
    required EmployeeShift shift,
    required EmployeePostOrder postOrder,
  }) async {
    if (
      _postOrderActionsLoading.contains(
        postOrder.versionId,
      )
    ) {
      return false;
    }

    _postOrderActionsLoading.add(
      postOrder.versionId,
    );
    _postOrdersErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      final bytes =
          await _scheduleRepository
              .downloadPostOrderPdf(
        shiftId: shift.id,
        versionId:
            postOrder.versionId,
      );

      final safeName =
          postOrder.originalFileName
              .replaceAll(
                RegExp(
                  r'[^A-Za-z0-9._-]',
                ),
                '_',
              );

      final file =
          File(
        '${Directory.systemTemp.path}/gc_${postOrder.versionId}_$safeName',
      );

      await file.writeAsBytes(
        bytes,
        flush: true,
      );

      final result =
          await OpenFilex.open(
        file.path,
        type: 'application/pdf',
      );

      if (
        result.type !=
        ResultType.done
      ) {
        _postOrdersErrors[shift.id] =
            result.message.isNotEmpty
                ? result.message
                : 'Unable to open the PDF.';
        return false;
      }

      return true;
    } on ApiException catch (error) {
      _postOrdersErrors[shift.id] =
          error.message;
      return false;
    } catch (_) {
      _postOrdersErrors[shift.id] =
          'Unable to open this Post Order PDF.';
      return false;
    } finally {
      _postOrderActionsLoading.remove(
        postOrder.versionId,
      );
      notifyListeners();
    }
  }

  Future<void> loadDar(
    EmployeeShift shift, {
    bool force = false,
  }) async {
    if (
      _darLoading.contains(shift.id) ||
      (!force &&
          _darEntriesByShift.containsKey(
            shift.id,
          ))
    ) {
      return;
    }

    _darLoading.add(
      shift.id,
    );
    _darErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      final result =
          await _scheduleRepository
              .getDarEntries(
        shift.id,
      );

      _darEntriesByShift[shift.id] =
          _sortDar(
        result,
      );
    } on ApiException catch (error) {
      _darErrors[shift.id] =
          error.message;
    } catch (_) {
      _darErrors[shift.id] =
          'Unable to load Daily Activity Report.';
    } finally {
      _darLoading.remove(
        shift.id,
      );
      notifyListeners();
    }
  }

  Future<DarEntry?> saveDarEntry({
    required EmployeeShift shift,
    DarEntry? existing,
    required DarActivityType activityType,
    required DarPriority priority,
    required DateTime occurredAt,
    required String notes,
  }) async {
    final actionKey =
        existing == null
            ? 'dar-create-${shift.id}'
            : 'dar-entry-${existing.id}';

    if (
      _darActionsLoading.contains(
        actionKey,
      )
    ) {
      return null;
    }

    _darActionsLoading.add(
      actionKey,
    );
    _darErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      final saved =
          existing == null
              ? await _scheduleRepository
                  .createDarEntry(
                  shiftId: shift.id,
                  activityType:
                      activityType,
                  priority: priority,
                  occurredAt: occurredAt,
                  notes: notes,
                )
              : await _scheduleRepository
                  .updateDarEntry(
                  shiftId: shift.id,
                  existing: existing,
                  activityType:
                      activityType,
                  priority: priority,
                  occurredAt: occurredAt,
                  notes: notes,
                );

      final current =
          darEntriesFor(
            shift.id,
          );

      final next =
          existing == null
              ? [
                  saved,
                  ...current,
                ]
              : current
                  .map(
                    (item) =>
                        item.id == saved.id
                            ? saved
                            : item,
                  )
                  .toList(
                    growable: false,
                  );

      _darEntriesByShift[shift.id] =
          _sortDar(
        next,
      );

      return saved;
    } on ApiException catch (error) {
      _darErrors[shift.id] =
          error.message;
      return null;
    } catch (_) {
      _darErrors[shift.id] =
          'Unable to save this DAR entry.';
      return null;
    } finally {
      _darActionsLoading.remove(
        actionKey,
      );
      notifyListeners();
    }
  }

  Future<bool> uploadDarAttachment({
    required EmployeeShift shift,
    required DarEntry entry,
    required DarPendingAttachment attachment,
  }) async {
    final key =
        'dar-upload-${entry.id}-${attachment.fileName}';

    if (
      _darActionsLoading.contains(
        key,
      )
    ) {
      return false;
    }

    _darActionsLoading.add(
      key,
    );
    _darErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      final uploaded =
          await _scheduleRepository
              .uploadDarAttachment(
        shiftId: shift.id,
        entryId: entry.id,
        attachment: attachment,
      );

      _replaceDarEntry(
        shiftId: shift.id,
        entry: entry.copyWith(
          attachments: [
            ...entry.attachments,
            uploaded,
          ],
        ),
      );

      return true;
    } on ApiException catch (error) {
      _darErrors[shift.id] =
          error.message;
      return false;
    } catch (_) {
      _darErrors[shift.id] =
          'Unable to upload ${attachment.fileName}.';
      return false;
    } finally {
      _darActionsLoading.remove(
        key,
      );
      notifyListeners();
    }
  }

  Future<bool> deleteDarAttachment({
    required EmployeeShift shift,
    required DarEntry entry,
    required DarAttachment attachment,
  }) async {
    final key =
        'dar-delete-${attachment.id}';

    if (
      _darActionsLoading.contains(
        key,
      )
    ) {
      return false;
    }

    _darActionsLoading.add(
      key,
    );
    _darErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      await _scheduleRepository
          .deleteDarAttachment(
        shiftId: shift.id,
        entryId: entry.id,
        attachmentId:
            attachment.id,
      );

      _replaceDarEntry(
        shiftId: shift.id,
        entry: entry.copyWith(
          attachments: entry.attachments
              .where(
                (item) =>
                    item.id !=
                    attachment.id,
              )
              .toList(
                growable: false,
              ),
        ),
      );

      return true;
    } on ApiException catch (error) {
      _darErrors[shift.id] =
          error.message;
      return false;
    } catch (_) {
      _darErrors[shift.id] =
          'Unable to remove this attachment.';
      return false;
    } finally {
      _darActionsLoading.remove(
        key,
      );
      notifyListeners();
    }
  }

  Future<bool> openDarAttachment({
    required EmployeeShift shift,
    required DarEntry entry,
    required DarAttachment attachment,
  }) async {
    final key =
        'dar-open-${attachment.id}';

    if (
      _darActionsLoading.contains(
        key,
      )
    ) {
      return false;
    }

    _darActionsLoading.add(
      key,
    );
    _darErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      final bytes =
          await _scheduleRepository
              .downloadDarAttachment(
        shiftId: shift.id,
        entryId: entry.id,
        attachmentId:
            attachment.id,
      );

      final safeName =
          attachment.originalFileName
              .replaceAll(
                RegExp(
                  r'[^A-Za-z0-9._-]',
                ),
                '_',
              );

      final file =
          File(
        '${Directory.systemTemp.path}/gc_dar_${attachment.id}_$safeName',
      );

      await file.writeAsBytes(
        bytes,
        flush: true,
      );

      final result =
          await OpenFilex.open(
        file.path,
        type: attachment.mimeType,
      );

      if (
        result.type !=
        ResultType.done
      ) {
        _darErrors[shift.id] =
            result.message.isNotEmpty
                ? result.message
                : 'Unable to open the attachment.';
        return false;
      }

      return true;
    } on ApiException catch (error) {
      _darErrors[shift.id] =
          error.message;
      return false;
    } catch (_) {
      _darErrors[shift.id] =
          'Unable to open this attachment.';
      return false;
    } finally {
      _darActionsLoading.remove(
        key,
      );
      notifyListeners();
    }
  }

  List<DarEntry> _sortDar(
    Iterable<DarEntry> values,
  ) {
    final result = [
      ...values,
    ];

    result.sort(
      (a, b) => b.occurredAt.compareTo(
        a.occurredAt,
      ),
    );

    return result;
  }

  void _replaceDarEntry({
    required String shiftId,
    required DarEntry entry,
  }) {
    final current =
        darEntriesFor(
          shiftId,
        )
            .map(
              (item) =>
                  item.id == entry.id
                      ? entry
                      : item,
            )
            .toList(
              growable: false,
            );

    _darEntriesByShift[shiftId] =
        _sortDar(
      current,
    );
  }



  /// Loads Patrols for this employee-owned Shift.
  Future<void> loadShiftPatrols(
    EmployeeShift shift, {
    bool force = false,
  }) async {
    if (_shiftPatrolsLoading.contains(shift.id) ||
        (!force && _shiftPatrolsByShift.containsKey(shift.id))) {
      return;
    }

    _shiftPatrolsLoading.add(shift.id);
    _shiftPatrolErrors.remove(shift.id);
    notifyListeners();

    try {
      final patrols = await _scheduleRepository.getShiftPatrols(shift.id);
      _shiftPatrolsByShift[shift.id] = _sortShiftPatrols(patrols);
    } on ApiException catch (error) {
      _shiftPatrolErrors[shift.id] = error.message;
    } catch (_) {
      _shiftPatrolErrors[shift.id] = 'Unable to load Shift patrols.';
    } finally {
      _shiftPatrolsLoading.remove(shift.id);
      notifyListeners();
    }
  }

  Future<bool> startShiftPatrol({
    required EmployeeShift shift,
    required ShiftPatrol patrol,
  }) => _runShiftPatrolAction(
    shift: shift,
    patrol: patrol,
    action: () => _scheduleRepository.startShiftPatrol(
      shiftId: shift.id, patrol: patrol,
    ),
    fallbackError: 'Unable to start this Patrol.',
  );

  Future<bool> completeShiftPatrolCheckpoint({
    required EmployeeShift shift,
    required ShiftPatrol patrol,
    required ShiftPatrolCheckpoint checkpoint,
    String? note,
    double? latitude,
    double? longitude,
  }) => _runShiftPatrolAction(
    shift: shift,
    patrol: patrol,
    action: () => _scheduleRepository.completeShiftPatrolCheckpoint(
      shiftId: shift.id,
      patrol: patrol,
      checkpoint: checkpoint,
      note: note,
      latitude: latitude,
      longitude: longitude,
    ),
    fallbackError: 'Unable to complete this checkpoint.',
  );

  Future<bool> skipShiftPatrolCheckpoint({
    required EmployeeShift shift,
    required ShiftPatrol patrol,
    required ShiftPatrolCheckpoint checkpoint,
    String? note,
    double? latitude,
    double? longitude,
  }) => _runShiftPatrolAction(
    shift: shift,
    patrol: patrol,
    action: () => _scheduleRepository.skipShiftPatrolCheckpoint(
      shiftId: shift.id,
      patrol: patrol,
      checkpoint: checkpoint,
      note: note,
      latitude: latitude,
      longitude: longitude,
    ),
    fallbackError: 'Unable to skip this checkpoint.',
  );

  Future<ShiftTaskAttachment> uploadShiftTaskPhoto({
    required EmployeeShift shift,
    required ShiftTask task,
    required String filePath,
    required String fileName,
    required String mimeType,
  }) => _scheduleRepository.uploadShiftTaskPhoto(
    shiftId: shift.id,
    taskId: task.id,
    filePath: filePath,
    fileName: fileName,
    mimeType: mimeType,
  );

  Future<ShiftPatrolCheckpointAttachment> uploadShiftPatrolCheckpointPhoto({
    required EmployeeShift shift,
    required ShiftPatrol patrol,
    required ShiftPatrolCheckpoint checkpoint,
    required String filePath,
    required String fileName,
    required String mimeType,
  }) => _scheduleRepository.uploadShiftPatrolCheckpointPhoto(
    shiftId: shift.id,
    patrolId: patrol.id,
    checkpointId: checkpoint.id,
    filePath: filePath,
    fileName: fileName,
    mimeType: mimeType,
  );

  Future<bool> completeShiftPatrol({
    required EmployeeShift shift,
    required ShiftPatrol patrol,
  }) => _runShiftPatrolAction(
    shift: shift,
    patrol: patrol,
    action: () => _scheduleRepository.completeShiftPatrol(
      shiftId: shift.id, patrol: patrol,
    ),
    fallbackError: 'Unable to complete this Patrol.',
  );

  /// Replaces the full Patrol with the server response after each transition.
  Future<bool> _runShiftPatrolAction({
    required EmployeeShift shift,
    required ShiftPatrol patrol,
    required Future<ShiftPatrol> Function() action,
    required String fallbackError,
  }) async {
    if (_shiftPatrolActionsLoading.contains(patrol.id)) return false;

    _shiftPatrolActionsLoading.add(patrol.id);
    _shiftPatrolErrors.remove(shift.id);
    notifyListeners();

    try {
      final updated = await action();
      final current = shiftPatrolsFor(shift.id);
      _shiftPatrolsByShift[shift.id] = _sortShiftPatrols(
        current.map((item) => item.id == updated.id ? updated : item),
      );
      return true;
    } on ApiException catch (error) {
      _shiftPatrolErrors[shift.id] = error.message;
      return false;
    } catch (_) {
      _shiftPatrolErrors[shift.id] = fallbackError;
      return false;
    } finally {
      _shiftPatrolActionsLoading.remove(patrol.id);
      notifyListeners();
    }
  }

  List<ShiftPatrol> _sortShiftPatrols(Iterable<ShiftPatrol> values) {
    final result = [...values];
    result.sort((a, b) {
      if (a.scheduledAt != null && b.scheduledAt != null) {
        final order = a.scheduledAt!.compareTo(b.scheduledAt!);
        if (order != 0) return order;
      } else if (a.scheduledAt != null) {
        return -1;
      } else if (b.scheduledAt != null) {
        return 1;
      }
      return a.name.compareTo(b.name);
    });
    return result;
  }

  /// Loads all checklist items assigned to this Shift.
  ///
  /// GET remains valid for completed Shifts, so the same cache can later be
  /// reused by historical Shift Details.
  Future<void> loadShiftTasks(
    EmployeeShift shift, {
    bool force = false,
  }) async {
    if (
      _shiftTasksLoading.contains(
        shift.id,
      ) ||
      (!force &&
          _shiftTasksByShift.containsKey(
            shift.id,
          ))
    ) {
      return;
    }

    _shiftTasksLoading.add(
      shift.id,
    );
    _shiftTaskErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      final tasks =
          await _scheduleRepository
              .getShiftTasks(
        shift.id,
      );

      _shiftTasksByShift[shift.id] =
          _sortShiftTasks(
        tasks,
      );
    } on ApiException catch (error) {
      _shiftTaskErrors[shift.id] =
          error.message;
    } catch (_) {
      _shiftTaskErrors[shift.id] =
          'Unable to load Shift tasks.';
    } finally {
      _shiftTasksLoading.remove(
        shift.id,
      );
      notifyListeners();
    }
  }

  /// Completes or reopens one task.
  ///
  /// Online responses remain authoritative. During a transport outage the
  /// repository returns a durable optimistic snapshot backed by sync_queue.
  Future<bool> setShiftTaskCompleted({
    required EmployeeShift shift,
    required ShiftTask task,
    required bool completed,
    String? note,
    double? latitude,
    double? longitude,
  }) async {
    if (
      _shiftTaskActionsLoading.contains(
        task.id,
      )
    ) {
      return false;
    }

    _shiftTaskActionsLoading.add(
      task.id,
    );
    _shiftTaskErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      final updated =
          await _scheduleRepository
              .setShiftTaskCompleted(
        shiftId: shift.id,
        task: task,
        completed: completed,
        note: note,
        latitude: latitude,
        longitude: longitude,
      );

      final current =
          shiftTasksFor(
        shift.id,
      );

      _shiftTasksByShift[shift.id] =
          _sortShiftTasks(
        current.map(
          (item) =>
              item.id == updated.id
                  ? updated
                  : item,
        ),
      );

      return true;
    } on ApiException catch (error) {
      _shiftTaskErrors[shift.id] =
          error.message;
      return false;
    } catch (_) {
      _shiftTaskErrors[shift.id] =
          'Unable to update this Shift task.';
      return false;
    } finally {
      _shiftTaskActionsLoading.remove(
        task.id,
      );
      notifyListeners();
    }
  }

  List<ShiftTask> _sortShiftTasks(
    Iterable<ShiftTask> values,
  ) {
    final result = [
      ...values,
    ];

    result.sort(
      (a, b) {
        final order =
            a.sortOrder.compareTo(
          b.sortOrder,
        );

        if (order != 0) {
          return order;
        }

        return a.createdAt.compareTo(
          b.createdAt,
        );
      },
    );

    return result;
  }

  /// Loads all Incident Reports associated with this employee-owned Shift.
  ///
  /// The backend allows reads after Clock Out, although the first mobile
  /// surface using this data is the active My Shift screen.
  Future<void> loadIncidentReports(
    EmployeeShift shift, {
    bool force = false,
  }) async {
    if (
      _incidentReportsLoading.contains(
        shift.id,
      ) ||
      (!force &&
          _incidentReportsByShift.containsKey(
            shift.id,
          ))
    ) {
      return;
    }

    _incidentReportsLoading.add(
      shift.id,
    );
    _incidentReportErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      final reports =
          await _scheduleRepository
              .getIncidentReports(
        shift.id,
      );

      _incidentReportsByShift[shift.id] =
          _sortIncidentReports(
        reports,
      );
    } on ApiException catch (error) {
      _incidentReportErrors[shift.id] =
          error.message;
    } catch (_) {
      _incidentReportErrors[shift.id] =
          'Unable to load Incident Reports.';
    } finally {
      _incidentReportsLoading.remove(
        shift.id,
      );
      notifyListeners();
    }
  }

  /// Creates a new DRAFT or updates an existing DRAFT.
  ///
  /// SUBMITTED reports are blocked by the backend and are intentionally not
  /// editable in the UI.
  Future<IncidentReport?> saveIncidentReport({
    required EmployeeShift shift,
    IncidentReport? existing,
    required IncidentType incidentType,
    required IncidentSeverity severity,
    required DateTime occurredAt,
    required String? locationDetails,
    required String? personsInvolved,
    required String description,
    required String? actionTaken,
  }) async {
    final key =
        existing == null
            ? 'incident-create-${shift.id}'
            : 'incident-save-${existing.id}';

    if (
      _incidentReportActionsLoading.contains(
        key,
      )
    ) {
      return null;
    }

    _incidentReportActionsLoading.add(
      key,
    );
    _incidentReportErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      final saved =
          existing == null
              ? await _scheduleRepository
                  .createIncidentReport(
                  shiftId: shift.id,
                  incidentType:
                      incidentType,
                  severity: severity,
                  occurredAt: occurredAt,
                  locationDetails:
                      locationDetails,
                  personsInvolved:
                      personsInvolved,
                  description: description,
                  actionTaken:
                      actionTaken,
                )
              : await _scheduleRepository
                  .updateIncidentReport(
                  shiftId: shift.id,
                  existing: existing,
                  incidentType:
                      incidentType,
                  severity: severity,
                  occurredAt: occurredAt,
                  locationDetails:
                      locationDetails,
                  personsInvolved:
                      personsInvolved,
                  description: description,
                  actionTaken:
                      actionTaken,
                );

      final current =
          incidentReportsFor(
        shift.id,
      );

      final next =
          existing == null
              ? [
                  saved,
                  ...current,
                ]
              : current
                  .map(
                    (item) =>
                        item.id == saved.id
                            ? saved
                            : item,
                  )
                  .toList(
                    growable: false,
                  );

      _incidentReportsByShift[shift.id] =
          _sortIncidentReports(
        next,
      );

      return saved;
    } on ApiException catch (error) {
      _incidentReportErrors[shift.id] =
          error.message;
      return null;
    } catch (_) {
      _incidentReportErrors[shift.id] =
          'Unable to save this Incident Report.';
      return null;
    } finally {
      _incidentReportActionsLoading.remove(
        key,
      );
      notifyListeners();
    }
  }

  Future<IncidentReport?> submitIncidentReport({
    required EmployeeShift shift,
    required IncidentReport report,
  }) async {
    final key =
        'incident-submit-${report.id}';

    if (
      _incidentReportActionsLoading.contains(
        key,
      )
    ) {
      return null;
    }

    _incidentReportActionsLoading.add(
      key,
    );
    _incidentReportErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      final submitted =
          await _scheduleRepository
              .submitIncidentReport(
        shiftId: shift.id,
        reportId: report.id,
      );

      _replaceIncidentReport(
        shiftId: shift.id,
        report: submitted,
      );

      return submitted;
    } on ApiException catch (error) {
      _incidentReportErrors[shift.id] =
          error.message;
      return null;
    } catch (_) {
      _incidentReportErrors[shift.id] =
          'Unable to submit this Incident Report.';
      return null;
    } finally {
      _incidentReportActionsLoading.remove(
        key,
      );
      notifyListeners();
    }
  }

  Future<IncidentAttachment?> uploadIncidentAttachment({
    required EmployeeShift shift,
    required IncidentReport report,
    required IncidentPendingAttachment attachment,
  }) async {
    final key =
        'incident-upload-${report.id}-${attachment.fileName}';

    if (
      _incidentReportActionsLoading.contains(
        key,
      )
    ) {
      return null;
    }

    _incidentReportActionsLoading.add(
      key,
    );
    _incidentReportErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      final uploaded =
          await _scheduleRepository
              .uploadIncidentAttachment(
        shiftId: shift.id,
        reportId: report.id,
        attachment: attachment,
      );

      _replaceIncidentReport(
        shiftId: shift.id,
        report: report.copyWith(
          attachments: [
            ...report.attachments,
            uploaded,
          ],
        ),
      );

      return uploaded;
    } on ApiException catch (error) {
      _incidentReportErrors[shift.id] =
          error.message;
      return null;
    } catch (_) {
      _incidentReportErrors[shift.id] =
          'Unable to upload ${attachment.fileName}.';
      return null;
    } finally {
      _incidentReportActionsLoading.remove(
        key,
      );
      notifyListeners();
    }
  }

  Future<bool> deleteIncidentAttachment({
    required EmployeeShift shift,
    required IncidentReport report,
    required IncidentAttachment attachment,
  }) async {
    final key =
        'incident-delete-${attachment.id}';

    if (
      _incidentReportActionsLoading.contains(
        key,
      )
    ) {
      return false;
    }

    _incidentReportActionsLoading.add(
      key,
    );
    _incidentReportErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      await _scheduleRepository
          .deleteIncidentAttachment(
        shiftId: shift.id,
        reportId: report.id,
        attachmentId:
            attachment.id,
      );

      _replaceIncidentReport(
        shiftId: shift.id,
        report: report.copyWith(
          attachments: report.attachments
              .where(
                (item) =>
                    item.id !=
                    attachment.id,
              )
              .toList(
                growable: false,
              ),
        ),
      );

      return true;
    } on ApiException catch (error) {
      _incidentReportErrors[shift.id] =
          error.message;
      return false;
    } catch (_) {
      _incidentReportErrors[shift.id] =
          'Unable to remove this attachment.';
      return false;
    } finally {
      _incidentReportActionsLoading.remove(
        key,
      );
      notifyListeners();
    }
  }

  /// Downloads authenticated evidence to a temporary file and delegates opening
  /// to the native platform, matching the existing DAR/Post Orders behavior.
  Future<bool> openIncidentAttachment({
    required EmployeeShift shift,
    required IncidentReport report,
    required IncidentAttachment attachment,
  }) async {
    final key =
        'incident-open-${attachment.id}';

    if (
      _incidentReportActionsLoading.contains(
        key,
      )
    ) {
      return false;
    }

    _incidentReportActionsLoading.add(
      key,
    );
    _incidentReportErrors.remove(
      shift.id,
    );
    notifyListeners();

    try {
      final bytes =
          await _scheduleRepository
              .downloadIncidentAttachment(
        shiftId: shift.id,
        reportId: report.id,
        attachmentId:
            attachment.id,
      );

      final safeName =
          attachment.originalFileName
              .replaceAll(
                RegExp(
                  r'[^A-Za-z0-9._-]',
                ),
                '_',
              );

      final file =
          File(
        '${Directory.systemTemp.path}/gc_incident_${attachment.id}_$safeName',
      );

      await file.writeAsBytes(
        bytes,
        flush: true,
      );

      final result =
          await OpenFilex.open(
        file.path,
        type: attachment.mimeType,
      );

      if (
        result.type !=
        ResultType.done
      ) {
        _incidentReportErrors[shift.id] =
            result.message.isNotEmpty
                ? result.message
                : 'Unable to open the attachment.';
        return false;
      }

      return true;
    } on ApiException catch (error) {
      _incidentReportErrors[shift.id] =
          error.message;
      return false;
    } catch (_) {
      _incidentReportErrors[shift.id] =
          'Unable to open this attachment.';
      return false;
    } finally {
      _incidentReportActionsLoading.remove(
        key,
      );
      notifyListeners();
    }
  }

  List<IncidentReport> _sortIncidentReports(
    Iterable<IncidentReport> values,
  ) {
    final result = [
      ...values,
    ];

    result.sort(
      (a, b) => b.occurredAt.compareTo(
        a.occurredAt,
      ),
    );

    return result;
  }

  void _replaceIncidentReport({
    required String shiftId,
    required IncidentReport report,
  }) {
    final current =
        incidentReportsFor(
          shiftId,
        )
            .map(
              (item) =>
                  item.id == report.id
                      ? report
                      : item,
            )
            .toList(
              growable: false,
            );

    _incidentReportsByShift[shiftId] =
        _sortIncidentReports(
      current,
    );
  }

  /// Sends Clock In to the backend and replaces the local Shift with the
  /// authoritative response returned by the server.
  Future<bool> clockIn(
    EmployeeShift shift,
  ) async {
    return _performClockAction(
      action: () => _scheduleRepository.clockIn(
        shift.id,
      ),
    );
  }

  Future<bool> clockOut(
    EmployeeShift shift,
  ) async {
    final success =
        await _performClockAction(
      action: () => _scheduleRepository.clockOut(
        shift.id,
      ),
    );

    if (success) {
      _postOrdersByShift.remove(
        shift.id,
      );
      _postOrdersErrors.remove(
        shift.id,
      );
    }

    return success;
  }

  Future<bool> clockInBreak({
    required EmployeeShift shift,
    required EmployeeShiftBreak breakItem,
  }) async {
    return _performClockAction(
      action: () => _scheduleRepository.clockInBreak(
        shiftId: shift.id,
        breakId: breakItem.id,
      ),
    );
  }

  Future<bool> clockOutBreak({
    required EmployeeShift shift,
    required EmployeeShiftBreak breakItem,
  }) async {
    return _performClockAction(
      action: () => _scheduleRepository.clockOutBreak(
        shiftId: shift.id,
        breakId: breakItem.id,
      ),
    );
  }

  Future<bool> _performClockAction({
    required Future<EmployeeShift> Function() action,
  }) async {
    if (_isClockActionLoading) {
      return false;
    }

    _isClockActionLoading = true;
    _clockActionErrorMessage = null;
    notifyListeners();

    try {
      final updatedShift = await action();
      _replaceShift(updatedShift);
      return true;
    } on ApiException catch (error) {
      _clockActionErrorMessage = error.message;
      return false;
    } catch (_) {
      _clockActionErrorMessage =
          'Unable to update your clock status. Please try again.';
      return false;
    } finally {
      _isClockActionLoading = false;
      notifyListeners();
    }
  }

  /// Reloads only operational resources that are already in memory.
  ///
  /// SyncCoordinator calls this after replay so optimistic local timestamps are
  /// replaced by authoritative server values.
  Future<void> refreshLoadedOperationalData() async {
    final futures = <Future<void>>[];

    for (final shift in _shifts) {
      if (_postOrdersByShift.containsKey(shift.id)) {
        futures.add(loadPostOrders(shift, force: true));
      }
      if (_shiftTasksByShift.containsKey(shift.id)) {
        futures.add(loadShiftTasks(shift, force: true));
      }
      if (_shiftPatrolsByShift.containsKey(shift.id)) {
        futures.add(loadShiftPatrols(shift, force: true));
      }
      if (_darEntriesByShift.containsKey(shift.id)) {
        futures.add(loadDar(shift, force: true));
      }
      if (_incidentReportsByShift.containsKey(shift.id)) {
        futures.add(loadIncidentReports(shift, force: true));
      }
    }

    await Future.wait(futures);
  }

  /// One shared update automatically refreshes Home, Schedule and My Shift.
  void _replaceShift(
    EmployeeShift updatedShift,
  ) {
    _shifts = _shifts
        .map(
          (shift) => shift.id == updatedShift.id
              ? updatedShift
              : shift,
        )
        .toList()
      ..sort(
        (a, b) => a.startLocalDateTime.compareTo(
          b.startLocalDateTime,
        ),
      );
  }

  List<EmployeeShift> get upcomingShifts {
    final now = DateTime.now();

    return _shifts
        .where(
          (shift) =>
              shift.employeeClockOutUtc == null &&
              shift.endLocalDateTime.isAfter(now),
        )
        .toList(growable: false);
  }

  List<EmployeeShift> get previousShifts {
    final now = DateTime.now();

    return _shifts
        .where(
          (shift) =>
              shift.employeeClockOutUtc != null ||
              !shift.endLocalDateTime.isAfter(now),
        )
        .toList(growable: false)
        .reversed
        .toList(growable: false);
  }
}
