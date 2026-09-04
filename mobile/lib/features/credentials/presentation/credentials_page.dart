import 'package:flutter/material.dart';

import '../../../shared/widgets/gc_card.dart';
import '../../../shared/widgets/gc_empty_state.dart';
import '../../../shared/widgets/gc_page_header.dart';
import '../../self_service/data/mobile_self_service_repository.dart';
import '../../self_service/models/mobile_self_service_models.dart';

/// Read-only employee view of licenses/certifications and their current status.
class CredentialsPage extends StatefulWidget {
  const CredentialsPage({required this.repository, super.key});

  final MobileSelfServiceRepository repository;

  @override
  State<CredentialsPage> createState() => _CredentialsPageState();
}

class _CredentialsPageState extends State<CredentialsPage> {
  List<EmployeeCredentialItem> _items = const [];
  bool _loading = true;
  String? _error;

  @override
  void initState() { super.initState(); _load(); }

  Future<void> _load() async {
    setState(() { _loading = true; _error = null; });
    try {
      final items = await widget.repository.getCredentials();
      if (mounted) setState(() => _items = items);
    } catch (error) {
      if (mounted) setState(() => _error = error.toString());
    } finally {
      if (mounted) setState(() => _loading = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Credentials')),
      body: RefreshIndicator(
        onRefresh: _load,
        child: ListView(
          padding: const EdgeInsets.all(20),
          children: [
            const GcPageHeader(
              title: 'Credentials',
              subtitle: 'Licenses and certifications used for shift eligibility.',
            ),
            const SizedBox(height: 16),
            if (_loading) const Center(child: CircularProgressIndicator())
            else if (_error != null) GcEmptyState(  icon: Icons.error_outline,title: 'Unable to load credentials', message: _error!)
            else if (_items.isEmpty) const GcEmptyState(  icon: Icons.error_outline,title: 'No credentials', message: 'No credentials are currently on file.')
            else ..._items.map((item) => Padding(
              padding: const EdgeInsets.only(bottom: 12),
              child: GcCard(child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Row(mainAxisAlignment: MainAxisAlignment.spaceBetween, children: [
                  Expanded(child: Text(item.credentialTypeName, style: Theme.of(context).textTheme.titleMedium)),
                  Text(item.status, style: TextStyle(fontWeight: FontWeight.w600, color: _statusColor(context, item.status))),
                ]),
                if (item.credentialNumber != null) Text('Number: ${item.credentialNumber}'),
                if (item.issuingAuthority != null) Text('Issued by: ${item.issuingAuthority}'),
                if (item.expirationDate != null) Text('Expires: ${item.expirationDate}'),
              ])),
            )),
          ],
        ),
      ),
    );
  }

  Color _statusColor(BuildContext context, String status) {
    if (status == 'EXPIRED' || status == 'SUSPENDED') return Theme.of(context).colorScheme.error;
    return Theme.of(context).colorScheme.primary;
  }
}
