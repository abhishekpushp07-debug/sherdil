import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import { NEUTRAL } from '../../src/core2/bot2.ts';
import { makeCover } from '../../src/core2/cover.ts';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import { step2 } from '../../src/core2/step.ts';
import type { Cover, Event2, Stance, Zone } from '../../src/core2/types.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('move: stances differ in four ways', async () => {
  const { STANCE2, NOISE2, SURFACE_NOISE } = await import('../../src/core2/data/index.ts');
  assert.deepEqual(STANCE2, {
    stand: { speed: 4.2, noise: 14, sight: 1, accuracy: 1, noticeTime: 1 },
    crouch: { speed: 1.3, noise: 2.5, sight: 0.75, accuracy: 1.15, noticeTime: 2 },
    prone: { speed: 0.6, noise: 1, sight: 0.5, accuracy: 1.3, noticeTime: 4 },
  });
  assert.deepEqual(NOISE2, { walk: 6, run: 14, sprint: 20, crouch: 2.5, prone: 1 });
  assert.deepEqual(SURFACE_NOISE, { ground: 1, snow: 1.2, wood: 1.5, grass: 0.8 });

  const file = (path: string) => readFileSync(new URL(`../../${path}`, import.meta.url), 'utf8');
  const player: { run: number; crouch: number; prone: number } = JSON.parse(file('design2/player.json'));
  const senses: { stance: string; noise: string } = JSON.parse(file('design2/senses.json'));
  const { stand, crouch, prone } = STANCE2;
  assert.deepEqual([stand.speed, crouch.speed, prone.speed], [player.run, player.crouch, player.prone]);
  assert.ok(senses.stance.includes(
    `crouched x${crouch.noticeTime} time and range x${crouch.sight}; prone x${prone.noticeTime} time and range x${prone.sight}`,
  ));
  assert.ok(senses.noise.includes(
    `crouch-walk ${NOISE2.crouch} m, walk ${NOISE2.walk}, run ${NOISE2.run}, sprint ${NOISE2.sprint}, prone ${NOISE2.prone}`,
  ));
  assert.ok(senses.noise.includes(
    `snow x${SURFACE_NOISE.snow}, wood floor x${SURFACE_NOISE.wood}, grass x${SURFACE_NOISE.grass}`,
  ));
  assert.ok(file('docs/v2/ACCURACY.md').includes(
    `stance = ${stand.accuracy.toFixed(2)} standing, ${crouch.accuracy.toFixed(2)} crouched, ${prone.accuracy.toFixed(2)} prone.`,
  ));
});

test('move: crouch and prone speeds', () => {
  const pushes = [
    { mx: 0.16, my: 0, dx: 1, dy: 0, facing: 0 },
    { mx: 1, my: 1, dx: Math.SQRT1_2, dy: Math.SQRT1_2, facing: Math.PI / 4 },
  ];
  for (const [stance, speed] of [['crouch', 1.3], ['prone', 0.6]] as const) {
    for (const { mx, my, dx, dy, facing } of pushes) {
      const world = createWorld2(SCENARIOS.range(), 7);
      world.soldier.stance = stance;
      world.soldier.facing = Math.PI;
      const start = { ...world.soldier.pos };
      const input = { ...NEUTRAL, mx, my, sprint: true };
      for (let tick = 0; tick < 30; tick++) {
        step2(world, input);
        assert.equal(world.soldier.gait, 'walk');
      }
      assert.equal(world.tick, 30);
      assert.equal(world.soldier.stance, stance);
      assert.equal(world.soldier.facing, facing);
      assert.ok(Math.abs(world.soldier.pos.x - start.x - dx * speed) < 0.001);
      assert.ok(Math.abs(world.soldier.pos.y - start.y - dy * speed) < 0.001);

      const stopped = { ...world.soldier.pos };
      for (const idleY of [0, -0.02, -0.14]) {
        step2(world, { ...NEUTRAL, my: idleY });
        assert.equal(world.soldier.gait, 'still');
        assert.deepEqual(world.soldier.pos, stopped);
        assert.equal(world.soldier.facing, facing);
      }
    }
  }
});

