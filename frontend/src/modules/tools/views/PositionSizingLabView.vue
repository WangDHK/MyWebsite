<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import type {
  LadderLegInput,
  PositionSizingInputs,
  SavedRiskProfile,
  TradeSide,
} from '@/modules/tools/types/positionSizing'
import {
  LEVERAGE_COMPARE_LEVELS,
  analyzeRisk,
  buildCopyText,
  compareLeverages,
  computeLadder,
  computePositionSizing,
  formatPct,
  formatUsdt,
  DEFAULT_INPUTS,
  DEFAULT_LADDER,
  buildBlankLadderLegs,
  syncRiskFromPct,
  syncRiskPctFromAmount,
  symbolLabel,
} from '@/modules/tools/utils/positionSizing'
import {
  loadLabState,
  loadProfiles,
  saveLabState,
  saveProfiles,
} from '@/modules/tools/utils/positionSizingStorage'

const { t } = useI18n()
const initial = loadLabState()
const inputs = reactive<PositionSizingInputs>({ ...initial.inputs })
const ladder = reactive<LadderLegInput[]>(initial.ladder.map((l) => ({ ...l })))
const ladderEnabled = ref(initial.ladderEnabled)
const profiles = ref<SavedRiskProfile[]>(loadProfiles())
const profileName = ref('')
const copyHint = ref<string | null>(null)
const syncingRisk = ref(false)

/** Collapsible panels — account/risk start collapsed so the trade ticket stays primary. */
const openAccount = ref(false)
const openRisk = ref(false)
const openAdvanced = ref(false)
const openLadder = ref(false)
const openLeverage = ref(false)
const openProfiles = ref(false)
const result = computed(() => computePositionSizing(inputs))
const ladderResult = computed(() => computeLadder(inputs, ladder, inputs.stopPrice))
const risk = computed(() =>
  analyzeRisk(inputs, result.value, ladderResult.value, ladderEnabled.value),
)
const leverageRows = computed(() => {
  const notional = ladderEnabled.value
    ? ladderResult.value.totalNotional
    : result.value.suggestedNotional
  return compareLeverages(notional, inputs.equity, inputs.usedMargin, LEVERAGE_COMPARE_LEVELS)
})

const statusLabel = computed(() => {
  switch (risk.value.status) {
    case 'safe':
      return '安全'
    case 'near_limit':
      return '接近上限'
    default:
      return '超出限制'
  }
})

const accountSummary = computed(
  () =>
    `权益 ${formatUsdt(inputs.equity, 0)} · 可用 ${formatUsdt(inputs.availableBalance, 0)} · 已用保证金 ${formatUsdt(inputs.usedMargin, 0)}`,
)

const riskSummary = computed(
  () =>
    `单笔风险 ${formatUsdt(inputs.riskAmount, 0)} (${formatPct(inputs.riskPct, 1)}) · 敞口上限 ${formatPct(inputs.maxAccountRiskPct, 0)}`,
)

/** Display metrics: single ticket, or ladder totals when 分批建仓 is on. */
const displayNotional = computed(() =>
  ladderEnabled.value ? ladderResult.value.totalNotional : result.value.suggestedNotional,
)
const displayMargin = computed(() =>
  ladderEnabled.value ? ladderResult.value.totalMargin : result.value.initialMargin,
)
const displayStopLoss = computed(() =>
  ladderEnabled.value ? ladderResult.value.totalStopRisk : result.value.estimatedStopLoss,
)
const displayRemaining = computed(() =>
  ladderEnabled.value
    ? roundRemaining(inputs.availableBalance, displayMargin.value)
    : result.value.remainingAvailable,
)

function roundRemaining(available: number, margin: number): number {
  return Math.round((available - margin) * 100) / 100
}

/** Plain-language teaching line for risk → notional. */
const teachLine = computed(() => {
  if (!(result.value.riskBudget > 0)) return null
  if (ladderEnabled.value && ladderResult.value.legs.length) {
    return `单笔风险 ${formatUsdt(result.value.riskBudget)} USDT（权益的 ${formatPct(inputs.riskPct)}），按各笔风险占比与建仓价换算名义仓位；统一止损 ${formatUsdt(inputs.stopPrice, 4)}`
  }
  if (!(result.value.suggestedNotional > 0)) return null
  return `愿意亏 ${formatUsdt(result.value.riskBudget)} USDT（${formatPct(inputs.riskPct)}）÷ 止损距离 ${formatPct(result.value.stopDistancePct)} = 建议名义仓位 ${formatUsdt(result.value.suggestedNotional)} USDT`
})

/** Keep ladder leg stop fields aligned with the unified stop (for saved state). */
watch(
  () => inputs.stopPrice,
  (stop) => {
    for (const leg of ladder) {
      leg.stopPrice = stop
    }
  },
)

const priceMarks = computed(() => {
  const prices = [inputs.entryPrice, inputs.stopPrice]
  if (inputs.takeProfitPrice != null && inputs.takeProfitPrice > 0) {
    prices.push(inputs.takeProfitPrice)
  }
  const min = Math.min(...prices)
  const max = Math.max(...prices)
  const span = Math.max(max - min, 1e-8)
  const pos = (p: number) => ((p - min) / span) * 100
  return {
    entry: pos(inputs.entryPrice),
    stop: pos(inputs.stopPrice),
    tp:
      inputs.takeProfitPrice != null && inputs.takeProfitPrice > 0
        ? pos(inputs.takeProfitPrice)
        : null,
    long: inputs.side === 'long',
  }
})

watch(
  [inputs, ladder, ladderEnabled],
  () => {
    saveLabState({
      inputs: { ...inputs },
      ladder: ladder.map((l) => ({ ...l })),
      ladderEnabled: ladderEnabled.value,
    })
  },
  { deep: true },
)

function onRiskPctChange() {
  if (syncingRisk.value) return
  syncingRisk.value = true
  inputs.riskAmount = syncRiskFromPct(inputs.equity, inputs.riskPct)
  syncingRisk.value = false
}

