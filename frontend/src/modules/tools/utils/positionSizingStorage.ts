import type { LadderLegInput, PositionSizingInputs, SavedRiskProfile } from '@/modules/tools/types/positionSizing'
import { DEFAULT_INPUTS, DEFAULT_LADDER } from '@/modules/tools/utils/positionSizing'

const STATE_KEY = 'jasper-position-sizing-lab'
const PROFILES_KEY = 'jasper-position-sizing-profiles'

export type PersistedLabState = {
  inputs: PositionSizingInputs
  ladder: LadderLegInput[]
  ladderEnabled: boolean
}

export function loadLabState(): PersistedLabState {
  try {
    const raw = localStorage.getItem(STATE_KEY)
    if (!raw) {
      return {
        inputs: { ...DEFAULT_INPUTS },
        ladder: DEFAULT_LADDER.map((l) => ({ ...l })),
        ladderEnabled: false,
      }
    }
    const parsed = JSON.parse(raw) as Partial<PersistedLabState>
    return {
      inputs: { ...DEFAULT_INPUTS, ...(parsed.inputs ?? {}) },
      ladder:
        Array.isArray(parsed.ladder) && parsed.ladder.length > 0
          ? parsed.ladder
          : DEFAULT_LADDER.map((l) => ({ ...l })),
      ladderEnabled: Boolean(parsed.ladderEnabled),
    }
  } catch {
    return {
      inputs: { ...DEFAULT_INPUTS },
      ladder: DEFAULT_LADDER.map((l) => ({ ...l })),
      ladderEnabled: false,
    }
  }
}

export function saveLabState(state: PersistedLabState): void {
  try {
    localStorage.setItem(STATE_KEY, JSON.stringify(state))
  } catch {
    /* ignore quota */
  }
}

export function loadProfiles(): SavedRiskProfile[] {
  try {
    const raw = localStorage.getItem(PROFILES_KEY)
    if (!raw) return []
    const parsed = JSON.parse(raw) as SavedRiskProfile[]
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return []
  }
}

export function saveProfiles(profiles: SavedRiskProfile[]): void {
  try {
    localStorage.setItem(PROFILES_KEY, JSON.stringify(profiles))
  } catch {
    /* ignore */
  }
}
