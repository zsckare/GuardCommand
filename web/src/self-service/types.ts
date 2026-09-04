export type OpenShiftRequest = {
  id: string
  shiftId: string
  employeeId: string
  employeeName: string
  status: string
  requestedAt: string
  decisionNote?: string | null
}

export type ShiftSwap = {
  id: string
  shiftId: string
  requestedByEmployeeId: string
  requestedByEmployeeName: string
  proposedEmployeeId?: string | null
  acceptedByEmployeeId?: string | null
  status: string
  employeeNote?: string | null
  supervisorNote?: string | null
  createdAt: string
}
