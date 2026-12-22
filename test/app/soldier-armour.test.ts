import assert from 'node:assert/strict';
import test from 'node:test';
import { SkinnedMesh } from 'three';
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
