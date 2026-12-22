// Run with: npm test
import assert from 'node:assert/strict';
import { globSync, readFileSync } from 'node:fs';
import { test } from 'node:test';
import { DT, MAX_WEAPON_LEVEL, PASSIVES, SAATHI_ORDER, WEAPONS, WEAPON_IDS, joshNeed } from '../src/core/data/arsenal.ts';
import { ENEMIES, ENEMY_KINDS } from '../src/core/data/enemies.ts';
import { MISSIONS, expectedLoadout, loadoutFor, missionById } from '../src/core/data/missions.ts';
import { angleDiff, dist, segDist } from '../src/core/geom.ts';
import { applyChoice, rollChoices } from '../src/core/levelup.ts';
import { rngNew, rnd } from '../src/core/rng.ts';
import { botInput, botPick, botWith } from '../src/core/bot.ts';
import { fingerprint, runMission } from '../src/core/run.ts';
import { createWorld, revive, stars, step } from '../src/core/sim.ts';
import { addBlast, fireWeapons, hurtEnemy, hurtPlayer, updateBlasts, updateShots } from '../src/core/combat.ts';
import { spawn, updateEnemies } from '../src/core/foes.ts';
import type { Input, Obstacle, ObstacleKind, Shot, World } from '../src/core/types.ts';
import { checkSource } from '../tools/constitution-check.ts';

const still: Input = { mx: 0, my: 0, pick: -1 };
const fresh = (id: number, seed = 7): World => createWorld(missionById(id), seed, expectedLoadout(id));
const run = (w: World, secs: number, input: Input = still): void => { for (let i = 0; i < secs / DT; i++) step(w, input); };

