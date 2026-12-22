import { seconds } from '../core/sim.ts';
import type { Enemy, World } from '../core/types.ts';

function percent(w: World, done: number, total: number): number {
  if (total <= 0) return 0;
  const limit = w.status === 'lost' ? 99 : 100;
  return Math.min(limit, Math.max(0, Math.round(100 * done / total)));
}

export function howFar(w: World): number {
  const objective = w.m.objective;
  switch (objective.kind) {
    case 'survive':
    case 'hold':
      return percent(w, seconds(w), objective.seconds);
    case 'deliver':
      return percent(w, w.goal.step, objective.stops.length);
    case 'rescue':
      return percent(w, w.goal.step, 2 * objective.casualties.length);
    case 'climb':
      return percent(w, w.m.start.y - w.p.pos.y, w.m.start.y - objective.summitY);
    case 'destroy':
    case 'boss': {
      const counts = (enemy: Pick<Enemy, 'kind' | 'target'>): boolean =>
        enemy.target || (objective.kind === 'boss' && enemy.kind === 'bunker');
      const total = w.m.placed.filter(counts).length;
      const remaining = w.enemies.filter((enemy) => enemy.hp > 0 && counts(enemy)).length;
      return percent(w, total - remaining, total);
    }
  }
}
