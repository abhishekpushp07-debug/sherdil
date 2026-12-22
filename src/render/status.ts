import { ENDLESS } from '../core/data/missions.ts';
import { bossShielded } from '../core/foes.ts';
import { dist } from '../core/geom.ts';
import { STOP_R } from '../core/goals.ts';
import { seconds } from '../core/sim.ts';
import type { Objective, World } from '../core/types.ts';

export type ObjectiveStatus =
  | { kind: 'survive' | 'endless' }
  | { kind: 'deliver'; stop: number | null; total: number; remainingStops: number; holdSeconds: number }
  | { kind: 'hold'; leaks: number; maxLeaks: number; graceSeconds: number | null; failed: boolean }
  | { kind: 'destroy'; remaining: number }
  | { kind: 'boss'; remaining: number; shielded: boolean }
  | { kind: 'climb'; meters: number }
  | { kind: 'rescue'; phase: 'approach' | 'lift' | 'return' | 'complete'; casualty: number | null; total: number; liftSeconds: number };

export function missionClock(world: World): { kind: 'remaining' | 'elapsed'; seconds: number } {
  return objectiveClock(world.m.objective, seconds(world), world.m.id === ENDLESS.id);
}

export function objectiveClock(objective: Objective, elapsed: number, endless = objective === ENDLESS.objective): { kind: 'remaining' | 'elapsed'; seconds: number } {
  if (!endless && (objective.kind === 'survive' || objective.kind === 'hold')) {
    return { kind: 'remaining', seconds: Math.max(0, Math.ceil(objective.seconds - elapsed)) };
  }
  return { kind: 'elapsed', seconds: Math.floor(elapsed) };
}

export function objectiveStatus(world: World): ObjectiveStatus {
  const { m, goal, p } = world;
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
  if (objective.kind === 'rescue') {
    const index = Math.floor(goal.step / 2);
    const target = objective.casualties[index];
    const total = objective.casualties.length;
    if (!target) return { kind: 'rescue', phase: 'complete', casualty: null, total, liftSeconds: 0 };
    if (p.carrying > 0) return { kind: 'rescue', phase: 'return', casualty: index + 1, total, liftSeconds: 0 };
    return {
      kind: 'rescue', phase: dist(p.pos, target) <= STOP_R ? 'lift' : 'approach',
      casualty: index + 1, total, liftSeconds: Math.max(0, objective.liftSeconds - goal.hold),
    };
  }
  if (objective.kind === 'hold') {
    return {
      kind: 'hold', leaks: goal.leaks, maxLeaks: objective.maxLeaks,
      graceSeconds: goal.outside > 0 ? Math.max(0, objective.graceSeconds - goal.outside) : null,
      failed: goal.outside > objective.graceSeconds || goal.leaks >= objective.maxLeaks,
    };
  }
  if (objective.kind === 'destroy' || objective.kind === 'boss') {
    let remaining = 0;
    let bossAlive = false;
    for (const enemy of world.enemies) {
      if (enemy.fixed && enemy.target && enemy.hp > 0) {
        remaining++;
        if (enemy.kind === 'boss') bossAlive = true;
      }
    }
    if (objective.kind === 'destroy') return { kind: 'destroy', remaining };
    return { kind: 'boss', remaining, shielded: bossAlive && bossShielded(world) };
  }
  if (objective.kind === 'climb') {
    return { kind: 'climb', meters: Math.max(0, Math.ceil((p.pos.y - objective.summitY) / 10)) };
  }
  return { kind: objective.kind };
}

export function clock(seconds: number): string {
  return `${Math.floor(seconds / 60)}:${String(Math.floor(seconds % 60)).padStart(2, '0')}`;
}
