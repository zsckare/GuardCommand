import 'package:flutter/material.dart';

import '../../../shared/theme/gc_colors.dart';
import '../../../shared/theme/gc_tokens.dart';
import '../../../shared/widgets/gc_badge.dart';
import '../../../shared/widgets/gc_button.dart';
import '../../../shared/widgets/gc_card.dart';
import '../../../shared/widgets/gc_page_header.dart';

/// Operational shift screen.
///
/// This screen is intentionally state-driven. Later it will render different
/// content for no shift, upcoming shift, active shift, and completed shift.
class MyShiftPage extends StatelessWidget {
  const MyShiftPage({super.key});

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
            title: 'My Shift',
            subtitle:
                'Everything you need while on duty.',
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
                        'No active shift',
                        style: TextStyle(
                          color:
                              GcColors.textPrimary,
                          fontSize: 16,
                          fontWeight:
                              FontWeight.w600,
                        ),
                      ),
                    ),
                    GcBadge(label: 'Off duty'),
                  ],
                ),
                const SizedBox(
                  height: GcTokens.spaceMd,
                ),
                Text(
                  'Your upcoming or active shift will appear here.',
                  style: Theme.of(context)
                      .textTheme
                      .bodyMedium
                      ?.copyWith(
                        color:
                            GcColors.textTertiary,
                      ),
                ),
                const SizedBox(
                  height: GcTokens.spaceXl,
                ),
                const GcButton(
                  label: 'Clock In',
                  onPressed: null,
                  icon: Icons.login_outlined,
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}