test('move: hands are busy changing stance or sprinting', async () => {
  const { handsBusy } = await import('../../src/core2/move.ts');
  const world = createWorld2(SCENARIOS.range(), 7);
  const { soldier } = world;
  assert.equal(handsBusy(soldier), false);
  step2(world, NEUTRAL);
  assert.equal(soldier.gait, 'still');
  assert.equal(handsBusy(soldier), false);

  step2(world, { ...NEUTRAL, mx: 0.4 });
  assert.equal(soldier.gait, 'walk');
  assert.equal(handsBusy(soldier), false);
  step2(world, { ...NEUTRAL, mx: 0.7 });
  assert.equal(soldier.gait, 'run');
  assert.equal(handsBusy(soldier), false);
  step2(world, { ...NEUTRAL, mx: 1, sprint: true });
  assert.equal(soldier.gait, 'sprint');
  assert.equal(handsBusy(soldier), true);
  step2(world, NEUTRAL);
  assert.equal(handsBusy(soldier), false);

  step2(world, { ...NEUTRAL, stance: 'crouch' });
  assert.equal(soldier.gait, 'still');
  assert.equal(handsBusy(soldier), true);
  step2(world, { ...NEUTRAL, mx: 0.4 });
  assert.equal(soldier.gait, 'walk');
  assert.equal(handsBusy(soldier), true);
  for (let tick = 0; tick < 6; tick++) step2(world, NEUTRAL);
  assert.equal(soldier.stance, 'crouch');
  assert.equal(handsBusy(soldier), false);

  step2(world, { ...NEUTRAL, stance: 'prone' });
  assert.equal(handsBusy(soldier), true);
  step2(world, { ...NEUTRAL, stance: 'crouch' });
  assert.equal(handsBusy(soldier), false);
});

test('move: sprint needs standing and a strong push', () => {
  const cases = [
    { stance: 'stand', mx: 1, sprint: true, gait: 'sprint', distance: 6 },
    { stance: 'stand', mx: 0.65, sprint: true, gait: 'sprint', distance: 6 },
    { stance: 'stand', mx: 0.4, sprint: true, gait: 'walk', distance: 2.2 },
    { stance: 'stand', mx: 0.4, sprint: false, gait: 'walk', distance: 2.2 },
    { stance: 'stand', mx: 1, sprint: false, gait: 'run', distance: 4.2 },
    { stance: 'crouch', mx: 1, sprint: true, gait: 'walk', distance: 1.3 },
    { stance: 'prone', mx: 1, sprint: true, gait: 'walk', distance: 0.6 },
  ] as const;
  for (const { stance, mx, sprint, gait, distance } of cases) {
    const world = createWorld2(SCENARIOS.range(), 7);
    world.soldier.stance = stance;
    const start = { ...world.soldier.pos };
    const input = { ...NEUTRAL, mx, sprint };
    for (let tick = 0; tick < 30; tick++) {
      step2(world, input);
      assert.equal(world.soldier.gait, gait);
    }
    assert.equal(world.tick, 30);
    assert.ok(Math.abs(world.soldier.pos.x - start.x - distance) < 0.001);
    assert.equal(world.soldier.pos.y, start.y);
  }

  const world = createWorld2(SCENARIOS.range(), 7);
  const sprint = { ...NEUTRAL, mx: 1, sprint: true };
  step2(world, { ...sprint, stance: 'stand' });
  assert.equal(world.soldier.gait, 'sprint');
  step2(world, sprint);
  assert.equal(world.soldier.gait, 'sprint');
  step2(world, { ...sprint, stance: 'crouch' });
  assert.ok(['run', 'walk'].includes(world.soldier.gait));
});