function onRiskAmountChange() {
  if (syncingRisk.value) return
  syncingRisk.value = true
  inputs.riskPct = syncRiskPctFromAmount(inputs.equity, inputs.riskAmount)
  syncingRisk.value = false
}

function onEquityChange() {
  if (syncingRisk.value) return
  syncingRisk.value = true
  inputs.riskAmount = syncRiskFromPct(inputs.equity, inputs.riskPct)
  if (inputs.availableBalance > inputs.equity) {
    inputs.availableBalance = inputs.equity
  }
  syncingRisk.value = false
}

function setSide(side: TradeSide) {
  inputs.side = side
}

function resetAll() {
  Object.assign(inputs, { ...DEFAULT_INPUTS })
  ladder.splice(0, ladder.length, ...DEFAULT_LADDER.map((l) => ({ ...l })))
  ladderEnabled.value = false
  openAccount.value = false
  openRisk.value = false
}

function addLeg() {
  const n = ladder.length + 1
  const alloc = 1 / n
  for (const leg of ladder) {
    leg.allocationPct = alloc
  }
  ladder.push({
    id: `leg-${Date.now()}`,
    allocationPct: alloc,
    entryPrice: inputs.entryPrice,
    stopPrice: inputs.stopPrice,
    takeProfitPrice: null,
  })
  const sum = ladder.slice(0, -1).reduce((s, l) => s + l.allocationPct, 0)
  const last = ladder.at(-1)
  if (last) last.allocationPct = Math.max(0, 1 - sum)
}

function removeLeg(id: string) {
  const idx = ladder.findIndex((l) => l.id === id)
  if (idx >= 0 && ladder.length > 1) ladder.splice(idx, 1)
}

/** Create N blank legs with equal risk share; user fills each entry price. */
function applyLadderTemplate(count: 2 | 3 | 4) {
  const legs = buildBlankLadderLegs({
    legCount: count,
    baseEntry: inputs.entryPrice,
    stopPrice: inputs.stopPrice,
  })
  ladder.splice(0, ladder.length, ...legs)
  ladderEnabled.value = true
  openLadder.value = true
}

async function copyResult() {
  const text = buildCopyText({
    symbol: symbolLabel(inputs),
    side: inputs.side,
    result: result.value,
    ladderEnabled: ladderEnabled.value,
    ladder: ladderResult.value,
  })
  try {
    await navigator.clipboard.writeText(text)
    copyHint.value = '已复制'
  } catch {
    copyHint.value = '复制失败'
  }
  window.setTimeout(() => {
    copyHint.value = null
  }, 1600)
}

function saveProfile() {
  const name = profileName.value.trim() || `配置 ${profiles.value.length + 1}`
  const item: SavedRiskProfile = {
    id: `profile-${Date.now()}`,
    name,
    savedAt: new Date().toISOString(),
    inputs: { ...inputs },
    ladder: ladder.map((l) => ({ ...l })),
    ladderEnabled: ladderEnabled.value,
  }
  profiles.value = [item, ...profiles.value].slice(0, 12)
  saveProfiles(profiles.value)
  profileName.value = ''
}

function loadProfile(id: string) {
  const item = profiles.value.find((p) => p.id === id)
  if (!item) return
  Object.assign(inputs, { ...item.inputs })
  ladder.splice(0, ladder.length, ...item.ladder.map((l) => ({ ...l })))
  ladderEnabled.value = item.ladderEnabled
}

function deleteProfile(id: string) {
  profiles.value = profiles.value.filter((p) => p.id !== id)
  saveProfiles(profiles.value)
}

function usageClass(rate: number, soft = 0.8, hard = 1): string {
  if (rate > hard) return 'is-danger'
  if (rate > soft) return 'is-warn'
  return 'is-ok'
}
</script>

