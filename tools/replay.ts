import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname } from 'node:path';
import { botInput } from '../src/core/bot.ts';
import { ENDLESS, expectedLoadout } from '../src/core/data/missions.ts';
import { createRecorder, packLog, playLog, record, unpackLog } from '../src/core/replay.ts';
import { fingerprint, runMission } from '../src/core/run.ts';
import { result } from '../src/core/sim.ts';

function recordRun(missionText: string | undefined, seedText: string | undefined, path: string | undefined): void {
  const mission = Number(missionText);
  if (!Number.isInteger(mission) || mission < 1 || mission > ENDLESS.id) {
    throw new Error(`Mission must be an integer from 1 to ${ENDLESS.id}`);
  }
  const seed = Number(seedText);
  if (!seedText?.trim() || !Number.isFinite(seed)) throw new Error('Seed must be a finite number');
  if (!path) throw new Error('Replay output file is required');

  const recorder = createRecorder(mission, seed, expectedLoadout(mission));
  const { world } = runMission(mission, seed, 0, current => {
    const input = botInput(current);
    record(recorder, current, input);
    return input;
  });
  recorder.log.end = world.tick;
  const packed = packLog(recorder.log);
  try {
    mkdirSync(dirname(path), { recursive: true });
    writeFileSync(path, packed, 'utf8');
  } catch {
    throw new Error('Could not write replay file');
  }
  console.log(`mission ${mission} ${world.status} fingerprint ${fingerprint(world)} ${Buffer.byteLength(packed)} bytes`);
}

function playFile(path: string | undefined): void {
  if (!path) throw new Error('Replay input file is required');
  let packed: string;
  try {
    packed = readFileSync(path, 'utf8');
  } catch (error) {
    const missing = error instanceof Error && 'code' in error && error.code === 'ENOENT';
    throw new Error(missing ? 'Replay file is missing' : 'Could not read replay file');
  }
  const decoded = unpackLog(packed);
  if (decoded.kind === 'bad') throw new Error(decoded.reason);
  const world = playLog(decoded.log);
  const outcome = result(world, decoded.log.seed);
  console.log(`mission ${outcome.mission} ${world.status} ${outcome.seconds}s ${outcome.kills} kills fingerprint ${fingerprint(world)}`);
}

function main(args: string[]): void {
  try {
    const [command, first, second, third] = args;
    if (command === 'record') recordRun(first, second, third);
    else if (command === 'play') playFile(first);
    else if (command === undefined) throw new Error('Usage: node tools/replay.ts record <mission> <seed> <file> or play <file>');
    else throw new Error('Unknown replay command. Use record or play.');
  } catch (error) {
    console.error(error instanceof Error ? error.message : 'Replay command failed');
    process.exitCode = 1;
  }
}

if (import.meta.main) main(process.argv.slice(2));
