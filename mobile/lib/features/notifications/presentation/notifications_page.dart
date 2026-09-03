import 'package:flutter/material.dart';

import '../../../shared/theme/gc_colors.dart';
import '../../../shared/theme/gc_tokens.dart';
import '../../../shared/widgets/gc_card.dart';
import '../../../shared/widgets/gc_empty_state.dart';
import '../../../shared/widgets/gc_page_header.dart';
import '../models/notification_item.dart';
import '../state/notifications_controller.dart';

/// Employee notification inbox shown from More.
/// Inbox de notificaciones del empleado mostrado desde More.
class NotificationsPage extends StatefulWidget {
  const NotificationsPage({required this.controller, super.key});

  final NotificationsController controller;

  @override
  State<NotificationsPage> createState() => _NotificationsPageState();
}

class _NotificationsPageState extends State<NotificationsPage> {
  @override
  void initState() {
    super.initState();
    widget.controller.load(silent: true);
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: GcColors.backgroundSecondary,
      appBar: AppBar(
        title: const Text('Notifications'),
        actions: [
          ListenableBuilder(
            listenable: widget.controller,
            builder: (context, _) => TextButton(
              onPressed: widget.controller.unreadCount == 0
                  ? null
                  : widget.controller.markAllRead,
              child: const Text('Mark all read'),
            ),
          ),
        ],
      ),
      body: SafeArea(
        child: ListenableBuilder(
          listenable: widget.controller,
          builder: (context, _) {
            final controller = widget.controller;
            if (controller.isLoading && controller.items.isEmpty) {
              return const Center(child: CircularProgressIndicator());
            }
            return RefreshIndicator(
              onRefresh: controller.load,
              child: ListView(
                padding: const EdgeInsets.fromLTRB(
                  GcTokens.spaceXl,
                  GcTokens.spaceXl,
                  GcTokens.spaceXl,
                  GcTokens.space3xl,
                ),
                children: [
                  GcPageHeader(
                    title: 'Notifications',
                    subtitle: '${controller.unreadCount} unread update${controller.unreadCount == 1 ? '' : 's'}.',
                  ),
                  if (controller.errorMessage != null) ...[
                    const SizedBox(height: GcTokens.spaceLg),
                    GcCard(
                      child: Text(
                        controller.errorMessage!,
                        style: const TextStyle(color: Colors.red),
                      ),
                    ),
                  ],
                  const SizedBox(height: GcTokens.spaceXl),
                  if (controller.items.isEmpty)
                    const GcEmptyState(
                      icon: Icons.notifications_none_outlined,
                      title: 'No notifications',
                      message: 'Assignment and request updates will appear here.',
                    )
                  else
                    ...controller.items.map(
                      (item) => Padding(
                        padding: const EdgeInsets.only(bottom: GcTokens.spaceMd),
                        child: _NotificationCard(
                          item: item,
                          onTap: () => controller.markRead(item),
                        ),
                      ),
                    ),
                ],
              ),
            );
          },
        ),
      ),
    );
  }
}

class _NotificationCard extends StatelessWidget {
  const _NotificationCard({required this.item, required this.onTap});

  final NotificationItem item;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      borderRadius: BorderRadius.circular(12),
      onTap: onTap,
      child: GcCard(
        child: Row(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Container(
              margin: const EdgeInsets.only(top: 7),
              width: 9,
              height: 9,
              decoration: BoxDecoration(
                shape: BoxShape.circle,
                color: item.isRead ? GcColors.borderPrimary : GcColors.textPrimary,
              ),
            ),
            const SizedBox(width: GcTokens.spaceMd),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    item.title,
                    style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w700),
                  ),
                  const SizedBox(height: 4),
                  Text(
                    item.message,
                    style: const TextStyle(color: GcColors.textSecondary, height: 1.4),
                  ),
                  const SizedBox(height: GcTokens.spaceSm),
                  Text(
                    _formatDate(item.createdAt),
                    style: const TextStyle(fontSize: 12, color: GcColors.textTertiary),
                  ),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }
}

String _formatDate(DateTime value) {
  final local = value.toLocal();
  final month = local.month.toString().padLeft(2, '0');
  final day = local.day.toString().padLeft(2, '0');
  final hour = local.hour.toString().padLeft(2, '0');
  final minute = local.minute.toString().padLeft(2, '0');
  return '${local.year}-$month-$day $hour:$minute';
}