<template>
  <section class="page-shell page-shell-wide pslab">
    <RouterLink to="/tools" class="page-back-link">{{ t('common.backToTools') }}</RouterLink>

    <header class="pslab-top">
      <div>
        <p class="page-kicker">{{ t('pages.positionSizing.kicker') }}</p>
        <h1 class="page-title">{{ t('pages.positionSizing.title') }}</h1>
        <p class="page-lead">{{ t('pages.positionSizing.lead') }}</p>
      </div>
      <div class="pslab-top__actions">
        <button type="button" class="ps-btn" @click="resetAll">重置</button>
        <button type="button" class="ps-btn ps-btn--primary" @click="copyResult">
          {{ copyHint ?? '复制结果' }}
        </button>
      </div>
    </header>

    <!-- Collapsed config chips -->
    <div class="pslab-config">
      <button
        type="button"
        class="pslab-chip"
        :class="{ 'is-open': openAccount }"
        @click="openAccount = !openAccount"
      >
        <span class="pslab-chip__label">本金账户</span>
        <span class="pslab-chip__sum">{{ accountSummary }}</span>
        <span class="pslab-chip__chev">{{ openAccount ? '收起' : '配置' }}</span>
      </button>
      <button
        type="button"
        class="pslab-chip"
        :class="{ 'is-open': openRisk }"
        @click="openRisk = !openRisk"
      >
        <span class="pslab-chip__label">风险管理</span>
        <span class="pslab-chip__sum">{{ riskSummary }}</span>
        <span class="pslab-chip__chev">{{ openRisk ? '收起' : '配置' }}</span>
      </button>
    </div>

    <div v-if="openAccount" class="pslab-drawer">
      <div class="pslab-drawer__head">
        <h2>本金账户</h2>
        <button type="button" class="ps-link" @click="openAccount = false">完成并收起</button>
      </div>
      <div class="pslab-form-grid">
        <label class="ps-field">
          账户总资金 (USDT)
          <input v-model.number="inputs.equity" type="number" min="0" step="any" @change="onEquityChange" />
        </label>
        <label class="ps-field">
          当前可用资金
          <input v-model.number="inputs.availableBalance" type="number" min="0" step="any" />
        </label>
        <label class="ps-field">
          已占用保证金
          <input v-model.number="inputs.usedMargin" type="number" min="0" step="any" />
        </label>
        <label class="ps-field">
          最大总名义仓位
          <input v-model.number="inputs.maxTotalNotional" type="number" min="0" step="any" />
        </label>
        <label class="ps-field">
          最大保证金使用率 (%)
          <input
            :value="Number((inputs.maxMarginUsageRate * 100).toFixed(2))"
            type="number"
            min="1"
            max="100"
            step="1"
            @input="
              inputs.maxMarginUsageRate = Number(($event.target as HTMLInputElement).value) / 100
            "
          />
        </label>
      </div>
    </div>

    <div v-if="openRisk" class="pslab-drawer">
      <div class="pslab-drawer__head">
        <h2>风险管理</h2>
        <button type="button" class="ps-link" @click="openRisk = false">完成并收起</button>
      </div>
      <div class="pslab-form-grid">
        <label class="ps-field">
          单笔风险占比（占权益 %）
          <input
            :value="Number((inputs.riskPct * 100).toFixed(2))"
            type="number"
            min="0"
            max="100"
            step="0.1"
            @input="
              inputs.riskPct = Number(($event.target as HTMLInputElement).value) / 100;
              onRiskPctChange()
            "
          />
        </label>
        <label class="ps-field">
          对应亏损金额 (USDT)
          <input
            v-model.number="inputs.riskAmount"
            type="number"
            min="0"
            step="any"
            @change="onRiskAmountChange"
          />
        </label>
        <label class="ps-field">
          最大账户风险敞口 (%)
          <input
            :value="Number((inputs.maxAccountRiskPct * 100).toFixed(2))"
            type="number"
            min="0"
            max="100"
            step="0.1"
            @input="
              inputs.maxAccountRiskPct = Number(($event.target as HTMLInputElement).value) / 100
            "
          />
        </label>
        <label class="ps-field">
          最大允许亏损
          <input v-model.number="inputs.maxAllowedLoss" type="number" min="0" step="any" />
        </label>
        <label class="ps-check ps-check--block">
          <input v-model="inputs.allowMultiplePositions" type="checkbox" />
          允许同时持有多个仓位
        </label>
      </div>
    </div>

    <!-- Main workspace -->
    <div class="pslab-main">
      <section class="pslab-card">
        <div class="pslab-card__title-row">
          <h2>交易参数</h2>
          <div class="pslab-side">
            <button
              type="button"
              class="pslab-side__btn"
              :class="{ 'is-long': inputs.side === 'long' }"
              @click="setSide('long')"
            >
              做多
            </button>
            <button
              type="button"
              class="pslab-side__btn"
              :class="{ 'is-short': inputs.side === 'short' }"
              @click="setSide('short')"
            >
              做空
            </button>
          </div>
        </div>

        <div class="pslab-form-grid">
          <label class="ps-field">
            品种
            <select v-model="inputs.symbolPreset">
              <option value="BTCUSDT">BTCUSDT</option>
              <option value="ETHUSDT">ETHUSDT</option>
              <option value="CUSTOM">自定义</option>
            </select>
          </label>
          <label v-if="inputs.symbolPreset === 'CUSTOM'" class="ps-field">
            自定义代码
            <input v-model="inputs.customSymbol" type="text" placeholder="SOLUSDT" />
          </label>
          <label class="ps-field">
            入场价
            <input v-model.number="inputs.entryPrice" type="number" min="0" step="any" />
          </label>
          <label class="ps-field">
            止损价
            <input v-model.number="inputs.stopPrice" type="number" min="0" step="any" />
          </label>
          <label class="ps-field">
            止盈价（可选）
            <input
              :value="inputs.takeProfitPrice ?? ''"
              type="number"
              min="0"
              step="any"
              placeholder="不填也能算仓位"
              @input="
                inputs.takeProfitPrice =
                  ($event.target as HTMLInputElement).value.trim() === ''
                    ? null
                    : Number(($event.target as HTMLInputElement).value)
              "
            />
          </label>
          <label class="ps-field">
            杠杆
            <input v-model.number="inputs.leverage" type="number" min="1" max="125" step="1" />
          </label>
        </div>

        <button type="button" class="ps-fold" @click="openAdvanced = !openAdvanced">
          {{ openAdvanced ? '收起' : '展开' }}手续费 / 滑点
        </button>
        <div v-if="openAdvanced" class="pslab-form-grid ps-fold-body">
          <label class="ps-field">
            手续费率 (%)
            <input
              :value="Number((inputs.feeRate * 100).toFixed(4))"
              type="number"
              min="0"
              step="0.01"
              @input="inputs.feeRate = Number(($event.target as HTMLInputElement).value) / 100"
            />
          </label>
          <label class="ps-field">
            滑点 (%)
            <input
              :value="Number((inputs.slippagePct * 100).toFixed(4))"
              type="number"
              min="0"
              step="0.01"
              @input="inputs.slippagePct = Number(($event.target as HTMLInputElement).value) / 100"
            />
          </label>
        </div>
      </section>

      <section class="pslab-card pslab-card--result">
        <div class="pslab-card__title-row">
          <h2>建议开仓（名义）</h2>
          <span class="pslab-pill" :class="`is-${risk.status}`">{{ statusLabel }}</span>
        </div>

        <p v-if="teachLine" class="pslab-teach">{{ teachLine }}</p>

        <div
          v-if="result.blockers.length && result.suggestedNotional <= 0"
          class="ps-alert is-danger"
        >
          <ul>
            <li v-for="(b, i) in result.blockers" :key="i">{{ b }}</li>
          </ul>
        </div>
        <div v-else-if="result.blockers.length" class="ps-alert is-danger">
          <p>参考名义仓位已计算，但超出限制：</p>
          <ul>
            <li v-for="(b, i) in result.blockers" :key="i">{{ b }}</li>
          </ul>
        </div>
        <div v-if="result.warnings.length" class="ps-alert is-warn">
          <ul>
            <li v-for="(w, i) in result.warnings" :key="i">{{ w }}</li>
          </ul>
        </div>

        <div class="pslab-hero pslab-hero--3">
          <div class="pslab-hero__item is-accent-big">
            <span>{{ ladderEnabled ? '合计名义仓位' : '建议名义仓位' }}</span>
            <strong>{{ displayNotional > 0 ? formatUsdt(displayNotional) : '—' }}</strong>
            <small>USDT（按风险预算开这么大）</small>
          </div>
          <div class="pslab-hero__item is-loss">
            <span>{{ ladderEnabled ? '合计止损预计亏损' : '触及止损预计亏损' }}</span>
            <strong>{{ displayStopLoss > 0 ? formatUsdt(displayStopLoss) : '—' }}</strong>
            <small>USDT ≈ 你的风险预算</small>
          </div>
          <div class="pslab-hero__item is-gain">
            <span>盈亏比 R/R</span>
            <strong>{{ result.riskReward != null ? result.riskReward : '—' }}</strong>
            <small>{{ result.riskReward != null ? '倍' : '止盈可选' }}</small>
          </div>
        </div>

        <div class="pslab-rail" :class="{ 'is-long': priceMarks.long, 'is-short': !priceMarks.long }">
          <div class="pslab-rail__track" />
          <div class="pslab-rail__mark is-stop" :style="{ left: `${priceMarks.stop}%` }">SL</div>
          <div class="pslab-rail__mark is-entry" :style="{ left: `${priceMarks.entry}%` }">EN</div>
          <div
            v-if="priceMarks.tp != null"
            class="pslab-rail__mark is-tp"
            :style="{ left: `${priceMarks.tp}%` }"
          >
            TP
          </div>
        </div>

        <div class="pslab-kv">
          <div><span>所需保证金</span><b>{{ formatUsdt(displayMargin) }} USDT</b></div>
          <div>
            <span>{{ ladderEnabled ? '加权均价' : '止损距离' }}</span>
            <b>
              {{
                ladderEnabled
                  ? formatUsdt(ladderResult.weightedAvgEntry, 4)
                  : formatPct(result.stopDistancePct)
              }}
            </b>
          </div>
          <div>
            <span>预计止盈</span>
            <b :class="{ 'text-gain': result.estimatedTakeProfit != null }">
              {{ result.estimatedTakeProfit == null ? '—' : `${formatUsdt(result.estimatedTakeProfit)} USDT` }}
            </b>
          </div>
          <div><span>开仓后剩余可用</span><b>{{ formatUsdt(displayRemaining) }} USDT</b></div>
        </div>
      </section>

      <aside class="pslab-card">
        <h2 class="pslab-aside-title">风险仪表</h2>
        <div class="pslab-usage">
          <div>
            <div class="pslab-usage__label">
              <span>账户风险</span><span>{{ formatPct(risk.accountRiskUsage) }}</span>
            </div>
            <div class="pslab-usage__bar">
              <i
                :class="
                  usageClass(
                    risk.accountRiskUsage,
                    inputs.maxAccountRiskPct * 0.8,
                    inputs.maxAccountRiskPct,
                  )
                "
                :style="{ width: `${Math.min(risk.accountRiskUsage * 100, 100)}%` }"
              />
            </div>
          </div>
          <div>
            <div class="pslab-usage__label">
              <span>风险预算使用</span><span>{{ formatPct(risk.singleRiskBudgetUsage) }}</span>
            </div>
            <div class="pslab-usage__bar">
              <i
                :class="usageClass(risk.singleRiskBudgetUsage)"
                :style="{ width: `${Math.min(risk.singleRiskBudgetUsage * 100, 100)}%` }"
              />
            </div>
          </div>
          <div>
            <div class="pslab-usage__label">
              <span>名义上限</span><span>{{ formatPct(risk.notionalCapUsage) }}</span>
            </div>
            <div class="pslab-usage__bar">
              <i
                :class="usageClass(risk.notionalCapUsage)"
                :style="{ width: `${Math.min(risk.notionalCapUsage * 100, 100)}%` }"
              />
            </div>
          </div>
          <div>
            <div class="pslab-usage__label">
              <span>保证金占用</span><span>{{ formatPct(risk.marginUsage) }}</span>
            </div>
            <div class="pslab-usage__bar">
              <i
                :class="
                  usageClass(
                    risk.marginUsage,
                    inputs.maxMarginUsageRate * 0.8,
                    inputs.maxMarginUsageRate,
                  )
                "
                :style="{ width: `${Math.min(risk.marginUsage * 100, 100)}%` }"
              />
            </div>
          </div>
        </div>
        <p class="pslab-note">{{ risk.liquidationHint }}</p>
      </aside>
    </div>

    <!-- Secondary collapsibles -->
    <div class="pslab-more">
      <details class="pslab-details" :open="openLadder" @toggle="openLadder = ($event.target as HTMLDetailsElement).open">
        <summary>分批建仓计划 <em v-if="ladderEnabled">已启用</em></summary>
        <div class="pslab-details__body">
          <p class="pslab-note">
            总风险 = 权益 × 单笔风险比例。每笔填写<strong>建仓价</strong>与<strong>风险占比</strong>；止损统一用上方「止损价」。
            结果为各价位应开的 <strong>USDT 名义仓位</strong>，并给出「只成交前几笔」时的均价与止损金额。
          </p>

          <label class="ps-check">
            <input v-model="ladderEnabled" type="checkbox" />
            启用分批建仓
          </label>

          <template v-if="ladderEnabled">
            <div class="pslab-unified-stop">
              <span>统一止损价</span>
              <strong>{{ formatUsdt(inputs.stopPrice, 4) }}</strong>
              <small>在上方交易参数中修改</small>
            </div>

            <div class="pslab-preset-btns">
              <button type="button" class="ps-btn" @click="applyLadderTemplate(2)">2 笔模板</button>
              <button type="button" class="ps-btn" @click="applyLadderTemplate(3)">3 笔模板</button>
              <button type="button" class="ps-btn" @click="applyLadderTemplate(4)">4 笔模板</button>
            </div>

            <div v-for="(leg, idx) in ladder" :key="leg.id" class="pslab-leg">
              <div class="pslab-leg__head">
                <strong>第 {{ idx + 1 }} 笔建仓</strong>
                <button
                  v-if="ladder.length > 1"
                  type="button"
                  class="ps-link muted"
                  @click="removeLeg(leg.id)"
                >
                  移除
                </button>
              </div>
              <div class="pslab-form-grid">
                <label class="ps-field">
                  建仓价
                  <input v-model.number="leg.entryPrice" type="number" min="0" step="any" />
                </label>
                <label class="ps-field">
                  风险占比 (%)
                  <input
                    :value="Number((leg.allocationPct * 100).toFixed(1))"
                    type="number"
                    min="0"
                    max="100"
                    step="0.1"
                    @input="
                      leg.allocationPct = Number(($event.target as HTMLInputElement).value) / 100
                    "
                  />
                </label>
              </div>
              <div class="pslab-leg__out">
                <span>
                  该笔风险 <b>{{ formatUsdt(ladderResult.legs[idx]?.riskBudget ?? 0) }}</b> USDT
                </span>
                <span>
                  建议名义 <b>{{ formatUsdt(ladderResult.legs[idx]?.notional ?? 0) }}</b> USDT
                </span>
                <span>
                  保证金 <b>{{ formatUsdt(ladderResult.legs[idx]?.margin ?? 0) }}</b> USDT
                </span>
                <span class="text-loss">
                  止损亏 <b>{{ formatUsdt(ladderResult.legs[idx]?.estimatedStopLoss ?? 0) }}</b> USDT
                </span>
              </div>
              <p
                v-if="ladderResult.legs[idx]?.warnings?.length"
                class="pslab-leg__warn"
              >
                {{ ladderResult.legs[idx].warnings[0] }}
              </p>
            </div>

            <button type="button" class="ps-btn" @click="addLeg">添加建仓点</button>

            <div v-if="ladderResult.blockers.length" class="ps-alert is-danger">
              <ul>
                <li v-for="(b, i) in ladderResult.blockers" :key="i">{{ b }}</li>
              </ul>
            </div>
            <div v-if="ladderResult.warnings.length" class="ps-alert is-warn">
              <ul>
                <li v-for="(w, i) in ladderResult.warnings" :key="i">{{ w }}</li>
              </ul>
            </div>

            <h3 class="pslab-subhead">成交情景（前缀累计）</h3>
            <p class="pslab-note" style="margin-top: 0">
              假设按第 1 → 第 2 → … 顺序挂单；后面没接到时，看已成交部分的均价与止损金额。
            </p>
            <div class="pslab-scenario">
              <div class="pslab-scenario__head">
                <span>情景</span>
                <span>加权均价</span>
                <span>合计名义</span>
                <span>止损金额</span>
              </div>
              <div
                v-for="s in ladderResult.fillScenarios"
                :key="s.filledCount"
                class="pslab-scenario__row"
                :class="{ 'is-full': s.filledCount === ladder.length }"
              >
                <span>{{ s.label }}</span>
                <b>{{ s.totalNotional > 0 ? formatUsdt(s.weightedAvgEntry, 4) : '—' }}</b>
                <b>{{ s.totalNotional > 0 ? `${formatUsdt(s.totalNotional)} USDT` : '—' }}</b>
                <b class="text-loss">
                  {{ s.totalNotional > 0 ? `${formatUsdt(s.totalStopRisk)} USDT` : '—' }}
                </b>
              </div>
            </div>
          </template>
        </div>
      </details>

      <details
        class="pslab-details"
        :open="openLeverage"
        @toggle="openLeverage = ($event.target as HTMLDetailsElement).open"
      >
        <summary>杠杆对比</summary>
        <div class="pslab-details__body">
          <p class="pslab-note">名义仓位与风险不变，仅对比保证金占用。</p>
          <div class="ps-table">
            <div v-for="row in leverageRows" :key="row.leverage" class="ps-table__row" :class="{ 'is-on': row.leverage === inputs.leverage }">
              <span>{{ row.leverage }}x</span>
              <span>{{ formatUsdt(row.margin) }} USDT</span>
              <span>{{ formatPct(row.marginUsage) }}</span>
            </div>
          </div>
        </div>
      </details>

      <details
        class="pslab-details"
        :open="openProfiles"
        @toggle="openProfiles = ($event.target as HTMLDetailsElement).open"
      >
        <summary>配置存档</summary>
        <div class="pslab-details__body">
          <div class="pslab-profile-row">
            <input v-model="profileName" type="text" placeholder="配置名称" />
            <button type="button" class="ps-btn ps-btn--primary" @click="saveProfile">保存</button>
          </div>
          <ul v-if="profiles.length" class="pslab-profile-list">
            <li v-for="p in profiles" :key="p.id">
              <button type="button" class="ps-link" @click="loadProfile(p.id)">{{ p.name }}</button>
              <button type="button" class="ps-link muted" @click="deleteProfile(p.id)">删除</button>
            </li>
          </ul>
          <p v-else class="pslab-note">暂无存档</p>
        </div>
      </details>
    </div>

    <p class="pslab-foot">
      名义仓位 ≠ 保证金 ≠ 账户风险。杠杆不缩小止损亏损。强平相关仅为粗估。
    </p>
  </section>
