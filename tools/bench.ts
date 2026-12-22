// node tools/bench.ts [mission] [seconds] [--alive] [--check] [--stress] [--weapon <id> --level <n>] [--only <enemy kind> --count <n>]
// Times the rules (step only) while the test player plays, and prints the mean and the slowest-1-percent tick in ms.
// --weapon: the soldier holds only that weapon at that level.  --only: the map sends only that enemy, up to <count> alive.
// Seconds sets the total sample duration, restarting the mission whenever a run ends.
import { cpus } from 'node:os';
import { fileURLToPath } from 'node:url';
import { botInput } from '../src/core/bot.ts';
import { DT, WEAPON_IDS } from '../src/core/data/arsenal.ts';
import { ENEMY_KINDS } from '../src/core/data/enemies.ts';
import { ENDLESS, expectedLoadout, missionById } from '../src/core/data/missions.ts';
import { spawn } from '../src/core/foes.ts';
import { createWorld, step } from '../src/core/sim.ts';
import type { EnemyKind, MissionDef, Player, WeaponId, World } from '../src/core/types.ts';

const STRESS_ENEMIES = 220, SHOTS_PER_SIDE = 150;
export type BenchArgs = { mission: number; seconds: number; weapon: WeaponId | null; level: number; only: EnemyKind | null; count: number; alive: boolean; check: boolean; stress: boolean };

export function parseArgs(argv: readonly string[]): BenchArgs {
  const a: BenchArgs = { mission: 1, seconds: 60, weapon: null, level: 1, only: null, count: 200, alive: false, check: false, stress: false };
  const plain: string[] = [];
  for (let i = 0; i < argv.length; i++) {
    const k = argv[i]!; const v = argv[i + 1] ?? '';
    if (k === '--weapon') { if (!WEAPON_IDS.includes(v as WeaponId)) throw new Error(`unknown weapon "${v}"`); a.weapon = v as WeaponId; i++; }
    else if (k === '--level') { a.level = Number(v); i++; }
    else if (k === '--only') { if (!ENEMY_KINDS.includes(v as EnemyKind)) throw new Error(`unknown enemy "${v}"`); a.only = v as EnemyKind; i++; }
    else if (k === '--count') { a.count = Number(v); i++; }
    else if (k === '--check') a.check = true;
    else if (k === '--alive') a.alive = true;
    else if (k === '--stress') a.stress = true;
    else if (k.startsWith('--') || plain.length === 2) throw new Error(`unexpected argument "${k}"`);
    else plain.push(k);
  }
  if (plain[0] !== undefined) a.mission = Number(plain[0]);
  if (plain[1] !== undefined) a.seconds = Number(plain[1]);
  try { missionById(a.mission); }
  catch { throw new Error(`unknown mission "${plain[0]}": use 1 to ${ENDLESS.id}`); }
  if (!Number.isFinite(a.seconds) || a.seconds < 1) throw new Error('seconds must be 1 or more and finite');
  if (!(a.level >= 1 && a.level <= 8)) throw new Error('level must be 1 to 8');
  if (!(a.count >= 1)) throw new Error('count must be 1 or more');
  if (a.stress) {
    a.mission = ENDLESS.id;
    a.alive = true;
    a.count = STRESS_ENEMIES;
  }
  return a;
}

export const mean = (xs: readonly number[]): number => (xs.length === 0 ? 0 : xs.reduce((s, x) => s + x, 0) / xs.length);
export function percentile(xs: readonly number[], p: number): number {
  if (xs.length === 0) return 0;
  const s = [...xs].sort((x, y) => x - y);
  return s[Math.min(s.length - 1, Math.max(0, Math.ceil((p / 100) * s.length) - 1))]!;
}

/** Set by benchRun: the most enemies alive at once in the last run, so a reader can see the load was real. */
export let mostAlive = 0;

export function refillHealth(player: Pick<Player, 'hp' | 'maxHp'>): void {
  player.hp = player.maxHp;
}

function stressPoint(w: World, index: number) {
  const { w: width, h: height } = w.m.size;
  return { x: 32 + (137 * index) % (width - 64), y: 32 + (317 * index) % (height - 64) };
}

/** Restore the input load, preserving surviving enemies and in-flight shots up to each quota. */
export function topUpStress(w: World, kind: EnemyKind = 'sipahi'): void {
  if (w.enemies.length > STRESS_ENEMIES) w.enemies.length = STRESS_ENEMIES;
  while (w.enemies.length < STRESS_ENEMIES) spawn(w, kind, stressPoint(w, w.nextId), 0, false);

  let ours = 0, theirs = 0;
  for (const shot of w.shots) {
    if (shot.side === 'us' && ours < SHOTS_PER_SIDE) ours++;
    else if (shot.side === 'them' && theirs < SHOTS_PER_SIDE) theirs++;
    else continue;
    w.shots[ours + theirs - 1] = shot;
  }
  w.shots.length = ours + theirs;
  while (w.shots.length < 2 * SHOTS_PER_SIDE) {
    const index = w.tick * 301 + w.shots.length;
    const angle = index * 2.4;
    const side = ours < SHOTS_PER_SIDE ? 'us' : 'them';
    if (side === 'us') ours++;
    w.shots.push({
      side, pos: stressPoint(w, index), vel: { x: 300 * Math.cos(angle), y: 300 * Math.sin(angle) },
      damage: 3, pierce: 0, life: 2, r: 4, hit: [],
    });
  }
}

