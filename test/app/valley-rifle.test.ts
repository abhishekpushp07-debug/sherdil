import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SkinnedMesh, Vector3 } from 'three';
import { makeSoldier } from '../../src/render/valley/soldier.ts';

function firearm() {
  const hero = makeSoldier('hero');
  const mesh = hero.root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  const rifle = mesh.skeleton.bones.findIndex(bone => bone.name === 'rifle');
  const pos = mesh.geometry.getAttribute('position'), skin = mesh.geometry.getAttribute('skinIndex');
  const points: Vector3[] = [];
  for (let i = 0; i < pos.count; i++) {
    if (skin.getX(i) !== rifle) continue;
    points.push(new Vector3().fromBufferAttribute(pos,i).applyMatrix4(mesh.skeleton.boneInverses[rifle]!));
  }
  const triangles = mesh.geometry.index!.count / 3;
  hero.dispose();
  return { points, triangles };
}

test('rifle detail: nine rounded ribs sit flush around the handguard without widening its grip', () => {
  const { points, triangles } = firearm();
  assert.ok(triangles <= 22468);
  const ribs = points.filter(p => Math.abs(Math.hypot(p.x, p.y - .006) - .035) < 1e-5);
  for (let i = 0; i < 9; i++) {
    const z = -.394 - .024 * i;
    for (const end of [z + .004, z - .004]) {
      const section = ribs.filter(p => Math.abs(p.z - end) < 1e-5);
      assert.ok(section.length >= 8 && section.every(p => Math.abs(p.x) <= .03501));
    }
  }
});

test('rifle detail: front and rear optical glass sit inside round raised rims on the same skin', () => {
  const { points, triangles } = firearm();
  assert.ok(triangles <= 22468);
  for (const [end, radius, glass] of [[.157, .030, .158], [.356, .034, .355]] as const) {
    const rim = points.filter(p => Math.abs(p.z + end) < 1e-5 && Math.abs(Math.hypot(p.x, p.y-.083) - radius) < 1e-5);
    const sectors = new Set(rim.map(p => Math.round(Math.atan2(p.x,p.y-.083)*6/Math.PI + 12) % 12));
    assert.equal(sectors.size,12);
    assert.ok(points.some(p => Math.hypot(p.x, p.y-.083, p.z + glass) < 1e-5));
  }
});
