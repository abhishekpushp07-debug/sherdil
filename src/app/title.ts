import { VIEW } from '../core/data/arsenal.ts';
import { loadoutFor, missionById } from '../core/data/missions.ts';
import { createWorld } from '../core/sim.ts';
import type { Vec, World } from '../core/types.ts';
import { hash } from '../render/primitives.ts';

export function titleWorld(): World {
  return createWorld(missionById(1), 1, loadoutFor([], 0));
}

export function driftPos(seconds: number, start: Readonly<Vec>): Vec {
  const period = 64;
  const phase = (seconds % period) * (Math.PI * 2 / period);
  return { x: start.x + 160 * Math.sin(phase), y: start.y + 58 * (1 - Math.cos(phase)) };
}

export function flakes(seconds: number): (Vec & { size: number })[] {
  const time = ((seconds % VIEW.h) + VIEW.h) % VIEW.h;
  return Array.from({ length: 120 }, (_, index) => {
    const speed = 30 + Math.floor(31 * hash(index, 1));
    return {
      x: VIEW.w * hash(index, 2),
      y: (VIEW.h * hash(index, 3) + time * speed) % VIEW.h,
      size: 1.25 + 2.25 * hash(index, 4),
    };
  });
}
