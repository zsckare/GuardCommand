export type ClientPortalPermission =
  | 'dashboard'
  | 'schedule'
  | 'live_operations'
  | 'dar'
  | 'incidents'
  | 'patrols'
  | 'post_orders'
  | 'invoices'
  | 'documents'

export const clientPortalPermissions: Array<{
  code: ClientPortalPermission
  label: string
}> = [
  { code: 'dashboard', label: 'Dashboard' },
  { code: 'schedule', label: 'Schedule' },
  { code: 'live_operations', label: 'Live Operations' },
  { code: 'dar', label: 'DAR' },
  { code: 'incidents', label: 'Incident Reports' },
  { code: 'patrols', label: 'Patrol Activity' },
  { code: 'post_orders', label: 'Post Orders' },
  { code: 'invoices', label: 'Invoices' },
  { code: 'documents', label: 'Documents' },
]

export type ClientPortalMe = {
  id: string
  companyId: string
  clientId: string
  name: string
  email: string
  clientName: string
  permissions: ClientPortalPermission[]
}

export type ClientPortalUser = {
  id: string
  clientId: string
  name: string
  email: string
  status: 'ACTIVE' | 'DISABLED'
  permissions: ClientPortalPermission[]
  lastLoginAt?: string | null
  createdAt: string
}

export type PortalDashboard = {
  clientName: string
  guardsOnDuty: number
  activeLocations: number
  upcomingShifts: number
  recentDarEntries: number
  recentIncidents: number
  openInvoices: number
  outstandingBalance: string
}

export type PortalScheduleShift = {
  id: string
  locationId: string
  locationName: string
  siteId?: string | null
  siteName?: string | null
  startLocalDateTime: string
  endLocalDateTime: string
  officerDisplayName?: string | null
  status: string
}

export type PortalLiveShift = {
  id: string
  locationName: string
  siteName?: string | null
  officerDisplayName?: string | null
  startLocalDateTime: string
  endLocalDateTime: string
  clockedInAt?: string | null
  status: string
}

export type PortalDarEntry = {
  id: string
  shiftId: string
  locationName: string
  siteName?: string | null
  officerDisplayName?: string | null
  activityType: string
  priority: string
  occurredAt: string
  notes: string
  attachmentCount: number
}

export type PortalIncident = {
  id: string
  shiftId: string
  locationName: string
  siteName?: string | null
  officerDisplayName?: string | null
  incidentType: string
  severity: string
  status: string
  occurredAt: string
  locationDetails?: string | null
  description: string
  actionTaken?: string | null
  attachmentCount: number
}

export type PortalPatrol = {
  id: string
  shiftId: string
  locationName: string
  siteName?: string | null
  name: string
  status: string
  scheduledAt?: string | null
  startedAt?: string | null
  completedAt?: string | null
  checkpointCount: number
  completedCheckpointCount: number
}

export type PortalPatrolDetail = {
  patrol: PortalPatrol
  checkpoints: Array<{
    id: string
    name: string
    status: string
    required: boolean
    completedAt?: string | null
    completionNote?: string | null
  }>
}

export type PortalPostOrder = {
  id: string
  locationName: string
  title: string
  versionId: string
  versionNumber: number
  originalFileName: string
  mimeType: string
  publishedAt: string
}

export type PortalInvoice = {
  id: string
  invoiceNumber: string
  periodFrom: string
  periodTo: string
  invoiceDate: string
  dueDate?: string | null
  total: string
  paid: string
  credits: string
  balance: string
  paymentStatus: string
}

export type PortalDocument = {
  id: string
  title: string
  description?: string | null
  category: string
  originalFileName: string
  mimeType: string
  fileSizeBytes: number
  createdAt: string
}

export type PortalAttachment = {
  id: string
  originalFileName: string
  mimeType: string
  fileSizeBytes: number
  createdAt: string
}
