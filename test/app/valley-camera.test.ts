import assert from 'node:assert/strict';
import { test } from 'node:test';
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
