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
