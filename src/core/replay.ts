import { PASSIVE_IDS, SAATHI_ORDER, WEAPON_IDS } from './data/arsenal.ts';
import { ENDLESS, MISSIONS, missionById } from './data/missions.ts';
import { createWorld, revive, step } from './sim.ts';
import { stick } from './stick.ts';
import type { Input, Loadout, World } from './types.ts';

/** Versioned inputs and initial state needed to replay one mission. */
export type InputLog = {
  readonly v: 1;
  readonly seed: number;
  readonly mission: number;
  readonly loadout: Loadout;
  end: number;
  reviveAt?: number;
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

/** Run through end ticks, including a recorded choice or revival at the last tick. */
export function playLog(log: InputLog): World {
  const { end, reviveAt } = log;
  if (!isCount(end)) throw new Error('replay: invalid end tick');
  if (reviveAt !== undefined && !isReviveTick(reviveAt, end)) throw new Error('replay: invalid revive tick');
  const world = createWorld(missionById(log.mission), log.seed, log.loadout);
  const player = createPlayer(log);
  while (world.status === 'choosing' || (world.status === 'playing' && world.tick < end)) {
    const input = nextInput(player, world);
    if (world.status === 'choosing' && !world.choices[input.pick]) break;
    step(world, input);
    if (world.tick === reviveAt && !revive(world)) break;
  }
  if (reviveAt !== undefined && !world.revived) throw new Error('replay: revive tick does not match a health defeat');
  return world;
}

const ALPHABET = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_';
const AXIS_STEPS = 33;
const MOVE_COUNT = AXIS_STEPS * AXIS_STEPS;
const PICK_START = 2 * MOVE_COUNT;
const DOUBLE_START = PICK_START + 3;
const SHORT_START = DOUBLE_START + MOVE_COUNT;
const SHORT_COUNT = 32;
const MAX_GAP = 64 ** 3 - 1;

type PackedLog = Omit<InputLog, 'entries'> & { entries: string };
type BadLog = { kind: 'bad'; reason: string };
type UnpackedLog = { kind: 'ok'; log: InputLog } | BadLog;

function isObject(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function isCount(value: unknown): value is number {
  return typeof value === 'number' && Number.isSafeInteger(value) && value >= 0;
}

function isReviveTick(value: unknown, end: number): value is number {
  return isCount(value) && value > 0 && value <= end;
}

function hasIds<T extends string>(value: unknown, allowed: readonly T[]): value is T[] {
  return Array.isArray(value) && value.every((id: unknown) => allowed.some((candidate) => candidate === id));
}

function readHeader(value: unknown): PackedLog | BadLog {
  if (!isObject(value)) return bad('Invalid replay header');
  if (value.v !== 1) return bad('Unsupported replay version');
  const { mission, seed, end, loadout, entries, reviveAt } = value;
  if (!isCount(mission) || (mission !== ENDLESS.id && !MISSIONS.some((item) => item.id === mission))) return bad('Unknown replay mission');
  if (typeof seed !== 'number' || !Number.isFinite(seed)) return bad('Invalid replay seed');
  if (!isCount(end)) return bad('Invalid replay end tick');
  if (reviveAt !== undefined && !isReviveTick(reviveAt, end)) return bad('Invalid replay revive tick');
  if (typeof entries !== 'string') return bad('Invalid replay entries');
  if (!isObject(loadout)) return bad('Invalid replay loadout');
  const { weapons, passives, saathi } = loadout;
  if (!hasIds(weapons, WEAPON_IDS) || !hasIds(passives, PASSIVE_IDS) || !hasIds(saathi, SAATHI_ORDER)) return bad('Invalid replay loadout');
  const header: PackedLog = { v: 1, mission, seed, end, loadout: { weapons, passives, saathi }, entries };
  if (reviveAt !== undefined) header.reviveAt = reviveAt;
  return header;
}

function axisCode(axis: number): number {
  const code = axis * 16 + 16;
  if (!Number.isInteger(code) || code < 0 || code >= AXIS_STEPS) throw new Error('replay: invalid stick axis');
  return code;
}

function writeDigits(value: number, width: number): string {
  let result = '';
  for (let i = 0; i < width; i++) {
    result = ALPHABET[value & 63]! + result;
    value >>= 6;
  }
  return result;
}

function readDigits(text: string, start: number, width: number): number {
  let value = 0;
  for (let i = start; i < start + width; i++) {
    const digit = ALPHABET.indexOf(text[i]!);
    if (digit < 0) return -1;
    value = value * 64 + digit;
  }
  return value;
}

function bad(reason: string): BadLog {
  return { kind: 'bad', reason };
}

export function packLog(log: InputLog): string {
  const { v, seed, mission, loadout, end, reviveAt } = log;
  if (!isCount(end)) throw new Error('replay: invalid end tick');
  if (reviveAt !== undefined && !isReviveTick(reviveAt, end)) throw new Error('replay: invalid revive tick');
  let entries = '';
  let previous = -1;
  for (const [tick, mx, my, pick] of log.entries) {
    const gap = tick - previous;
    if (!isCount(tick) || tick > end || gap < 0 || gap > MAX_GAP) throw new Error('replay: invalid entry tick or gap');
    let code: number;
    if (pick === -1) {
      code = axisCode(mx) * AXIS_STEPS + axisCode(my);
      if (gap === 2) {
        entries += writeDigits(DOUBLE_START + code, 2);
        previous = tick;
        continue;
      }
      if (gap >= 3 && gap < 3 + SHORT_COUNT) {
        const short = (gap - 3) * MOVE_COUNT + code;
        entries += writeDigits(SHORT_START * 64 + short, 3);
        previous = tick;
        continue;
      }
      if (gap !== 1) code += MOVE_COUNT;
    } else {
      if (!Number.isInteger(pick) || pick < 0 || pick > 2 || mx !== 0 || my !== 0) throw new Error('replay: invalid card entry');
      code = PICK_START + pick;
    }
    entries += writeDigits(code, 2);
    if (code >= MOVE_COUNT) entries += writeDigits(gap, 3);
    previous = tick;
  }
  return JSON.stringify({ v, seed, mission, loadout, end, entries, reviveAt });
}

export function unpackLog(text: string): UnpackedLog {
  let value: unknown;
  try { value = JSON.parse(text); }
  catch { return bad('Invalid replay JSON'); }
  const header = readHeader(value);
  if ('kind' in header) return header;
  const { entries, ...meta } = header;
  const log: InputLog = { ...meta, entries: [] };
  let tick = -1;
  let i = 0;
  while (i < entries.length) {
    if (i + 1 >= entries.length) return bad('Truncated replay entry');
    let code = readDigits(entries, i, 2);
    if (code < 0) return bad('Invalid replay character');
    if (code >= SHORT_START + Math.ceil(SHORT_COUNT * MOVE_COUNT / 64)) return bad('Invalid replay entry code');
    i += 2;

    let gap = 1;
    if (code >= SHORT_START) {
      if (i >= entries.length) return bad('Truncated replay short gap');
      const tail = readDigits(entries, i++, 1);
      if (tail < 0) return bad('Invalid replay character');
      const short = (code - SHORT_START) * 64 + tail;
      if (short >= SHORT_COUNT * MOVE_COUNT) return bad('Invalid replay entry code');
      gap = Math.floor(short / MOVE_COUNT) + 3;
      code = short % MOVE_COUNT;
    } else if (code >= DOUBLE_START) {
      gap = 2;
      code -= DOUBLE_START;
    } else if (code >= MOVE_COUNT) {
      if (i + 3 > entries.length) return bad('Truncated replay tick gap');
      gap = readDigits(entries, i, 3);
      if (gap < 0) return bad('Invalid replay character');
      i += 3;
    }
    tick += gap;
    if (!isCount(tick) || tick > log.end) return bad('Invalid replay entry tick');
    if (code >= PICK_START) log.entries.push([tick, 0, 0, code - PICK_START]);
    else {
      const move = code % MOVE_COUNT;
      log.entries.push([tick, (Math.floor(move / AXIS_STEPS) - 16) / 16, (move % AXIS_STEPS - 16) / 16, -1]);
    }
  }
  return { kind: 'ok', log };
}
