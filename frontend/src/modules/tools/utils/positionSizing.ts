import type {
  LadderAggregate,
  LadderFillScenario,
  LadderLegInput,
  LadderLegResult,
  LeverageCompareRow,
  PositionSizingInputs,
  PositionSizingResult,
  RiskAnalysis,
  RiskStatus,
  TradeSide,
} from '@/modules/tools/types/positionSizing'

export const DEFAULT_INPUTS: PositionSizingInputs = {
  equity: 10_000,
  availableBalance: 10_000,
  usedMargin: 0,
  maxTotalNotional: 50_000,
  maxMarginUsageRate: 0.5,
  riskAmount: 100,
  riskPct: 0.01,
  maxAccountRiskPct: 0.05,
  maxAllowedLoss: 500,
  allowMultiplePositions: true,
  symbolPreset: 'BTCUSDT',
  customSymbol: '',
  side: 'long',
  entryPrice: 60_000,
  stopPrice: 58_800,
  takeProfitPrice: null,
  leverage: 5,
  feeRate: 0.0005,
  slippagePct: 0.0005,
  quantityPrecision: 8,
}

export const DEFAULT_LADDER: LadderLegInput[] = [
  { id: 'leg-1', allocationPct: 0.4, entryPrice: 60_000, stopPrice: 58_800, takeProfitPrice: null },
  { id: 'leg-2', allocationPct: 0.3, entryPrice: 59_500, stopPrice: 58_800, takeProfitPrice: null },
  { id: 'leg-3', allocationPct: 0.3, entryPrice: 59_000, stopPrice: 58_800, takeProfitPrice: null },
]

export const LEVERAGE_COMPARE_LEVELS = [1, 2, 3, 5, 10] as const

const EPS = 1e-12

export function clamp(n: number, min: number, max: number): number {
  if (!Number.isFinite(n)) return min
  return Math.min(max, Math.max(min, n))
}

export function roundTo(n: number, digits: number): number {
  if (!Number.isFinite(n)) return 0
  const d = clamp(Math.floor(digits), 0, 8)
  const f = 10 ** d
  return Math.round(n * f) / f
}

/** Coerce UI / JSON numbers; empty or invalid → fallback. */
export function finiteOr(n: unknown, fallback = 0): number {
  const v = typeof n === 'number' ? n : Number(n)
  return Number.isFinite(v) ? v : fallback
}

/**
 * Round quantity without collapsing a positive size to 0
 * (common when price is high and precision is coarse).
 */
export function roundQuantity(rawQty: number, digits: number): number {
  if (!Number.isFinite(rawQty) || rawQty <= 0) return 0
  const d = clamp(Math.floor(digits), 0, 8)
  const rounded = roundTo(rawQty, d)
  if (rounded > 0) return rounded
  return 1 / 10 ** d
}

export function formatUsdt(n: number, digits = 2): string {
  if (!Number.isFinite(n)) return '—'
  return n.toLocaleString('en-US', {
    minimumFractionDigits: digits,
    maximumFractionDigits: digits,
  })
}

export function formatQty(n: number, digits: number): string {
  if (!Number.isFinite(n)) return '—'
  return n.toLocaleString('en-US', {
    minimumFractionDigits: 0,
    maximumFractionDigits: clamp(digits, 0, 8),
  })
}

export function formatPct(fraction: number, digits = 2): string {
  if (!Number.isFinite(fraction)) return '—'
  return `${(fraction * 100).toFixed(digits)}%`
}

export function symbolLabel(inputs: PositionSizingInputs): string {
  if (inputs.symbolPreset === 'CUSTOM') {
    return inputs.customSymbol.trim() || 'CUSTOM'
  }
  return inputs.symbolPreset
}

/** Apply slippage against the trader (worse fill). */
export function effectiveEntryPrice(entry: number, side: TradeSide, slippagePct: number): number {
  const s = Math.max(0, slippagePct)
  return side === 'long' ? entry * (1 + s) : entry * (1 - s)
}

export function effectiveStopPrice(stop: number, side: TradeSide, slippagePct: number): number {
  const s = Math.max(0, slippagePct)
  return side === 'long' ? stop * (1 - s) : stop * (1 + s)
}

export function validateStopDirection(
  side: TradeSide,
  entry: number,
  stop: number,
): string | null {
  if (!(entry > 0) || !(stop > 0)) return '入场价与止损价必须为正数'
  if (side === 'long' && stop >= entry) return '做多时止损价必须低于入场价'
  if (side === 'short' && stop <= entry) return '做空时止损价必须高于入场价'
  return null
}