</template>

<style scoped>
.pslab {
  /* Dark defaults — soft on violet glass */
  --gain: #34d399;
  --loss: #f87171;
  --warn: #fbbf24;
  --ps-inset: color-mix(in srgb, var(--color-fg) 7%, transparent);
  --ps-track: color-mix(in srgb, var(--color-fg) 12%, transparent);
  --ps-alert-danger-fg: #fecaca;
  --ps-alert-warn-fg: #fde68a;
  --ps-side-idle-bg: color-mix(in srgb, var(--color-fg) 4%, transparent);
  max-width: 68rem;
}

/* Light: deepen semantic colors so they stay readable on pale glass */
:global(html[data-theme='light']) .pslab {
  --gain: #047857;
  --loss: #b91c1c;
  --warn: #b45309;
  --ps-inset: color-mix(in srgb, var(--color-fg) 5%, #fff);
  --ps-track: color-mix(in srgb, var(--color-fg) 10%, transparent);
  --ps-alert-danger-fg: #991b1b;
  --ps-alert-warn-fg: #92400e;
  --ps-side-idle-bg: color-mix(in srgb, var(--color-fg) 3%, #fff);
}

.pslab-top {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 1rem;
  align-items: flex-end;
  margin-bottom: 1.25rem;
}

.pslab-top__actions {
  display: flex;
  gap: 0.5rem;
}

.pslab-config {
  display: grid;
  gap: 0.65rem;
  margin-bottom: 0.85rem;
}

@media (min-width: 768px) {
  .pslab-config {
    grid-template-columns: 1fr 1fr;
  }
}

.pslab-chip {
  display: grid;
  grid-template-columns: auto 1fr auto;
  gap: 0.65rem;
  align-items: center;
  width: 100%;
  text-align: left;
  padding: 0.85rem 1rem;
  border-radius: 1rem;
  border: 1px solid var(--color-border);
  background: var(--glass-panel-bg);
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
  color: var(--color-fg);
  cursor: pointer;
  transition:
    border-color 0.2s ease,
    background 0.2s ease;
}

.pslab-chip:hover,
.pslab-chip.is-open {
  border-color: color-mix(in srgb, var(--color-accent) 45%, var(--color-border));
  background: color-mix(in srgb, var(--color-accent) 10%, var(--glass-panel-bg));
}

.pslab-chip__label {
  font-size: 0.72rem;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: var(--color-accent);
  font-weight: 600;
}

.pslab-chip__sum {
  font-size: 0.82rem;
  color: var(--color-fg-muted);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.pslab-chip__chev {
  font-size: 0.78rem;
  color: var(--color-accent);
}

.pslab-drawer {
  margin-bottom: 0.85rem;
  padding: 1rem 1.1rem 1.15rem;
  border-radius: 1rem;
  border: 1px solid color-mix(in srgb, var(--color-accent) 28%, var(--color-border));
  background: var(--glass-panel-bg-strong);
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
  box-shadow: var(--glass-shadow);
}

.pslab-drawer__head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 0.85rem;
}

.pslab-drawer__head h2 {
  margin: 0;
  font-family: var(--font-display);
  font-size: 1rem;
}

.pslab-main {
  display: grid;
  gap: 0.85rem;
}

@media (min-width: 1024px) {
  .pslab-main {
    grid-template-columns: 1.05fr 1.2fr 0.85fr;
    align-items: start;
  }
}

.pslab-card {
  padding: 1.1rem;
  border-radius: 1.1rem;
  border: 1px solid var(--color-border);
  background: var(--glass-panel-bg);
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
  box-shadow: var(--glass-shadow);
  color: var(--color-fg);
}

.pslab-card--result {
  border-color: color-mix(in srgb, var(--color-accent) 32%, var(--color-border));
  background: color-mix(in srgb, var(--color-accent) 6%, var(--glass-panel-bg-strong));
}

.pslab-card__title-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 0.75rem;
  margin-bottom: 0.9rem;
}

.pslab-card__title-row h2,
.pslab-aside-title {
  margin: 0;
  font-family: var(--font-display);
  font-size: 1rem;
}

.pslab-form-grid {
  display: grid;
  gap: 0.7rem;
  grid-template-columns: 1fr;
}

@media (min-width: 560px) {
  .pslab-form-grid {
    grid-template-columns: 1fr 1fr;
  }
}

.ps-field {
  display: block;
  font-size: 0.75rem;
  color: var(--color-fg-muted);
}

.ps-field input,
.ps-field select,
.pslab-profile-row input {
  display: block;
  width: 100%;
  margin-top: 0.3rem;
  border-radius: 0.55rem;
  border: 1px solid var(--color-border);
  background: var(--glass-panel-bg-strong);
  color: var(--color-fg);
  padding: 0.5rem 0.65rem;
  outline: none;
  color-scheme: inherit;
}

.ps-field input:focus,
.ps-field select:focus,
.pslab-profile-row input:focus {
  border-color: color-mix(in srgb, var(--color-accent) 55%, var(--color-border));
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--color-accent) 18%, transparent);
}

