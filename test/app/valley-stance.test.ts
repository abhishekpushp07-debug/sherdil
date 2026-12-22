import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Vector3 } from 'three';
import { makeSoldier } from '../../src/render/valley/soldier.ts';
import { performer } from '../../src/render/valley/movement.ts';
import { rescueView } from '../../src/render/valley/rescue.ts';
import type { TravelPose } from '../../src/render/valley/soldier-motion.ts';

const idle: TravelPose = { phase: 0, cycleLength: 0, stance: 0.53, x: 0, z: -1, blend: 0 };

function fixture() {
  const hero = makeSoldier('hero');
  const bone = (name: string) => hero.root.getObjectByName(name)!;
  const point = (name: string, y = 0, z = 0) => bone(name).localToWorld(new Vector3(0, y, z));
  const direction = (name: string) => point(name, 0, -1).sub(point(name)).normalize();
  function grips() {
    assert.ok(point('right.upperArm').distanceTo(point('rifle')) < 0.16);
    for (const side of ['left', 'right']) {
      assert.ok(point(side + '.forearm', -0.308).distanceTo(point(side + '.grip')) < 0.001);
    }
  }
  return { ...hero, bone, point, direction, grips };
}

test('valley stance: weighted idle breath and gaze keep both soles and the shouldered aim stable', () => {
  const { pose, point, direction, grips, dispose } = fixture();
  pose(0, 0, 0, false, idle);
  const left = point('left.foot'), right = point('right.foot');
  assert.ok(right.x - left.x > 0.34 && right.z - left.z > 0.25);
  const aim = direction('rifle'), muzzle = point('rifle', 0, -0.86);
  assert.ok(aim.z < -0.99);
  const pelvis: number[] = [], chest: number[] = [];
  let gaze = direction('head'), maxGaze = 0;
  for (let tick = 0; tick <= 240; tick++) {
    pose(tick / 30, 0, 0, false, idle);
    assert.ok(point('left.foot').distanceTo(left) < 1e-8);
    assert.ok(point('right.foot').distanceTo(right) < 1e-8);
    assert.ok(Math.abs(point('left.foot', -0.08).y) < 1e-8);
    assert.ok(Math.abs(point('right.foot', -0.08).y) < 1e-8);
    const hip = point('hips');
    assert.ok(hip.y > 0.89 && hip.y < 0.94);
    pelvis.push(hip.x);
    chest.push(point('chest').y);
    const look = direction('head');
    assert.ok(gaze.angleTo(look) < 0.004);
    maxGaze = Math.max(maxGaze, Math.abs(look.x));
    gaze = look;
    assert.ok(aim.angleTo(direction('rifle')) < 0.005);
    assert.ok(muzzle.distanceTo(point('rifle', 0, -0.86)) < 0.021);
    grips();
  }
  assert.ok(maxGaze > 0.01 && maxGaze < 0.07);
  assert.ok(Math.max(...pelvis) - Math.min(...pelvis) > 0.01);
  assert.ok(Math.max(...chest) - Math.min(...chest) > 0.006);
  dispose();
});

test('valley stance: starting and stopping preserve joint continuity and leave the portrait unchanged', () => {
  const { root, pose, point, direction, grips, dispose } = fixture();
  const snapshot = () => {
    root.updateMatrixWorld(true);
    return root.getObjectsByProperty('type', 'Bone').map(bone => bone.matrixWorld.toArray());
  };
  pose(2, 0, 0, false);
  const portrait = snapshot();
  pose(1, 0, 0, false, idle);
  const ready = snapshot();
  const travel = { ...idle, phase: 0.21, cycleLength: 1.5 };
  let gaze = direction('head'), muzzle = point('rifle', 0, -0.86);
  for (let frame = 1; frame <= 80; frame++) {
    const run = 1 - Math.abs(40 - frame) / 40;
    pose(1 + frame / 30, run, 0, false, { ...travel, blend: run });
    assert.ok(gaze.angleTo(direction('head')) < 0.015);
    assert.ok(muzzle.distanceTo(point('rifle', 0, -0.86)) < 0.04);
    gaze = direction('head');
    muzzle = point('rifle', 0, -0.86);
    grips();
  }
  pose(3, 0.8, 1, true, { ...travel, blend: 0.8 });
  grips();
  pose(1, 0, 0, false, idle);
  assert.deepEqual(snapshot(), ready);
  pose(2, 0, 0, false);
  assert.deepEqual(snapshot(), portrait);
  dispose();
});

test('valley stance: loaded rescue support stays fixed to the moving shoulders', () => {
  const { root, pose, bone, grips, dispose } = fixture();
  const rescue = rescueView(root);
  const person = { x: 0, y: 0 };
  for (const run of [0, 0.2, 0.6, 1, 0]) {
    pose(2, run, 0.5, true, { ...idle, cycleLength: 1.1, phase: 0.4, blend: run });
    rescue.update(person, true, 2);
    const hips = rescue.root.getObjectByName('hips')!.getWorldPosition(new Vector3());
    assert.ok(bone('chest').worldToLocal(hips).distanceTo(new Vector3(0.212, 0.613, 0.266)) < 1e-6);
    grips();
  }
  dispose();
});

test('valley stance: a full-speed start and stop keep the gaze and barrel on heading', () => {
  const hero = fixture();
  const driver = performer(hero);
  const degrees = Math.PI / 180;
  driver.place(0, { x: 0, y: 0 }, -Math.PI / 2, 0, false, true);
  let head = hero.direction('head'), barrel = hero.direction('rifle');
  for (let tick = 1; tick <= 44; tick++) {
    driver.place(tick, { x: 0, y: -5 * Math.min(20, tick) }, -Math.PI / 2, 0, false, true);
    const nextHead = hero.direction('head'), nextBarrel = hero.direction('rifle');
    assert.ok(nextHead.angleTo(head) < 1.5 * degrees);
    assert.ok(nextBarrel.angleTo(barrel) < 4 * degrees);
    head = nextHead;
    barrel = nextBarrel;
    hero.grips();
  }
  const guide = hero.point('rifle', 0, -0.86);
  driver.place(45, { x: 0, y: -100 }, -Math.PI / 2, 0.6, false, true);
  assert.ok(hero.point('rifle', 0, -0.86).y > guide.y + 0.1);
  hero.grips();
  hero.dispose();
});