function stopDistancePct(entry: number, stop: number): number {
  if (!(entry > 0)) return 0
  return Math.abs(entry - stop) / entry
}

/**
 * Single-trade risk budget = equity × riskPct (preset loss ratio).
 * riskAmount is kept in sync in the UI as the USDT display of that ratio.
 */
export function resolveRiskBudget(equity: number, riskPct: number, riskAmount: number): number {
  const e = Math.max(0, finiteOr(equity))
  const pct = clamp(finiteOr(riskPct), 0, 1)
  const fromPct = e * pct
  if (fromPct > 0) return fromPct
  return Math.max(0, finiteOr(riskAmount))
}

/**
 * Core sizing: Notional = Risk / D (USDT).
 * Take-profit is optional — sizing never depends on it.
 */
export function computePositionSizing(inputs: PositionSizingInputs): PositionSizingResult {
  const warnings: string[] = []
  const hardBlockers: string[] = []
  const softBlockers: string[] = []

  const equity = finiteOr(inputs.equity)
  const availableBalance = finiteOr(inputs.availableBalance)
  const usedMargin = Math.max(0, finiteOr(inputs.usedMargin))
  const maxTotalNotional = Math.max(0, finiteOr(inputs.maxTotalNotional))
  const maxMarginUsageRate = clamp(finiteOr(inputs.maxMarginUsageRate, 0.5), 0, 1)
  const riskAmount = Math.max(0, finiteOr(inputs.riskAmount))
  const riskPct = clamp(finiteOr(inputs.riskPct), 0, 1)
  const maxAccountRiskPct = clamp(finiteOr(inputs.maxAccountRiskPct, 0.05), 0, 1)
  const maxAllowedLoss = Math.max(0, finiteOr(inputs.maxAllowedLoss, Number.POSITIVE_INFINITY))
  const entryPrice = finiteOr(inputs.entryPrice)
  const stopPrice = finiteOr(inputs.stopPrice)
  const takeProfitPrice =
    inputs.takeProfitPrice == null ? null : finiteOr(inputs.takeProfitPrice, NaN)
  const leverage = Math.max(1, finiteOr(inputs.leverage, 1))
  const feeRate = Math.max(0, finiteOr(inputs.feeRate))
  const slippagePct = Math.max(0, finiteOr(inputs.slippagePct))
  const qtyDigits = clamp(Math.floor(finiteOr(inputs.quantityPrecision, 4)), 0, 8)

  if (!(equity > 0)) hardBlockers.push('账户总资金必须大于 0')
  if (!(availableBalance >= 0)) hardBlockers.push('可用资金不能为负')
  if (!(entryPrice > 0) || !(stopPrice > 0)) {
    hardBlockers.push('入场价 / 止损价必须大于 0')
  }

  const dirErr = validateStopDirection(inputs.side, entryPrice, stopPrice)
  if (dirErr) hardBlockers.push(dirErr)

  const riskBudget = resolveRiskBudget(equity, riskPct, riskAmount)
  if (!(riskBudget > 0)) {
    hardBlockers.push('单笔风险预算必须大于 0（请在风险设置里填写风险比例）')
  }

  const effEntry = effectiveEntryPrice(entryPrice, inputs.side, slippagePct)
  const effStop = effectiveStopPrice(stopPrice, inputs.side, slippagePct)
  const d = stopDistancePct(effEntry, effStop)
  if (d < EPS) hardBlockers.push('止损距离过小，无法安全计算仓位')

  let suggestedNotional = 0
  let suggestedQuantity = 0
  let initialMargin = 0
  let feeEstimate = 0
  let estimatedStopLoss = 0
  let estimatedTakeProfit: number | null = null
  let riskReward: number | null = null
  let remainingAvailable = availableBalance

  if (hardBlockers.length === 0) {
    suggestedNotional = riskBudget / d
    suggestedQuantity = roundQuantity(suggestedNotional / effEntry, qtyDigits)
    initialMargin = suggestedNotional / leverage
    feeEstimate = suggestedNotional * feeRate * 2
    estimatedStopLoss = suggestedNotional * d + feeEstimate / 2
    remainingAvailable = availableBalance - initialMargin - feeEstimate / 2

    const tp = takeProfitPrice != null && Number.isFinite(takeProfitPrice) ? takeProfitPrice : null
    if (tp != null && tp > 0) {
      const tpOk = inputs.side === 'long' ? tp > entryPrice : tp < entryPrice
      if (!tpOk) {
        warnings.push('止盈方向与交易方向不一致，无法计算盈亏比')
      } else {
        const rewardPct = Math.abs(tp - effEntry) / effEntry
        estimatedTakeProfit = suggestedNotional * rewardPct - feeEstimate / 2
        if (estimatedStopLoss > EPS) {
          riskReward = estimatedTakeProfit / estimatedStopLoss
        }
      }
    }

    if (riskBudget > maxAllowedLoss + EPS) {
      softBlockers.push('单笔风险预算超过「最大允许亏损金额」')
    }
    if (equity > 0 && riskBudget / equity > maxAccountRiskPct + EPS) {
      softBlockers.push('单笔风险超过「最大账户风险敞口」')
    }
    if (suggestedNotional > maxTotalNotional + EPS) {
      softBlockers.push('建议名义仓位超过「最大总名义仓位」上限')
    }
    const marginUsage = equity > 0 ? (usedMargin + initialMargin) / equity : 1
    if (marginUsage > maxMarginUsageRate + EPS) {
      softBlockers.push('开仓后保证金使用率将超过上限')
    }
    if (initialMargin + feeEstimate > availableBalance + EPS) {
      softBlockers.push('可用资金不足以覆盖初始保证金与预估手续费')
    }
    if (estimatedStopLoss > riskBudget * 1.05) {
      warnings.push('计入滑点/手续费后，触及止损的预计亏损略高于风险预算')
    }
  }

  const blockers = [...hardBlockers, ...softBlockers]

  return {
    stopDistanceAbs: Math.abs(effEntry - effStop),
    stopDistancePct: d,
    riskBudget: roundTo(riskBudget, 2),
    suggestedNotional: roundTo(suggestedNotional, 2),
    suggestedQuantity,
    initialMargin: roundTo(initialMargin, 2),
    estimatedStopLoss: roundTo(estimatedStopLoss, 2),
    estimatedTakeProfit:
      estimatedTakeProfit == null ? null : roundTo(estimatedTakeProfit, 2),
    riskReward: riskReward == null ? null : roundTo(riskReward, 2),
    remainingAvailable: roundTo(remainingAvailable, 2),
    feeEstimate: roundTo(feeEstimate, 2),
    effectiveEntry: roundTo(effEntry, 4),
    effectiveStop: roundTo(effStop, 4),
    warnings,
    blockers,
    canTrade: hardBlockers.length === 0 && softBlockers.length === 0 && suggestedNotional > 0,
  }
}

