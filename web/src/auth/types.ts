export type LoginRequest = {
  tenantCode: string
  email: string
  password: string
}

export type LoginResponse = {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
}

export type RefreshRequest = {
  refreshToken: string
}

export type RefreshResponse = {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
}

export type CurrentUser = {
  employeeId: string
  companyId: string
  employeeNumber: string
  firstName: string
  lastName: string
  email: string | null
  permissions: string[]
  isPlatformSuperAdmin: boolean
}

export type TenantSummary = {
  id: string
  name: string
  tenantCode: string
}

export type AvailableTenantsResponse = { tenants: TenantSummary[] }

export type TenantSwitchResponse = LoginResponse & { companyId: string }