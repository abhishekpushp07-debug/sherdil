import assert from 'node:assert/strict';
import test from 'node:test';
import { createCanvas } from '@napi-rs/canvas';
import { createControls, movement, moveStick, setMovementKey, startStick, type Controls } from '../../src/app/controls.ts';
import { vision } from '../../src/core/combat.ts';
import { DT, VIEW } from '../../src/core/data/arsenal.ts';
import { ENDLESS, expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { tr } from '../../src/core/data/strings.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { drawWorld, fxNew, fxStep, type Ctx } from '../../src/render/draw.ts';

function input(controls: Controls) {
  const { x, y } = movement(controls);
  return { mx: x, my: y, pick: -1 };
}

test('repeated HUD draws preserve the live world, RNG, effects, controls and next step', () => {
  const c = createCanvas(VIEW.w, VIEW.h).getContext('2d') as unknown as Ctx;
  const L = tr(2);
  // Destroy, hold, climb, night delivery, blizzard rescue, survival, boss and Endless.
  for (const id of [3, 6, 9, 12, 14, 18, 20, ENDLESS.id]) {
    const world = createWorld(missionById(id), 42, expectedLoadout(id));
    const fx = fxNew();
    const keys = setMovementKey(createControls(), 'w', true);
    const controls = moveStick(startStick(keys, 7, { x: 120, y: 960 }), 7, { x: 145, y: 915 });
    for (let tick = 0; tick < 1 / DT; tick++) {
      step(world, input(controls));
      fxStep(fx, world.events);
    }
    const label = world.m.name;
    assert.equal(world.status, 'playing', label);
    assert.ok(fx.radio, label);
    if (id === 12 || id === 14) assert.ok(vision(world) < VIEW.w, label);

    const undrawn = structuredClone({ world, fx, controls });
    for (let frame = 0; frame < 2; frame++) {
      drawWorld(c, world, fx, L, controls.stick);
      assert.deepEqual(world.rng, undrawn.world.rng, label);
      assert.deepEqual({ world, fx, controls }, undrawn, label);
    }
    step(world, input(controls));
    step(undrawn.world, input(undrawn.controls));
    assert.deepEqual(world, undrawn.world, label);
  }
});
