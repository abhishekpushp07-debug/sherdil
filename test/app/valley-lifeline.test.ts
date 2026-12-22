import assert from 'node:assert/strict';
import test from 'node:test';
import { Box3, Scene, Vector3 } from 'three';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { follow, METRE, screenPoint, valleyCamera } from '../../src/render/valley/camera.ts';
import { playerView } from '../../src/render/valley/movement.ts';
import { release } from '../../src/render/valley/release.ts';
import { rescueStation } from '../../src/render/valley/rescue-station.ts';
import { rescueBrace, rescueView } from '../../src/render/valley/rescue.ts';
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

test('lifeline: the base litter is low and leaves the return lane clear', () => {
  for (const id of [4, 14]) {
    const { objective } = missionById(id);
    assert.equal(objective.kind, 'rescue');
    const litter = rescueStation(objective.base);
    const bounds = new Box3().setFromObject(litter);
    const { base } = objective;
    const lane = base.x / METRE;
    assert.ok(bounds.min.x > lane + .6 && bounds.max.x < lane + 1.7);
    assert.ok(bounds.min.y > -.025 && bounds.max.y < .27);
    assert.ok(bounds.max.z - bounds.min.z > 1.9);
    assert.ok(litter.geometry.attributes.position!.count / 3 < 350);
    assert.equal(litter.matrixAutoUpdate, false);
    const camera = valleyCamera();
    follow(camera, { x: base.x - 18, y: base.y - 88 });
    const visible = screenPoint(camera, { x: litter.position.x * METRE, y: litter.position.z * METRE }, .12);
    assert.ok(visible && visible.x >= 500 && visible.x <= 680 && visible.y < 1120);
    release(litter);
  }
});

test('lifeline: late pickup and delivery brace the carrier over planted boots', () => {
  const mission = missionById(4);
  assert.equal(mission.objective.kind, 'rescue');
  const { base, casualties: [person] } = mission.objective;
  assert.ok(person);
  assert.equal(rescueBrace(person, person, base, .5, false), 0);
  assert.equal(rescueBrace({ x: person.x, y: person.y + 70 }, person, base, .99, false), 0);
  const lift = rescueBrace(person, person, base, .99, false);
  const deliver = rescueBrace({ x: base.x + 52, y: base.y }, person, base, 0, true);
  assert.ok(lift > deliver && deliver > .25);
  assert.equal(rescueBrace(person, person, base, .99, true), 0);

  const world = createWorld(mission, 1999, expectedLoadout(4));
  const carrier = playerView(true);
  const pelvis = () => carrier.root.getObjectByName('hips')!.getWorldPosition(new Vector3());
  const ankle = () => carrier.root.getObjectByName('left.foot')!.getWorldPosition(new Vector3());
  carrier.update(world);
  const upright = pelvis().y, planted = ankle(), origin = carrier.root.position.clone();
  for (let i = 0; i < 16; i++) {
    world.tick++;
    carrier.update(world, false, lift);
  }
  const crouch = pelvis().y;
  assert.ok(upright - crouch > .12);
  assert.ok(planted.distanceTo(ankle()) < .035);
  assert.deepEqual(carrier.root.position, origin);
  world.tick++;
  carrier.update(world, false, 0);
  assert.ok(pelvis().y - crouch < .07, 'the pickup transition releases the load gradually');
  release(carrier.root);
});