/** Time playing steps after warm-up, in milliseconds, excluding bot decisions and card picks. */
export function benchRun(a: BenchArgs): {
  times: number[]; runs: number; played: number; peakEnemies: number; peakShots: number;
} {
  const base = a.stress ? ENDLESS : missionById(a.mission);
  const m: MissionDef = a.only === null ? base
    : { ...base, placed: [], maxAlive: a.count, waves: a.only === 'boss' ? [] : [{ from: 0, to: 99999, kind: a.only, every: 0.1, batch: 6, where: 'ring' }] };
  const loadout = expectedLoadout(base.id);
  const times: number[] = [];
  let runs = 0, played = 0, peakShots = 0;
  mostAlive = 0;
  const warmup = 90;
  const ticks = Math.round(a.seconds / DT);
  function recordPeaks(w: World) {
    if (w.enemies.length > mostAlive) mostAlive = w.enemies.length;
    if (w.shots.length > peakShots) peakShots = w.shots.length;
  }
  while (times.length < ticks) {
    const w = createWorld(m, 1999 + runs++, loadout);
    if (a.weapon !== null) { for (const id of WEAPON_IDS) w.p.weapons[id] = 0; w.p.weapons[a.weapon] = a.level; }
    if (a.only !== null || a.stress) { w.p.hp = 1e9; w.p.maxHp = 1e9; }
    while ((w.status === 'playing' || w.status === 'choosing') && times.length < ticks) {
      if (a.alive) refillHealth(w.p);
      const playing = w.status === 'playing';
      if (playing && a.stress) {
        topUpStress(w, a.only ?? 'sipahi');
        recordPeaks(w); // Measure the actual input load before collisions and expiry.
      }
      // A campaign boss wave ignores maxAlive by design. Fill this isolated
      // load before timing so --count remains an actual ceiling.
      if (playing && !a.stress && a.only === 'boss') {
        while (w.enemies.length < a.count) spawn(w, 'boss', stressPoint(w, w.nextId), 0, false);
        recordPeaks(w);
      }
      const input = botInput(w);
      if (playing && played >= warmup) {
        const t0 = performance.now();
        step(w, input);
        times.push(performance.now() - t0);
      } else {
        step(w, input);
      }
      if (playing) played++;
      if (!a.stress) recordPeaks(w);
    }
  }
  return { times, runs, played, peakEnemies: mostAlive, peakShots };
}

export const BUDGET_MS = 4;
export const verdict = (p99: number): 'OK' | 'OVER' => p99 < BUDGET_MS ? 'OK' : 'OVER';

export const exitFor = (result: ReturnType<typeof verdict>): 0 | 1 => result === 'OK' ? 0 : 1;

function main(): void {
  if (process.argv.length === 3 && process.argv[2] === '--machine') {
    const processors = cpus();
    console.log(`Node ${process.version}, ${processors[0]?.model.trim() ?? 'unreported CPU'}, ${processors.length} logical cores`);
    return;
  }
  const a = parseArgs(process.argv.slice(2));
  const { times, peakEnemies, peakShots } = benchRun(a);
  const p99 = percentile(times, 99);
  const tail = percentile(times.slice(-Math.round(60 / DT)), 99);
  const max = times.reduce((largest, ms) => Math.max(largest, ms), 0);
  const what = [`mission ${a.mission}`, `${a.seconds} s`, a.alive ? 'alive' : '', a.stress ? 'stress' : '',
    a.weapon ? `${a.weapon} level ${a.level}` : '', a.only ? `only ${a.only} x ${a.count}` : ''].filter(Boolean).join(', ');
  console.log(`${what}: ${times.length} ticks, mean ${mean(times).toFixed(3)} ms, p99 ${p99.toFixed(3)} ms, max ${max.toFixed(3)} ms, peak enemies ${peakEnemies}, peak shots ${peakShots}, last ${Math.min(60, a.seconds)} s p99 ${tail.toFixed(3)} ms ${verdict(p99)}`);
  if (a.check) process.exitCode = exitFor(verdict(p99));
}

if (process.argv[1] === fileURLToPath(import.meta.url)) { try { main(); } catch (e) { console.error(String(e instanceof Error ? e.message : e)); process.exit(2); } }
