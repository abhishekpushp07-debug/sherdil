import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Color, SkinnedMesh, Vector3 } from 'three';
import { DEFAULT_LOOK } from '../../src/render/look.ts';
import { release } from '../../src/render/valley/release.ts';
import { soldierArmour } from '../../src/render/valley/soldier-armour.ts';
import { canvasU } from '../../src/render/valley/soldier-fabric.ts';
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

test('soldier face: both visor ends fasten to a woven strap beneath the rim', () => {
  for (const armoured of [true, false]) {
    const points = face(armoured);
    for (const s of [-1,1]) {
      const temple = points.filter(p => s*p.x > .091 && p.y > .109 && p.y < .15 && p.z < -.03);
      const strap = temple.filter(p => p.u > .875 && p.u < 1);
      assert.ok(strap.some(p => p.z < -.062));
      assert.ok(strap.some(p => p.z > -.054));
      assert.ok(temple.some(p => s*p.x > .103 && Math.abs(p.z+.071) < .004 && p.u === 0));
    }
  }
});

test('soldier face: winter canvas follows a projecting nose, chin and tucked jaw', () => {
  const cloth = face().filter(p => p.u > .5 && p.u < .875 && p.z < -.078);
  const central = cloth.filter(p => Math.abs(p.x) < .002);
  const depth = (h: number) => -Math.min(...central.filter(p => Math.abs(p.y-h)<.004).map(p => p.z));
  assert.ok(depth(.1) >= .133 && depth(.1) < .14);
  assert.ok(depth(.1) - depth(.077) > .01);
  assert.ok(depth(.036) - depth(.007) > .012);
  assert.ok(depth(.036) < depth(.1) - .012);
  assert.ok(cloth.filter(p => p.y > .08 && Math.abs(p.x) > .03).every(p => p.z > -.127));
});

test('soldier face: helmet webbing wraps under the chin with two strap slides', () => {
  const points = face();
  for (const s of [-1,1]) {
    const side = points.filter(p => p.x*s > .02 && p.z < -.034 && p.y > 0 && p.y < .11);
    const strap = side.filter(p => p.u > .875);
    assert.ok(strap.some(p => p.y < .019 && p.z < -.084 && p.x*s < .046));
    assert.ok(strap.some(p => p.y > .094 && p.x*s > .089));
    const slide = side.filter(p => p.u === 0 && p.y > .045 && p.y < .073 && p.x*s > .06
      && p.z < -.065 && p.z > -.105 && p.tint.r > .12);
    assert.ok(slide.some(p => p.y < .055));
    assert.ok(slide.some(p => p.y > .063));
  }
});

test('soldier face: the stitched canvas seam follows the middle of the gaiter', () => {
  const centre = face().filter(p => Math.abs(p.x) < .002 && p.z < -.085 && p.u > .5 && p.u < .875);
  const seam = centre.filter(p => Math.abs(p.u-canvasU(.5)) < .0001);
  assert.ok(seam.some(p => p.y > .095 && p.y < .105));
  assert.ok(seam.some(p => p.y > .03 && p.y < .04));
  assert.ok(seam.some(p => p.y < 0));
});
