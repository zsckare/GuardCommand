export type ProfitabilityRow = {
  clientId: string
  clientName: string
  locationId: string
  locationName: string
  siteId?: string | null
  siteName?: string | null
  revenue: string
  additionalItemsRevenue: string
  laborCost: string
  regularCost: string
  overtimeCost: string
  doubleTimeCost: string
  grossProfit: string
  grossMarginPercent: string
  hoursBilled: string
  hoursPaid: string
}

export type ProfitabilityComparison = {
  from: string
  to: string
  revenue: string
  laborCost: string
  grossProfit: string
  grossMarginPercent: string
  revenueChangePercent?: string | null
  laborCostChangePercent?: string | null
  grossProfitChangePercent?: string | null
  marginPointChange: string
}

export type Profitability = {
  from: string
  to: string
  revenue: string
  additionalItemsRevenue: string
  laborCost: string
  unallocatedSalaryCost: string
  regularCost: string
  overtimeCost: string
  doubleTimeCost: string
  grossProfit: string
  grossMarginPercent: string
  hoursBilled: string
  hoursPaid: string
  rows: ProfitabilityRow[]
  comparison?: ProfitabilityComparison | null
}
