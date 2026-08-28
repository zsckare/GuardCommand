import 'package:flutter/material.dart';

import '../../../shared/theme/gc_colors.dart';
import '../../auth/state/auth_controller.dart';
import '../../home/presentation/home_page.dart';
import '../../more/presentation/more_page.dart';
import '../../my_shift/presentation/my_shift_page.dart';
import '../../schedule/presentation/schedule_page.dart';

/// Main authenticated application container.
///
/// Comparable to:
/// - SwiftUI TabView
/// - Android NavigationBar/BottomNavigation
///
/// IndexedStack keeps each tab alive while switching tabs, which will become
/// useful once Schedule and My Shift contain scroll position and local state.
class MainShell extends StatefulWidget {
  const MainShell({
    required this.authController,
    super.key,
  });

  final AuthController authController;

  @override
  State<MainShell> createState() =>
      _MainShellState();
}

class _MainShellState extends State<MainShell> {
  int _selectedIndex = 0;

  late final List<Widget> _pages = [
    const HomePage(),
    const SchedulePage(),
    const MyShiftPage(),
    MorePage(
      authController: widget.authController,
    ),
  ];

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      body: IndexedStack(
        index: _selectedIndex,
        children: _pages,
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
          onDestinationSelected: (index) {
            setState(() {
              _selectedIndex = index;
            });
          },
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
              icon:
                  Icon(Icons.shield_outlined),
              selectedIcon:
                  Icon(Icons.shield),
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
