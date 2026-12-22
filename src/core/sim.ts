// The whole game rule-set in one place: make a world, then step it 30 times a second.
// Pure and deterministic: same mission + seed + inputs = same result on every device.
import { fireWeapons, updateBlasts, updateSaathi, updateShots } from './combat.ts';
import { DT, PASSIVES, PLAYER, POWERS } from './data/arsenal.ts';
import { ENEMIES, SOLID } from './data/enemies.ts';
import { spawn, spawnWaves, updateEnemies } from './foes.ts';
import { clamp, dist, must } from './geom.ts';
import { updateGoal, updatePickups, updateScript } from './goals.ts';
import { applyChoice, checkLevelUp } from './levelup.ts';
import { rngNew } from './rng.ts';
import { stick } from './stick.ts';
import type { Input, Loadout, MissionDef, RunResult, World } from './types.ts';

export function createWorld(m: MissionDef, seed: number, loadout: Loadout): World {
  const w: World = {
    tick: 0, rng: rngNew(seed), m, loadout, revived: false, safe: 0,
    p: {
      pos: { x: m.start.x, y: m.start.y }, hp: PLAYER.hp, maxHp: PLAYER.hp, level: 1, xp: 0,
      weapons: { insas: 1, lmg: 0, sniper: 0, grenade: 0, mortar: 0, bofors: 0, bayonet: 0 },
      passives: { jacket: 0, helmet: 0, dawai: 0 },
      cd: { insas: 0, lmg: 0, sniper: 0, grenade: 0, mortar: 0, bofors: 0, bayonet: 0 },
      orbit: 0, face: -Math.PI / 2, carrying: 0, gussa: 0, goli: 0, reveal: 0, tiranga: 0,
    },
    enemies: [], shots: [], blasts: [], saathi: [], saathiLevel: 1,
    pickups: m.boxes.map((b) => ({ kind: b.kind, pos: { x: b.pos.x, y: b.pos.y }, value: 0 })),
    goal: { step: 0, hold: 0, outside: 0, leaks: 0, flare: 0 },
    status: 'playing', choices: [], events: [], nextId: 1,
    stats: {
      hurtBy: { touch: 0, bullet: 0, sniper: 0, shell: 0, rock: 0 }, kills: 0,
      byKind: { sipahi: 0, tez: 0, bhaari: 0, bunker: 0, sniper: 0, top: 0, drone: 0, boss: 0 },
      damageTaken: 0, damageDealt: 0, joshCollected: 0,
      byWeapon: { insas: 0, lmg: 0, sniper: 0, grenade: 0, mortar: 0, bofors: 0, bayonet: 0 },
    },
    acc: [], timers: { shell: 0, flare: 0, rock: 0, drop: 0, radio: 0 },
  };
  for (const pl of m.placed) spawn(w, pl.kind, pl.pos, pl.facing, pl.target);
  return w;
}

export function canRevive(w: Readonly<World>): boolean {
  if (w.revived || w.status !== 'lost' || !(w.p.hp <= 0)) return false;
  // The bridge may already have fallen on the same tick as the fatal hit.
  const goal = w.m.objective;
  return goal.kind !== 'hold' || (w.goal.leaks < goal.maxLeaks && w.goal.outside <= goal.graceSeconds);
}

/** Restore the player once on request. Neither step nor the bot ever calls revive. */
export function revive(w: World): boolean {
  if (!canRevive(w)) return false;
  w.p.hp = w.p.maxHp * 0.6;
  w.status = 'playing';
  w.revived = true;
  w.safe = 3;
  for (const e of w.enemies) {
    const { speed, attack } = ENEMIES[e.kind];
    if (speed <= 0 || (e.fixed && (attack.kind === 'shell' || attack.kind === 'snipe'))) continue;
    const d = dist(e.pos, w.p.pos);
    if (d > 200) continue;
    const dx = d === 0 ? 0 : (e.pos.x - w.p.pos.x) / d;
    const dy = d === 0 ? -1 : (e.pos.y - w.p.pos.y) / d;
    e.pos.x = clamp(e.pos.x + 150 * dx, 20, w.m.size.w - 20);
    e.pos.y = clamp(e.pos.y + 150 * dy, 20, w.m.size.h - 20);
    if (e.aimAt) {
      e.aimAt = null;
      e.aimT = 0;
    }
  }
  return true;
}

export const seconds = (w: World): number => w.tick * DT;

const STICK_ORIGIN = Object.freeze({ x: 0, y: 0 });

