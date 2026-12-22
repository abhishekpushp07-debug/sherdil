import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Color, SkinnedMesh, Vector3 } from 'three';
import { DEFAULT_LOOK } from '../../src/render/look.ts';
import { release } from '../../src/render/valley/release.ts';
import { soldierArmour } from '../../src/render/valley/soldier-armour.ts';
import { makePlayerSoldier } from '../../src/render/valley/soldier.ts';

function face(armour = false) {
  const { root } = makePlayerSoldier(DEFAULT_LOOK);
  if (armour) soldierArmour(root)({ helmet: 1, jacket: 1, dawai: 0 });
  const mesh = root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  const g = mesh.geometry, joint = mesh.skeleton.bones.findIndex(b => b.name === 'head');
  const position = g.getAttribute('position'), color = g.getAttribute('color');
  const uv = g.getAttribute('uv'), skin = g.getAttribute('skinIndex');
  const points = [];
  for (let i = 0; i < position.count; i++) if (skin.getX(i) === joint) {
    const p = new Vector3().fromBufferAttribute(position,i).applyMatrix4(mesh.skeleton.boneInverses[joint]!);
    const tint = new Color().fromBufferAttribute(color,i);
    points.push({ x: p.x, y: p.y, z: p.z, tint, u: uv.getX(i) });
  }
  assert.ok(g.index!.count / 3 <= 22736);
  release(root);
  return points;
}

test('soldier face: one curved visor with a broken skyline survives the armour fit', () => {
  for (const armoured of [false, true]) {
    const sky = face(armoured).filter(p => p.y > .11 && p.y < .158 && p.z < -.065
      && p.u === 0 && p.tint.b > .18 && p.tint.b > p.tint.r);
    assert.ok(sky.some(p => Math.abs(p.x) < .001 && p.z < -.13));
    for (const side of [-1,1]) assert.ok(sky.some(p => side*p.x > .08 && p.z > -.108));
    assert.ok(new Set(sky.map(p => Math.round(1000*p.y))).size >= 6);
  }
});