test('move: crouch takes 0.25 s', () => {
  const world = createWorld2(SCENARIOS.range(), 7);
  const sprint = { ...NEUTRAL, mx: 1, sprint: true };
  step2(world, { ...sprint, stance: 'stand' });
  assert.equal(world.soldier.gait, 'sprint');
  assert.equal(world.soldier.change ?? null, null);

  for (let tick = 1; tick <= 8; tick++) {
    step2(world, tick === 1 ? { ...sprint, stance: 'crouch' } : sprint);
    assert.equal(world.soldier.stance, tick < 8 ? 'stand' : 'crouch');
    assert.deepEqual(world.soldier.change, tick < 8 ? { to: 'crouch', ticksLeft: 8 - tick } : null);
    assert.equal(world.soldier.gait, 'walk');
  }
  for (let tick = 1; tick <= 8; tick++) {
    step2(world, { ...sprint, stance: 'stand' });
    assert.equal(world.soldier.stance, tick < 8 ? 'crouch' : 'stand');
    assert.deepEqual(world.soldier.change, tick < 8 ? { to: 'stand', ticksLeft: 8 - tick } : null);
    if (tick < 8) assert.equal(world.soldier.gait, 'walk');
  }
  assert.equal(world.tick, 17);
  step2(world, { ...NEUTRAL, stance: 'prone' });
  assert.equal(world.soldier.stance, 'stand');

  const gesture = createWorld2(SCENARIOS.range(), 7);
  const push = { ...NEUTRAL, mx: 1 };
  step2(gesture, push);
  step2(gesture, NEUTRAL);
  assert.equal(gesture.soldier.tapArmed, true);
  step2(gesture, { ...push, stance: 'crouch' });
  assert.equal(gesture.soldier.gait, 'walk');
  step2(gesture, NEUTRAL);
  step2(gesture, push);
  assert.equal(gesture.soldier.gait, 'walk');
  assert.equal(gesture.soldier.stance, 'stand');
});

test('move: prone takes 0.6 s and can be reversed', () => {
  const push = { ...NEUTRAL, mx: 1 };
  const sprint = { ...push, sprint: true };
  for (const upright of ['stand', 'crouch'] as const) {
    const world = createWorld2(SCENARIOS.range(), 7);
    world.soldier.stance = upright;
    for (const target of ['prone', upright] as const) {
      const source = target === 'prone' ? upright : 'prone';
      const startX = world.soldier.pos.x;
      for (let tick = 1; tick <= 18; tick++) {
        step2(world, target === 'prone' && tick > 1 ? sprint : { ...sprint, stance: target });
        assert.equal(world.soldier.stance, tick < 18 ? source : target);
        assert.deepEqual(world.soldier.change, tick < 18 ? { to: target, ticksLeft: 18 - tick } : null);
        if (tick < 18) {
          assert.equal(world.soldier.gait, 'walk');
          assert.ok(Math.abs(world.soldier.pos.x - startX - tick * 0.6 / 30) < 0.001);
        }
      }
    }
    assert.equal(world.tick, 36);
  }

  const reversing = createWorld2(SCENARIOS.range(), 7);
  step2(reversing, push);
  step2(reversing, NEUTRAL);
  assert.equal(reversing.soldier.tapArmed, true);
  for (let tick = 0; tick < 9; tick++) {
    step2(reversing, tick === 4 ? NEUTRAL : { ...push, stance: 'prone' });
    assert.equal(reversing.soldier.gait, tick === 4 ? 'still' : 'walk');
  }
  assert.deepEqual(reversing.soldier.change, { to: 'prone', ticksLeft: 9 });
  step2(reversing, { ...sprint, stance: 'stand' });
  assert.equal(reversing.soldier.change, null);
  assert.equal(reversing.soldier.gait, 'sprint');
  for (let tick = 0; tick < 18; tick++) step2(reversing, NEUTRAL);
  assert.equal(reversing.soldier.stance, 'stand');
  assert.equal(reversing.soldier.change, null);

  const redirecting = createWorld2(SCENARIOS.range(), 7);
  step2(redirecting, { ...NEUTRAL, stance: 'prone' });
  for (let tick = 1; tick < 9; tick++) step2(redirecting, NEUTRAL);
  const startX = redirecting.soldier.pos.x;
  for (let tick = 1; tick <= 8; tick++) {
    step2(redirecting, { ...sprint, stance: 'crouch' });
    assert.equal(redirecting.soldier.stance, tick < 8 ? 'stand' : 'crouch');
    assert.deepEqual(redirecting.soldier.change, tick < 8 ? { to: 'crouch', ticksLeft: 8 - tick } : null);
    assert.equal(redirecting.soldier.gait, 'walk');
    assert.ok(Math.abs(redirecting.soldier.pos.x - startX - tick * 1.3 / 30) < 0.001);
  }
});

