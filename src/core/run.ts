// Headless runs: the bot plays a mission from start to finish with no screen.
import { botInput } from './bot.ts';
import { DT } from './data/arsenal.ts';
import { expectedLoadout, missionById } from './data/missions.ts';
import { createWorld, result, step } from './sim.ts';
import type { Input, RunResult, World } from './types.ts';

export const MAX_SECONDS = 1200;

export type Sample = { t: number; hp: number; level: number; kills: number; alive: number };

export function runMission(id: number, seed: number, sampleEvery = 0, pilot: (w: World) => Input = botInput): { result: RunResult; samples: Sample[]; world: World } {
  const w = createWorld(missionById(id), seed, expectedLoadout(id));
  const samples: Sample[] = [];
  const every = Math.round(sampleEvery / DT);
  while ((w.status === 'playing' || w.status === 'choosing') && w.tick < MAX_SECONDS / DT) {
    step(w, pilot(w));
    if (every > 0 && w.status === 'playing' && w.tick % every === 0) {
      samples.push({ t: Math.round(w.tick * DT), hp: Math.round(w.p.hp), level: w.p.level, kills: w.stats.kills, alive: w.enemies.length });
    }
  }
  return { result: result(w, seed), samples, world: w };
}

/** A short fingerprint of the final world. Two runs with the same seed must give the same string. */
export function fingerprint(w: World): string {
  const p = w.p;
  return [w.tick, w.status, w.stats.kills, Math.round(w.stats.damageTaken * 100), Math.round(p.pos.x * 100), Math.round(p.pos.y * 100), p.level, w.rng.s, w.saathi.length, w.enemies.length].join(':');
}
