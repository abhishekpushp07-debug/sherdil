import type { Vec, World } from '../core/types.ts';

export type Destination = { kind: 'delivery' | 'rescue' | 'return' | 'hold' | 'summit'; pos: Vec };

export function destination({ m, goal, status }: World): Destination | null {
  if (status === 'won' || status === 'lost') return null;

  const { objective } = m;
  switch (objective.kind) {
    case 'deliver': {
      const stop = objective.stops[goal.step];
      return stop ? { kind: 'delivery', pos: { ...stop } } : null;
    }
    default: return null;
  }
}