test('move: double full push sprints', () => {
  function controls() {
    const world = createWorld2(SCENARIOS.range(), 7);
    function push(mx: number, ticks = 1, sprint = false) {
      for (let i = 0; i < ticks; i++) step2(world, { ...NEUTRAL, mx, sprint });
      return world.soldier.gait;
    }
    return { push, soldier: world.soldier };
  }

  const { push, soldier } = controls();
  assert.equal(push(1, 6), 'run');
  assert.equal(push(0, 6), 'still');
  const start = soldier.pos.x;
  assert.equal(push(1), 'sprint');
  assert.equal(controls().push(1), 'run');
  assert.equal(push(1, 29), 'sprint');
  assert.ok(Math.abs(soldier.pos.x - start - 6) < 0.001);
  assert.equal(push(0.8), 'run');
  assert.equal(push(1), 'run');

  for (const gap of [9, 10, 15]) {
    const { push } = controls();
    assert.equal(push(0.95, 30), 'run');
    assert.equal(push(0.149, gap), 'still');
    const gait = gap <= 9 ? 'sprint' : 'run';
    assert.equal(push(0.95), gait);
    assert.equal(push(1, 12), gait);
  }

  for (const partial of [0.15, 0.8, 0.949]) {
    const { push } = controls();
    assert.equal(push(1), 'run');
    push(partial);
    assert.equal(push(1), 'run');
  }

  const button = controls();
  button.push(1);
  button.push(0);
  assert.equal(button.push(1), 'sprint');
  assert.equal(button.push(0.8, 1, true), 'sprint');
  assert.equal(button.push(1), 'run');
  assert.equal(button.push(1, 1, true), 'sprint');
  assert.equal(button.push(1), 'run');

  for (const stance of ['crouch', 'prone'] as const) {
    const { push, soldier } = controls();
    push(1);
    push(0);
    soldier.stance = stance;
    assert.equal(push(1), 'walk');
    soldier.stance = 'stand';
    assert.equal(push(1), 'run');
  }
});

test('move: circles stop and slide', () => {
  for (const offset of [0, 0.05, -0.05]) {
    const world = createWorld2(SCENARIOS.range(), 7);
    const { pos } = world.soldier;
    const x = pos.x + 3;
    const y = pos.y + offset;
    world.cover = [{
      id: 1, kind: 'boulder', height: 'high', material: 'stone', hp: 0,
      shape: { kind: 'circle', x, y, r: 1 },
    }];
    const run = { ...NEUTRAL, mx: 1 };
    for (let tick = 0; tick < 120; tick++) {
      const before = { ...pos };
      step2(world, run);
      const distance2 = (pos.x - x) ** 2 + (pos.y - y) ** 2;
      assert.ok(distance2 >= 1.35 ** 2 - 1e-10, `inside cover at tick ${tick}`);
      const stepSquared = (pos.x - before.x) ** 2 + (pos.y - before.y) ** 2;
      assert.ok(stepSquared <= (4.2 / 30) ** 2 + 1e-10, `too far at tick ${tick}`);
      assert.ok(pos.x >= before.x - 1e-10);
    }
    if (offset === 0) {
      assert.ok(Math.abs(pos.x - (x - 1.35)) < 1e-10);
      assert.equal(pos.y, y);
    } else {
      assert.ok(pos.x > x + 1.35);
      assert.ok((pos.y - y) * Math.sign(offset) < -1.34);
    }
    const stopped = { ...pos };
    step2(world, NEUTRAL);
    assert.deepEqual(pos, stopped);
  }
});