.ps-field input:disabled {
  opacity: 0.65;
  cursor: not-allowed;
  background: var(--ps-inset);
}

.pslab-side {
  display: inline-grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.35rem;
}

.pslab-side__btn {
  border-radius: 999px;
  border: 1px solid var(--color-border);
  background: var(--ps-side-idle-bg);
  color: var(--color-fg-muted);
  padding: 0.35rem 0.75rem;
  font-size: 0.78rem;
  cursor: pointer;
}

.pslab-side__btn.is-long {
  color: var(--gain);
  border-color: color-mix(in srgb, var(--gain) 55%, var(--color-border));
  background: color-mix(in srgb, var(--gain) 16%, transparent);
  font-weight: 600;
}

.pslab-side__btn.is-short {
  color: var(--loss);
  border-color: color-mix(in srgb, var(--loss) 55%, var(--color-border));
  background: color-mix(in srgb, var(--loss) 16%, transparent);
  font-weight: 600;
}

.ps-btn {
  border-radius: 0.55rem;
  border: 1px solid var(--color-border);
  background: var(--glass-panel-bg-strong);
  color: var(--color-fg);
  padding: 0.45rem 0.85rem;
  font-size: 0.82rem;
  cursor: pointer;
}

.ps-btn:hover {
  border-color: color-mix(in srgb, var(--color-accent) 40%, var(--color-border));
}

