/// Mutation types that are safe to replay in Offline V1.
///
/// Create DAR / Incident operations are deliberately absent: without a backend
/// idempotency key, a lost response followed by retry could create duplicates.
enum SyncOperationType {
  acknowledgePostOrder,
  completeTask,
  reopenTask,
  startPatrol,
  completePatrolCheckpoint,
  completePatrol,
  updateDar,
  updateIncidentDraft;

  String get storageValue => name;
}
