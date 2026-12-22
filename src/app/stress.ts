import { expectedLoadout, missionById } from '../core/data/missions.ts';
import { spawn } from '../core/foes.ts';
import { createWorld } from '../core/sim.ts';
import type { World } from '../core/types.ts';

const enemyCount = 200;
const roster = ['sipahi', 'tez', 'sipahi', 'bhaari', 'sniper'] as const;

/** The bridge layout and real rules, with enough time and replacements to profile sustained load. */
export function stressScene(): World {
  const mission = missionById(6);
  if (mission.objective.kind !== 'hold') throw new Error('Missing bridge objective in stress scene');
  const objective = { ...mission.objective, seconds: 3600 };
  const world = createWorld({ ...mission, objective, waves: [], maxAlive: enemyCount }, 1999, expectedLoadout(mission.id));
  stressTick(world);
  return world;
}

export function stressTick(world: World): void {
  world.p.hp = world.p.maxHp;
  world.goal.outside = world.goal.leaks = 0;
  if (world.status !== 'playing') {
    world.status = 'playing';
    world.p.xp = 0;
    world.choices.length = 0;
    world.events = world.events.filter(event => event.type !== 'end' && event.type !== 'levelup');
  }
  const { w, h } = world.m.size;
  while (world.enemies.length < enemyCount) {
    const i = world.nextId;
    spawn(world, roster[i % roster.length]!, {
      x: 28 + (137 * i) % (w - 56),
      y: 28 + (317 * i) % (h - 56),
    }, Math.PI / 2, false);
  }
}
