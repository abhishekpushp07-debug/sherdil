import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import { step2, SYSTEMS } from '../../src/core2/step.ts';
import type { Input2, World2 } from '../../src/core2/types.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('step: events last one tick and death ends the run', () => {
  const idle: Input2 = { mx: 0, my: 0, sprint: false, stance: null, holdFire: false, tap: null };
  const scenario = SCENARIOS.range();
  const living = createWorld2({ ...scenario, foes: [], objectives: [
    { k: 'reach', pos: scenario.soldier, r: 1 },
  ] }, 7);
  living.events.push({ type: 'stance', stance: 'stand' });
  step2(living, idle);
  assert.deepEqual(living.events, []);
  assert.equal(living.tick, 1);
  assert.equal(living.status, 'playing');

  for (const hp of [0, -1]) {
    const world = createWorld2(scenario, 7);
    world.soldier.hp = hp;
    world.events.push({ type: 'end', won: false });
    step2(world, idle);
    assert.equal(world.status, 'lost');
    assert.equal(world.tick, 1);
    assert.deepEqual(world.events, [{ type: 'lost' }]);

    const frozen = structuredClone(world);
    step2(world, { ...idle, mx: 1, sprint: true, stance: 'crouch' });
    assert.deepEqual(world, frozen);
  }
});

test('step: full stick walks 2.2 m in a second', () => {
  const idle: Input2 = { mx: 0, my: 0, sprint: false, stance: null, holdFire: false, tap: null };
  const world = createWorld2(SCENARIOS.range(), 7);
  const { x, y } = world.soldier.pos;
  world.soldier.facing = Math.PI;

  const east: Input2 = { ...idle, mx: 1 };
  for (let tick = 0; tick < 30; tick++) step2(world, east);
  assert.equal(world.tick, 30);
  assert.ok(Math.abs(world.soldier.pos.x - x - 2.2) < 0.001);
  assert.equal(world.soldier.pos.y, y);
  assert.equal(world.soldier.facing, 0);

  const eastX = world.soldier.pos.x;
  step2(world, { ...idle, my: -0.5 });
  assert.equal(world.soldier.pos.x, eastX);
  assert.ok(Math.abs(y - world.soldier.pos.y - 2.2 * 0.5 / 30) < 0.001);
  assert.equal(world.soldier.facing, -Math.PI / 2);

  const moving = { ...world.soldier.pos };
  step2(world, idle);
  assert.deepEqual(world.soldier.pos, moving);
  assert.equal(world.soldier.facing, -Math.PI / 2);
});

test('input: a bad stick value is harmless', (t) => {
  const move = SYSTEMS.find(({ name }) => name === 'move');
  assert.ok(move);
  const { run } = move;
  const controls: Input2[] = [];
  t.mock.method(move, 'run', (world: World2, input: Input2) => {
    controls.push(input);
    return run(world, input);
  });

  const cases = [
    { mx: NaN, my: 0, expectedX: 0, expectedY: 0 },
    { mx: Infinity, my: -Infinity, expectedX: 0, expectedY: 0 },
    { mx: 0.5, my: NaN, expectedX: 0.5, expectedY: 0 },
    { mx: 5, my: 5, expectedX: Math.SQRT1_2, expectedY: Math.SQRT1_2 },
    { mx: Number.MAX_VALUE, my: -Number.MAX_VALUE / 2, expectedX: 2 / Math.sqrt(5), expectedY: -1 / Math.sqrt(5) },
    { mx: 0.25, my: -0.5, expectedX: 0.25, expectedY: -0.5 },
    { mx: 1, my: 0, expectedX: 1, expectedY: 0 },
  ];
  for (const { mx, my, expectedX, expectedY } of cases) {
    const world = createWorld2(SCENARIOS.range(), 7);
    const { x, y } = world.soldier.pos;
    const input: Input2 = Object.freeze({ mx, my, sprint: false, stance: null, holdFire: true, tap: 5 });
    step2(world, input);

    const next = controls.pop();
    assert.ok(next);
    if (mx === expectedX && my === expectedY) assert.equal(next, input);
    else assert.notEqual(next, input);
    assert.ok(Math.abs(next.mx - expectedX) < 1e-12);
    assert.ok(Math.abs(next.my - expectedY) < 1e-12);
    assert.deepEqual({ ...next, mx, my }, input);
    assert.ok(Math.abs(world.soldier.pos.x - x - expectedX * 2.2 / 30) < 1e-12);
    assert.ok(Math.abs(world.soldier.pos.y - y - expectedY * 2.2 / 30) < 1e-12);
  }
});

test('step: the soldier stays inside the map', () => {
  const scenario = { ...SCENARIOS.range(), cover: [], items: [], foes: [] };
  const idle: Input2 = { mx: 0, my: 0, sprint: false, stance: null, holdFire: false, tap: null };
  const min = 0.35;
  const maxX = scenario.size.w - min;
  const maxY = scenario.size.h - min;

  for (const mx of [-1, 1]) {
    for (const my of [-1, 1]) {
      const world = createWorld2(scenario, 7);
      const input: Input2 = { ...idle, mx, my };
      const pos = world.soldier.pos;
      for (let tick = 0; tick < 100 * 30; tick++) {
        step2(world, input);
        assert.ok(pos.x >= min && pos.x <= maxX);
        assert.ok(pos.y >= min && pos.y <= maxY);
      }
      const corner = { x: mx < 0 ? min : maxX, y: my < 0 ? min : maxY };
      assert.deepEqual(pos, corner);
      step2(world, { ...idle, mx: -mx, my: -my });
      const delta = 2.2 / (30 * Math.SQRT2);
      assert.ok(Math.abs(pos.x - (corner.x - mx * delta)) < 1e-12);
      assert.ok(Math.abs(pos.y - (corner.y - my * delta)) < 1e-12);
    }
  }

  const narrow = createWorld2({
    ...scenario, size: { w: 0.5, h: 0.6 }, soldier: { x: 0, y: 0.6 },
  }, 7);
  step2(narrow, idle);
  assert.deepEqual(narrow.soldier.pos, { x: 0.25, y: 0.3 });
  step2(narrow, { ...idle, mx: 1, my: -1 });
  assert.deepEqual(narrow.soldier.pos, { x: 0.25, y: 0.3 });
});
