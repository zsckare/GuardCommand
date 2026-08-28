import 'package:flutter/material.dart';

import '../../../shared/theme/gc_colors.dart';
import '../../../shared/theme/gc_tokens.dart';
import '../../../shared/widgets/gc_badge.dart';
import '../../../shared/widgets/gc_card.dart';
import '../../../shared/widgets/gc_page_header.dart';

/// Employee dashboard.
///
/// For now these cards are still placeholders, but they already use the final
/// GuardCommand visual system so upcoming functionality can reuse the same
/// structure instead of redesigning the screen later.
class HomePage extends StatelessWidget {
  const HomePage({super.key});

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
            title: 'Home',
            subtitle: 'Your day at a glance.',
          ),
          const SizedBox(
            height: GcTokens.space2xl,
          ),
          GcCard(
            child: Column(
              crossAxisAlignment:
                  CrossAxisAlignment.start,
              children: [
                const Row(
                  children: [
                    Expanded(
                      child: Text(
                        'Next shift',
                        style: TextStyle(
                          color:
                              GcColors.textPrimary,
                          fontSize: 16,
                          fontWeight:
                              FontWeight.w600,
                        ),
                      ),
                    ),
                    GcBadge(
                      label: 'Upcoming',
                    ),
                  ],
                ),
                const SizedBox(
                  height: GcTokens.spaceMd,
                ),
                Text(
                  'Your next scheduled shift will appear here.',
                  style: Theme.of(context)
                      .textTheme
                      .bodyMedium
                      ?.copyWith(
                        color:
                            GcColors.textTertiary,
                      ),
                ),
              ],
            ),
          ),
          const SizedBox(
            height: GcTokens.spaceLg,
          ),
          const _DashboardItem(
            icon: Icons.shield_outlined,
            title: 'Current status',
            message:
                'Clock status and active shift information will appear here.',
          ),
          const SizedBox(
            height: GcTokens.spaceLg,
          ),
          const _DashboardItem(
            icon: Icons.bolt_outlined,
            title: 'Quick actions',
            message:
                'Schedule, availability, and other common actions will live here.',
          ),
        ],
      ),
    );
  }
}

class _DashboardItem extends StatelessWidget {
  const _DashboardItem({
    required this.icon,
    required this.title,
    required this.message,
  });

  final IconData icon;
  final String title;
  final String message;

  @override
  Widget build(BuildContext context) {
    return GcCard(
      child: Row(
        crossAxisAlignment:
            CrossAxisAlignment.start,
        children: [
          Container(
            width: 40,
            height: 40,
            decoration: BoxDecoration(
              color:
                  GcColors.backgroundTertiary,
              borderRadius: BorderRadius.circular(
                GcTokens.radiusLg,
              ),
            ),
            child: Icon(
              icon,
              size: 20,
              color: GcColors.textSecondary,
            ),
          ),
          const SizedBox(
            width: GcTokens.spaceMd,
          ),
          Expanded(
            child: Column(
              crossAxisAlignment:
                  CrossAxisAlignment.start,
              children: [
                Text(
                  title,
                  style: Theme.of(context)
                      .textTheme
                      .titleMedium,
                ),
                const SizedBox(
                  height: GcTokens.spaceXs,
                ),
                Text(
                  message,
                  style: Theme.of(context)
                      .textTheme
                      .bodyMedium
                      ?.copyWith(
                        color:
                            GcColors.textTertiary,
                      ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
