import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { botInput } from '../../src/core/bot.ts';
import { vision } from '../../src/core/combat.ts';
import { DT } from '../../src/core/data/arsenal.ts';
import { SOLID } from '../../src/core/data/enemies.ts';
import { expectedLoadout } from '../../src/core/data/missions.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import { dist } from '../../src/core/geom.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { PLAYER } from '../../src/core/data/arsenal.ts';
import { spawn, updateEnemies } from '../../src/core/foes.ts';
import { hurtEnemy } from '../../src/core/combat.ts';
import type { EnemyKind, Input, MissionDef, Obstacle, PickupKind } from '../../src/core/types.ts';

const design = JSON.parse(readFileSync(new URL('../../design/data.json', import.meta.url), 'utf8')) as {
  missions: MissionDef[];
  runs: Record<number, { buckets: Partial<Record<EnemyKind, number>>[] } | undefined>;
};

export function assertMissionRecord(mission: MissionDef): void {
  const published = design.missions.find(({ id }) => id === mission.id);
  assert.ok(published, `missing mission ${mission.id} in design/data.json`);
  assert.deepEqual(mission, published);
}

export function assertMapFair(mission: MissionDef, clippedIce?: Obstacle): void {
  const { size, objective } = mission;
  const anchors = [mission.start, ...mission.placed.map(({ pos }) => pos), ...mission.boxes.map(({ pos }) => pos)];
  if (objective.kind === 'deliver') anchors.push(...objective.stops);
  if (objective.kind === 'rescue') anchors.push(objective.base, ...objective.casualties);

  for (const obstacle of mission.obstacles) {
    const { kind, pos: { x, y }, r } = obstacle;
    const name = `mission ${mission.id} ${kind} at (${x}, ${y})`;
    const margin = obstacle === clippedIce && kind === 'ice' ? 0 : r;
    assert.ok(x >= margin && x <= size.w - margin && y >= margin && y <= size.h - margin, `${name} footprint exceeds the map`);
    if (SOLID[kind]) for (const anchor of anchors) {
      assert.ok(dist({ x, y }, anchor) >= 150, `${name} too close to (${anchor.x}, ${anchor.y})`);
    }
  }
  for (const { kind, pos: { x, y } } of mission.boxes) {
    assert.ok(x >= 0 && x <= size.w && y >= 0 && y <= size.h, `mission ${mission.id} ${kind} at (${x}, ${y}) exceeds the map`);
  }
}

export const still: Input = { mx: 0, my: 0, pick: -1 };

export function worldWithoutWaves(mission: MissionDef) {
  const w = createWorld({ ...mission, waves: [] }, 7, expectedLoadout(mission.id));
  w.p.hp = w.p.maxHp = 1_000_000;
  return w;
}

export function assertClearWeather(mission: MissionDef): void {
  assert.deepEqual(mission.modifiers, { night: null, blizzard: null, shelling: null, rockfall: null, march: false });
  const w = worldWithoutWaves({ ...mission, placed: [] });
  // Leave unrelated objective completion out of the forecast observation.
  w.m = { ...w.m, objective: { kind: 'survive', seconds: 41 } };
  for (let tick = 1; tick <= 40 / DT; tick++) {
    step(w, still);
    assert.equal(vision(w), 9999);
    assert.ok(w.blasts.every(({ side }) => side === 'us'));
    assert.ok(w.shots.every(({ side }) => side === 'us'));
  }
  assert.equal(w.tick, 40 / DT);
}

export function assertFirstArrivals(mission: MissionDef): void {
  const published = design.runs[mission.id]?.buckets[0];
  assert.ok(published, `missing first arrival bucket for mission ${mission.id}`);
  const w = createWorld(mission, 1999, expectedLoadout(mission.id));
  const counts: Partial<Record<EnemyKind, number>> = {};
  const end = Math.round(10 / DT);
  while (w.tick < end && (w.status === 'playing' || w.status === 'choosing')) {
    const firstNewId = w.nextId;
    step(w, botInput(w));
    // The exporter gives tick 300 to the next ten-second bucket.
    if (w.tick === end) break;
    for (const enemy of w.enemies) if (enemy.id >= firstNewId) counts[enemy.kind] = (counts[enemy.kind] ?? 0) + 1;
  }
  assert.equal(w.tick, end);
  assert.deepEqual(counts, published);
}

export function assertMissionStrings(id: number): void {
  for (const suffix of ['name', 'brief', 'start', 'mid']) {
    const key = `m${id}.${suffix}`;
    const row = STRINGS[key];
    assert.ok(row, `missing ${key}`);
    assert.equal(row.length, 3, key);
    for (const text of row) {
      assert.ok(text.trim().length > 0, key);
      if (suffix === 'start' || suffix === 'mid') assert.ok([...text].length <= 60, key);
    }
  }
}

