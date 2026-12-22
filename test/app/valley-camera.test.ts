import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Vector3 } from 'three';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { edgeArrow } from '../../src/render/hud-edge.ts';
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

test('valley camera: close tracking holds a north-facing portrait at every arrival tick', () => {
  const c = valleyCamera();
  const lens = c.projectionMatrix.toArray();
  for (const pos of [p, { x: 0, y: 0 }, { x: 460, y: 13980 }]) {
    follow(c, pos, undefined, true);
    const still = c.matrixWorld.toArray();
    assert.ok(c.position.y > 1 && c.position.y < 1.5);
    const north = c.getWorldDirection(new Vector3());
    assert.ok(north.z < -.99 && north.x === 0);
    for (const tick of [0, 1, 15, 45, 60, 60]) {
      follow(c, pos, tick, true);
      assert.deepEqual(c.matrixWorld.toArray(), still);
      assert.deepEqual(c.projectionMatrix.toArray(), lens);
      const foot = screenPoint(c, pos)!, head = screenPoint(c, pos, 1.82)!;
      const size = (foot.y - head.y) / 1280;
      assert.ok(size > .36 && size < .43);
      assert.ok(Math.abs(foot.x - 360) < .001 && foot.y < 980 && head.y > 164);
    }
    // Leaving the close view must recover both the opening dolly and the chase.
    const standard = valleyCamera();
    for (const tick of [0, 18, 45, undefined]) {
      follow(c, pos, tick, false);
      follow(standard, pos, tick);
      assert.deepEqual(c.matrixWorld.toArray(), standard.matrixWorld.toArray());
    }
  }
});

test('valley camera: the close frustum contains the moving boots, helmet and recoiling muzzle', () => {
  for (let i = 0; i < 16; i++) {
    const w = createWorld(missionById(1), 1999, expectedLoadout(1));
    const view = playerView();
    const angle = i * Math.PI / 8, mx = Math.cos(angle), my = Math.sin(angle);
    spawn(w, 'bhaari', { x: w.p.pos.x + 340 * mx, y: w.p.pos.y + 340 * my }, 0, false);
    view.update(w);
    let fired = false;
    for (let tick = 1; tick <= 30; tick++) {
      step(w, { mx, my, pick: -1 });
      view.update(w);
      follow(view.camera, w.p.pos, tick, true);
      const check = (name: string, y: number, z: number) => {
        const point = view.root.getObjectByName(name)!.localToWorld(new Vector3(0, y, z)).project(view.camera);
        assert.ok(Math.abs(point.x) < 1 && Math.abs(point.z) < 1);
        assert.ok(point.y > -.6 && point.y < .74);
      };
      check('head', .3, 0);
      check('rifle', 0, -.862);
      if (view.flash?.visible) {
        check('INSAS flash', 0, -.254);
        fired = true;
      }
      for (const side of ['left', 'right']) {
        check(side + '.foot', -.08, -.216);
        check(side + '.foot', -.08, .08);
      }
    }
    assert.ok(fired);
  }
});

test('valley camera: close goal markers stay on their side at the edges and behind the eye', () => {
  const c = valleyCamera(), world = createWorld(missionById(2), 7, expectedLoadout(2));
  world.p.pos = { ...p };
  follow(c, p, 0, true);
  const player = screenPoint(c, p)!;
  const bearing = (x: number, y: number) => {
    const point = projectGoal(c, p, { x: p.x + x, y: p.y + y }, 1024);
    return edgeArrow(point, { world, player, radioTop: 1024 });
  };
  assert.deepEqual(projectGoal(c, p, p, 1024), player);
  assert.equal(bearing(0, 0), null);
  for (const sign of [-1, 1]) {
    const visible = { x: p.x + sign * 26, y: p.y };
    assert.deepEqual(projectGoal(c, p, visible, 1024), screenPoint(c, visible));
    assert.equal(bearing(sign * 26, 0), null);
    const edge = bearing(sign * 27, 0);
    assert.ok(edge && Math.sign(edge.x - player.x) === sign);
    assert.ok(Math.abs(edge.y - player.y) < .001);
    for (const behind of [85, 500]) {
      assert.equal(screenPoint(c, { x: p.x, y: p.y + behind }), null);
      const cue = bearing(sign * 56, behind);
      assert.ok(cue && Math.sign(cue.x - player.x) === sign);
      assert.ok(cue.y > player.y && cue.y <= 1024 - 38);
    }
  }
  assert.ok(bearing(0, 28)!.y > player.y);
  assert.ok(bearing(0, -10000)!.y < player.y);
});

test('valley camera: switching distance while paused preserves the soldier and clock', () => {
  for (const id of [1, 5, 8]) {
    const world = createWorld(missionById(id), 31, expectedLoadout(id));
    const view = playerView(id === 5);
    for (const tick of [0, 24, 60]) {
      world.tick = tick;
      view.update(world);
      const original = view.camera.matrixWorld.toArray();
      const bones = () => ['head', 'left.foot', 'right.foot', 'rifle'].map(name =>
        view.root.getObjectByName(name)!.getWorldPosition(new Vector3()).toArray());
      const before = bones();
      view.update(world, true);
      assert.equal(view.camera.position.y, 1.2);
      assert.deepEqual(bones(), before);
      view.update(world, false);
      assert.deepEqual(view.camera.matrixWorld.toArray(), original);
      assert.deepEqual(bones(), before);
      assert.equal(world.tick, tick);
    }
  }
});
