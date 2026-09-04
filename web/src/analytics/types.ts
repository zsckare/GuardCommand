export type ProfitabilityRow = {
  clientId: string
  clientName: string
  locationId: string
  locationName: string
  revenue: string
  laborCost: string
  regularCost: string
  overtimeCost: string
  doubleTimeCost: string
  grossProfit: string
  grossMarginPercent: string
  hoursBilled: string
  hoursPaid: string
}
export type Profitability = {
  from: string
  to: string
  revenue: string
  laborCost: string
  regularCost: string
  overtimeCost: string
  doubleTimeCost: string
  grossProfit: string
  grossMarginPercent: string
  hoursBilled: string
  hoursPaid: string
  rows: ProfitabilityRow[]
}