/** Blank ladder template: equal risk share; user fills each entry price. */
export function buildBlankLadderLegs(options: {
  legCount: number
  baseEntry: number
  stopPrice: number
}): LadderLegInput[] {
  const n = clamp(Math.floor(options.legCount), 1, 6)
  const alloc = roundTo(1 / n, 4)
  const legs: LadderLegInput[] = []
  for (let i = 0; i < n; i++) {
    legs.push({
      id: `leg-${i + 1}`,
      allocationPct: i === n - 1 ? roundTo(1 - alloc * (n - 1), 4) : alloc,
      entryPrice: roundTo(Math.max(EPS, options.baseEntry), 4),
      stopPrice: options.stopPrice,
      takeProfitPrice: null,
    })
  }
  return legs
}

function scenarioLabel(filledCount: number, total: number): string {
  if (filledCount >= total) return `全部 ${total} 笔成交`
  if (filledCount === 1) return '仅第 1 笔成交'
  return `第 1–${filledCount} 笔成交（后段未成交）`
}

/** Build prefix fill scenarios from ordered leg results. */
export function buildFillScenarios(legs: LadderLegResult[]): LadderFillScenario[] {
  const scenarios: LadderFillScenario[] = []
  const total = legs.length
  if (total === 0) return scenarios

  for (let k = 1; k <= total; k++) {
    const slice = legs.slice(0, k)
    const ok = slice.every((l) => l.canTrade)
    if (!ok) {
      scenarios.push({
        filledCount: k,
        label: scenarioLabel(k, total),
        weightedAvgEntry: 0,
        totalNotional: 0,
        totalMargin: 0,
        totalStopRisk: 0,
        riskBudgetUsed: 0,
      })
      continue
    }
    const totalNotional = slice.reduce((s, l) => s + l.notional, 0)
    const totalMargin = slice.reduce((s, l) => s + l.margin, 0)
    const totalStopRisk = slice.reduce((s, l) => s + l.estimatedStopLoss, 0)
    const riskBudgetUsed = slice.reduce((s, l) => s + l.riskBudget, 0)
    const weightedAvgEntry =
      totalNotional > EPS
        ? slice.reduce((s, l) => s + l.entryPrice * l.notional, 0) / totalNotional
        : 0
    scenarios.push({
      filledCount: k,
      label: scenarioLabel(k, total),
      weightedAvgEntry: roundTo(weightedAvgEntry, 4),
      totalNotional: roundTo(totalNotional, 2),
      totalMargin: roundTo(totalMargin, 2),
      totalStopRisk: roundTo(totalStopRisk, 2),
      riskBudgetUsed: roundTo(riskBudgetUsed, 2),
    })
  }
  return scenarios
}