test('move: boxes stop and slide', () => {
  function atWall(x: number, y: number) {
    const world = createWorld2(SCENARIOS.range(), 7);
    world.soldier.pos = { x, y };
    world.cover = [{
      id: 1, kind: 'brick_wall', height: 'wall', material: 'stone', hp: 0,
      shape: { kind: 'box', x: 20, y: 60, w: 20, h: 4 },
    }];
    return world;
  }

  for (const mx of [-1, 0, 1]) {
    const world = atWall(30, 58);
    const step = 4.2 / (30 * Math.sqrt(1 + mx * mx));
    for (let tick = 1; tick <= 60; tick++) {
      step2(world, { ...NEUTRAL, mx, my: 1 });
      const { x, y } = world.soldier.pos;
      assert.ok(Math.abs(x - (30 + tick * mx * step)) < 1e-10);
      assert.ok(Math.abs(y - Math.min(58 + tick * step, 59.65)) < 1e-10);
    }
    step2(world, { ...NEUTRAL, my: -1 });
    assert.ok(Math.abs(world.soldier.pos.y - (59.65 - 4.2 / 30)) < 1e-10);
  }

  const corner = atWall(19.7, 59.7);
  step2(corner, NEUTRAL);
  assert.deepEqual(corner.soldier.pos, { x: 19.7, y: 59.7 });
  step2(corner, { ...NEUTRAL, mx: 1, my: 1 });
  const offset = 0.35 / Math.SQRT2;
  assert.ok(Math.abs(corner.soldier.pos.x - (20 - offset)) < 1e-10);
  assert.ok(Math.abs(corner.soldier.pos.y - (60 - offset)) < 1e-10);

  for (const [x, y, exitX, exitY] of [
    [20.1, 62, 19.65, 62], [39.9, 62, 40.35, 62],
    [30, 60, 30, 59.65], [30, 63.8, 30, 64.35],
  ] as const) {
    const world = atWall(x, y);
    step2(world, NEUTRAL);
    assert.deepEqual(world.soldier.pos, { x: exitX, y: exitY });
  }
});

