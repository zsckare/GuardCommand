/// Mutation types that are safe to replay in Offline V1.
///
/// Create DAR / Incident operations are safe because Mobile supplies a stable
/// clientGeneratedId that the backend uses as the resource UUID.
enum SyncOperationType {
  acknowledgePostOrder,
  completeTask,
  reopenTask,
  startPatrol,
  completePatrolCheckpoint,
  completePatrol,
  createDar,
  updateDar,
  uploadDarAttachment,
  createIncidentDraft,
  updateIncidentDraft,
  uploadIncidentAttachment;

  String get storageValue => name;
}
