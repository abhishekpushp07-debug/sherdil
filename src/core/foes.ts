// Spawning the dushman and running their very simple brains.
import { assertNever } from './assert.ts';
import { addBlast, hurtPlayer, vision } from './combat.ts';
import { DT, PLAYER } from './data/arsenal.ts';
import { COVER, ENEMIES, MARCH_AGGRO, SOLID, WARMUP_SECONDS, isContact } from './data/enemies.ts';
import { angleDiff, angleTo, clamp, dist, norm, segDist } from './geom.ts';
import { rnd, rndRange } from './rng.ts';
import type { Enemy, EnemyKind, SpawnSide, Vec, World } from './types.ts';

const SPAWN_R = 760; // just outside the 720 x 1280 view

/** Things on the map at the start (tick 0) use scale.hp. Things that arrive later grow tougher by the minute. */
export function spawn(w: World, kind: EnemyKind, pos: Vec, facing: number, target: boolean): Enemy {
  const def = ENEMIES[kind];
  const hp = Math.round(def.hp * (w.tick === 0 ? w.m.scale.hp : 1 + (w.m.scale.growth * w.tick * DT) / 60));
  const e: Enemy = {
    id: w.nextId++, kind, pos: { x: pos.x, y: pos.y }, hp, maxHp: hp, face: facing,
    cd: 1 + rnd(w.rng), aimT: 0, aimAt: null, touchCd: 0, slow: 0, target, fixed: w.tick === 0, summonCd: 4, shellCd: 3,
  };
  w.enemies.push(e);
  return e;
}

function spawnPoint(w: World, where: SpawnSide): Vec {
  const { w: W, h: H } = w.m.size;
  const p = w.p.pos;
  if (w.m.modifiers.march) return { x: rndRange(w.rng, 50, W - 50), y: 20 }; // always from the far end of the bridge
  if (where === 'north') return { x: clamp(p.x + rndRange(w.rng, -330, 330), 30, W - 30), y: Math.max(20, p.y - SPAWN_R) };
  if (where === 'south') return { x: clamp(p.x + rndRange(w.rng, -330, 330), 30, W - 30), y: Math.min(H - 20, p.y + SPAWN_R) };
  if (where === 'east') return { x: Math.min(W - 20, p.x + 420), y: clamp(p.y + rndRange(w.rng, -600, 600), 30, H - 30) };
  if (where === 'west') return { x: Math.max(20, p.x - 420), y: clamp(p.y + rndRange(w.rng, -600, 600), 30, H - 30) };
  let best = { x: p.x, y: p.y };
  let bestD = -1;
  for (let i = 0; i < 6; i++) { // ring: try six angles, keep the farthest point that fits in the map
    const a = rnd(w.rng) * 2 * Math.PI;
    const c = { x: clamp(p.x + Math.cos(a) * SPAWN_R, 20, W - 20), y: clamp(p.y + Math.sin(a) * SPAWN_R, 20, H - 20) };
    const d = dist(c, p);
    if (d > bestD) { bestD = d; best = c; }
    if (d > 600) break;
  }
  return best;
}

export function spawnWaves(w: World, t: number): void {
  let i = 0;
  for (const wave of w.m.waves) {
    const k = i++;
    if (t < wave.from || t >= wave.to) continue;
    let acc = (w.acc[k] ?? 0) + DT * Math.min(1, 0.4 + (0.6 * t) / WARMUP_SECONDS);
    while (acc >= wave.every) {
      acc -= wave.every;
      // A Commander always arrives, even when the field is full.
      for (let b = 0; b < wave.batch && (wave.kind === 'boss' || w.enemies.length < w.m.maxAlive); b++) spawn(w, wave.kind, spawnPoint(w, wave.where), Math.PI / 2, false);
    }
    w.acc[k] = acc;
  }
}

/** The Commander stays inside his bunker, untouchable, until every bunker on the map is destroyed. */
export const bossShielded = (w: World): boolean => w.enemies.some((b) => b.kind === 'bunker' && b.hp > 0);

/** True when a rock, post or truck (or, half the time, a sandbag) lies on the line a-b. */
function covered(w: World, a: Vec, b: Vec): boolean {
  for (const o of w.m.obstacles) {
    const c = COVER[o.kind];
    if (c > 0 && segDist(o.pos, a, b) < o.r && rnd(w.rng) < c) return true;
  }
  return false;
}

function walk(w: World, e: Enemy, tx: number, ty: number, speed: number): void {
  let s = speed * (w.m.modifiers.blizzard ? w.m.modifiers.blizzard.enemySpeed : 1) * (e.slow > 0 ? 0.7 : 1);
  for (const o of w.m.obstacles) if (o.kind === 'wire' && dist(e.pos, o.pos) < o.r) { s *= 0.5; break; }
  const d = norm(tx - e.pos.x, ty - e.pos.y);
  e.pos.x += d.x * s * DT;
  e.pos.y += d.y * s * DT;
  if (d.x !== 0 || d.y !== 0) e.face = Math.atan2(d.y, d.x);
  clearCover(w, e, ENEMIES[e.kind].radius);
}

