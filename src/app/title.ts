import { loadoutFor, missionById } from '../core/data/missions.ts';
import { createWorld } from '../core/sim.ts';
import type { Vec, World } from '../core/types.ts';

export function titleWorld(): World {
  return createWorld(missionById(1), 1, loadoutFor([], 0));
}

export function driftPos(seconds: number, start: Readonly<Vec>): Vec {
  const period = 64;
  const phase = (seconds % period) * (Math.PI * 2 / period);
  return { x: start.x + 160 * Math.sin(phase), y: start.y + 58 * (1 - Math.cos(phase)) };
}