/**
 * Ladder sizing with a single unified stop.
 * Each leg: risk_i = totalRisk × allocationPct_i, notional_i = risk_i / distance_i.
 */
export function computeLadder(
  inputs: PositionSizingInputs,
  legs: LadderLegInput[],
  unifiedStopPrice?: number,
): LadderAggregate {
  const warnings: string[] = []
  const blockers: string[] = []
  const allocationSum = legs.reduce((s, l) => s + Math.max(0, l.allocationPct), 0)
  const stopPrice = finiteOr(
    unifiedStopPrice != null ? unifiedStopPrice : inputs.stopPrice,
    finiteOr(inputs.stopPrice),
  )

  if (legs.length === 0) blockers.push('请至少添加一笔分仓')
  if (Math.abs(allocationSum - 1) > 0.02) {
    warnings.push(`各笔风险占比合计为 ${formatPct(allocationSum)}，建议合计为 100%`)
  }
  if (!inputs.allowMultiplePositions && legs.length > 1) {
    blockers.push('当前设置不允许同时持有多个仓位')
  }
  if (!(stopPrice > 0)) blockers.push('统一止损价必须大于 0')

  const base = computePositionSizing(inputs)
  const totalRiskBudget = base.riskBudget

  const legResults: LadderLegResult[] = legs.map((leg, index) => {
    const legBlockers: string[] = []
    const legWarnings: string[] = []
    const alloc = Math.max(0, leg.allocationPct)
    const riskBudget = totalRiskBudget * alloc
    const entryPrice = finiteOr(leg.entryPrice)

    const dirErr = validateStopDirection(inputs.side, entryPrice, stopPrice)
    if (dirErr) legBlockers.push(dirErr)
    if (!(entryPrice > 0)) legBlockers.push('建仓价必须为正')
    if (riskBudget <= 0) legBlockers.push('该笔风险预算为 0')

    const effEntry = effectiveEntryPrice(entryPrice, inputs.side, inputs.slippagePct)
    const effStop = effectiveStopPrice(stopPrice, inputs.side, inputs.slippagePct)
    const d = stopDistancePct(effEntry, effStop)
    if (d < EPS) legBlockers.push('止损距离过小')

    let notional = 0
    let quantity = 0
    let margin = 0
    let estimatedStopLoss = 0

    if (legBlockers.length === 0) {
      notional = riskBudget / d
      quantity = roundQuantity(notional / effEntry, inputs.quantityPrecision)
      margin = inputs.leverage > 0 ? notional / inputs.leverage : notional
      const fee = notional * Math.max(0, inputs.feeRate)
      estimatedStopLoss = notional * d + fee
      if (d < 0.005) {
        legWarnings.push(`第 ${index + 1} 笔止损很近，同等风险下名义仓位会很大`)
      }
    }

    return {
      id: leg.id,
      allocationPct: alloc,
      entryPrice,
      stopPrice,
      riskBudget: roundTo(riskBudget, 2),
      notional: roundTo(notional, 2),
      quantity,
      margin: roundTo(margin, 2),
      estimatedStopLoss: roundTo(estimatedStopLoss, 2),
      warnings: legWarnings,
      blockers: legBlockers,
      canTrade: legBlockers.length === 0 && notional > 0,
    }
  })

  const fillScenarios = buildFillScenarios(legResults)
  const full = fillScenarios[fillScenarios.length - 1]
  const okLegs = legResults.filter((l) => l.canTrade)
  const totalNotional = full?.totalNotional ?? 0
  const totalMargin = full?.totalMargin ?? 0
  const totalStopRisk = full?.totalStopRisk ?? 0
  const totalQuantity = okLegs.reduce((s, l) => s + l.quantity, 0)
  const weightedAvgEntry = full?.weightedAvgEntry ?? 0

  if (totalNotional > inputs.maxTotalNotional + EPS) {
    blockers.push('分仓合计名义仓位超过总名义上限')
  }
  if (
    inputs.equity > 0 &&
    (inputs.usedMargin + totalMargin) / inputs.equity > inputs.maxMarginUsageRate + EPS
  ) {
    blockers.push('分仓合计后保证金使用率将超限')
  }
  if (totalMargin > inputs.availableBalance + EPS) {
    blockers.push('可用资金不足以覆盖分仓合计保证金')
  }
  if (totalStopRisk > totalRiskBudget * 1.08) {
    warnings.push('全部分仓成交后，合计止损风险略高于总风险预算（含手续费/滑点）')
  }
  if (totalStopRisk > inputs.maxAllowedLoss + EPS) {
    blockers.push('分仓合计止损风险超过最大允许亏损')
  }

  legResults.forEach((leg, i) => {
    const firstBlocker = leg.blockers[0]
    const firstWarning = leg.warnings[0]
    if (firstBlocker) blockers.push(`第 ${i + 1} 笔: ${firstBlocker}`)
    if (firstWarning) warnings.push(firstWarning)
  })

  // Ladder sizing only needs equity + risk + stop; ignore single-ticket entry blockers when legs exist.
  const baseHardOnly =
    base.riskBudget <= 0 || !(inputs.equity > 0)
      ? base.blockers
      : base.blockers.filter(
          (b) =>
            b.includes('风险') ||
            b.includes('账户总资金') ||
            b.includes('可用资金不能为负'),
        )

  return {
    legs: legResults,
    weightedAvgEntry: roundTo(weightedAvgEntry, 4),
    totalNotional: roundTo(totalNotional, 2),
    totalMargin: roundTo(totalMargin, 2),
    totalStopRisk: roundTo(totalStopRisk, 2),
    totalQuantity: roundTo(totalQuantity, inputs.quantityPrecision),
    allocationSum: roundTo(allocationSum, 4),
    unifiedStopPrice: roundTo(stopPrice, 4),
    fillScenarios,
    warnings: [...warnings],
    blockers: [...baseHardOnly, ...blockers].filter((v, i, a) => a.indexOf(v) === i),
    canTrade: blockers.length === 0 && okLegs.length === legs.length && legs.length > 0,
  }
}