test('rng: same seed gives the same numbers, 0 <= x < 1', () => {
  const a = rngNew(42), b = rngNew(42);
  for (let i = 0; i < 1000; i++) { const x = rnd(a); assert.equal(x, rnd(b)); assert.ok(x >= 0 && x < 1); }
});
test('geom: angleDiff wraps, segDist measures to the segment', () => {
  assert.ok(Math.abs(angleDiff(3.1, -3.1) + 0.083) < 0.01);
  assert.equal(segDist({ x: 5, y: 3 }, { x: 0, y: 0 }, { x: 10, y: 0 }), 3);
  assert.equal(segDist({ x: -4, y: 3 }, { x: 0, y: 0 }, { x: 10, y: 0 }), 5);
});
test('data: 20 missions, ids 1..20, 10 per part', () => {
  assert.deepEqual(MISSIONS.map((m) => m.id), Array.from({ length: 20 }, (_, i) => i + 1));
  assert.equal(MISSIONS.filter((m) => m.part === 1).length, 10);
});
test('data: 7 weapons with 8 levels each, never weaker at a higher level', () => {
  assert.equal(WEAPON_IDS.length, 7);
  for (const id of WEAPON_IDS) {
    const ls = WEAPONS[id].levels;
    assert.equal(ls.length, MAX_WEAPON_LEVEL);
    for (let i = 1; i < ls.length; i++) {
      assert.ok(ls[i]!.damage >= ls[i - 1]!.damage, `${id} damage`);
      assert.ok(ls[i]!.cooldown <= ls[i - 1]!.cooldown, `${id} cooldown`);
      assert.ok(ls[i]!.count >= ls[i - 1]!.count, `${id} count`);
    }
  }
});
test('data: 8 enemy kinds, 4 saathi, josh curve rises', () => {
  assert.equal(ENEMY_KINDS.length, 8);
  assert.equal(SAATHI_ORDER.length, 4);
  for (let l = 1; l < 40; l++) assert.ok(joshNeed(l + 1) > joshNeed(l));
});
test('data: every obstacle and box lies inside its map, nothing sits on the start', () => {
  for (const m of MISSIONS) {
    for (const o of m.obstacles) {
      assert.ok(o.pos.x >= 0 && o.pos.x <= m.size.w && o.pos.y >= 0 && o.pos.y <= m.size.h, `m${m.id} obstacle`);
      if (o.kind !== 'ice' && o.kind !== 'wire') assert.ok(Math.hypot(o.pos.x - m.start.x, o.pos.y - m.start.y) > o.r + 20, `m${m.id} start blocked`);
    }
    for (const b of m.boxes) assert.ok(b.pos.x > 0 && b.pos.x < m.size.w && b.pos.y > 0 && b.pos.y < m.size.h);
  }
});
test('unlocks follow the owner\'s list: M1 LMG, M2 grenade, M3 mortar, M4 saathi, M5 sniper saathi, M6 bayonet, M7 Bofors, M8 jacket, M9 two saathi, M10 endless', () => {
  const r = (id: number) => missionById(id).reward;
  assert.deepEqual(r(1), { kind: 'weapon', id: 'lmg' });
  assert.deepEqual(r(2), { kind: 'weapon', id: 'grenade' });
  assert.deepEqual(r(3), { kind: 'weapon', id: 'mortar' });
  assert.deepEqual(r(4), { kind: 'saathi', kinds: ['rifle'] });
  assert.deepEqual(r(5), { kind: 'saathi', kinds: ['marksman'] });
  assert.deepEqual(r(6), { kind: 'weapon', id: 'bayonet' });
  assert.deepEqual(r(7), { kind: 'weapon', id: 'bofors' });
  assert.deepEqual(r(8), { kind: 'passive', id: 'jacket' });
  assert.deepEqual(r(9), { kind: 'saathi', kinds: ['gunner', 'medic'] });
  assert.deepEqual(r(10), { kind: 'mode', id: 'endless' });
});
test('loadout: first mission has INSAS only; after all of part 1 everything is open', () => {
  assert.deepEqual(loadoutFor([], 0), { weapons: ['insas'], passives: [], saathi: [] });
  const full = loadoutFor([1, 2, 3, 4, 5, 6, 7, 8, 9, 10], 20);
  assert.equal(full.weapons.length, 7);
  assert.equal(full.passives.length, 3);
  assert.equal(full.saathi.length, 4);
});
test('sim: standing still in mission 1 for 5 s, the soldier fires and the clock moves', () => {
  const w = fresh(1);
  run(w, 5);
  assert.equal(w.tick, 150);
  assert.equal(w.status, 'playing');
  assert.ok(w.enemies.length > 0);
});
test('sim: the soldier cannot leave the map or walk through a rock', () => {
  const w = fresh(1);
  run(w, 30, { mx: -1, my: 0, pick: -1 });
  assert.ok(w.p.pos.x >= 14);
  for (const o of w.m.obstacles) if (o.kind === 'rock') assert.ok(Math.hypot(w.p.pos.x - o.pos.x, w.p.pos.y - o.pos.y) >= o.r + 14 - 0.01);
});
test('level-up: three different cards, picking one applies it and resumes play', () => {
  const w = fresh(3);
  w.p.xp = joshNeed(1);
  step(w, still);
  assert.equal(w.status, 'choosing');
  assert.equal(w.choices.length, 3);
  assert.equal(new Set(w.choices.map((c) => JSON.stringify(c))).size, 3);
  const tick = w.tick;
  step(w, still);
  assert.equal(w.tick, tick, 'world must not move while choosing');
  step(w, { mx: 0, my: 0, pick: 0 });
  assert.equal(w.status, 'playing');
  assert.equal(w.p.level, 2);
});
test('level-up: never more than 4 weapons; when all is maxed the cards are heals', () => {
  const w = fresh(20);
  for (let i = 0; i < 200; i++) { const c = rollChoices(w)[0]!; applyChoice(w, c); }
  assert.ok(WEAPON_IDS.filter((id) => w.p.weapons[id] > 0).length <= 4);
  assert.deepEqual(rollChoices(w), [{ kind: 'heal' }, { kind: 'heal' }, { kind: 'heal' }]);
  assert.equal(w.saathi.length, 4);
});
test('passives: helmet adds 20 max HP, jacket cuts damage by 8% a level', () => {
  const w = fresh(20);
  applyChoice(w, { kind: 'passive', id: 'helmet', toLevel: 1 });
  assert.equal(w.p.maxHp, 120);
  assert.equal(PASSIVES.jacket.perLevel, 0.08);
});
test('bunker: armoured while the soldier is in its firing arc, soft from behind', () => {
  const w = fresh(3);
  const b = w.enemies.find((e) => e.kind === 'bunker')!;
  w.p.pos = { x: b.pos.x, y: b.pos.y + 200 }; // in front (bunkers face south)
  const hp = b.hp;
  hurtEnemy(w, b, 100);
  assert.equal(Math.round(hp - b.hp), 10);
  w.p.pos = { x: b.pos.x, y: b.pos.y - 200 }; // behind
  hurtEnemy(w, b, 100);
  assert.equal(Math.round(hp - b.hp), 110);
});
test('boss: cannot be hurt while a bunker stands', () => {
  const w = fresh(10);
  const boss = w.enemies.find((e) => e.kind === 'boss')!;
  const hp = boss.hp;
  hurtEnemy(w, boss, 500);
  assert.equal(boss.hp, hp);
  for (const e of w.enemies) if (e.kind === 'bunker') e.hp = 0;
  w.enemies = w.enemies.filter((e) => e.hp > 0);
  hurtEnemy(w, boss, 500);
  assert.equal(boss.hp, hp - 500);
});
test('growth: an enemy that arrives at minute 2 has more HP than one at the start', () => {
  const w = fresh(8);
  w.tick = 1; // tick 0 is reserved for things placed on the map, which use scale.hp instead
  const early = spawn(w, 'sipahi', { x: 10, y: 10 }, 0, false).maxHp;
  w.tick = 120 / DT;
  const late = spawn(w, 'sipahi', { x: 10, y: 10 }, 0, false).maxHp;
  assert.equal(early, ENEMIES.sipahi.hp);
  assert.ok(late > early);
});
test('hold mission: leaving the zone for longer than the grace time loses', () => {
  const w = fresh(6);
  run(w, 12, { mx: 0, my: 1, pick: -1 });
  assert.equal(w.status, 'lost');
});
test('survive mission: the clock alone wins it if the soldier lives', () => {
  const w = fresh(1);
  w.p.hp = w.p.maxHp = 1e9;
  for (let i = 0; i < 181 / DT && w.status !== 'won'; i++) step(w, w.status === 'choosing' ? { mx: 0, my: 0, pick: 0 } : still);
  assert.equal(w.status, 'won');
  assert.ok(stars(w) >= 1);
});
test('determinism: same mission + seed + pilot = identical fingerprint', () => {
  for (const id of [1, 6, 9]) assert.equal(fingerprint(runMission(id, 1999).world), fingerprint(runMission(id, 1999).world));
  assert.notEqual(fingerprint(runMission(1, 1999).world), fingerprint(runMission(1, 2000).world));
});
test('bot: wins mission 1 with three stars on seed 1999', () => {
  const r = runMission(1, 1999).result;
  assert.equal(r.won, true);
  assert.equal(r.stars, 3);
});