test('move: sprint never passes a thin wall', () => {
  const start = { x: 30, y: 70 };
  const left = 25;
  const top = 65;
  const right = 35;
  const bottom = 75;
  const thin = 0.1;
  const tolerance = 1e-10;
  const walls = [
    { x: left - thin, y: top - thin, w: thin, h: bottom - top + 2 * thin },
    { x: right, y: top - thin, w: thin, h: bottom - top + 2 * thin },
    { x: left, y: top - thin, w: right - left, h: thin },
    { x: left, y: bottom, w: right - left, h: thin },
  ].map((shape, index): Cover => ({
    id: index + 1, kind: 'hut_wall', height: 'wall', material: 'thinwall', hp: 250,
    shape: { ...shape, kind: 'box' },
  }));
  const arena = { ...SCENARIOS.range(), soldier: start, cover: walls, items: [], foes: [] };

  const free = createWorld2(arena, 7);
  free.cover.push({
    id: 5, kind: 'rock', height: 'high', material: 'stone', hp: 100,
    shape: { kind: 'circle', x: 20, y: 60, r: 1 },
  });
  const visits = free.cover.map((piece) => {
    const { shape } = piece;
    const record = { count: 0 };
    Object.defineProperty(piece, 'shape', { get: () => { record.count++; return shape; } });
    return record;
  });
  const pos = free.soldier.pos;
  let x = pos.x;
  const distances: number[] = [];
  Object.defineProperty(pos, 'x', {
    get: () => x,
    set: (next: number) => { distances.push(next - x); x = next; },
  });
  step2(free, { ...NEUTRAL, mx: 1, sprint: true });
  assert.ok(distances.length >= 2);
  assert.ok(distances.every((distance) => distance > 0 && distance <= thin + tolerance));
  assert.ok(visits.every(({ count }) => count === 2 * distances.length));
  assert.ok(Math.abs(x - start.x - 0.2) < tolerance);
  assert.equal(pos.y, start.y);
  assert.equal(free.soldier.facing, 0);

  for (let heading = 0; heading < 72; heading++) {
    const world = createWorld2(arena, 7);
    const theta = heading * 2 * Math.PI / 72;
    const input = { ...NEUTRAL, mx: Math.cos(theta), my: Math.sin(theta), sprint: true };
    for (let tick = 1; tick <= 60; tick++) {
      const { x: previousX, y: previousY } = world.soldier.pos;
      step2(world, input);
      const { x, y } = world.soldier.pos;
      const movedSquared = (x - previousX) ** 2 + (y - previousY) ** 2;
      assert.equal(world.soldier.gait, movedSquared < 0.001 ** 2 ? 'still' : 'sprint');
      assert.ok(x >= left + 0.35 - tolerance && x <= right - 0.35 + tolerance
        && y >= top + 0.35 - tolerance && y <= bottom - 0.35 + tolerance, `Heading ${heading}, tick ${tick}`);
      if (tick === 1) {
        assert.ok(Math.abs(x - start.x - input.mx * 0.2) < tolerance);
        assert.ok(Math.abs(y - start.y - input.my * 0.2) < tolerance);
      }
    }
    const { x, y } = world.soldier.pos;
    const horizontal = Math.min(x - left, right - x);
    const vertical = Math.min(y - top, bottom - y);
    assert.ok(Math.abs(Math.min(horizontal, vertical) - 0.35) < tolerance, `No wall contact at heading ${heading}`);
    if (heading % 18 === 9) assert.ok(Math.abs(Math.max(horizontal, vertical) - 0.35) < tolerance);
    assert.equal(world.tick, 60);
  }

  const overlap = createWorld2(arena, 7);
  overlap.soldier.pos.x = left + 0.1;
  step2(overlap, NEUTRAL);
  assert.ok(Math.abs(overlap.soldier.pos.x - left - 0.35) < tolerance);
  assert.equal(overlap.soldier.pos.y, start.y);
});

