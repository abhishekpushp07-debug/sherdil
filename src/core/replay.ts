import { missionById } from './data/missions.ts';
import { createWorld, step } from './sim.ts';
import { stick } from './stick.ts';
import type { Input, Loadout, World } from './types.ts';

/** Versioned inputs and initial state needed to replay one mission. */
export type InputLog = {
  readonly v: 1;
  readonly seed: number;
  readonly mission: number;
  readonly loadout: Loadout;
  end: number;
  readonly entries: [tick: number, mx: number, my: number, pick: number][];
};

export function newLog(mission: number, seed: number, loadout: Loadout): InputLog {
  if (!Number.isInteger(mission) || mission < 1) throw new Error('replay: mission must be a positive integer');
  if (!Number.isFinite(seed)) throw new Error('replay: seed must be finite');
  return {
    v: 1, seed, mission,
    loadout: { weapons: [...loadout.weapons], passives: [...loadout.passives], saathi: [...loadout.saathi] },
    end: 0, entries: [],
  };
}

type Recorder = { log: InputLog; mx: number; my: number };

export function createRecorder(mission: number, seed: number, loadout: Loadout): Recorder {
  return { log: newLog(mission, seed, loadout), mx: 0, my: 0 };
}

/** Record just before stepping, with the stick initially neutral. */
export function record(recorder: Recorder, world: World, input: Input): void {
  const { tick, status } = world;
  recorder.log.end = tick;
  if (status === 'choosing') {
    if (Number.isInteger(input.pick) && input.pick >= 0) recorder.log.entries.push([tick, 0, 0, input.pick]);
    return;
  }
  if (status !== 'playing') return;
  const { mx, my } = stick(input.mx, input.my);
  if (mx === recorder.mx && my === recorder.my) return;
  recorder.log.entries.push([tick, mx, my, -1]);
  recorder.mx = mx;
  recorder.my = my;
}

type ReplayPlayer = { readonly log: InputLog; cursor: number; mx: number; my: number };

export function createPlayer(log: InputLog): ReplayPlayer {
  return { log, cursor: 0, mx: 0, my: 0 };
}

export function nextInput(player: ReplayPlayer, world: World): Input {
  const { status, tick } = world;
  const { entries } = player.log;
  let pick = -1;
  if (status === 'choosing') {
    const entry = entries[player.cursor];
    if (entry && entry[0] === tick && entry[3] >= 0) {
      pick = entry[3];
      player.cursor++;
    }
  } else if (status === 'playing') {
    for (;;) {
      const entry = entries[player.cursor];
      if (!entry || entry[0] > tick || entry[3] >= 0) break;
      player.mx = entry[1];
      player.my = entry[2];
      player.cursor++;
    }
  }
  return { mx: player.mx, my: player.my, pick };
}

/** Run through end ticks, including a recorded choice at the last tick. */
export function playLog(log: InputLog): World {
  if (!Number.isSafeInteger(log.end) || log.end < 0) throw new Error('replay: invalid end tick');
  const world = createWorld(missionById(log.mission), log.seed, log.loadout);
  const player = createPlayer(log);
  while (world.status === 'choosing' || (world.status === 'playing' && world.tick < log.end)) {
    const input = nextInput(player, world);
    if (world.status === 'choosing' && !world.choices[input.pick]) break;
    step(world, input);
  }
  return world;
}