test('revive: a new world is not revived and has no safe time', () => {
  const w = fresh(1);
  assert.equal(w.revived, false);
  assert.equal(w.safe, 0);
});

function fallen(): World {
  const w = fresh(1);
  w.p.hp = 0;
  w.status = 'lost';
  return w;
}

test('revive: health returns at sixty percent', () => {
  const w = fallen();
  w.p.maxHp = 140;
  assert.equal(revive(w), true);
  assert.equal(w.p.hp, 84);
  assert.equal(w.status, 'playing');
  assert.equal(w.revived, true);
});

test('revive: a second revive is refused', () => {
  const w = fallen();
  assert.ok(revive(w));
  w.p.hp = 0;
  w.status = 'lost';
  spawn(w, 'sipahi', { x: w.p.pos.x + 20, y: w.p.pos.y }, 0, false);
  const before = structuredClone(w);
  assert.equal(revive(w), false);
  assert.equal(w.p.hp, 0);
  assert.equal(w.status, 'lost');
  assert.deepEqual(w.enemies, before.enemies);
  assert.deepEqual(w, before);
});

test('revive: refused unless health reached zero', () => {
  const leaks = fresh(6);
  assert.ok(leaks.m.objective.kind === 'hold');
  leaks.goal.leaks = leaks.m.objective.maxLeaks;
  step(leaks, still);
  assert.equal(leaks.status, 'lost');
  assert.ok(leaks.p.hp > 0);

  const other = (['playing', 'choosing', 'won'] as const).map(status => ({ ...fallen(), status }));
  for (const w of [fresh(1), leaks, ...other]) {
    const before = structuredClone(w);
    assert.equal(revive(w), false);
    assert.equal(w.revived, false);
    assert.deepEqual(w, before);
  }
  const w = fallen();
  w.p.hp = -1;
  assert.ok(revive(w));
});

