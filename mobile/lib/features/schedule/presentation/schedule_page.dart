import 'package:flutter/material.dart';

import '../../../shared/theme/gc_tokens.dart';
import '../../../shared/widgets/gc_empty_state.dart';
import '../../../shared/widgets/gc_page_header.dart';

/// Schedule module root.
///
/// Real employee shift data will replace this empty state in the next phase.
class SchedulePage extends StatelessWidget {
  const SchedulePage({super.key});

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
        children: const [
          GcPageHeader(
            title: 'Schedule',
            subtitle:
                'View your upcoming and previous shifts.',
          ),
          SizedBox(
            height: GcTokens.space2xl,
          ),
          GcEmptyState(
            icon: Icons.calendar_month_outlined,
            title: 'My Schedule',
            message:
                'Your scheduled shifts will appear here.',
          ),
        ],
      ),
    );
  }
}