.ps-btn--primary {
  border-color: color-mix(in srgb, var(--color-accent) 45%, var(--color-border));
  background: color-mix(in srgb, var(--color-accent) 16%, var(--glass-panel-bg-strong));
  color: var(--color-accent);
  font-weight: 600;
}

.ps-link {
  border: 0;
  background: none;
  color: var(--color-accent);
  cursor: pointer;
  font-size: 0.82rem;
  padding: 0;
}

.ps-link.muted {
  color: var(--color-fg-muted);
}

.ps-fold {
  margin-top: 0.75rem;
  border: 0;
  background: none;
  color: var(--color-fg-muted);
  font-size: 0.78rem;
  cursor: pointer;
  padding: 0;
}

.ps-fold-body {
  margin-top: 0.65rem;
}

.ps-check {
  display: inline-flex;
  align-items: center;
  gap: 0.4rem;
  font-size: 0.82rem;
  color: var(--color-fg-muted);
}

.ps-check--block {
  display: flex;
  margin-top: 0.35rem;
}

.pslab-pill {
  font-size: 0.72rem;
  letter-spacing: 0.06em;
  padding: 0.3rem 0.65rem;
  border-radius: 999px;
  border: 1px solid var(--color-border);
}

.pslab-pill.is-safe {
  color: var(--gain);
  border-color: color-mix(in srgb, var(--gain) 40%, transparent);
  background: color-mix(in srgb, var(--gain) 12%, transparent);
}

