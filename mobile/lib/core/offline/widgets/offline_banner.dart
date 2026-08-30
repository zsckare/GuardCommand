import 'package:flutter/material.dart';

import '../../../shared/theme/gc_colors.dart';
import '../../../shared/theme/gc_tokens.dart';
import '../connectivity/connectivity_controller.dart';
import '../sync/sync_status_controller.dart';

/// Global operational status shown above every authenticated tab.
///
/// Priority is deliberate:
/// 1. FAILED needs employee attention.
/// 2. Offline explains why saved data/pending changes remain local.
/// 3. Syncing confirms that queued work is actively being sent.
/// 4. Pending tells the employee work is safely queued but not finished yet.
class OfflineBanner extends StatelessWidget {
  const OfflineBanner({
    required this.controller,
    required this.syncStatusController,
    required this.child,
    this.onFailuresTap,
    super.key,
  });

  final ConnectivityController controller;
  final SyncStatusController syncStatusController;
  final Widget child;
  final VoidCallback? onFailuresTap;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: Listenable.merge([
        controller,
        syncStatusController,
      ]),
      builder: (context, _) {
        final status = _status();

        return Column(
          children: [
            if (status != null)
              GestureDetector(
                behavior: HitTestBehavior.opaque,
                onTap: status.isActionable ? onFailuresTap : null,
                child: Container(
                width: double.infinity,
                padding: const EdgeInsets.symmetric(
                  horizontal: GcTokens.spaceMd,
                  vertical: GcTokens.spaceSm,
                ),
                color: status.background,
                child: SafeArea(
                  bottom: false,
                  child: Row(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      if (status.showProgress)
                        const SizedBox(
                          width: 14,
                          height: 14,
                          child: CircularProgressIndicator(
                            strokeWidth: 2,
                            color: GcColors.textPrimary,
                          ),
                        )
                      else
                        Icon(
                          status.icon,
                          size: 16,
                          color: status.foreground,
                        ),
                      const SizedBox(width: GcTokens.spaceSm),
                      Flexible(
                        child: Text(
                          status.text,
                          textAlign: TextAlign.center,
                          style: TextStyle(
                            color: status.foreground,
                            fontSize: 12,
                            fontWeight: FontWeight.w600,
                          ),
                        ),
                      ),
                    ],
                  ),
                ),
              ),
              ),
            Expanded(child: child),
          ],
        );
      },
    );
  }

  _BannerStatus? _status() {
    final failed = syncStatusController.failedCount;
    final pending = syncStatusController.pendingCount;

    if (failed > 0) {
      return _BannerStatus(
        text: failed == 1
            ? '1 change needs attention'
            : '$failed changes need attention',
        icon: Icons.error_outline,
        background: GcColors.errorSoft,
        foreground: GcColors.errorPrimary,
        isActionable: true,
      );
    }

    if (controller.isOffline) {
      final suffix = pending == 0
          ? 'Showing saved data'
          : pending == 1
              ? '1 change pending sync'
              : '$pending changes pending sync';

      return _BannerStatus(
        text: 'Offline · $suffix',
        icon: Icons.cloud_off_outlined,
        background: GcColors.warningSoft,
        foreground: GcColors.warningPrimary,
      );
    }

    if (syncStatusController.isSyncing) {
      return const _BannerStatus(
        text: 'Syncing changes…',
        icon: Icons.sync,
        background: GcColors.backgroundTertiary,
        foreground: GcColors.textPrimary,
        showProgress: true,
      );
    }

    if (pending > 0) {
      return _BannerStatus(
        text: pending == 1
            ? '1 change pending sync'
            : '$pending changes pending sync',
        icon: Icons.cloud_upload_outlined,
        background: GcColors.warningSoft,
        foreground: GcColors.warningPrimary,
      );
    }

    return null;
  }
}

class _BannerStatus {
  const _BannerStatus({
    required this.text,
    required this.icon,
    required this.background,
    required this.foreground,
    this.showProgress = false,
    this.isActionable = false,
  });

  final String text;
  final IconData icon;
  final Color background;
  final Color foreground;
  final bool showProgress;
  final bool isActionable;
}
