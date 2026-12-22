import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SkinnedMesh, Vector3 } from 'three';
import { makeSoldier } from '../../src/render/valley/soldier.ts';

function uniform(actor: ReturnType<typeof makeSoldier>) {
  const mesh = actor.root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  return mesh;
}

function front(actor: ReturnType<typeof makeSoldier>) {
  const mesh = uniform(actor);
  const bone = mesh.skeleton.bones.findIndex(b => b.name === 'rifle');
  assert.ok(bone >= 0);
  const position = mesh.geometry.getAttribute('position');
  const skin = mesh.geometry.getAttribute('skinIndex');
  let reach = 0;
  for (let i = 0; i < position.count; i++) {
    if (skin.getX(i) === bone) reach = Math.max(reach, -position.getZ(i) - .107);
  }
  return reach;
}

test('valley: short rifle reads differently in silhouette without shifting either wrist', () => {
  const plain = makeSoldier('foe');
  const reach = front(plain);
  assert.ok(reach > .68 && reach < .71);
  assert.ok(front(makeSoldier('heavy')) - reach > .15);
  assert.ok(front(makeSoldier('hero')) > .85);
  const mesh = uniform(plain);
  assert.ok(mesh.geometry.index!.count / 3 < 4600);
  for (const run of [0, .4, 1]) {
    plain.pose(.21, run, 0, false);
    plain.root.updateMatrixWorld(true);
    for (const side of ['left', 'right']) {
      const wrist = plain.root.getObjectByName(side + '.forearm')!.localToWorld(new Vector3(0, -.308, 0));
      const grip = plain.root.getObjectByName(side + '.grip')!.getWorldPosition(new Vector3());
      assert.ok(wrist.distanceTo(grip) < .001);
    }
  }
});

test('valley: reissued marksman skin keeps the original skeleton and one visible mesh', () => {
  const figure = makeSoldier('foe');
  const base = uniform(figure);
  figure.pose(.8, 1, 0, false);
  figure.root.position.set(22, 0, 31);
  figure.root.updateMatrixWorld(true);
  figure.issue('sniper');
  const scoped = uniform(figure);
  assert.ok(front(figure) > 1.15);
  assert.equal(base.skeleton, scoped.skeleton);
  assert.equal(base.visible, false);
  assert.equal(scoped.visible, true);
  const other = makeSoldier('foe');
  other.issue('sniper');
  assert.equal(uniform(other).geometry, scoped.geometry);
  assert.notEqual(uniform(other).skeleton, scoped.skeleton);
  figure.issue('sipahi');
  assert.equal(uniform(figure), base);
  assert.equal(scoped.visible, false);
  assert.equal(base.visible, true);
});
