import { dist2 } from '../core/geom.ts';
import type { Vec, World } from '../core/types.ts';
import { destination } from './destination.ts';

export function goalTargets(w: World): Vec[] {
  if (w.status !== 'playing') return [];
  const objective = w.m.objective;
  switch (objective.kind) {
    case 'rescue': {
      const casualty = objective.casualties[Math.floor(w.goal.step / 2)];
      return casualty ? [{ ...(w.goal.step % 2 ? objective.base : casualty) }] : [];
    }
    case 'hold': {
      const { x, y, w: width, h } = objective.zone;
      return [{ x: x + width / 2, y: y + h / 2 }];
    }
    case 'destroy':
    case 'boss':
      return w.enemies.filter(({ target, hp }) => target && hp > 0)
        .sort((a, b) => dist2(a.pos, w.p.pos) - dist2(b.pos, w.p.pos) || a.id - b.id)
        .slice(0, 3).map(({ pos }) => ({ ...pos }));
    default: {
      const next = destination(w);
      return next ? [next.pos] : [];
    }
  }
}