export function analyzeRisk(
  inputs: PositionSizingInputs,
  result: PositionSizingResult,
  ladder: LadderAggregate | null,
  ladderEnabled: boolean,
): RiskAnalysis {
  const equity = Math.max(inputs.equity, EPS)
  const notional = ladderEnabled && ladder ? ladder.totalNotional : result.suggestedNotional
  const margin = ladderEnabled && ladder ? ladder.totalMargin : result.initialMargin
  const stopRisk = ladderEnabled && ladder ? ladder.totalStopRisk : result.estimatedStopLoss
  const riskBudget = result.riskBudget

  const accountRiskUsage = stopRisk / equity
  const singleRiskBudgetUsage = riskBudget > 0 ? stopRisk / riskBudget : 0
  const notionalCapUsage =
    inputs.maxTotalNotional > 0 ? notional / inputs.maxTotalNotional : 0
  const marginUsage = (inputs.usedMargin + margin) / equity

  const notes: string[] = [
    '强平距离仅为线性合约粗估，不等于交易所真实强平价。',
    '杠杆降低的是保证金占用，不会缩小止损触发时的账户亏损（名义仓位相同时）。',
    '仓位单位为 USDT 名义；止盈价可选，不影响按风险算仓。',
  ]

  const over =
    accountRiskUsage > inputs.maxAccountRiskPct + EPS ||
    notionalCapUsage > 1 + EPS ||
    marginUsage > inputs.maxMarginUsageRate + EPS ||
    stopRisk > inputs.maxAllowedLoss + EPS ||
    (ladderEnabled ? Boolean(ladder && !ladder.canTrade) : !result.canTrade)

  const near =
    !over &&
    (accountRiskUsage > inputs.maxAccountRiskPct * 0.8 ||
      notionalCapUsage > 0.8 ||
      marginUsage > inputs.maxMarginUsageRate * 0.8 ||
      singleRiskBudgetUsage > 0.9)

  const status: RiskStatus = over ? 'over_limit' : near ? 'near_limit' : 'safe'

  const maintRate = 0.005
  let liquidationHint = '无法估算（缺少有效仓位）'
  const refEntry =
    ladderEnabled && ladder && ladder.weightedAvgEntry > 0
      ? ladder.weightedAvgEntry
      : inputs.entryPrice
  if (notional > 0 && margin > 0 && refEntry > 0) {
    const qty = notional / refEntry
    const buffer = Math.max(0, margin - notional * maintRate)
    const move = qty > 0 ? buffer / qty : 0
    const liq = inputs.side === 'long' ? refEntry - move : refEntry + move
    if (liq > 0) {
      liquidationHint = `粗估参考价约 ${formatUsdt(liq, 2)} USDT（非交易所强平价）`
    }
  }

  return {
    accountRiskUsage: roundTo(accountRiskUsage, 4),
    singleRiskBudgetUsage: roundTo(singleRiskBudgetUsage, 4),
    notionalCapUsage: roundTo(notionalCapUsage, 4),
    marginUsage: roundTo(marginUsage, 4),
    status,
    liquidationHint,
    notes,
  }
}