type Scheduled<T> = readonly [name: T, seconds: number];

export function assertMissionSchedule(
  mission: MissionDef, crates: readonly Scheduled<PickupKind>[], radioAt: readonly [start: number, mid: number],
): void {
  const w = worldWithoutWaves(mission);
  const seen = new Set(w.pickups);
  const cratesSeen: Scheduled<PickupKind>[] = [];
  const radioSeen: Scheduled<string>[] = [];
  const deadline = Math.round((Math.max(...radioAt, ...crates.map(([, t]) => t)) + 1) / DT);
  for (let tick = 1; tick <= deadline; tick++) {
    step(w, still);
    for (const pickup of w.pickups) {
      if (pickup.kind === 'josh' || seen.has(pickup)) continue;
      seen.add(pickup);
      cratesSeen.push([pickup.kind, w.tick * DT]);
    }
    for (const event of w.events) if (event.type === 'radio') radioSeen.push([event.key, w.tick * DT]);
  }
  assert.equal(w.tick, deadline);
  function assertTimes<T>(actual: readonly Scheduled<T>[], expected: readonly Scheduled<T>[]) {
    assert.deepEqual(actual.map(([name]) => name), expected.map(([name]) => name));
    for (const [i, [name, seconds]] of expected.entries()) {
      assert.ok(Math.abs(actual[i]![1] - seconds) <= DT + 1e-8, `mission ${mission.id}: ${String(name)} at ${actual[i]![1]}s, expected ${seconds}s`);
    }
  }
  assertTimes(cratesSeen, crates);
  assertTimes(radioSeen, [[`m${mission.id}.start`, radioAt[0]], [`m${mission.id}.mid`, radioAt[1]]]);
}

export function assertSurvivalClock(mission: MissionDef, seconds: number): void {
  const w = worldWithoutWaves(mission);
  const lastTick = Math.round(seconds / DT);
  for (let i = 1; i < lastTick; i++) step(w, still);
  assert.equal(w.tick, lastTick - 1);
  assert.equal(w.status, 'playing');
  step(w, still);
  assert.equal(w.tick, lastTick);
  assert.equal(w.status, 'won');
  assert.ok(w.events.some(event => event.type === 'end' && event.won));
}

export function assertDeliveryKeepsProgress(mission: MissionDef): void {
  const w = worldWithoutWaves(mission);
  const goal = w.m.objective;
  assert.equal(goal.kind, 'deliver');
  const stop = goal.stops[0]!;
  const half = Math.round(goal.holdSeconds / (2 * DT));

  w.p.pos = { ...stop };
  for (let tick = 0; tick < half; tick++) step(w, still);
  assert.equal(w.goal.step, 0);
  assert.ok(Math.abs(w.goal.hold - goal.holdSeconds / 2) < 1e-8);

  const held = w.goal.hold;
  w.p.pos = { ...mission.start };
  for (let tick = 0; tick < half; tick++) step(w, still);
  assert.equal(w.goal.hold, held);
  assert.equal(w.goal.step, 0);

  w.p.pos = { ...stop };
  for (let tick = 0; tick < half; tick++) step(w, still);
  // The floating-point hold accumulator can reach its boundary one tick late.
  if (w.goal.step === 0) step(w, still);
  assert.equal(w.goal.step, 1);
  assert.equal(w.goal.hold, 0);
}

export function assertNightVision(mission: MissionDef, expected: NonNullable<MissionDef['modifiers']['night']>): void {
  const w = worldWithoutWaves(mission);
  assert.deepEqual(w.m.modifiers.night, expected);
  assert.equal(vision(w), Math.min(expected.vision, w.m.modifiers.blizzard?.vision ?? 9999));
  w.goal.flare = 1;
  assert.equal(vision(w), w.m.modifiers.blizzard?.vision ?? 9999);
}

export function assertLastTargetWins(mission: MissionDef): void {
  const w = worldWithoutWaves(mission);
  const targets = w.enemies.filter(({ target }) => target);
  assert.ok(targets.length > 1);
  const final = targets.at(-1)!;
  for (const enemy of targets.slice(0, -1)) enemy.hp = 0;
  step(w, still);
  assert.equal(w.status, 'playing');
  final.hp = 0;
  step(w, still);
  assert.equal(w.status, 'won');
}

