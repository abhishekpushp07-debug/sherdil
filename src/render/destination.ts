import { clamp } from '../core/geom.ts';
import type { Vec, World } from '../core/types.ts';

export type Destination = { kind: 'delivery' | 'rescue' | 'return' | 'hold' | 'summit'; pos: Vec };

export function destination({ m, goal, p, status }: World): Destination | null {
  if (status === 'won' || status === 'lost') return null;

  const { objective } = m;
  switch (objective.kind) {
    case 'deliver': {
      const stop = objective.stops[goal.step];
      return stop ? { kind: 'delivery', pos: { ...stop } } : null;
    }
    case 'rescue': {
      const casualty = objective.casualties[Math.floor(goal.step / 2)];
      if (!casualty) return null;
      return p.carrying > 0 ? { kind: 'return', pos: { ...objective.base } } : { kind: 'rescue', pos: { ...casualty } };
    }
    case 'hold': {
      const { zone } = objective;
      const x = clamp(p.pos.x, zone.x, zone.x + zone.w);
      const y = clamp(p.pos.y, zone.y, zone.y + zone.h);
      return x === p.pos.x && y === p.pos.y ? null : { kind: 'hold', pos: { x, y } };
    }
    case 'climb':
      return p.pos.y <= objective.summitY ? null : { kind: 'summit', pos: { x: p.pos.x, y: objective.summitY } };
    default: return null;
  }
}
