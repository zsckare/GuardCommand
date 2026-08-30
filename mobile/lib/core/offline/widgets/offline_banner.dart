import 'package:flutter/material.dart';

import '../../../shared/theme/gc_colors.dart';
import '../../../shared/theme/gc_tokens.dart';
import '../connectivity/connectivity_controller.dart';

/// Global indicator shown while the device has no network transport.
class OfflineBanner extends StatelessWidget {
  const OfflineBanner({required this.controller, required this.child, super.key});

  final ConnectivityController controller;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    return ListenableBuilder(
      listenable: controller,
      builder: (context, _) => Column(
        children: [
          if (controller.isOffline)
            Container(
              width: double.infinity,
              padding: const EdgeInsets.symmetric(
                horizontal: GcTokens.spaceMd,
                vertical: GcTokens.spaceSm,
              ),
              color: GcColors.warningPrimary,
              child: const SafeArea(
                bottom: false,
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    Icon(Icons.cloud_off_outlined, size: 16),
                    SizedBox(width: GcTokens.spaceSm),
                    Flexible(
                      child: Text(
                        'Offline · Showing saved data',
                        textAlign: TextAlign.center,
                        style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600),
                      ),
                    ),
                  ],
                ),
              ),
            ),
          Expanded(child: child),
        ],
      ),
    );
  }
}
