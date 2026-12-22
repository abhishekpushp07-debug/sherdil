import { addSample, summary, type PerfWindow } from './perf.ts';

export type Tier = 'high' | 'middle' | 'low';
type Quality = Readonly<{ maxDecals: number; maxSparks: number; renderScale: number }>;

const effects = { maxDecals: 220, maxSparks: 300 } as const;
export const QUALITY: Readonly<Record<Tier, Quality>> = {
  high: { ...effects, renderScale: 1 },
  middle: { ...effects, renderScale: .90 },
  low: { ...effects, renderScale: .82 },
};

export function chooseTier(p95 = 0): Tier {
  if (!Number.isFinite(p95) || p95 < 11) return 'high';
  return p95 < 17 ? 'middle' : 'low';
}

export function nextTier(tier: Tier): Tier {
  if (tier === 'high') return 'middle';
  return tier === 'middle' ? 'low' : 'high';
}
type QualityWindow = Readonly<{
  activeMs: number;
  last: number | null;
  samples: PerfWindow;
  decision: Readonly<{ tier: Tier; p95: number }> | null;
}>;

export function qualityNew(): QualityWindow {
  return { activeMs: 0, last: null, samples: [], decision: null };
}

export function qualityFrame(state: QualityWindow, now: number, cpuMs: number | null): QualityWindow {
  if (state.decision) return state;
  if (cpuMs === null || !Number.isFinite(cpuMs) || cpuMs < 0 || !Number.isFinite(now)) {
    return state.last === null ? state : { ...state, last: null };
  }
  if (state.last === null) return { ...state, last: now };
  if (now <= state.last) return state;
  const activeMs = state.activeMs + now - state.last;
  const samples = addSample(state.samples, cpuMs);
  if (activeMs < 5000) return { activeMs, last: now, samples, decision: null };
  const { p95 } = summary(samples);
  return { activeMs, last: null, samples: [], decision: { tier: chooseTier(p95), p95 } };
}

/** Fits 9×16 pixel blocks at or below native width, reserving 450 px where available. */
export function fieldRenderUnits(width: number, density: number, renderScale: number): number {
  if (!Number.isFinite(width * density) || width <= 0 || density <= 0) return 0;
  const native = Math.min(80, Math.floor(width * density / 9));
  const scale = Number.isFinite(renderScale) ? renderScale : 1;
  return Math.max(Math.min(50, native), Math.min(native, Math.floor(native * scale)));
}
