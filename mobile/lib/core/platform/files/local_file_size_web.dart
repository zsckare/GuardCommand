/// Browser paths are not real filesystem paths. Pending Web attachments will
/// later provide their bytes directly; returning zero keeps optimistic demo
/// metadata safe until the server responds with the authoritative size.
Future<int> localFileSize(String path) async => 0;
