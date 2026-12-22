import { vision } from '../core/combat.ts';
import { dist2 } from '../core/geom.ts';
import type { Enemy, World } from '../core/types.ts';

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
