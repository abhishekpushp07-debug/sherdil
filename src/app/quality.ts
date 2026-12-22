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

/** Fits 9×16 pixel blocks at or below native width, reserving 450 px where available. */
export function fieldRenderUnits(width: number, density: number, renderScale: number): number {
  if (!Number.isFinite(width * density) || width <= 0 || density <= 0) return 0;
  const native = Math.min(80, Math.floor(width * density / 9));
  const scale = Number.isFinite(renderScale) ? renderScale : 1;
  return Math.max(Math.min(50, native), Math.min(native, Math.floor(native * scale)));
}
