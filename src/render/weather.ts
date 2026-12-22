import { vision } from '../core/combat.ts';
import { clamp, dist2 } from '../core/geom.ts';
import type { Blast, Enemy, World } from '../core/types.ts';
import { flareShade } from './anim.ts';
import { hash } from './primitives.ts';

export function isHidden(w: World, enemy: Pick<Enemy, 'kind' | 'pos'>, sight = vision(w)): boolean {
  return enemy.kind !== 'bunker' && enemy.kind !== 'boss' && dist2(w.p.pos, enemy.pos) > (sight + 30) ** 2;
}

export type Darkness =
  | { kind: 'clear' | 'flare'; radius: null }
  | { kind: 'night' | 'storm'; radius: number };

export function darkness(w: World, sight = vision(w)): Darkness {
  const { night, blizzard } = w.m.modifiers;
  if (night && w.goal.flare <= 0 && w.p.reveal <= 0) return { kind: 'night', radius: sight };
  if (blizzard) return { kind: 'storm', radius: sight };
  return { kind: night ? 'flare' : 'clear', radius: null };
}

export function nightRadius(w: World): number {
  const { night, blizzard } = w.m.modifiers;
  return Math.min(night?.vision ?? Infinity, blizzard?.vision ?? Infinity);
}

export function flareLight(w: World): number {
  const { night } = w.m.modifiers;
  return night ? 1 - flareShade(w.goal.flare, night.flareFor) : 0;
}

export function streak(i: number, seconds: number): { x: number; y: number } {
  return {
    x: (hash(i, 3) * 900 + seconds * (180 + hash(i, 5) * 150)) % 900 - 90,
    y: (hash(i, 9) * 1400 + seconds * (270 + hash(i, 4) * 180)) % 1400 - 60,
  };
}

export function warnFill({ fuse, total }: Pick<Blast, 'fuse' | 'total'>): number {
  return total > 0 ? clamp(1 - fuse / total, 0, 1) : 0;
}
