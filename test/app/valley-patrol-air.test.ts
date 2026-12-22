import assert from 'node:assert/strict';
import test from 'node:test';
import { Mesh, ShaderMaterial } from 'three';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { fxNew } from '../../src/render/draw.ts';
import { missionScene } from '../../src/render/valley/mission.ts';
import { release } from '../../src/render/valley/release.ts';

function patrolScene(id: number, reduced = false) {
  const w = createWorld(missionById(id), 1999, expectedLoadout(id));
  const scene = missionScene({ width: 1536, height: 1024 } as HTMLImageElement, w, undefined, reduced);
  const fx = fxNew(false);
  const puff = () => scene.scene.getObjectByName('Cold breath');
  const draw = (close = true) => scene.update(fx, close);
  const finish = () => { scene.dispose(); release(scene.scene); };
  return { w, draw, puff, finish };
}

test('patrol air: resting in Close 3D exhales once per chest cycle and never in the wide view', () => {
  const { w, draw, puff, finish } = patrolScene(2);
  draw(false);
  assert.equal(puff(), undefined);
  const starts: number[] = [];
  let active = false;
  for (w.tick = 1; w.tick <= 235; w.tick++) {
    draw();
    const air = puff();
    if (air?.visible && !active) starts.push(w.tick);
    active = !!air?.visible;
    if (w.tick === 93) {
      assert.ok(air instanceof Mesh && active);
      const origin = air.position.clone();
      const before = structuredClone(w);
      draw(false);
      assert.ok(!air.visible);
      draw();
      assert.ok(air.visible && origin.equals(air.position));
      assert.deepEqual(w, before);
    }
  }
  assert.deepEqual(starts, [85, 152, 219]);
  finish();
});

test('patrol air: an interrupted guard, a moving soldier and a carrier start no new plume', () => {
  const { w, draw, puff, finish } = patrolScene(4);
  for (w.tick = 0; w.tick <= 247; w.tick++) {
    w.events = w.tick === 84 ? [{ type: 'fire', weapon: 'lmg' }] : [];
    if (w.tick >= 145 && w.tick < 160) w.p.pos.x += 4;
    if (w.tick === 208) w.p.carrying = 1;
    draw();
    assert.ok(!puff()?.visible, 'tick ' + w.tick);
  }
  finish();
  for (const [id, reduced] of [[2, true], [8, false]] as const) {
    const scene = patrolScene(id, reduced);
    scene.draw();
    scene.w.tick = 85;
    scene.draw();
    assert.equal(scene.puff(), undefined);
    scene.finish();
  }
});

test('patrol air: moonlight softens the plume and a flare brightens it without a second emission', () => {
  const { w, draw, puff, finish } = patrolScene(12);
  for (w.tick = 0; w.tick < 93; w.tick++) draw();
  draw();
  const air = puff();
  assert.ok(air instanceof Mesh && air.visible);
  assert.ok(air.material instanceof ShaderMaterial);
  const { strength, elapsed } = air.material.uniforms;
  assert.ok(strength && elapsed);
  const dim = strength.value, age = elapsed.value, location = air.position.clone();
  assert.ok(dim > .18 && dim < .36);
  w.p.reveal = 1;
  draw();
  assert.ok(strength.value > 2 * dim && strength.value < .95);
  assert.ok(location.equals(air.position) && elapsed.value === age);
  w.p.reveal = 0;
  draw();
  assert.equal(strength.value, dim);
  finish();
});