function clearCover(w: World, e: Enemy, r: number): void {
  for (const o of w.m.obstacles) {
    // Most obstacles are nowhere near this walker. Check the current
    // position each time because an earlier collision may have pushed it.
    const reach = o.r + r;
    const dx = e.pos.x - o.pos.x;
    if (Math.abs(dx) >= reach) continue;
    const dy = e.pos.y - o.pos.y;
    if (Math.abs(dy) >= reach || !SOLID[o.kind]) continue;
    const dd = Math.sqrt(dx * dx + dy * dy);
    if (dd < reach && dd > 1e-6) {
      e.pos.x = o.pos.x + (dx / dd) * reach;
      e.pos.y = o.pos.y + (dy / dd) * reach;
    }
  }
}

function keepDistance(w: World, e: Enemy, keep: number, speed: number): void {
  const p = w.p.pos;
  const d = dist(e.pos, p);
  if (d > keep + 40) walk(w, e, p.x, p.y, speed);
  else if (d < keep - 40) walk(w, e, e.pos.x * 2 - p.x, e.pos.y * 2 - p.y, speed);
  e.pos.x = clamp(e.pos.x, 20, w.m.size.w - 20);
  e.pos.y = clamp(e.pos.y, 20, w.m.size.h - 20);
}

function enemyShot(w: World, from: Vec, angle: number, speed: number, damage: number, range: number): void {
  w.shots.push({ side: 'them', pos: { x: from.x, y: from.y }, vel: { x: Math.cos(angle) * speed, y: Math.sin(angle) * speed }, damage, pierce: 0, life: range / speed, r: 4, hit: [] });
}