test('revive: near walkers are pushed away', () => {
  const w = fallen();
  const { x, y } = w.p.pos;
  const overlap = spawn(w, 'sipahi', { x, y }, 0, false);
  const boundary = spawn(w, 'tez', { x: x - 200, y }, 0, false);
  w.tick = 1;
  const moving = spawn(w, 'sniper', { x: x + 60, y: y + 80 }, 0, false);
  moving.aimAt = { x, y };
  moving.aimT = 0.8;
  const drone = spawn(w, 'drone', { x, y: y + 20 }, 0, false);
  drone.aimT = 0.3;

  assert.ok(revive(w));
  assert.deepEqual(overlap.pos, { x, y: y - 150 });
  assert.deepEqual(boundary.pos, { x: x - 350, y });
  assert.deepEqual(moving.pos, { x: x + 150, y: y + 200 });
  assert.equal(moving.aimAt, null);
  assert.equal(moving.aimT, 0);
  assert.equal(drone.aimT, 0.3, 'the fuse of an existing blast keeps counting down');
});

test('revive: bunkers and far enemies do not move', () => {
  const w = fallen();
  const { x, y } = w.p.pos;
  const untouched = [
    spawn(w, 'bunker', { x: x + 100, y }, 0, true),
    spawn(w, 'top', { x, y: y + 100 }, 0, true),
    spawn(w, 'sniper', { x, y: y - 100 }, 0, false),
    spawn(w, 'sipahi', { x: x + 250, y }, 0, false),
  ];
  const before = structuredClone(untouched);
  assert.ok(revive(w));
  assert.deepEqual(untouched, before);

  const corner = fallen();
  const { w: width, h: height } = corner.m.size;
  corner.p.pos = { x: 50, y: height - 50 };
  const walker = spawn(corner, 'sipahi', { x: 40, y: height - 40 }, 0, false);
  assert.ok(revive(corner));
  assert.ok(walker.pos.x >= 0 && walker.pos.x <= width);
  assert.ok(walker.pos.y >= 0 && walker.pos.y <= height);
});

test('revive: no damage for three seconds', () => {
  const w = fallen();
  assert.ok(revive(w));
  assert.equal(w.safe, 3);
  const hp = w.p.hp, stats = structuredClone(w.stats);
  w.shots.push({
    side: 'them', pos: { ...w.p.pos }, vel: { x: 0, y: 0 },
    damage: 20, pierce: 0, life: 1, r: 4, hit: [],
  });
  addBlast(w, 'them', w.p.pos, 50, 40, DT, 'shell');
  updateShots(w);
  updateBlasts(w);
  assert.equal(w.shots.length, 0);
  assert.equal(w.blasts.length, 0);
  assert.deepEqual(w.events.map(e => e.type), ['boom']);
  assert.equal(w.p.hp, hp);
  assert.deepEqual(w.stats, stats);
});

test('revive: damage returns after three seconds', () => {
  const w = fallen();
  assert.ok(revive(w));
  w.status = 'choosing';
  w.choices = [{ kind: 'weapon', id: 'insas', toLevel: 2 }];
  step(w, still);
  step(w, { ...still, pick: 0 });
  assert.equal(w.safe, 3);
  assert.equal(w.tick, 0);

  const hp = w.p.hp;
  for (let tick = 1; tick <= 91; tick++) {
    addBlast(w, 'them', w.p.pos, 50, 1, DT, 'shell');
    step(w, still);
    if (tick <= 90) assert.equal(w.p.hp, hp, 'protected tick ' + tick);
    assert.equal(w.safe > 0, tick < 90);
  }
  assert.equal(w.safe, 0);
  assert.equal(w.tick, 91);
  assert.ok(w.stats.hurtBy.shell > 0);
  const before = w.p.hp;
  hurtPlayer(w, 1, 'bullet');
  assert.ok(w.p.hp < before);
  assert.ok(w.stats.hurtBy.bullet > 0);
});

