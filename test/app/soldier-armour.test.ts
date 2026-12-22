import assert from 'node:assert/strict';
import test from 'node:test';
import { SkinnedMesh } from 'three';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { createWorld, step } from '../../src/core/sim.ts';
import { playerView } from '../../src/render/valley/movement.ts';
import { release } from '../../src/render/valley/release.ts';
import { soldierArmour } from '../../src/render/valley/soldier-armour.ts';
import { makeSoldier } from '../../src/render/valley/soldier.ts';

function player() {
  const hero = makeSoldier('hero');
  const mesh = hero.root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  const base = mesh.geometry;
  const equip = soldierArmour(hero.root);
  return { ...hero, mesh, base, equip };
}

test('armour: winter cover follows the head and leaves shared kit unchanged', () => {
  const { root, mesh, base, equip, pose } = player();
  const { material, skeleton } = mesh;
  const original = base.getAttribute('position').array.slice();
  const passives = { helmet: 0, jacket: 0, dawai: 1 };
  equip(passives);
  assert.equal(mesh.geometry,base);
  pose(.3,1,1,false);
  root.updateMatrixWorld(true);
  passives.helmet = 1;
  equip(passives);
  const cover = mesh.geometry;
  assert.notEqual(cover,base);
  assert.equal(mesh.material,material);
  assert.equal(mesh.skeleton,skeleton);
  assert.deepEqual(base.getAttribute('position').array,original);
  const head = skeleton.bones.findIndex(bone => bone.name === 'head');
  const skin = cover.getAttribute('skinIndex'), position = cover.getAttribute('position');
  const start = original.length / 3;
  assert.ok(position.count > start && cover.index!.count / 3 <= 22_736);
  for (let i = 0; i < position.count; i++) {
    if (i >= start) assert.equal(skin.getX(i),head);
    else if (skin.getX(i) !== head) assert.equal(position.getY(i),original[3*i+1]);
  }
  passives.helmet++;
  equip(passives);
  assert.equal(mesh.geometry,cover);
  let disposed = 0;
  cover.addEventListener('dispose', () => disposed++);
  passives.helmet = 0;
  equip(passives);
  assert.equal(mesh.geometry,base);
  assert.equal(disposed,1);
  release(root);
});

test('armour: jacket and helmet share one draw, fitted at rest or mid-stride', () => {
  const still = player(), stride = player();
  const { mesh, root, base, equip } = stride;
  const { material, skeleton } = mesh;
  const levels = { helmet: 0, jacket: 1, dawai: 0 };
  stride.pose(.25,1,.8,false);
  root.updateMatrixWorld(true);
  const pose = skeleton.bones.map(bone => bone.matrixWorld.clone());
  equip(levels);
  const jacket = mesh.geometry;
  assert.notEqual(jacket,base);
  const skin = jacket.getAttribute('skinIndex');
  const joints = new Set<string>();
  for (let i = base.getAttribute('position').count; i < skin.count; i++) {
    joints.add(skeleton.bones[skin.getX(i)]!.name);
  }
  assert.deepEqual(joints,new Set(['left.upperArm','right.upperArm']));
  let retired = 0;
  jacket.addEventListener('dispose', () => retired++);
  levels.helmet = 1;
  equip(levels);
  assert.equal(retired,1);
  assert.equal(still.mesh.geometry,base);
  still.equip(levels);
  const both = mesh.geometry;
  assert.deepEqual(both.getAttribute('position').array,still.mesh.geometry.getAttribute('position').array);
  assert.ok(both.index!.count > jacket.index!.count && both.index!.count / 3 <= 22_736);
  assert.equal(both.groups.length,0);
  assert.equal(mesh.material,material);
  assert.equal(mesh.skeleton,skeleton);
  root.updateMatrixWorld(true);
  assert.deepEqual(skeleton.bones.map(bone => bone.matrixWorld),pose);
  equip({ helmet: 2, jacket: 2, dawai: 1 });
  assert.equal(mesh.geometry,both);
  still.equip({ helmet: 0, jacket: 0, dawai: 0 });
  assert.equal(still.mesh.geometry,base);
  still.dispose();
  let source = 0, current = 0;
  base.addEventListener('dispose', () => source++);
  both.addEventListener('dispose', () => current++);
  release(root);
  assert.deepEqual([source,current],[1,1]);
});

test('armour: real selections update the paused uniform without moving the camera or advancing time', () => {
  const w = createWorld(missionById(1), 22, expectedLoadout(1));
  const view = playerView();
  view.update(w, true);
  const mesh = view.root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  const camera = view.camera.matrixWorld.toArray();
  for (const [id, toLevel] of [['helmet', 1], ['dawai', 1], ['jacket', 1], ['helmet', 2], ['jacket', 2]] as const) {
    const before: SkinnedMesh['geometry'] = mesh.geometry;
    w.status = 'choosing';
    w.choices = [{ kind: 'passive', id, toLevel }];
    step(w, { mx: 0, my: 0, pick: 0 });
    view.update(w, true);
    assert.equal(w.tick, 0);
    assert.equal(w.p.passives[id], toLevel);
    assert.deepEqual(view.camera.matrixWorld.toArray(), camera);
    assert.equal(before !== mesh.geometry, id !== 'dawai' && toLevel === 1);
  }
  release(view.root);
});
