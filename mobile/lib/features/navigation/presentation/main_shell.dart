import 'package:flutter/material.dart';

import '../../../core/offline/connectivity/connectivity_controller.dart';
import '../../../core/offline/widgets/offline_banner.dart';
import '../../../core/offline/sync/sync_status_controller.dart';
import '../../../core/offline/sync/sync_engine.dart';
import '../../../core/offline/sync/sync_failures_sheet.dart';
import '../../../shared/theme/gc_colors.dart';
import '../../auth/state/auth_controller.dart';
import '../../home/presentation/home_page.dart';
import '../../more/presentation/more_page.dart';
import '../../my_shift/presentation/my_shift_page.dart';
import '../../schedule/presentation/schedule_page.dart';
import '../../schedule/state/schedule_controller.dart';
import '../../time_off/state/time_off_controller.dart';
import '../../notifications/state/notifications_controller.dart';
import '../../self_service/data/mobile_self_service_repository.dart';

/// Main authenticated application container.
///
/// Comparable to:
/// - SwiftUI TabView
/// - Android NavigationBar/BottomNavigation
///
/// Home, Schedule, and My Shift receive the same [ScheduleController].
/// This keeps employee shift data in one source of truth and avoids duplicate
/// requests between tabs.
class MainShell extends StatefulWidget {
  const MainShell({
    required this.authController,
    required this.scheduleController,
    required this.connectivityController,
    required this.syncStatusController,
    required this.syncEngine,
    required this.timeOffController,
    required this.notificationsController,
    required this.mobileSelfServiceRepository,
    super.key,
  });

  final AuthController authController;
  final ScheduleController scheduleController;
  final ConnectivityController connectivityController;
  final SyncStatusController syncStatusController;
  final SyncEngine syncEngine;
  final TimeOffController timeOffController;
  final NotificationsController notificationsController;
  final MobileSelfServiceRepository mobileSelfServiceRepository;

  @override
  State<MainShell> createState() =>
      _MainShellState();
}

class _MainShellState extends State<MainShell> {
  int _selectedIndex = 0;

  /// Lets Home behave as a dashboard that can jump directly to a primary tab.
  void _selectTab(int index) {
    if (_selectedIndex == index) {
      return;
    }

    setState(() {
      _selectedIndex = index;
    });
  }

  late final List<Widget> _pages = [
    HomePage(
      scheduleController:
          widget.scheduleController,
      onOpenSchedule: () =>
          _selectTab(1),
      onOpenMyShift: () =>
          _selectTab(2),
    ),
    SchedulePage(
      scheduleController:
          widget.scheduleController,
    ),
    MyShiftPage(
      scheduleController:
          widget.scheduleController,
    ),
    MorePage(
      authController: widget.authController,
      timeOffController: widget.timeOffController,
      notificationsController: widget.notificationsController,
      scheduleController: widget.scheduleController,
      mobileSelfServiceRepository: widget.mobileSelfServiceRepository,
    ),
  ];

  @override
  void initState() {
    super.initState();

    // Load the employee schedule once when the authenticated app starts.
    // All tabs observe this same controller instance.
    widget.scheduleController.load();
    widget.notificationsController.initialize();
  }

  @override
  void dispose() {
    widget.notificationsController.stopRealtime();
    super.dispose();
  }

  /// Opens the durable failure queue without navigating away from the active tab.
  Future<void> _showSyncFailures() {
    return showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      useSafeArea: true,
      builder: (_) => FractionallySizedBox(
        heightFactor: 0.78,
        child: SyncFailuresSheet(
          syncEngine: widget.syncEngine,
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: OfflineBanner(
        controller: widget.connectivityController,
        syncStatusController: widget.syncStatusController,
        onFailuresTap: _showSyncFailures,
        child: IndexedStack(
          index: _selectedIndex,
          children: _pages,
        ),
      ),
      bottomNavigationBar: Container(
        decoration: const BoxDecoration(
          color: GcColors.backgroundPrimary,
          border: Border(
            top: BorderSide(
              color: GcColors.borderPrimary,
            ),
          ),
        ),
        child: NavigationBar(
          selectedIndex: _selectedIndex,
          onDestinationSelected: _selectTab,
          destinations: const [
            NavigationDestination(
              icon: Icon(Icons.home_outlined),
              selectedIcon: Icon(Icons.home),
              label: 'Home',
            ),
            NavigationDestination(
              icon: Icon(
                Icons.calendar_month_outlined,
              ),
              selectedIcon: Icon(
                Icons.calendar_month,
              ),
              label: 'Schedule',
            ),
            NavigationDestination(
              icon: Icon(Icons.shield_outlined),
              selectedIcon: Icon(Icons.shield),
              label: 'My Shift',
            ),
            NavigationDestination(
              icon: Icon(Icons.more_horiz),
              selectedIcon:
                  Icon(Icons.more_horiz),
              label: 'More',
            ),
          ],
        ),
      ),
    );
  }
}
