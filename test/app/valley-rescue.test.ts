import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Box3, Group, SkinnedMesh, Vector3 } from 'three';
import { makeSoldier } from '../../src/render/valley/soldier.ts';
import { rescueView } from '../../src/render/valley/rescue.ts';
import { release } from '../../src/render/valley/release.ts';

test('valley rescue: resting on the ground, breathing and bracing with one raised knee', () => {
  const scene = new Group(), hero = makeSoldier('hero');
  const rescue = rescueView(hero.root);
  scene.add(hero.root, rescue.root);
  const target = { x: 620, y: 420 };
  const height = (name: string) => rescue.root.getObjectByName(name)!.getWorldPosition(new Vector3()).y;
  const heights: number[] = [];
  for (const t of [0, 0.7, 1.6, 2.4]) {
    rescue.update(target, false, t);
    scene.updateMatrixWorld(true);
    const box = new Box3().setFromObject(rescue.root, true);
    assert.ok(Math.abs(box.min.y) < 0.015, `resting ground ${box.min.y}`);
    assert.ok(box.max.y < 1.05 && box.max.y > 0.65);
    assert.ok(Math.abs(height('left.shin') - height('right.shin')) > 0.2);
    assert.ok(Math.abs(height('left.grip') - 0.068) < 0.01);
    const chest = rescue.root.getObjectByName('chest')!;
    const wrist = rescue.root.getObjectByName('right.grip')!.getWorldPosition(new Vector3());
    assert.ok(chest.worldToLocal(wrist).z < -0.2);
    heights.push(height('head'));
    assert.deepEqual(rescue.root.position.toArray(), [31,0,21]);
  }
  assert.ok(Math.max(...heights) - Math.min(...heights) > 0.002);
  release(scene);
});

test('valley rescue: supported carry follows the moving torso and leaves regular allies intact', () => {
  const scene = new Group(), hero = makeSoldier('hero'), ally = makeSoldier('ally');
  const rescue = rescueView(hero.root);
  scene.add(hero.root, ally.root, rescue.root);
  const person = { x: 200, y: 300 };
  const chest = hero.root.getObjectByName('chest')!;
  const local = (name: string) => chest.worldToLocal(rescue.root.getObjectByName(name)!.getWorldPosition(new Vector3()));
  rescue.update(person, false, 0);
  for (const t of [0, 0.16, 0.52, 1.27]) {
    hero.root.position.set(11+t,0,14-t);
    hero.root.rotation.y = 2*t;
    hero.pose(t,1,0.8,true);
    rescue.update(person, true, t);
    scene.updateMatrixWorld(true);
    const hips = local('hips'), head = local('head');
    assert.ok(hips.x > 0.17 && head.x < -0.22 && hips.y > head.y);
    assert.ok(hips.y > 0.49 && hips.y < 0.68 && hips.z > 0.2);
    assert.ok(local('left.foot').y < 0 && local('right.foot').y < 0);
    assert.ok(local('left.grip').y < 0.1 && local('right.grip').y < 0.1);
    assert.ok(new Box3().setFromObject(rescue.root, true).min.y > 0.35);
  }
  assert.equal(ally.root.getObjectByName('right.grip')?.parent?.name, 'rifle');
  assert.equal(hero.root.getObjectByName('rifle')?.scale.x, 1);
  assert.equal(rescue.root.getObjectByName('right.grip')?.parent?.name, 'right.forearm');
  rescue.update({ x: 320, y: 480 }, false, 1.3);
  scene.updateMatrixWorld(true);
  assert.deepEqual(rescue.root.position.toArray(), [16,0,24]);
  assert.ok(Math.abs(new Box3().setFromObject(rescue.root, true).min.y) < 0.015);
  rescue.update(undefined, false, 1.4);
  assert.equal(rescue.root.visible, false);
  const mesh = rescue.root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  mesh.skeleton.computeBoneTexture();
  let disposed = 0;
  mesh.skeleton.boneTexture!.addEventListener('dispose', () => disposed++);
  release(scene);
  release(scene);
  assert.equal(disposed, 1);
});

test('valley rescue: the lift follows close contact, pauses and releases without dragging the ally', () => {
  const scene = new Group(), hero = makeSoldier('hero');
  const rescue = rescueView(hero.root);
  scene.add(hero.root, rescue.root);
  const target = { x: 0, y: 0 };
  const pose = (t: number, hold: number, carrying = false) => {
    rescue.update(target, carrying, t, hold);
    scene.updateMatrixWorld(true);
    return ['hips', 'left.grip', 'right.foot'].map(name => rescue.root.getObjectByName(name)!.matrixWorld.toArray());
  };
  hero.root.position.set(-0.8,0,0);
  const rest = pose(0, 0);
  const mid = pose(1, 0.91);
  const pelvis = () => rescue.root.getObjectByName('hips')!.getWorldPosition(new Vector3());
  assert.ok(pelvis().y > 0.5 && pelvis().y < 1.6);
  assert.deepEqual(pose(1, 0.91), mid);
  assert.notDeepEqual(mid[1], rest[1]);
  assert.notDeepEqual(mid[2], rest[2]);
  hero.root.position.x = -3;
  pose(1.1, 0.91);
  assert.ok(Math.abs(pelvis().x) < 1);
  hero.root.position.x = -5;
  pose(1.55, 0.91);
  assert.deepEqual(rescue.root.position.toArray(), [0,0,0]);
  hero.root.position.x = 0.8;
  pose(1.58, 0.92);
  assert.ok(pelvis().y < 0.19);
  for (let i = 1; i <= 35; i++) {
    pose(1.58+i/30, Math.min(1, 0.92+i/150), i >= 12);
    const bounds = new Box3().setFromObject(rescue.root, true);
    assert.ok(bounds.min.y > -0.015, `step ${i} ground ${bounds.min.y}`);
  }
  assert.ok(pelvis().y > 1.5);
  rescue.update({ x: 1200, y: 420 }, false, 2.8, 0);
  assert.deepEqual(rescue.root.position.toArray(), [60,0,21]);
  assert.ok(pelvis().y < 0.16);
  release(scene);
});

test('valley rescue: saved hold at the ring edge cannot lift an ally before confirmed pickup', () => {
  const hero = makeSoldier('hero');
  const rescue = rescueView(hero.root);
  const target = { x: 80, y: 0 };
  rescue.update(target, false, 3, 0.9);
  rescue.update(target, false, 4, 0.99);
  assert.deepEqual(rescue.root.position.toArray(), [4,0,0]);
  rescue.update(target, true, 4.03, 0);
  assert.ok(rescue.root.position.x > 3.9);
  rescue.update(target, true, 5, 0);
  assert.ok(rescue.root.position.x < 0.1);
  rescue.update(undefined, false, 6, 0);
  assert.equal(rescue.root.visible, false);
  release(rescue.root);
  release(hero.root);
});
