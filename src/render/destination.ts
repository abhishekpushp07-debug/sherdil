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
    default: return null;
  }
}
