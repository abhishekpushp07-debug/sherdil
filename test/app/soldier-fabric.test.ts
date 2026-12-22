import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SkinnedMesh, Vector3 } from 'three';
import { makeSaathi, makeSoldier } from '../../src/render/valley/soldier.ts';

test('soldier: helmet and pack use the shared fabric atlas within the existing mesh budgets', () => {
  for (const [role, triangles] of [['hero', 22_736], ['ally', 3652], ['foe', 3440], ['heavy', 3672]] as const) {
    const actor = makeSoldier(role);
    const mesh = actor.root.getObjectByName('uniform');
    assert.ok(mesh instanceof SkinnedMesh && !Array.isArray(mesh.material));
    assert.ok(mesh.geometry.index && mesh.geometry.index.count <= triangles*3);
    const map = mesh.material.map;
    assert.equal(mesh.material.bumpMap, map);
    assert.deepEqual([map.image.width, map.image.height], [512, 256]);
    if (role === 'hero') {
      const uv = mesh.geometry.getAttribute('uv'), joints = mesh.geometry.getAttribute('skinIndex');
      for (const name of ['head', 'chest']) {
        const joint = mesh.skeleton.bones.findIndex(bone => bone.name === name);
        const panels = new Set<string>();
        for (let i = 0; i < uv.count; i++) {
          if (joints.getX(i) !== joint || uv.getX(i) === 0) continue;
          const x = uv.getX(i)*512;
          panels.add(x < 256 ? 'cloth' : x < 448 ? 'canvas' : 'webbing');
        }
        assert.deepEqual(panels, new Set(['cloth', 'canvas', 'webbing']));
      }
    }
    actor.dispose();
  }
});

test('soldier: textured boots plant their tread on both gait pivots', () => {
  const actor = makeSoldier('hero');
  const mesh = actor.root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  const pos = mesh.geometry.getAttribute('position');
  const uv = mesh.geometry.getAttribute('uv');
  const joints = mesh.geometry.getAttribute('skinIndex');
  const local = new Vector3();
  for (const name of ['left.foot', 'right.foot']) {
    const foot = mesh.skeleton.bones.findIndex(bone => bone.name === name);
    const contact = new Set<number>();
    let leather = false, cuff = false;
    for (let i = 0; i < pos.count; i++) {
      if (joints.getX(i) !== foot) continue;
      local.fromBufferAttribute(pos, i).applyMatrix4(mesh.skeleton.boneInverses[foot]!);
      assert.ok(local.y >= -.080001);
      if (local.y < -.079999) contact.add(Math.round(1000*local.z));
      if (local.y > 0 && uv.getX(i) > .5 && uv.getX(i) < .875) leather = true;
      if (local.y > .1 && uv.getX(i) > .875) cuff = true;
    }
    assert.equal(Math.min(...contact), -216);
    assert.equal(Math.max(...contact), 86);
    assert.ok(contact.size > 8 && leather && cuff);
  }
  actor.dispose();
});

test('soldier: saathi packs wrap the bedroll and lower pocket within the same skin', () => {
  const actor = makeSaathi('#ffffff');
  const mesh = actor.root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  const geometry = mesh.geometry, index = geometry.index!;
  assert.ok(index.count / 3 <= 3652);
  const pos = geometry.getAttribute('position'), uv = geometry.getAttribute('uv');
  const skin = geometry.getAttribute('skinIndex');
  const chest = mesh.skeleton.bones.findIndex(joint => joint.name === 'chest');
  const a = new Vector3(), b = new Vector3(), c = new Vector3();
  const panels = new Set<string>();
  for (let i = 0; i < pos.count; i++) {
    if (skin.getX(i) !== chest || uv.getX(i) < .5) continue;
    a.fromBufferAttribute(pos,i).applyMatrix4(mesh.skeleton.boneInverses[chest]!);
    const weave = uv.getX(i) > .875 ? 'webbing' : 'canvas';
    if (a.y > .35 && a.z > .2) panels.add('roll ' + weave);
    if (a.y < .15 && a.z > .33) panels.add('pocket ' + weave);
  }
  assert.deepEqual(panels,new Set(['roll canvas','roll webbing','pocket canvas','pocket webbing']));
  for (let i = 0; i < index.count; i += 3) {
    a.fromBufferAttribute(pos,index.getX(i));
    b.fromBufferAttribute(pos,index.getX(i+1));
    c.fromBufferAttribute(pos,index.getX(i+2));
    assert.ok(b.sub(a).cross(c.sub(a)).lengthSq() > 0,'No zero-area faces at closed ends');
  }
  actor.dispose();
});
