import 'package:flutter/foundation.dart';

import '../../../core/api/api_exception.dart';
import '../data/schedule_repository.dart';
import '../models/employee_shift.dart';

/// Observable state for the Schedule feature.
///
/// This is intentionally similar to a Kotlin ViewModel or Swift ObservableObject.
/// The presentation layer asks the controller to load/refresh and only renders
/// the resulting state.
class ScheduleController extends ChangeNotifier {
  ScheduleController({
    required ScheduleRepository scheduleRepository,
  }) : _scheduleRepository = scheduleRepository;

  final ScheduleRepository _scheduleRepository;

  bool _isLoading = false;
  bool _hasLoaded = false;
  String? _errorMessage;
  List<EmployeeShift> _shifts = const [];

  bool get isLoading => _isLoading;
  bool get hasLoaded => _hasLoaded;
  String? get errorMessage => _errorMessage;
  List<EmployeeShift> get shifts => _shifts;

  /// Loads a useful mobile window: the previous 14 days plus the next 60 days.
  /// This supports the Upcoming/Previous tabs without requesting an unbounded
  /// employee history.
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

  List<EmployeeShift> get upcomingShifts {
    final now = DateTime.now();
    return _shifts
        .where(
          (shift) => shift.endLocalDateTime.isAfter(now),
        )
        .toList(growable: false);
  }

  List<EmployeeShift> get previousShifts {
    final now = DateTime.now();
    return _shifts
        .where(
          (shift) => !shift.endLocalDateTime.isAfter(now),
        )
        .toList(growable: false)
        .reversed
        .toList(growable: false);
  }
}
