import 'package:flutter/foundation.dart';

import '../../../core/api/api_exception.dart';
import '../data/time_off_repository.dart';
import '../models/time_off_request.dart';

/// Observable state for the employee Time Off screen.
class TimeOffController extends ChangeNotifier {
  TimeOffController({required TimeOffRepository repository}) : _repository = repository;

  final TimeOffRepository _repository;

  List<TimeOffRequest> _requests = const [];
  bool _isLoading = false;
  bool _isSubmitting = false;
  String? _errorMessage;

  List<TimeOffRequest> get requests => _requests;
  bool get isLoading => _isLoading;
  bool get isSubmitting => _isSubmitting;
  String? get errorMessage => _errorMessage;

  Future<void> load() async {
    _isLoading = true;
    _errorMessage = null;
    notifyListeners();
    try {
      _requests = await _repository.listMine();
    } on ApiException catch (error) {
      _errorMessage = error.message;
    } catch (_) {
      _errorMessage = 'Unable to load Time Off requests.';
    } finally {
      _isLoading = false;
      notifyListeners();
    }
  }

  Future<bool> create({
    required TimeOffType type,
    required DateTime startAt,
    required DateTime endAt,
    required String? reason,
  }) async {
    _isSubmitting = true;
    _errorMessage = null;
    notifyListeners();
    try {
      final created = await _repository.create(
        type: type,
        startAt: startAt,
        endAt: endAt,
        reason: reason,
      );
      _requests = [created, ..._requests];
      return true;
    } on ApiException catch (error) {
      _errorMessage = error.message;
      return false;
    } catch (_) {
      _errorMessage = 'Unable to submit the Time Off request.';
      return false;
    } finally {
      _isSubmitting = false;
      notifyListeners();
    }
  }

  Future<bool> cancel(TimeOffRequest request) async {
    _isSubmitting = true;
    _errorMessage = null;
    notifyListeners();
    try {
      final updated = await _repository.cancel(request);
      _requests = _requests.map((item) => item.id == updated.id ? updated : item).toList(growable: false);
      return true;
    } on ApiException catch (error) {
      _errorMessage = error.message;
      return false;
    } catch (_) {
      _errorMessage = 'Unable to cancel the Time Off request.';
      return false;
    } finally {
      _isSubmitting = false;
      notifyListeners();
    }
  }
}