export function updateEnemies(w: World): void {
  const p = w.p;
  const march = w.m.modifiers.march;
  const exitY = w.m.size.h - 30;
  const see = vision(w);
  let shielded = false;
  for (const e of w.enemies) {
    if (e.hp <= 0) continue;
    const def = ENEMIES[e.kind];
    const a = def.attack;
    const d = dist(e.pos, p.pos);
    e.touchCd -= DT;
    if (e.slow > 0) e.slow -= DT;
    switch (a.kind) {
      case 'contact':
        if (march && d > MARCH_AGGRO) {
          walk(w, e, e.pos.x, exitY + 200, def.speed);
          if (e.pos.y >= exitY) { e.hp = 0; w.goal.leaks++; continue; } // slipped past: gone, no kill, counts as a leak
        } else walk(w, e, p.pos.x, p.pos.y, def.speed);
        break;
      case 'mg':
        if (d <= a.range && Math.abs(angleDiff(angleTo(e.pos, p.pos), e.face)) < a.arc) {
          e.cd -= DT;
          if (e.cd <= 0) {
            const ang = angleTo(e.pos, p.pos);
            for (let i = 0; i < a.burst; i++) enemyShot(w, e.pos, ang + (i - (a.burst - 1) / 2) * 0.1, 300 + i * 25, a.damage, a.range + 60);
            e.cd = a.cooldown;
          }
        }
        break;
      case 'snipe':
        if (e.aimAt) {
          e.aimT -= DT;
          if (e.aimT <= 0) {
            const dir = norm(e.aimAt.x - e.pos.x, e.aimAt.y - e.pos.y);
            const b = { x: e.pos.x + dir.x * a.range, y: e.pos.y + dir.y * a.range };
            if (segDist(p.pos, e.pos, b) <= PLAYER.r + 4 && !covered(w, e.pos, p.pos)) hurtPlayer(w, a.damage, 'sniper');
            w.events.push({ type: 'rail', a: { x: e.pos.x, y: e.pos.y }, b, side: 'them' });
            e.aimAt = null;
            e.cd = a.cooldown;
          }
        } else {
          if (!e.fixed) keepDistance(w, e, a.keep, def.speed);
          e.cd -= DT;
          if (e.cd <= 0 && d <= a.range && d <= see + 200) { e.aimAt = { x: p.pos.x, y: p.pos.y }; e.aimT = a.aim; }
        }
        break;
      case 'shell':
        if (!e.fixed) keepDistance(w, e, a.keep, def.speed); // a gun placed on the map is an emplacement: it never moves
        e.cd -= DT;
        if (e.cd <= 0 && d <= a.range) { addBlast(w, 'them', p.pos, a.radius, a.damage, a.fuse, 'shell'); e.cd = a.cooldown; }
        break;
      case 'dive':
        // A drone flies over everything. Close to the soldier it stops, marks a circle and blows up.
        if (e.aimT > 0) { e.aimT -= DT; if (e.aimT <= 0) e.hp = 0; }
        else if (d <= a.trigger) { addBlast(w, 'them', e.pos, a.radius, a.damage, a.fuse, 'drone'); e.aimT = a.fuse; }
        else {
          const dir = norm(p.pos.x - e.pos.x, p.pos.y - e.pos.y);
          const s = def.speed * (w.m.modifiers.blizzard ? w.m.modifiers.blizzard.enemySpeed : 1) * (e.slow > 0 ? 0.7 : 1);
          e.pos.x += dir.x * s * DT; e.pos.y += dir.y * s * DT;
          e.face = Math.atan2(dir.y, dir.x);
        }
        break;
      case 'boss': {
        const phase = e.hp > e.maxHp * 0.66 ? 1 : e.hp > e.maxHp * 0.33 ? 2 : 3;
        shielded = bossShielded(w);
        if (!shielded) walk(w, e, p.pos.x, p.pos.y, def.speed * (phase === 3 ? 1.6 : 1));
        if (!shielded) e.cd -= DT;
        if (e.cd <= 0 && d < 620) {
          const n = a.burst + (phase - 1);
          const ang = angleTo(e.pos, p.pos);
          for (let i = 0; i < n; i++) enemyShot(w, e.pos, ang + (i - (n - 1) / 2) * 0.22, 250, a.burstDamage, 700);
          e.cd = a.burstCooldown;
        }
        e.summonCd -= DT;
        if (e.summonCd <= 0) {
          for (let i = 0; i < a.summonCount && w.enemies.length < w.m.maxAlive; i++) {
            spawn(w, i % 2 === 0 ? 'sipahi' : 'tez', { x: e.pos.x + rndRange(w.rng, -80, 80), y: e.pos.y + rndRange(w.rng, 30, 90) }, Math.PI / 2, false);
          }
          e.summonCd = a.summonEvery;
        }
        if (phase >= 2) {
          e.shellCd -= DT;
          if (e.shellCd <= 0) {
            for (let i = 0; i < 3; i++) addBlast(w, 'them', { x: p.pos.x + rndRange(w.rng, -140, 140), y: p.pos.y + rndRange(w.rng, -140, 140) }, 72, a.shellDamage, 1.5, 'shell');
            e.shellCd = a.shellEvery;
          }
        }
        break;
      }
      default: return assertNever(a);
    }
    if (isContact(e.kind) && def.touch > 0 && e.touchCd <= 0 && d < def.radius + PLAYER.r + 2) {
      hurtPlayer(w, def.touch, 'touch');
      e.touchCd = 0.6;
    }
  }
  separate(w, shielded);
  w.enemies = w.enemies.filter((e) => e.hp > 0);
}

/** Walking enemies push each other apart so they form a crowd, not a stack. */
function separate(w: World, shielded: boolean): void {
  if (w.enemies.length < 2) return;
  // Read the definition once per actor. Keep the original order and live
  // position references so a push still affects every subsequent pair.
  const walkers: Enemy[] = [];
  const radii: number[] = [];
  const pushed: boolean[] = [];
  for (const enemy of w.enemies) {
    if (enemy.hp <= 0) continue;
    const def = ENEMIES[enemy.kind];
    if (!def.speed) continue;
    walkers.push(enemy);
    radii.push(def.radius);
  }
  for (let i = 0; i < walkers.length; i++) {
    const a = walkers[i]!.pos, radius = radii[i]!;
    for (let j = i + 1; j < walkers.length; j++) {
      const b = walkers[j]!.pos;
      const min = radius + radii[j]!;
      const dx = b.x - a.x;
      if (Math.abs(dx) >= min) continue;
      const dy = b.y - a.y;
      if (Math.abs(dy) >= min) continue;
      const dd = Math.sqrt(dx * dx + dy * dy);
      if (dd >= min || dd < 1e-6) continue;
      // The shield holds the boss in place. His neighbour takes the full push.
      const holdA = shielded && walkers[i]!.kind === 'boss';
      const holdB = shielded && walkers[j]!.kind === 'boss';
      const push = (min - dd) / (holdA || holdB ? 1 : 2);
      if (!holdA) { a.x -= (dx / dd) * push; a.y -= (dy / dd) * push; pushed[i] = true; }
      if (!holdB) { b.x += (dx / dd) * push; b.y += (dy / dd) * push; pushed[j] = true; }
    }
    // No later pair can move this walker. Check cover once, even after many pushes.
    const e = walkers[i]!;
    if (pushed[i] && e.kind !== 'drone') clearCover(w, e, radius);
  }
}
