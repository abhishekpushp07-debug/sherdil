import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SkinnedMesh, Vector3 } from 'three';
import { DEFAULT_LOOK } from '../../src/render/look.ts';
import { release } from '../../src/render/valley/release.ts';
import { soldierArmour } from '../../src/render/valley/soldier-armour.ts';
import { makePlayerSoldier } from '../../src/render/valley/soldier.ts';

function front(armour: boolean) {
  const { root } = makePlayerSoldier(DEFAULT_LOOK);
  if (armour) soldierArmour(root)({ helmet: 1, jacket: 1, dawai: 0 });
  const mesh = root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  assert.ok(mesh.geometry.index!.count/3 <= 22736);
  assert.equal(mesh.geometry.groups.length,0);
  const joints = mesh.geometry.getAttribute('skinIndex');
  const xyz = mesh.geometry.getAttribute('position'), uv = mesh.geometry.getAttribute('uv');
  const chest = mesh.skeleton.bones.findIndex(b => b.name === 'chest');
  const points = [];
  for (let i = 0; i < joints.count; i++) if (joints.getX(i) === chest) {
    const p = new Vector3().fromBufferAttribute(xyz,i).applyMatrix4(mesh.skeleton.boneInverses[chest]!);
    if (p.z < -.1) points.push({ x: p.x, y: p.y, z: p.z, u: uv.getX(i) });
  }
  release(root);
  return points;
}

test('soldier carrier: webbing folds around both shoulder adjusters', () => {
  for (const armoured of [false,true]) {
    const points = front(armoured);
    for (const side of [-1,1]) {
      const clip = points.filter(p => p.x*side > .076 && p.x*side < .166 && p.y > .271 && p.y < .33);
      const web = clip.filter(p => p.u > .875 && p.y > .292 && p.y < .311);
      assert.ok(web.some(p => p.z < -.17) && web.some(p => p.z > -.158));
      const metal = clip.filter(p => p.u === 0 && p.z < -.16);
      assert.ok(metal.some(p => p.y > .318) && metal.some(p => p.y < .285));
      assert.ok(metal.some(p => p.y > .296 && p.y < .31));
    }
  }
});

test('soldier carrier: each of three curved pocket flaps has a web tab and a snap', () => {
  for (const armoured of [false,true]) {
    const points = front(armoured);
    for (const x of [-.092,0,.092]) {
      const pocket = points.filter(p => Math.abs(p.x-x) < .02 && p.y > .11 && p.y < .25);
      assert.ok(pocket.some(p => p.y > .22 && p.u > .5 && p.u < .875 && p.z < -.177));
      assert.ok(pocket.some(p => p.z < -.204 && p.u > .875));
      assert.ok(pocket.some(p => p.z < -.202 && p.u === 0 && p.y < .15));
    }
  }
});

test('soldier carrier: two woven chest straps meet in a recessed quick release', () => {
  for (const armour of [false,true]) {
    const points = front(armour).filter(p => p.y > .308 && p.y < .366 && p.z < -.145);
    const buckle = points.filter(p => Math.abs(p.x) < .032 && p.u === 0);
    assert.ok(buckle.some(p => p.z < -.173));
    assert.ok(buckle.some(p => p.z > -.166));
    for (const side of [-1,1]) {
      const strap = points.filter(p => p.u > .875 && p.x*side > 0);
      assert.ok(strap.some(p => p.x*side < .04 && p.z < -.157));
      assert.ok(strap.some(p => p.x*side > .104));
    }
  }
});

test('soldier carrier: stitched breast panel gathers under the harness', () => {
  for (const armour of [false,true]) {
    const bib = front(armour).filter(p => Math.abs(p.x) < .09 && p.u > .5 && p.u < .875
      && p.z < -.125 && p.y > .25 && p.y < .4);
    assert.ok(bib.some(p => p.y < .29 && p.z < -.153));
    assert.ok(bib.some(p => p.y > .36));
    assert.ok(new Set(bib.map(p => Math.round(p.u*512))).size >= 5);
  }
});
