import { loadoutFor, missionById } from '../core/data/missions.ts';
import { createWorld } from '../core/sim.ts';
import type { World } from '../core/types.ts';

export function titleWorld(): World {
  return createWorld(missionById(1), 1, loadoutFor([], 0));
}
