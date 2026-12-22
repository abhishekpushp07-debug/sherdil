import assert from 'node:assert/strict';
import test from 'node:test';
import { SkinnedMesh, Vector3 } from 'three';
import { performer } from '../../src/render/valley/movement.ts';
import { makeSoldier } from '../../src/render/valley/soldier.ts';

const gait = { x: 0, z: -1, phase: 0, cycleLength: 3.03, stance: 0.3, blend: 1 };
const kit = ['pack', 'left.pouch', 'right.pouch'];

test('soldier load: the pack rebounds after each step and pouches swing from fixed belt points', () => {
  const hero = makeSoldier('hero');
  const mesh = hero.root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  const skin = mesh.geometry.getAttribute('skinIndex');
  for (const name of kit) {
    const index = mesh.skeleton.bones.findIndex(joint => joint.name === name);
    assert.ok(index >= 0 && skin.array.includes(index), name);
  }

  const delta = (name: string, x: number, y: number, z: number) => {
    const joint = hero.root.getObjectByName(name)!;
    const point = new Vector3(x, y, z);
    return point.clone().applyMatrix4(joint.matrix).sub(point);
  };
  const lifts: number[] = [], sway: number[] = [];
  let swing = 0;
  for (let i = 0; i < 64; i++) {
    hero.pose(0, 1, 0, false, { ...gait, phase: i / 64 });
    hero.root.updateMatrixWorld(true);
    const lower = delta('pack', 0, 0.06, 0.4);
    assert.ok(lower.length() < 0.035);
    assert.ok(delta('pack', 0, 0.35, 0.145).length() < 0.014);
    lifts.push(lower.y);
    sway.push(lower.x);
    for (const side of [-1, 1]) {
      const name = side < 0 ? 'left.pouch' : 'right.pouch';
      assert.ok(delta(name, side * 0.186, 0.098, 0.042).length() < 1e-6);
      const hem = delta(name, side * 0.2, -0.02, 0.042);
      assert.ok(hem.length() < 0.025);
      swing = Math.max(swing, hem.length());
    }
  }
  assert.ok(swing > 0.012);
  assert.ok(Math.max(...lifts) - Math.min(...lifts) > 0.025);
  assert.ok(Math.max(...sway) - Math.min(...sway) > 0.018);
  assert.ok(Math.abs(lifts[0]! - lifts[32]!) < 0.001);
  assert.ok(Math.abs(sway[0]! + sway[32]!) < 0.001);
  hero.dispose();
});

test('soldier load: stationary, portrait and reduced motion stay still while a rescue dampens the load', () => {
  const hero = makeSoldier('hero'), reduced = makeSoldier('hero');
  const motion = (actor: typeof hero) => kit.map(name => actor.root.getObjectByName(name)!.quaternion.angleTo(actor.root.quaternion));
  hero.pose(0, 1, 0, false, gait);
  const run = motion(hero);
  hero.pose(0, 1, 0, true, gait);
  assert.ok(motion(hero).every((angle, i) => angle < run[i]!));
  const driver = performer(reduced, 0, true);
  driver.place(0, { x: 0, y: 0 }, -Math.PI / 2, 0, false, true);
  driver.place(10, { x: 0, y: -50 }, -Math.PI / 2, 0, false, true);
  assert.deepEqual(motion(reduced), [0, 0, 0]);
  hero.pose(1, 0, 0, false, { ...gait, blend: 0 });
  assert.deepEqual(motion(hero), [0, 0, 0]);
  hero.pose(1, 1, 0, false);
  assert.deepEqual(motion(hero), [0, 0, 0]);
  hero.pose(0, 1, 0, false, gait);
  assert.deepEqual(motion(hero), run);
  hero.dispose();
  reduced.dispose();
});
