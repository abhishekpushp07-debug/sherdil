import assert from 'node:assert/strict';
import test from 'node:test';
import { Scene, Vector3 } from 'three';
import { release } from '../../src/render/valley/release.ts';
import { rescueView } from '../../src/render/valley/rescue.ts';
import { makeSoldier } from '../../src/render/valley/soldier.ts';

test('lifeline: the resting ally looks toward the carrier without shifting a boot', () => {
  const { root: carrier } = makeSoldier('hero');
  const rescue = rescueView(carrier, true);
  const scene = new Scene();
  scene.add(carrier, rescue.root);
  const point = { x: 300, y: 400 };
  const head = rescue.root.getObjectByName('head')!;
  const foot = rescue.root.getObjectByName('right.foot')!;
  function pose(x: number, seconds: number) {
    carrier.position.set(x, 0, 18.8);
    rescue.update(point, false, seconds);
    return { aim: head.rotation.toArray(), yaw: head.rotation.y, boot: foot.getWorldPosition(new Vector3()).toArray() };
  }

  const left = pose(13.4, 1);
  const right = pose(16.6, 1);
  assert.ok(Math.abs(left.yaw - right.yaw) > .35);
  assert.deepEqual(left.boot, right.boot);
  assert.deepEqual(right, pose(16.6, 1.4), 'reduced motion keeps the same resting pose');
  const far = pose(7.5, 2);
  assert.equal(far.yaw, .22);
  assert.deepEqual(far.boot, right.boot);
  release(scene);
});