export function compareLeverages(
  notional: number,
  equity: number,
  usedMargin: number,
  levels: readonly number[] = LEVERAGE_COMPARE_LEVELS,
): LeverageCompareRow[] {
  const n = Math.max(0, notional)
  const e = Math.max(equity, EPS)
  return levels.map((leverage) => {
    const margin = leverage > 0 ? n / leverage : n
    return {
      leverage,
      margin: roundTo(margin, 2),
      marginUsage: roundTo((usedMargin + margin) / e, 4),
    }
  })
}

/** Keep riskAmount and riskPct linked when one changes. */
export function syncRiskFromPct(equity: number, riskPct: number): number {
  return roundTo(Math.max(0, equity) * clamp(riskPct, 0, 1), 2)
}

export function syncRiskPctFromAmount(equity: number, riskAmount: number): number {
  if (!(equity > 0)) return 0
  return roundTo(clamp(riskAmount / equity, 0, 1), 4)
}

export function buildCopyText(payload: {
  symbol: string
  side: TradeSide
  result: PositionSizingResult
  ladderEnabled: boolean
  ladder: LadderAggregate | null
}): string {
  const { symbol, side, result, ladderEnabled, ladder } = payload
  const lines = [
    `Position Sizing Lab — ${symbol} ${side === 'long' ? 'LONG' : 'SHORT'}`,
    `Risk budget: ${formatUsdt(result.riskBudget)} USDT`,
    `Stop distance: ${formatPct(result.stopDistancePct)}`,
  ]
  if (ladderEnabled && ladder) {
    lines.push(
      `Unified stop: ${formatUsdt(ladder.unifiedStopPrice, 4)}`,
      `Ladder notional (all filled): ${formatUsdt(ladder.totalNotional)} USDT`,
      `Ladder margin: ${formatUsdt(ladder.totalMargin)} USDT`,
      `Ladder stop risk: ${formatUsdt(ladder.totalStopRisk)} USDT`,
      `Avg entry (all): ${formatUsdt(ladder.weightedAvgEntry, 4)}`,
    )
    ladder.legs.forEach((leg, i) => {
      lines.push(
        `  Leg ${i + 1}: entry ${formatUsdt(leg.entryPrice, 4)} · risk share ${formatPct(leg.allocationPct)} → notional ${formatUsdt(leg.notional)} USDT`,
      )
    })
    if (ladder.fillScenarios.length) {
      lines.push('Fill scenarios:')
      for (const s of ladder.fillScenarios) {
        lines.push(
          `  ${s.label}: avg ${formatUsdt(s.weightedAvgEntry, 4)} · notional ${formatUsdt(s.totalNotional)} · stop loss ${formatUsdt(s.totalStopRisk)} USDT`,
        )
      }
    }
  } else {
    lines.push(
      `Suggested notional: ${formatUsdt(result.suggestedNotional)} USDT`,
      `Initial margin: ${formatUsdt(result.initialMargin)} USDT`,
      `Est. stop loss: ${formatUsdt(result.estimatedStopLoss)} USDT`,
      `R/R: ${result.riskReward == null ? '— (TP optional)' : result.riskReward}`,
    )
  }
  lines.push('Disclaimer: risk tool only — not trading advice.')
  return lines.join('\n')
}