test('move: a corner holds without jitter', () => {
  const wall = (id: number, x: number, y: number, w: number, h: number): Cover => ({
    id, kind: 'hut_wall', height: 'wall', material: 'thinwall', hp: 250,
    shape: { kind: 'box', x, y, w, h },
  });
  const empty = { ...SCENARIOS.range(), cover: [], items: [], foes: [] };
  const corner = createWorld2({
    ...empty,
    soldier: { x: 28, y: 67 },
    cover: [wall(1, 30, 60, 2, 10), wall(2, 20, 70, 12, 2)],
  }, 7);
  const firstWall = corner.cover[0];
  assert.ok(firstWall);
  const { shape } = firstWall;
  let separationPasses = 0;
  Object.defineProperty(firstWall, 'shape', { get: () => { separationPasses++; return shape; } });

  const input = { ...NEUTRAL, mx: 1, my: 1, sprint: true };
  const tolerance = 1e-10;
  let drift = 0;
  for (let tick = 1; tick <= 90; tick++) {
    const { x: beforeX, y: beforeY } = corner.soldier.pos;
    step2(corner, input);
    const { x, y } = corner.soldier.pos;
    assert.ok(x <= 29.65 + tolerance && y <= 69.65 + tolerance, `Overlapped cover at tick ${tick}`);
    if (tick === 1) {
      assert.equal(separationPasses, 4);
      assert.equal(corner.soldier.gait, 'sprint');
      assert.ok(x > beforeX && y > beforeY);
    }
    if (tick > 60) {
      drift += Math.sqrt((x - beforeX) ** 2 + (y - beforeY) ** 2);
      assert.equal(corner.soldier.gait, 'still');
    }
  }
  assert.equal(corner.tick, 90);
  assert.ok(Math.abs(corner.soldier.pos.x - 29.65) < tolerance);
  assert.ok(Math.abs(corner.soldier.pos.y - 69.65) < tolerance);
  assert.ok(drift < 0.01);

  const rollback = createWorld2({
    ...empty, soldier: { x: 0.35, y: 59.65 }, cover: [wall(1, 0.5, 60, 2, 4)],
  }, 7);
  step2(rollback, { ...NEUTRAL, my: 1, sprint: true });
  assert.deepEqual(rollback.soldier.pos, { x: 0.35, y: 59.65 });
  assert.equal(rollback.soldier.gait, 'still');
  assert.equal(rollback.soldier.stamina, 100);

  const nearEdge = createWorld2({ ...empty, soldier: { x: 59.6495, y: 70 } }, 7);
  step2(nearEdge, { ...NEUTRAL, mx: 1, sprint: true });
  assert.deepEqual(nearEdge.soldier.pos, { x: 59.65, y: 70 });
  assert.equal(nearEdge.soldier.gait, 'still');
});

test('move: steps carry surface and loudness', () => {
  const start = { x: 30, y: 110 };
  const empty = { ...SCENARIOS.range(), soldier: start, cover: [], items: [], foes: [] };
  const ground = 0;
  const cases: {
    stance: Stance; mx: number; sprint: boolean; zone?: Zone; surface: Zone['surface']; stride: number; radius: number;
  }[] = [
    {
      stance: 'stand', mx: 0.4, sprint: false, stride: 0.75, surface: 'snow', radius: 7.2,
      zone: { shape: { kind: 'circle', x: 31, y: 110, r: 4 }, surface: 'snow', ground },
    },
    {
      stance: 'stand', mx: 1, sprint: false, stride: 1.2, surface: 'wood', radius: 21,
      zone: { shape: { kind: 'box', x: 30, y: 109, w: 6, h: 1.5 }, surface: 'wood', ground },
    },
    { stance: 'stand', mx: 1, sprint: true, stride: 1.6, surface: 'ground', radius: 20 },
    {
      stance: 'crouch', mx: 1, sprint: false, stride: 0.6, surface: 'grass', radius: 2,
      zone: { shape: { kind: 'box', x: 29, y: 109, w: 4, h: 3 }, surface: 'grass', ground },
    },
    {
      stance: 'prone', mx: 1, sprint: false, stride: 0.4, surface: 'ground', radius: 1,
      zone: { shape: { kind: 'circle', x: 28, y: 108, r: 2.5 }, surface: 'snow', ground },
    },
  ];
  for (const { stance, mx, sprint, zone, surface, stride, radius } of cases) {
    const world = createWorld2(empty, 7);
    world.soldier.stance = stance;
    if (zone) world.zones.push(zone);
    const steps: { event: Extract<Event2, { type: 'step' }>; x: number }[] = [];
    const input = { ...NEUTRAL, mx, sprint };
    for (let tick = 0; tick < 30; tick++) {
      step2(world, input);
      const { pos } = world.soldier;
      for (const event of world.events) {
        if (event.type !== 'step') continue;
        assert.equal(event.surface, surface);
        assert.ok(Math.abs(event.radius - radius) < 1e-10);
        assert.deepEqual(event.pos, pos);
        assert.notEqual(event.pos, pos);
        steps.push({ event, x: pos.x });
      }
      assert.equal(steps.length, Math.floor((pos.x - start.x) / stride), `${stance} on ${surface} at tick ${tick + 1}`);
    }
    assert.ok(steps.length > 0);
    step2(world, NEUTRAL);
    assert.deepEqual(world.events, []);
    for (const { event, x } of steps) assert.deepEqual(event.pos, { x, y: start.y });
  }

  const blocked = createWorld2({
    ...empty,
    cover: [makeCover('hut_wall', { kind: 'box', x: 31, y: 109, w: 0.1, h: 2 }, 1)],
  }, 7);
  for (let tick = 0; tick < 60; tick++) {
    step2(blocked, { ...NEUTRAL, mx: 1, sprint: true });
    assert.deepEqual(blocked.events, []);
  }
  assert.ok(Math.abs(blocked.soldier.pos.x - 30.65) < 1e-10);
  assert.equal(blocked.soldier.gait, 'still');
});

