import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SCENARIOS } from '../../src/core2/scenarios/index.ts';
import { step2 } from '../../src/core2/step.ts';
import type { World2 } from '../../src/core2/types.ts';
import { createWorld2 } from '../../src/core2/world.ts';

function play(lastStick: number): World2 {
  const world = createWorld2(SCENARIOS.range(), 7);
  for (let tick = 0; tick < 300; tick++) {
    const mx = tick === 299 ? lastStick : tick % 2 === 0 ? 1 : -1;
    step2(world, { mx, my: 0, sprint: false, stance: null, holdFire: true, tap: null });
  }
  assert.equal(world.tick, 300);
  return world;
}

test('fingerprint: same inputs give the same value', async () => {
  const { fingerprint2 } = await import('../../src/core2/fingerprint.ts');
  const world = play(-1);
  const value = fingerprint2(world);
  assert.equal(fingerprint2(play(-1)), value);
  const changed = play(1);
  assert.notEqual(changed.soldier.pos.x, world.soldier.pos.x);
  assert.notEqual(fingerprint2(changed), value);

  function differs(field: string, edit: (copy: World2) => void) {
    const copy = structuredClone(world);
    edit(copy);
    assert.notEqual(fingerprint2(copy), value, field);
  }
  differs('tick', w => w.tick++);
  differs('status', w => w.status = 'won');
  differs('rng', w => w.rng.s++);
  differs('soldier hp', w => w.soldier.hp--);
  differs('soldier stance', w => w.soldier.stance = 'crouch');
  differs('foe hp', w => w.foes[0]!.hp--);
  differs('foe aim', w => w.foes[0]!.aiming = !w.foes[0]!.aiming);
  differs('foe routine', w => w.foes[0]!.routine = { k: 'patrol', points: [{ x: 10, y: 20 }] });
  differs('cover hp', w => w.cover[0]!.hp++);
  differs('item count', w => w.items[0]!.count++);
  differs('item kind', w => w.items[0]!.itemId += '-other');

  for (const { pos } of [world.soldier, world.foes[0]!, world.items[0]!]) {
    for (const axis of ['x', 'y'] as const) {
      pos[axis] = 10;
      const exact = fingerprint2(world);
      pos[axis] = 10.004;
      assert.equal(fingerprint2(world), exact);
      pos[axis] = 10.006;
      assert.notEqual(fingerprint2(world), exact);
    }
  }
});
