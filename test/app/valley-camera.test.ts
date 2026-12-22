import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Vector3 } from 'three';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { playerView } from '../../src/render/valley/movement.ts';
import { follow, projectGoal, screenPoint, valleyCamera, yaw } from '../../src/render/valley/camera.ts';

const p = { x: 430, y: 3200 };
const camera = valleyCamera();
follow(camera, p);

test('valley camera keeps the whole soldier between the header and radio during travel', () => {
  const other = valleyCamera();
  for (const pos of [p, { x: 0, y: 0 }, { x: 100, y: 13980 }]) {
    follow(other, pos);
    const foot = screenPoint(other, pos)!;
    const head = screenPoint(other, pos, 1.82)!;
    assert.ok(Math.abs(foot.x - 360) < 0.001);
    assert.ok(foot.y < 1000 && head.y > 164 && foot.y - head.y > 100);
  }
});

test('valley camera agrees with the simulation axes, heading and perspective scale', () => {
  assert.equal(yaw(-Math.PI / 2), 0);
  assert.equal(yaw(0), -Math.PI / 2);
  const at = screenPoint(camera, p)!;
  const near = screenPoint(camera, { ...p, x: p.x + 40 })!;
  const far = screenPoint(camera, { x: p.x + 40, y: p.y - 200 })!;
  assert.ok(near.x > far.x && far.x > at.x && far.y < at.y);
  assert.deepEqual(projectGoal(camera, p, { ...p, x: p.x + 40 }, 1024), near);
});

test('valley bearings retain side behind the near plane and avoid the radio', () => {
  for (const sign of [-1, 1]) {
    const goal = { x: p.x + sign * 100, y: p.y + 500 };
    assert.equal(screenPoint(camera, goal), null);
    const projected = projectGoal(camera, p, goal, 1024);
    assert.equal(Math.sign(projected.x - 360), sign);
    assert.ok(projected.y > 1280);
  }
  const south = { ...p, y: p.y + 52 };
  assert.ok(screenPoint(camera, south)!.y > 1024);
  assert.ok(projectGoal(camera, p, south, 1024).y > 1280);
  assert.ok(projectGoal(camera, p, { ...p, y: p.y - 10000 }, 1024).y < 0);
});

test('valley camera: first mission pulls back on simulation ticks, keeping a moving soldier clear of HUD bands', () => {
  const w = createWorld(missionById(1), 7, expectedLoadout(1));
  const view = playerView();
  const c = view.camera;
  const lens = c.projectionMatrix.toArray();
  let last = Infinity;
  for (let tick = 0; tick <= 45; tick++) {
    w.tick = tick;
    w.p.pos.x += 3;
    w.p.pos.y -= 4;
    view.update(w);
    const head = screenPoint(c, w.p.pos, 1.82)!;
    const boot = screenPoint(c, w.p.pos)!;
    const height = boot.y - head.y;
    assert.ok(head.y > 200 && boot.y < 990 && Math.abs(boot.x - 360) < 0.001);
    if (!tick) assert.ok(height > 540 && c.position.y < 1.6, 'open close behind the player');
    assert.ok(height < last && (!tick || last - height < 28));
    assert.deepEqual(c.projectionMatrix.toArray(), lens);
    last = height;
    const pose = c.matrixWorld.toArray();
    view.update(w);
    assert.deepEqual(c.matrixWorld.toArray(), pose);
  }
  const standard = valleyCamera();
  follow(standard, w.p.pos);
  assert.deepEqual(c.matrixWorld.toArray(), standard.matrixWorld.toArray());
});

test('valley camera: reduced motion and other missions start at the regular gameplay distance', () => {
  for (const id of [1, 2, 21]) {
    const w = createWorld(missionById(id), 7, expectedLoadout(id));
    const view = playerView(id === 1);
    const standard = valleyCamera();
    follow(standard, w.p.pos);
    view.update(w);
    assert.deepEqual(view.camera.matrixWorld.toArray(), standard.matrixWorld.toArray());
  }
});

test('valley camera: running from the first tick keeps the muzzle and toes inside the frame', () => {
  for (let i = 0; i < 8; i++) {
    const w = createWorld(missionById(1), 1999, expectedLoadout(1));
    const view = playerView();
    const offset = (name: string, y: number, z: number) => view.root.getObjectByName(name)!
      .localToWorld(new Vector3(0, y, z)).project(view.camera);
    const angle = i * Math.PI / 4;
    view.update(w);
    for (let tick = 1; tick <= 45; tick++) {
      step(w, { mx: Math.cos(angle), my: Math.sin(angle), pick: -1 });
      view.update(w);
      for (const point of [offset('rifle', 0, -0.862), offset('left.foot', -0.08, -0.216), offset('right.foot', -0.08, -0.216)]) {
        assert.ok(Math.abs(point.x) < 1 && Math.abs(point.z) < 1);
        assert.ok(point.y > -0.6 && point.y < 0.74);
      }
    }
  }
});
