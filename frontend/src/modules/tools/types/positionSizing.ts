export type TradeSide = 'long' | 'short'

export type RiskStatus = 'safe' | 'near_limit' | 'over_limit'

export type SymbolPreset = 'BTCUSDT' | 'ETHUSDT' | 'CUSTOM'

export interface PositionSizingInputs {
  /** Account equity E (USDT) */
  equity: number
  availableBalance: number
  usedMargin: number
  /** Max total notional exposure (USDT) */
  maxTotalNotional: number
  /** 0–1 */
  maxMarginUsageRate: number

  /** Absolute single-trade risk budget (USDT); synced with riskPct */
  riskAmount: number
  /** Single-trade risk as fraction of equity (0–1) */
  riskPct: number
  /** Max account risk exposure as fraction of equity (0–1) */
  maxAccountRiskPct: number
  maxAllowedLoss: number
  allowMultiplePositions: boolean

  symbolPreset: SymbolPreset
  customSymbol: string
  side: TradeSide
  entryPrice: number
  stopPrice: number
  takeProfitPrice: number | null
  leverage: number
  /** Fee rate as fraction (e.g. 0.0005 = 0.05%) */
  feeRate: number
  /** Slippage as fraction of price */
  slippagePct: number
  quantityPrecision: number
}

export interface LadderLegInput {
  id: string
  /** Share of total risk budget (0–1); legs should sum ≈ 1 */
  allocationPct: number
  entryPrice: number
  stopPrice: number
  takeProfitPrice: number | null
}

export interface PositionSizingResult {
  stopDistanceAbs: number
  stopDistancePct: number
  riskBudget: number
  suggestedNotional: number
  suggestedQuantity: number
  initialMargin: number
  estimatedStopLoss: number
  estimatedTakeProfit: number | null
  riskReward: number | null
  remainingAvailable: number
  feeEstimate: number
  effectiveEntry: number
  effectiveStop: number
  warnings: string[]
  blockers: string[]
  canTrade: boolean
}

export interface LadderLegResult {
  id: string
  allocationPct: number
  entryPrice: number
  stopPrice: number
  riskBudget: number
  notional: number
  quantity: number
  margin: number
  estimatedStopLoss: number
  warnings: string[]
  blockers: string[]
  canTrade: boolean
}

/** Prefix fill: legs 1..k assumed filled; later legs skipped. */
export interface LadderFillScenario {
  filledCount: number
  label: string
  weightedAvgEntry: number
  totalNotional: number
  totalMargin: number
  totalStopRisk: number
  riskBudgetUsed: number
}

export interface LadderAggregate {
  legs: LadderLegResult[]
  weightedAvgEntry: number
  totalNotional: number
  totalMargin: number
  totalStopRisk: number
  totalQuantity: number
  allocationSum: number
  /** Unified stop applied to every leg (USDT price). */
  unifiedStopPrice: number
  /** Cumulative fill scenarios: 1 / 1–2 / … / all. */
  fillScenarios: LadderFillScenario[]
  warnings: string[]
  blockers: string[]
  canTrade: boolean
}

export interface RiskAnalysis {
  accountRiskUsage: number
  singleRiskBudgetUsage: number
  notionalCapUsage: number
  marginUsage: number
  status: RiskStatus
  liquidationHint: string
  notes: string[]
}

export interface LeverageCompareRow {
  leverage: number
  margin: number
  marginUsage: number
}

export interface SavedRiskProfile {
  id: string
  name: string
  savedAt: string
  inputs: PositionSizingInputs
  ladder: LadderLegInput[]
  ladderEnabled: boolean
}
