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

import { PASSIVE_IDS, SAATHI_ORDER, WEAPON_IDS } from './data/arsenal.ts';

const ALPHABET = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_';
const AXIS_STEPS = 33;
const MOVE_COUNT = AXIS_STEPS * AXIS_STEPS;

type PackedLog = Omit<InputLog, 'entries'> & { entries: string };
type UnpackedLog = { kind: 'ok'; log: InputLog } | { kind: 'bad'; reason: string };

function isObject(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function isCount(value: unknown): value is number {
  return typeof value === 'number' && Number.isSafeInteger(value) && value >= 0;
}

function hasIds<T extends string>(value: unknown, allowed: readonly T[]): value is T[] {
  return Array.isArray(value) && value.every((id: unknown) => allowed.some((candidate) => candidate === id));
}

function readHeader(value: unknown): PackedLog | undefined {
  if (!isObject(value) || value.v !== 1) return undefined;
  const { mission, seed, end, loadout, entries } = value;
  if (!isCount(mission) || mission === 0 || typeof seed !== 'number' || !Number.isFinite(seed)
    || !isCount(end) || typeof entries !== 'string' || !isObject(loadout)) return undefined;
  const { weapons, passives, saathi } = loadout;
  if (!hasIds(weapons, WEAPON_IDS) || !hasIds(passives, PASSIVE_IDS) || !hasIds(saathi, SAATHI_ORDER)) return undefined;
  return { v: 1, mission, seed, end, loadout: { weapons, passives, saathi }, entries };
}

function axisCode(axis: number): number {
  const code = axis * 16 + 16;
  if (!Number.isInteger(code) || code < 0 || code >= AXIS_STEPS) throw new Error('replay: invalid stick axis');
  return code;
}

function bad(reason: string): UnpackedLog {
  return { kind: 'bad', reason };
}

export function packLog(log: InputLog): string {
  const { v, seed, mission, loadout, end } = log;
  if (!isCount(end)) throw new Error('replay: invalid end tick');
  let entries = '';
  let previous = -1;
  for (const [tick, mx, my, pick] of log.entries) {
    if (tick !== previous + 1 || tick > end || pick !== -1) throw new Error('replay: invalid consecutive movement entry');
    const code = axisCode(mx) * AXIS_STEPS + axisCode(my);
    entries += ALPHABET[code >> 6]! + ALPHABET[code & 63]!;
    previous = tick;
  }
  return JSON.stringify({ v, seed, mission, loadout, end, entries });
}

export function unpackLog(text: string): UnpackedLog {
  let value: unknown;
  try { value = JSON.parse(text); }
  catch { return bad('Invalid replay JSON'); }
  const header = readHeader(value);
  if (!header) return bad('Invalid replay header');
  const { entries, ...meta } = header;
  const log: InputLog = { ...meta, entries: [] };
  for (let i = 0; i < entries.length; i += 2) {
    if (i + 1 >= entries.length) return bad('Truncated replay entry');
    const a = ALPHABET.indexOf(entries[i]!);
    const b = ALPHABET.indexOf(entries[i + 1]!);
    if (a < 0 || b < 0) return bad('Invalid replay character');
    const code = a * 64 + b;
    if (code >= MOVE_COUNT) return bad('Invalid replay entry code');
    const tick = i / 2;
    if (tick > log.end) return bad('Replay entry exceeds end tick');
    log.entries.push([tick, (Math.floor(code / AXIS_STEPS) - 16) / 16, (code % AXIS_STEPS - 16) / 16, -1]);
  }
  return { kind: 'ok', log };
}