.pslab-pill.is-near_limit {
  color: var(--warn);
  border-color: color-mix(in srgb, var(--warn) 40%, transparent);
  background: color-mix(in srgb, var(--warn) 12%, transparent);
}

.pslab-pill.is-over_limit {
  color: var(--loss);
  border-color: color-mix(in srgb, var(--loss) 40%, transparent);
  background: color-mix(in srgb, var(--loss) 12%, transparent);
}

.pslab-teach {
  margin: 0 0 0.85rem;
  padding: 0.65rem 0.8rem;
  border-radius: 0.75rem;
  border: 1px solid color-mix(in srgb, var(--color-accent) 35%, var(--color-border));
  background: color-mix(in srgb, var(--color-accent) 12%, var(--glass-panel-bg-strong));
  color: var(--color-fg);
  font-size: 0.82rem;
  line-height: 1.45;
}

.pslab-hero {
  display: grid;
  gap: 0.55rem;
  grid-template-columns: 1fr 1fr;
  margin-bottom: 1rem;
}

.pslab-hero--3 {
  grid-template-columns: 1fr;
}

@media (min-width: 640px) {
  .pslab-hero--3 {
    grid-template-columns: 1.2fr 1fr 0.9fr;
  }
}

.pslab-hero__item.is-accent-big strong {
  font-size: 1.45rem;
}

.pslab-hero__item {
  padding: 0.75rem 0.8rem;
  border-radius: 0.85rem;
  border: 1px solid var(--color-border);
  background: var(--ps-inset);
}

.pslab-hero__item span {
  display: block;
  font-size: 0.7rem;
  color: var(--color-fg-muted);
}

.pslab-hero__item strong {
  display: block;
  margin-top: 0.25rem;
  font-family: var(--font-display);
  font-size: 1.2rem;
  color: var(--color-accent);
  line-height: 1.15;
}

.pslab-hero__item.is-loss strong {
  color: var(--loss);
}

.pslab-hero__item.is-gain strong {
  color: var(--gain);
}

.pslab-hero__item small {
  font-size: 0.68rem;
  color: var(--color-fg-muted);
}

.pslab-rail {
  position: relative;
  height: 2.4rem;
  margin-bottom: 0.9rem;
}

.pslab-rail__track {
  position: absolute;
  left: 0;
  right: 0;
  top: 50%;
  height: 6px;
  transform: translateY(-50%);
  border-radius: 999px;
  background: linear-gradient(
    90deg,
    color-mix(in srgb, var(--loss) 55%, transparent),
    transparent 50%,
    color-mix(in srgb, var(--gain) 55%, transparent)
  );
}

.pslab-rail.is-short .pslab-rail__track {
  background: linear-gradient(
    90deg,
    color-mix(in srgb, var(--gain) 55%, transparent),
    transparent 50%,
    color-mix(in srgb, var(--loss) 55%, transparent)
  );
}

.pslab-rail__mark {
  position: absolute;
  top: 0;
  transform: translateX(-50%);
  font-size: 0.62rem;
  font-weight: 700;
  padding: 0.12rem 0.3rem;
  border-radius: 0.3rem;
  border: 1px solid var(--color-border);
  background: var(--glass-panel-bg-strong);
}

.pslab-rail__mark.is-stop {
  color: var(--loss);
}
.pslab-rail__mark.is-entry {
  color: var(--color-accent);
}
.pslab-rail__mark.is-tp {
  color: var(--gain);
}

.pslab-kv {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0.45rem 0.75rem;
}

.pslab-kv--compact {
  margin-top: 0.75rem;
}

.pslab-kv div {
  display: flex;
  justify-content: space-between;
  gap: 0.5rem;
  font-size: 0.8rem;
  padding-bottom: 0.35rem;
  border-bottom: 1px solid color-mix(in srgb, var(--color-border) 70%, transparent);
}

.pslab-kv span {
  color: var(--color-fg-muted);
}

