import { ENDLESS } from '../core/data/missions.ts';
import { seconds } from '../core/sim.ts';
import type { World } from '../core/types.ts';

export function missionClock(world: World): { kind: 'remaining' | 'elapsed'; seconds: number } {
  const { id, objective } = world.m;
  const elapsed = seconds(world);
  if (id !== ENDLESS.id && (objective.kind === 'survive' || objective.kind === 'hold')) {
    return { kind: 'remaining', seconds: Math.max(0, Math.ceil(objective.seconds - elapsed)) };
  }
  return { kind: 'elapsed', seconds: Math.floor(elapsed) };
}