function movePlayer(w: World, input: Input): void {
  const p = w.p;
  const mod = w.m.modifiers;
  const len = dist(STICK_ORIGIN, { x: input.mx, y: input.my });
  const k = len > 1 ? 1 / len : 1;
  const o = w.m.objective;
  let speed = PLAYER.speed * (o.kind === 'climb' ? o.speed : 1) * (p.carrying > 0 ? 0.6 : 1) * (mod.blizzard ? mod.blizzard.playerSpeed : 1) * (p.tiranga > 0 ? POWERS.tiranga.speed : 1);
  for (const o of w.m.obstacles) {
    if (SOLID[o.kind] || dist(p.pos, o.pos) >= o.r) continue;
    speed *= o.kind === 'wire' ? 0.5 : 1.35; // wire slows, ice slides
    break;
  }
  const startX = p.pos.x, startY = p.pos.y;
  const right = w.m.size.w - PLAYER.r, bottom = w.m.size.h - PLAYER.r;
  p.pos.x = clamp(startX + input.mx * k * speed * DT, PLAYER.r, right);
  p.pos.y = clamp(startY + input.my * k * speed * DT, PLAYER.r, bottom);
  const pushOut = (cx: number, cy: number, r: number): void => {
    const dx = p.pos.x - cx, dy = p.pos.y - cy;
    const d = dist(p.pos, { x: cx, y: cy });
    if (d < r + PLAYER.r && d > 1e-6) { p.pos.x = cx + (dx / d) * (r + PLAYER.r); p.pos.y = cy + (dy / d) * (r + PLAYER.r); }
  };
  for (const o of w.m.obstacles) if (SOLID[o.kind]) pushOut(o.pos.x, o.pos.y, o.r);
  for (const e of w.enemies) if (ENEMIES[e.kind].speed === 0) pushOut(e.pos.x, e.pos.y, ENEMIES[e.kind].radius);
  // A push through the wall means the gap is too narrow. Clamping again would
  // put the soldier back inside cover, so keep the last valid position.
  if (p.pos.x < PLAYER.r || p.pos.x > right || p.pos.y < PLAYER.r || p.pos.y > bottom) {
    p.pos.x = startX;
    p.pos.y = startY;
  }
}

/** Advance the world by one tick (1/30 s). While 'choosing', only a card pick moves it on. */
export function step(w: World, input: Input): void {
  if (w.status === 'choosing') {
    if (input.pick < 0) return;
    applyChoice(w, must(w.choices[input.pick], 'choice'));
    w.choices = [];
    w.status = 'playing';
    return;
  }
  if (w.status !== 'playing') return;
  w.events = [];
  w.tick++;
  const t = seconds(w);
  const p = w.p;
  // Quantise movement input for replays so recorded and live ticks use the same stick values.
  movePlayer(w, { ...stick(input.mx, input.my), pick: input.pick });
  p.hp = Math.min(p.maxHp, p.hp + PASSIVES.dawai.perLevel * p.passives.dawai * DT);
  fireWeapons(w);
  updateSaathi(w);
  spawnWaves(w, t);
  updateEnemies(w);
  updateShots(w);
  updateBlasts(w);
  w.enemies = w.enemies.filter((e) => e.hp > 0);
  // A power lasts through its final movement and combat tick. Spend it before
  // collecting a replacement, so a new pickup starts with its full duration.
  if (p.gussa > 0) p.gussa = Math.max(0, Math.round(p.gussa / DT) - 1) * DT;
  if (p.goli > 0) p.goli = Math.max(0, Math.round(p.goli / DT) - 1) * DT;
  if (p.reveal > 0) p.reveal = Math.max(0, Math.round(p.reveal / DT) - 1) * DT;
  if (p.tiranga > 0) p.tiranga = Math.max(0, Math.round(p.tiranga / DT) - 1) * DT;
  updatePickups(w);
  updateScript(w, t);
  updateGoal(w, t);
  if (p.hp <= 0 && w.status === 'playing') { p.hp = 0; w.status = 'lost'; w.events.push({ type: 'end', won: false }); }
  checkLevelUp(w);
  // Spend protection after damage. Counting whole ticks avoids a fractional 91st tick.
  if (w.safe > 0) w.safe = Math.max(0, Math.round(w.safe / DT) - 1) * DT;
}

/** One star for the win, one for being quick (or for kills when the clock is fixed), one for staying healthy. */
export function starFlags(w: World) {
  if (w.status !== 'won') return { quick: false, healthy: false };
  const k = w.m.objective.kind;
  const fixedClock = k === 'survive' || k === 'hold';
  const quick = fixedClock ? w.stats.kills >= w.m.par.kills : seconds(w) <= w.m.par.seconds;
  const healthy = w.stats.damageTaken <= w.m.par.hpLoss;
  return { quick, healthy };
}

export function starMarks(w: World) {
  return { win: w.status === 'won', ...starFlags(w) };
}

export function stars(w: World): number {
  const { quick, healthy } = starFlags(w);
  return Number(w.status === 'won') + Number(quick) + Number(healthy);
}

export function result(w: World, seed: number): RunResult {
  return {
    mission: w.m.id, seed, won: w.status === 'won', seconds: Math.round(seconds(w) * 10) / 10, kills: w.stats.kills,
    damageTaken: Math.round(w.stats.damageTaken), hpLeft: Math.round(w.p.hp), level: w.p.level, leaks: w.goal.leaks, stars: stars(w),
  };
}
