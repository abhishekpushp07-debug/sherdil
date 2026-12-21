import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Box3, SkinnedMesh, Vector3 } from 'three';
import { makeSoldier } from '../../src/render/valley/soldier.ts';

test('soldier: human scale, grounded soles and mirrored articulated limbs', () => {
  const { root } = makeSoldier('hero');
  root.updateMatrixWorld(true);
  const bounds = new Box3().setFromObject(root, true);
  assert.ok(Math.abs(bounds.min.y) < 0.001);
  assert.ok(Math.abs(bounds.max.y - 1.82) < 0.035);
  const mesh = root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  for (const joint of ['thigh', 'shin', 'foot', 'upperArm', 'forearm']) {
    const left = root.getObjectByName('left.' + joint)!;
    const right = root.getObjectByName('right.' + joint)!;
    assert.equal(left.position.x, -right.position.x || 0);
    assert.equal(left.position.y, right.position.y);
    assert.ok(mesh.skeleton.bones.includes(left as typeof mesh.skeleton.bones[number]));
  }
  assert.equal(root.getObjectByName('right.shin')?.parent?.name, 'right.thigh');
  assert.equal(root.getObjectByName('left.forearm')?.parent?.name, 'left.upperArm');
  const head = root.getObjectByName('head')!.getWorldPosition(new Vector3());
  assert.ok(head.y > 1.49 && head.y < 1.56);
});

test('soldier: continuous fitted field gear and generated fabric need just one draw mesh', () => {
  const { root } = makeSoldier('hero');
  const mesh = root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh && !Array.isArray(mesh.material));
  assert.ok(mesh.material.map.image.width >= 128);
  const bounds = new Box3().setFromObject(root, true);
  assert.ok(bounds.max.z > 0.32 && bounds.max.z < 0.52);
  assert.ok(bounds.max.y > 1.80 && bounds.max.y < 1.87);
  let calls = 0;
  root.traverse(node => { if (node instanceof SkinnedMesh) calls++; });
  assert.equal(calls, 1);
  for (const key of ['position', 'normal', 'uv', 'color']) {
    assert.ok(mesh.geometry.getAttribute(key).array.every(Number.isFinite));
  }
});

test('soldier: both wrists stay seated on the rifle through recoil, running and low ready', () => {
  const { root, pose } = makeSoldier('hero');
  for (const [time, run, recoil, carrying] of [[0,0,0,false],[0.2,1,1,false],[1,0.7,0,true]] as const) {
    pose(time,run,recoil,carrying);
    root.updateMatrixWorld(true);
    const rifle = root.getObjectByName('rifle')!;
    const butt = rifle.getWorldPosition(new Vector3());
    const muzzle = rifle.localToWorld(new Vector3(0,0,-0.86));
    assert.ok(muzzle.z < butt.z - 0.61);
    assert.ok(butt.distanceTo(root.getObjectByName('right.upperArm')!.getWorldPosition(new Vector3())) < 0.16);
    for (const side of ['left','right']) {
      const wrist = root.getObjectByName(side + '.forearm')!.localToWorld(new Vector3(0,-0.308,0));
      const grip = root.getObjectByName(side + '.grip')!.getWorldPosition(new Vector3());
      assert.ok(wrist.distanceTo(grip) < 0.001);
    }
  }
});

test('soldier: alternating lifted feet, planted soles and deterministic idle breathing', () => {
  const { root, pose } = makeSoldier('hero');
  const state = (time: number, run: number, carrying = false) => {
    pose(time,run,0,carrying);
    root.updateMatrixWorld(true);
    const y = (name: string) => root.getObjectByName(name)!.getWorldPosition(new Vector3()).y;
    return [y('left.foot'),y('right.foot'),y('head'),root.getObjectByName('chest')!.rotation.x] as const;
  };
  const idle = state(0,0);
  assert.notEqual(state(1,0)[3],idle[3]);
  assert.ok(state(0,1)[1] > state(0,1)[0] + 0.1);
  assert.ok(state(0.27,1)[0] > state(0.27,1)[1] + 0.1);
  for (const run of [0,0.25,0.5,0.75,1]) {
    for (let i = 0; i < 32; i++) {
      const [left,right] = state(i*0.54/32,run);
      assert.ok(Math.abs(Math.min(left,right) - 0.08) < 0.00001);
    }
  }
  const sample = state(2.375,0.81);
  assert.notDeepEqual(state(2.375,0.81,true),sample);
  assert.deepEqual(state(2.375,0.81),sample);
  assert.deepEqual(state(0,0),idle);
});

test('soldier: roles have distinct kit and share resources without sharing poses', () => {
  const mesh = (actor: ReturnType<typeof makeSoldier>) => {
    const item = actor.root.getObjectByName('uniform');
    assert.ok(item instanceof SkinnedMesh);
    return item;
  };
  const actors = (['hero','ally','foe','heavy'] as const).map(makeSoldier);
  const models = actors.map(mesh);
  const a = makeSoldier('foe'), b = makeSoldier('foe');
  assert.equal(mesh(a).geometry, mesh(b).geometry);
  assert.notEqual(mesh(a).skeleton, mesh(b).skeleton);
  assert.equal(new Set(models.map(m => m.material)).size, 1);
  assert.equal(new Set(models.map(m => m.geometry)).size, 4);
  assert.equal(new Set(models.map(m => m.geometry.getAttribute('color').getX(0))).size, 4);
  for (const model of models.slice(1)) assert.ok(model.geometry.index!.count / 3 < 4600);
  a.pose(0.24,1,0.2,false);
  assert.notEqual(a.root.getObjectByName('chest')!.rotation.x, b.root.getObjectByName('chest')!.rotation.x);
  a.dispose();
  b.pose(0.4,1,0,false);
  assert.equal(mesh(b).geometry, models[2]!.geometry);
});
