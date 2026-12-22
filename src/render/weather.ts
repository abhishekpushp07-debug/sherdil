import { vision } from '../core/combat.ts';
import { dist2 } from '../core/geom.ts';
import type { Enemy, World } from '../core/types.ts';

export function isHidden(w: World, enemy: Pick<Enemy, 'kind' | 'pos'>, sight = vision(w)): boolean {
  return enemy.kind !== 'bunker' && enemy.kind !== 'boss' && dist2(w.p.pos, enemy.pos) > (sight + 30) ** 2;
}