test('move: stance and tired events fire once', async () => {
  const { spendRoll } = await import('../../src/core2/stamina.ts');
  const holdFire = { ...NEUTRAL, holdFire: true };
  const world = createWorld2(SCENARIOS.range(), 7);
  for (const [from, to] of [['stand', 'crouch'], ['crouch', 'stand']] as const) {
    const button = { ...holdFire, stance: to };
    for (let tick = 1; tick < 8; tick++) {
      step2(world, tick === 1 ? button : holdFire);
      assert.deepEqual(world.events, []);
    }
    step2(world, button);
    assert.deepEqual(world.events, [{ type: 'stance', from, to }]);
    step2(world, button);
    assert.deepEqual(world.events, []);
  }
  step2(world, { ...holdFire, stance: 'prone' });
  assert.deepEqual(world.events, []);
  step2(world, { ...holdFire, stance: 'stand' });
  assert.deepEqual(world.events, []);
  for (let tick = 0; tick < 18; tick++) {
    step2(world, holdFire);
    assert.deepEqual(world.events, []);
  }

  const sprinting = createWorld2(SCENARIOS.range(), 7);
  const sprint = { ...holdFire, mx: 1, sprint: true };
  sprinting.soldier.stamina = 0.1;
  step2(sprinting, sprint);
  assert.equal(sprinting.soldier.stamina, 0);
  assert.deepEqual(sprinting.events, [{ type: 'tired' }]);
  for (let tick = 0; tick < 45; tick++) {
    step2(sprinting, sprint);
    assert.ok(!sprinting.events.some(({ type }) => type === 'tired'));
  }
  let repeated = 0;
  for (let tick = 0; tick < 54; tick++) {
    step2(sprinting, sprint);
    repeated += sprinting.events.filter(({ type }) => type === 'tired').length;
  }
  assert.equal(repeated, 1);

  const climbing = createWorld2(SCENARIOS.range(), 7);
  climbing.soldier.action = 'climb';
  climbing.soldier.stamina = 0.1;
  step2(climbing, holdFire);
  assert.equal(climbing.soldier.stamina, 0);
  assert.deepEqual(climbing.events, [{ type: 'tired' }]);
  for (let tick = 0; tick < 47; tick++) {
    step2(climbing, holdFire);
    assert.equal(climbing.soldier.stamina, 0);
    assert.deepEqual(climbing.events, []);
  }

  const rolling = createWorld2(SCENARIOS.range(), 7);
  rolling.soldier.action = 'roll';
  rolling.soldier.stamina = 35;
  assert.equal(spendRoll(rolling.soldier), true);
  assert.equal(rolling.soldier.stamina, 0);
  assert.deepEqual(rolling.events, []);
  step2(rolling, holdFire);
  assert.deepEqual(rolling.events, [{ type: 'tired' }]);
  assert.equal(spendRoll(rolling.soldier), false);
  step2(rolling, holdFire);
  assert.deepEqual(rolling.events, []);
});