test('revive: the bot run never revives', () => {
  for (const seed of [1, 7, 42]) {
    const { world } = runMission(7, seed);
    assert.equal(world.revived, false, `Mission 7 seed ${seed}`);
  }
  const loss = runMission(7, 7, 0, (w) => w.status === 'choosing' ? { ...still, pick: 0 } : still);
  assert.equal(loss.world.status, 'lost');
  assert.equal(loss.world.p.hp, 0);
  assert.equal(loss.world.revived, false);
  for (const file of ['run.ts', 'bot.ts']) {
    const source = readFileSync(new URL(`../src/core/${file}`, import.meta.url), 'utf8');
    assert.doesNotMatch(source, /\brevive\s*\(/, file);
  }
});

const moveEast: Input = { mx: 1, my: 0, pick: -1 };

function arena(kind: ObstacleKind, seed = 7) {
  const mission = missionById(1);
  const obstacle = { kind, pos: { x: mission.start.x + 100, y: mission.start.y }, r: 30 };
  const w = createWorld({ ...mission, obstacles: [obstacle], boxes: [], waves: [], placed: [] }, seed, expectedLoadout(1));
  return { w, obstacle };
}

function testSolidMove(prefix: string, kind: ObstacleKind): void {
  test(`${prefix}: blocks walking`, () => {
    const { w, obstacle } = arena(kind);
    const clearance = obstacle.r + 14;
    for (let tick = 0; tick < 60; tick++) {
      step(w, moveEast);
      assert.ok(dist(w.p.pos, obstacle.pos) >= clearance - 1e-8);
    }
    assert.equal(w.tick, 60);
    assert.equal(w.p.pos.x, obstacle.pos.x - clearance);
  });

  test(`${prefix}: speed beside it`, () => {
    const { w, obstacle } = arena(kind);
    w.p.pos = { x: obstacle.pos.x, y: obstacle.pos.y + obstacle.r + 24 };
    const start = { ...w.p.pos };
    step(w, moveEast);
    assert.equal(w.p.pos.x - start.x, 150 / 30);
    assert.equal(w.p.pos.y, start.y);
  });
}

testSolidMove('cover rock move', 'rock');

function crossesCover(w: World, obstacle: Obstacle, side: 'them' | 'rock'): boolean {
  const shot: Shot = {
    side, pos: { x: obstacle.pos.x + obstacle.r + 30, y: obstacle.pos.y },
    vel: { x: -300, y: 0 }, damage: 5, pierce: 0, life: 1, r: side === 'rock' ? 24 : 4, hit: [],
  };
  w.shots = [shot];
  const farSide = obstacle.pos.x - obstacle.r - 10;
  for (let tick = 0; tick < 15 && w.shots.length > 0 && shot.pos.x > farSide; tick++) updateShots(w);
  if (w.shots.length === 0) return false;
  assert.ok(shot.pos.x <= farSide);
  return true;
}

function assertCoverage(actual: number, expected: 0 | 0.5 | 1): void {
  if (expected === 0.5) assert.ok(actual >= 420 && actual <= 580, `got ${actual} of 1000`);
  else assert.equal(actual, expected);
}

function testCoverFire(prefix: string, kind: ObstacleKind, coverage: 0 | 0.5 | 1, blocksRock: boolean): void {
  const attempts = coverage === 0.5 ? 1000 : 1;

  test(`${prefix}: enemy bullets`, () => {
    const { w, obstacle } = arena(kind);
    let stopped = 0;
    for (let i = 0; i < attempts; i++) if (!crossesCover(w, obstacle, 'them')) stopped++;
    assertCoverage(stopped, coverage);
  });

  test(`${prefix}: sniper`, () => {
    const { w, obstacle } = arena(kind);
    const sniper = spawn(w, 'sniper', { x: obstacle.pos.x + 90, y: obstacle.pos.y }, 0, false);
    let hits = 0;
    for (let i = 0; i < attempts; i++) {
      w.events = [];
      w.p.hp = w.p.maxHp;
      sniper.aimAt = { ...w.p.pos };
      sniper.aimT = DT;
      updateEnemies(w);
      assert.ok(w.events.some(({ type }) => type === 'rail'));
      if (w.p.hp < w.p.maxHp) hits++;
    }
    assertCoverage(hits, coverage === 0.5 ? 0.5 : coverage === 1 ? 0 : 1);
  });

  test(`${prefix}: boulders`, () => {
    const { w, obstacle } = arena(kind);
    assert.equal(crossesCover(w, obstacle, 'rock'), !blocksRock);
  });

  test(`${prefix}: our fire`, () => {
    const { w, obstacle } = arena(kind);
    const enemy = spawn(w, 'sipahi', { x: obstacle.pos.x + 90, y: obstacle.pos.y }, 0, false);
    const hp = enemy.hp;
    fireWeapons(w);
    assert.equal(w.shots.length, 1);
    for (let tick = 0; tick < 30 && w.shots.length; tick++) updateShots(w);
    assert.ok(enemy.hp < hp);
  });
}

testCoverFire('cover rock fire', 'rock', 1, true);
testSolidMove('cover sandbag move', 'sandbag');
testCoverFire('cover sandbag fire', 'sandbag', 0.5, false);
testSolidMove('cover post move', 'post');
testCoverFire('cover post fire', 'post', 1, true);
testSolidMove('cover truck move', 'truck');
testCoverFire('cover truck fire', 'truck', 1, true);

function testSurfaceMove(prefix: string, kind: ObstacleKind, factor: number): void {
  test(`${prefix}: allows walking across`, () => {
    const { w, obstacle } = arena(kind);
    run(w, 2, moveEast);
    assert.equal(w.tick, 60);
    assert.ok(w.p.pos.x > obstacle.pos.x + obstacle.r + 14);
  });

  test(`${prefix}: speed inside`, () => {
    const { w, obstacle } = arena(kind);
    w.p.pos = { ...obstacle.pos };
    step(w, moveEast);
    assert.equal(w.p.pos.x - obstacle.pos.x, 150 * factor / 30);
    assert.equal(w.p.pos.y, obstacle.pos.y);
  });
}

testSurfaceMove('cover wire move', 'wire', 0.5);
testCoverFire('cover wire fire', 'wire', 0, false);
testSurfaceMove('cover ice move', 'ice', 1.35);
testCoverFire('cover ice fire', 'ice', 0, false);

test('sandbag uses the seeded rng', () => {
  const trial = (seed: number) => {
    const { w, obstacle } = arena('sandbag', seed);
    const start = w.rng.s;
    const expected = rngNew(start);
    const stopped = Array.from({ length: 200 }, () => {
      rnd(expected);
      return !crossesCover(w, obstacle, 'them');
    });
    assert.notEqual(w.rng.s, start);
    assert.equal(w.rng.s, expected.s, 'one random draw per bullet crossing the sandbag');
    return stopped;
  };

  const stopped = trial(7);
  assert.deepEqual(trial(7), stopped);
  assert.notDeepEqual(trial(8), stopped);
});

test('core has no unseeded luck', () => {
  const root = new URL('../', import.meta.url);
  const files = globSync('src/core/**/*.ts', { cwd: root });
  assert.ok(files.includes('src/core/rng.ts'));
  for (const file of files) {
    const issues = checkSource(file, readFileSync(new URL(file, root), 'utf8'))
      .filter(({ rule }) => rule === 'Math.random' || rule === 'Date');
    assert.deepEqual(issues, [], file);
  }
});

function sipahiTravelOnSurface(w: World, obstacle: Obstacle): { on: number; off: number } {
  const inside = { ...obstacle.pos };
  const outside = { x: inside.x + obstacle.r + 30, y: inside.y };
  const on = spawn(w, 'sipahi', inside, 0, false);
  const off = spawn(w, 'sipahi', outside, 0, false);
  updateEnemies(w);
  assert.equal(on.pos.y, inside.y);
  assert.equal(off.pos.y, outside.y);
  return { on: inside.x - on.pos.x, off: outside.x - off.pos.x };
}

test('wire slows enemies', () => {
  for (const overlapping of [false, true]) {
    const { w, obstacle } = arena('wire');
    if (overlapping) {
      const extra = { ...obstacle, pos: { x: obstacle.pos.x + 5, y: obstacle.pos.y } };
      w.m = { ...w.m, obstacles: [obstacle, extra] };
    }

    const { on, off } = sipahiTravelOnSurface(w, obstacle);
    assert.ok(Math.abs(off - ENEMIES.sipahi.speed * DT) < 1e-8);
    assert.ok(Math.abs(on - off / 2) < 1e-8, `overlapping wires: ${overlapping}`);
  }
});

test('ice is for the soldier only', () => {
  const { w, obstacle } = arena('ice');
  const { on, off } = sipahiTravelOnSurface(w, obstacle);
  assert.ok(Math.abs(off - ENEMIES.sipahi.speed * DT) < 1e-8);
  assert.ok(Math.abs(on - off) < 1e-8);

  w.enemies = [];
  const outsideX = w.p.pos.x;
  step(w, moveEast);
  const outsideTravel = w.p.pos.x - outsideX;
  w.p.pos = { ...obstacle.pos };
  step(w, moveEast);
  const iceTravel = w.p.pos.x - obstacle.pos.x;
  assert.equal(outsideTravel, 150 / 30);
  assert.equal(iceTravel, outsideTravel * 1.35);
});

test('layout: keep-out 150', () => {
  for (const mission of MISSIONS) {
    const points = [
      { pos: mission.start, name: 'start' },
      ...mission.placed.map(({ pos, kind }) => ({ pos, name: kind })),
      ...mission.boxes.map(({ pos, kind }) => ({ pos, name: kind })),
    ];
    const objective = mission.objective;
    switch (objective.kind) {
      case 'deliver':
        points.push(...objective.stops.map((pos, i) => ({ pos, name: `delivery stop ${i + 1}` })));
        break;
      case 'rescue':
        points.push({ pos: objective.base, name: 'rescue base' });
        points.push(...objective.casualties.map((pos, i) => ({ pos, name: `casualty ${i + 1}` })));
        break;
    }

    for (const obstacle of mission.obstacles) {
      for (const point of points) {
        const distance = dist(obstacle.pos, point.pos);
        assert.ok(distance >= 150, `mission ${mission.id}: ${obstacle.kind} is ${distance}px from ${point.name}`);
      }
    }
  }
});

test('layout: gap 70', () => {
  let visited = 0;
  for (const mission of MISSIONS) {
    visited++;
    for (const [i, a] of mission.obstacles.entries()) {
      for (const b of mission.obstacles.slice(i + 1)) {
        const gap = dist(a.pos, b.pos) - a.r - b.r;
        assert.ok(gap >= 70,
          `mission ${mission.id}: ${a.kind} at (${a.pos.x}, ${a.pos.y}) and ${b.kind} at (${b.pos.x}, ${b.pos.y}) leave ${gap}px`);
      }
    }
  }
  assert.equal(visited, 20);
});

test('endless: commander arrives on a full field', () => {
  const w = fresh(21);
  const cap = w.m.maxAlive;
  // Stationary units at the far end make the cap, not crowd travel, the variable.
  let arrival = 0;
  const through = Math.floor(320 / DT) + 1;
  while (w.tick < through && (w.status === 'playing' || w.status === 'choosing')) {
    w.p.hp = w.p.maxHp;
    while (w.enemies.length < cap) {
      const i = w.enemies.length;
      spawn(w, 'bunker', { x: 60 + 65 * (i % 22), y: 30 + 46 * Math.floor(i / 22) }, -Math.PI / 2, false);
    }
    if (!arrival) assert.equal(w.enemies.length, cap);
    step(w, w.status === 'choosing' ? { ...still, pick: 0 } : still);
    if (!arrival && w.enemies.some(e => e.kind === 'boss')) {
      arrival = w.tick;
      assert.equal(w.enemies.length, cap + 1);
    }
  }
  assert.equal(w.tick, through);
  assert.ok(arrival * DT >= 300 && arrival * DT <= 320);
  assert.equal(w.enemies.filter(e => e.kind === 'boss' && e.hp > 0).length, 1);
});

test('bot taste: weapons first picks a new weapon over a saathi', () => {
  const w = fresh(1);
  w.status = 'choosing';
  const weapons = botWith('weapons');
  const recruit = botWith('saathi');
  for (const id of WEAPON_IDS) {
    w.choices = [{ kind: 'saathi', add: 'rifle', toLevel: 1 }, { kind: 'weapon', id, toLevel: 1 }];
    assert.equal(botPick(w), 0);
    assert.equal(weapons(w).pick, 1);
    assert.deepEqual(recruit(w), botInput(w));
  }
  const golden = JSON.parse(readFileSync(new URL('./golden.json', import.meta.url), 'utf8'));
  assert.equal(fingerprint(runMission(1, 1999).world), golden['1']);
});
