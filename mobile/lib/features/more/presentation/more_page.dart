import 'package:flutter/material.dart';

import '../../../shared/theme/gc_colors.dart';
import '../../../shared/theme/gc_tokens.dart';
import '../../../shared/widgets/gc_button.dart';
import '../../../shared/widgets/gc_card.dart';
import '../../../shared/widgets/gc_page_header.dart';
import '../../auth/state/auth_controller.dart';
import '../../time_off/presentation/time_off_page.dart';
import '../../time_off/state/time_off_controller.dart';
import '../../notifications/presentation/notifications_page.dart';
import '../../notifications/state/notifications_controller.dart';
import '../../availability/presentation/availability_page.dart';
import '../../credentials/presentation/credentials_page.dart';
import '../../training/presentation/training_page.dart';
import '../../hours/presentation/hours_preview_page.dart';
import '../../open_shifts/presentation/open_shifts_page.dart';
import '../../schedule/state/schedule_controller.dart';
import '../../self_service/data/mobile_self_service_repository.dart';
import '../../shift_swaps/presentation/shift_swaps_page.dart';

/// Secondary application navigation.
///
/// Less frequently used modules live here so the bottom navigation stays
/// focused on the employee's core daily workflow.
class MorePage extends StatelessWidget {
  const MorePage({
    required this.authController,
    required this.timeOffController,
    required this.notificationsController,
    required this.scheduleController,
    required this.mobileSelfServiceRepository,
    super.key,
  });

  final AuthController authController;
  final TimeOffController timeOffController;
  final NotificationsController notificationsController;
  final ScheduleController scheduleController;
  final MobileSelfServiceRepository mobileSelfServiceRepository;

  @override
  Widget build(BuildContext context) {
    return SafeArea(
      child: ListView(
        padding: const EdgeInsets.fromLTRB(
          GcTokens.spaceXl,
          GcTokens.space2xl,
          GcTokens.spaceXl,
          GcTokens.space3xl,
        ),
        children: [
          const GcPageHeader(
            title: 'More',
            subtitle:
                'Employee tools and account settings.',
          ),
          const SizedBox(
            height: GcTokens.space2xl,
          ),
          GcCard(
            padding: EdgeInsets.zero,
            child: Column(
              children: [
                _MenuItem(
                  icon: Icons.work_outline,
                  title: 'Open Shifts',
                  onTap: () => Navigator.of(context).push(
                    MaterialPageRoute<void>(
                      builder: (_) => OpenShiftsPage(
                        repository: mobileSelfServiceRepository,
                      ),
                    ),
                  ),
                ),
                Divider(),
                _MenuItem(
                  icon: Icons.event_available_outlined,
                  title: 'Availability',
                  onTap: () => Navigator.of(context).push(
                    MaterialPageRoute<void>(
                      builder: (_) => AvailabilityPage(
                        repository: mobileSelfServiceRepository,
                      ),
                    ),
                  ),
                ),
                const Divider(),
                _MenuItem(
                  icon: Icons.swap_horiz,
                  title: 'Shift Swaps',
                  onTap: () => Navigator.of(context).push(
                    MaterialPageRoute<void>(
                      builder: (_) => ShiftSwapsPage(
                        repository: mobileSelfServiceRepository,
                        scheduleController: scheduleController,
                      ),
                    ),
                  ),
                ),
                const Divider(),
                _MenuItem(
                  icon: Icons.schedule_outlined,
                  title: 'Hours Preview',
                  onTap: () => Navigator.of(context).push(
                    MaterialPageRoute<void>(
                      builder: (_) => HoursPreviewPage(
                        repository: mobileSelfServiceRepository,
                      ),
                    ),
                  ),
                ),
                const Divider(),
                _MenuItem(
                  icon: Icons.badge_outlined,
                  title: 'Credentials',
                  onTap: () => Navigator.of(context).push(
                    MaterialPageRoute<void>(
                      builder: (_) => CredentialsPage(
                        repository: mobileSelfServiceRepository,
                      ),
                    ),
                  ),
                ),
                const Divider(),
                _MenuItem(
                  icon: Icons.school_outlined,
                  title: 'Training',
                  onTap: () => Navigator.of(context).push(
                    MaterialPageRoute<void>(
                      builder: (_) => TrainingPage(
                        repository: mobileSelfServiceRepository,
                      ),
                    ),
                  ),
                ),
                const Divider(),
                _MenuItem(
                  icon: Icons.beach_access_outlined,
                  title: 'Time Off',
                  onTap: () {
                    Navigator.of(context).push(
                      MaterialPageRoute<void>(
                        builder: (_) => TimeOffPage(
                          controller: timeOffController,
                        ),
                      ),
                    );
                  },
                ),
                const Divider(),
                ListenableBuilder(
                  listenable: notificationsController,
                  builder: (context, _) => _MenuItem(
                    icon: Icons.notifications_none_outlined,
                    title: notificationsController.unreadCount > 0
                        ? 'Notifications (${notificationsController.unreadCount})'
                        : 'Notifications',
                    onTap: () {
                      Navigator.of(context).push(
                        MaterialPageRoute<void>(
                          builder: (_) => NotificationsPage(
                            controller: notificationsController,
                          ),
                        ),
                      );
                    },
                  ),
                ),
                Divider(),
                _MenuItem(
                  icon: Icons.person_outline,
                  title: 'Profile',
                ),
                Divider(),
                _MenuItem(
                  icon: Icons.settings_outlined,
                  title: 'Settings',
                ),
              ],
            ),
          ),
          const SizedBox(
            height: GcTokens.space2xl,
          ),
          GcButton(
            label: 'Sign out',
            variant: GcButtonVariant.secondary,
            icon: Icons.logout_outlined,
            onPressed: authController.logout,
          ),
        ],
      ),
    );
  }
}

class _MenuItem extends StatelessWidget {
  const _MenuItem({
    required this.icon,
    required this.title,
    this.onTap,
  });

  final IconData icon;
  final String title;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    return ListTile(
      minLeadingWidth: 24,
      contentPadding: const EdgeInsets.symmetric(
        horizontal: GcTokens.spaceLg,
        vertical: GcTokens.spaceXs,
      ),
      leading: Icon(
        icon,
        size: 20,
        color: GcColors.textTertiary,
      ),
      title: Text(
        title,
        style: const TextStyle(
          color: GcColors.textSecondary,
          fontSize: 14,
          fontWeight: FontWeight.w500,
        ),
      ),
      trailing: const Icon(
        Icons.chevron_right,
        size: 20,
        color: GcColors.textPlaceholder,
      ),
      onTap: onTap,
    );
  }
}