export function assertRescueCarrying(mission: MissionDef): void {
  const w = worldWithoutWaves(mission);
  const goal = w.m.objective;
  assert.equal(goal.kind, 'rescue');
  w.p.pos = { ...goal.casualties[0]! };
  const ticks = Math.round(goal.liftSeconds / DT);
  for (let tick = 1; tick < ticks; tick++) step(w, still);
  assert.equal(w.p.carrying, 0);
  step(w, still);
  if (!w.p.carrying) step(w, still);
  assert.equal(w.p.carrying, 1);
  assert.equal(w.goal.step, 1);

  const x = w.p.pos.x;
  const stormFactor = w.m.modifiers.blizzard?.playerSpeed ?? 1;
  step(w, { mx: 1, my: 0, pick: -1 });
  assert.ok(Math.abs(w.p.pos.x - x - PLAYER.speed * 0.6 * stormFactor * DT) < 1e-8);
}

export function assertBlizzard(mission: MissionDef, expected: NonNullable<MissionDef['modifiers']['blizzard']>): void {
  const w = worldWithoutWaves({ ...mission, obstacles: [] });
  assert.deepEqual(w.m.modifiers.blizzard, expected);
  assert.equal(vision(w), expected.vision);
  const { x, y } = w.p.pos;
  for (let tick = 0; tick < 1 / DT; tick++) step(w, { mx: 1, my: 0, pick: -1 });
  assert.ok(Math.abs(w.p.pos.x - x - PLAYER.speed * expected.playerSpeed) < 1e-8);
  assert.equal(w.p.pos.y, y);
}

export function assertShelling(mission: MissionDef, expected: NonNullable<MissionDef['modifiers']['shelling']>): void {
  const w = worldWithoutWaves(mission);
  assert.deepEqual(w.m.modifiers.shelling, expected);
  let warned = false;
  for (let tick = 0; tick < 12 / DT; tick++) {
    step(w, still);
    warned ||= w.blasts.some(({ side, tag }) => side === 'them' && tag === 'shell');
  }
  assert.equal(w.tick, 12 / DT);
  assert.ok(warned);
}

export function assertBridgeGrace(mission: MissionDef): void {
  const w = worldWithoutWaves(mission);
  const goal = w.m.objective;
  assert.equal(goal.kind, 'hold');
  for (let tick = 0; tick < 120 && w.p.pos.y >= goal.zone.y; tick++) {
    step(w, { mx: 0, my: -1, pick: -1 });
  }
  assert.ok(w.p.pos.y < goal.zone.y);
  assert.equal(w.status, 'playing');
  const grace = Math.round(goal.graceSeconds / DT);
  for (let tick = 1; tick < grace; tick++) step(w, still);
  assert.equal(w.status, 'playing');
  for (let tick = 0; tick < 2 && w.status === 'playing'; tick++) step(w, still);
  assert.equal(w.status, 'lost');
  assert.ok(w.goal.outside > goal.graceSeconds);
  assert.equal(w.goal.leaks, 0);
}

export function assertMarch(mission: MissionDef): void {
  const w = worldWithoutWaves(mission);
  assert.equal(w.m.modifiers.march, true);
  const pos = { x: w.p.pos.x + 180, y: w.p.pos.y + 240 };
  const enemy = spawn(w, 'sipahi', pos, 0, false);
  updateEnemies(w);
  assert.equal(enemy.pos.x, pos.x);
  assert.ok(enemy.pos.y > pos.y);
}

export function assertSummitCrossing(mission: MissionDef): void {
  const w = worldWithoutWaves(mission);
  const goal = w.m.objective;
  assert.equal(goal.kind, 'climb');
  w.p.pos.y = goal.summitY + PLAYER.speed * goal.speed * DT / 2;
  assert.equal(w.status, 'playing');
  step(w, { mx: 0, my: -1, pick: -1 });
  assert.ok(w.p.pos.y < goal.summitY);
  assert.equal(w.status, 'won');
}

export function assertRockfall(mission: MissionDef, expected: NonNullable<MissionDef['modifiers']['rockfall']>): void {
  const w = worldWithoutWaves(mission);
  assert.deepEqual(w.m.modifiers.rockfall, expected);
  let rocks = false;
  for (let tick = 0; tick < 10 / DT; tick++) {
    step(w, still);
    rocks ||= w.shots.some(({ side }) => side === 'rock');
  }
  assert.equal(w.tick, 10 / DT);
  assert.ok(rocks);
}

export function assertCampaignBossShield(mission: MissionDef): void {
  const w = worldWithoutWaves(mission);
  const boss = w.enemies.find(({ kind, target }) => kind === 'boss' && target);
  assert.ok(boss);
  const bunkers = w.enemies.filter(({ kind, hp }) => kind === 'bunker' && hp > 0);
  assert.ok(bunkers.length > 0);
  const hp = boss.hp;
  hurtEnemy(w, boss, 500);
  assert.equal(boss.hp, hp);
  for (const bunker of bunkers) bunker.hp = 0;
  hurtEnemy(w, boss, 500);
  assert.equal(boss.hp, hp - 500);
}
