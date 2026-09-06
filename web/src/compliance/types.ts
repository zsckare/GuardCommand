export type CredentialType = {
  id: string
  name: string
  description?: string | null
  requiresExpiration: boolean
  warningDaysBeforeExpiration: number
  active: boolean
}

export type EmployeeCredential = {
  id: string
  employeeId: string
  credentialTypeId: string
  credentialTypeName: string
  credentialNumber?: string | null
  issuedDate?: string | null
  expirationDate?: string | null
  issuingAuthority?: string | null
  status: string
  notes?: string | null
  originalFileName?: string | null
  documentContentType?: string | null
  hasDocument: boolean
}

export type AssignmentRequirement = {
  id: string
  credentialTypeId: string
  credentialTypeName: string
  locationId?: string | null
  siteId?: string | null
  requirementLevel: string
}

export type ComplianceIssue = {
  employeeId: string
  employeeName: string
  credentialTypeId: string
  credentialTypeName: string
  issue: string
  expirationDate?: string | null
}

export type ComplianceDashboard = {
  expiredCount: number
  expiring7DaysCount: number
  expiring30DaysCount: number
  expiring90DaysCount: number
  issues: ComplianceIssue[]
}