.pslab-kv b {
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.pslab-usage {
  display: flex;
  flex-direction: column;
  gap: 0.75rem;
}

.pslab-usage__label {
  display: flex;
  justify-content: space-between;
  font-size: 0.75rem;
  color: var(--color-fg-muted);
  margin-bottom: 0.25rem;
}

.pslab-usage__bar {
  height: 7px;
  border-radius: 999px;
  background: var(--ps-track);
  overflow: hidden;
}

.pslab-usage__bar i {
  display: block;
  height: 100%;
}

.pslab-usage__bar i.is-ok {
  background: var(--gain);
}
.pslab-usage__bar i.is-warn {
  background: var(--warn);
}
.pslab-usage__bar i.is-danger {
  background: var(--loss);
}

.pslab-note {
  margin: 0.85rem 0 0;
  font-size: 0.75rem;
  line-height: 1.45;
  color: var(--color-fg-muted);
}

.ps-alert {
  margin-bottom: 0.75rem;
  padding: 0.65rem 0.75rem;
  border-radius: 0.75rem;
  font-size: 0.78rem;
}

.ps-alert ul {
  margin: 0.25rem 0 0;
  padding-left: 1rem;
}

.ps-alert.is-danger {
  border: 1px solid color-mix(in srgb, var(--loss) 40%, var(--color-border));
  background: color-mix(in srgb, var(--loss) 12%, var(--glass-panel-bg-strong));
  color: var(--ps-alert-danger-fg);
}

.ps-alert.is-warn {
  border: 1px solid color-mix(in srgb, var(--warn) 40%, var(--color-border));
  background: color-mix(in srgb, var(--warn) 12%, var(--glass-panel-bg-strong));
  color: var(--ps-alert-warn-fg);
}

.pslab-more {
  margin-top: 0.85rem;
  display: flex;
  flex-direction: column;
  gap: 0.55rem;
}

.pslab-details {
  border-radius: 0.9rem;
  border: 1px solid var(--color-border);
  background: var(--glass-panel-bg);
  backdrop-filter: var(--glass-blur);
  -webkit-backdrop-filter: var(--glass-blur);
  overflow: hidden;
  color: var(--color-fg);
}

.pslab-details summary {
  cursor: pointer;
  list-style: none;
  padding: 0.85rem 1rem;
  font-size: 0.88rem;
  font-weight: 500;
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: var(--color-fg);
}

.pslab-details summary::-webkit-details-marker {
  display: none;
}

.pslab-details summary em {
  font-style: normal;
  font-size: 0.72rem;
  color: var(--color-accent);
}

.pslab-details__body {
  padding: 0 1rem 1rem;
  border-top: 1px solid var(--color-border);
  padding-top: 0.85rem;
}

.pslab-leg {
  margin: 0.65rem 0;
  padding: 0.65rem;
  border-radius: 0.7rem;
  border: 1px dashed var(--color-border);
  background: var(--ps-inset);
}

.pslab-leg__head {
  display: flex;
  justify-content: space-between;
  margin-bottom: 0.4rem;
  font-size: 0.82rem;
}

.pslab-leg__out {
  margin: 0.55rem 0 0;
  display: flex;
  flex-wrap: wrap;
  gap: 0.55rem 0.85rem;
  font-size: 0.75rem;
  color: var(--color-fg-muted);
}

.pslab-leg__out b {
  color: var(--color-fg);
  font-weight: 600;
}

.pslab-leg__warn {
  margin: 0.35rem 0 0;
  font-size: 0.72rem;
  color: var(--warn);
}

.pslab-unified-stop {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 0.45rem 0.75rem;
  margin: 0.65rem 0;
  padding: 0.55rem 0.75rem;
  border-radius: 0.7rem;
  border: 1px solid color-mix(in srgb, var(--loss) 35%, var(--color-border));
  background: color-mix(in srgb, var(--loss) 8%, var(--glass-panel-bg-strong));
  font-size: 0.82rem;
  color: var(--color-fg-muted);
}

.pslab-unified-stop strong {
  color: var(--loss);
  font-variant-numeric: tabular-nums;
}

.pslab-unified-stop small {
  font-size: 0.72rem;
  opacity: 0.85;
}

.pslab-preset-btns {
  display: flex;
  flex-wrap: wrap;
  gap: 0.4rem;
  margin-bottom: 0.65rem;
}

.pslab-subhead {
  margin: 1rem 0 0.35rem;
  font-family: var(--font-display);
  font-size: 0.9rem;
}

.pslab-scenario {
  margin-top: 0.55rem;
  border-radius: 0.7rem;
  border: 1px solid var(--color-border);
  overflow: hidden;
  background: var(--ps-inset);
}

.pslab-scenario__head,
.pslab-scenario__row {
  display: grid;
  grid-template-columns: 1.4fr 1fr 1.1fr 1.1fr;
  gap: 0.4rem;
  padding: 0.5rem 0.65rem;
  font-size: 0.75rem;
  align-items: center;
}

.pslab-scenario__head {
  color: var(--color-fg-muted);
  border-bottom: 1px solid var(--color-border);
  background: color-mix(in srgb, var(--color-fg) 4%, transparent);
}

.pslab-scenario__row {
  border-top: 1px solid color-mix(in srgb, var(--color-border) 70%, transparent);
  color: var(--color-fg);
}

.pslab-scenario__row b {
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.pslab-scenario__row.is-full {
  background: color-mix(in srgb, var(--color-accent) 8%, transparent);
}

@media (max-width: 560px) {
  .pslab-scenario__head,
  .pslab-scenario__row {
    grid-template-columns: 1.3fr 1fr;
    gap: 0.2rem 0.45rem;
    font-size: 0.7rem;
  }
}

.ps-table {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
}

.ps-table__row {
  display: grid;
  grid-template-columns: 4rem 1fr 1fr;
  gap: 0.5rem;
  padding: 0.45rem 0.55rem;
  border-radius: 0.5rem;
  font-size: 0.8rem;
  border: 1px solid transparent;
  color: var(--color-fg);
  background: var(--ps-inset);
}

.ps-table__row.is-on {
  border-color: color-mix(in srgb, var(--color-accent) 45%, var(--color-border));
  background: color-mix(in srgb, var(--color-accent) 12%, var(--glass-panel-bg-strong));
}

.pslab-profile-row {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 0.45rem;
  margin-bottom: 0.55rem;
}

.pslab-profile-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
}

.pslab-profile-list li {
  display: flex;
  justify-content: space-between;
}

.pslab-foot {
  margin: 1rem 0 0;
  font-size: 0.72rem;
  color: var(--color-fg-muted);
  text-align: center;
}

.text-gain {
  color: var(--gain);
}
.text-loss {
  color: var(--loss);
}
</style>
