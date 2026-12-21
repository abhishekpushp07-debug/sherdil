import { ENDLESS } from '../core/data/missions.ts';
import { seconds } from '../core/sim.ts';
import type { World } from '../core/types.ts';

export type ObjectiveStatus =
  | { kind: 'survive' | 'endless' | 'rescue' | 'hold' | 'destroy' | 'boss' | 'climb' }
  | { kind: 'deliver'; stop: number | null; total: number; remainingStops: number; holdSeconds: number };

export function missionClock(world: World): { kind: 'remaining' | 'elapsed'; seconds: number } {
  const { id, objective } = world.m;
  const elapsed = seconds(world);
  if (id !== ENDLESS.id && (objective.kind === 'survive' || objective.kind === 'hold')) {
    return { kind: 'remaining', seconds: Math.max(0, Math.ceil(objective.seconds - elapsed)) };
  }
  return { kind: 'elapsed', seconds: Math.floor(elapsed) };
}

export function objectiveStatus({ m, goal }: World): ObjectiveStatus {
  if (m.id === ENDLESS.id) return { kind: 'endless' };
  const { objective } = m;
  if (objective.kind === 'deliver') {
    const total = objective.stops.length;
    const remainingStops = Math.max(0, total - goal.step);
    if (remainingStops === 0) return { kind: 'deliver', stop: null, total, remainingStops, holdSeconds: 0 };
    return {
      kind: 'deliver', stop: goal.step + 1, total, remainingStops,
      holdSeconds: Math.max(0, objective.holdSeconds - goal.hold),
    };
  }
  return { kind: objective.kind };
}
