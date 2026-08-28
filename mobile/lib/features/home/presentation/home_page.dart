import 'package:flutter/material.dart';

import '../../auth/state/auth_controller.dart';

class HomePage extends StatelessWidget {
  const HomePage({
    required this.authController,
    super.key,
  });

  final AuthController authController;

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('GuardCommand'),
        actions: [
          IconButton(
            tooltip: 'Sign out',
            onPressed: authController.logout,
            icon: const Icon(
              Icons.logout_outlined,
            ),
          ),
        ],
      ),
      body: Padding(
        padding: const EdgeInsets.all(24),
        child: Column(
          crossAxisAlignment:
              CrossAxisAlignment.start,
          children: [
            Text(
              'Welcome',
              style: Theme.of(context)
                  .textTheme
                  .headlineMedium
                  ?.copyWith(
                    fontWeight: FontWeight.w700,
                  ),
            ),
            const SizedBox(height: 8),
            const Text(
              'Your GuardCommand employee session is active.',
            ),
            const SizedBox(height: 32),
            Card(
              child: ListTile(
                leading: const Icon(
                  Icons.calendar_month_outlined,
                ),
                title: const Text('My Schedule'),
                subtitle: const Text(
                  'Coming in the next phase.',
                ),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
