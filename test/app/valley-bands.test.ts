import assert from 'node:assert/strict';
import test from 'node:test';
import { Color, Group, SkinnedMesh } from 'three';
import { SAATHI_ORDER } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';
import { BAND } from '../../src/render/draw.ts';
import { cast } from '../../src/render/valley/cast.ts';
import { release } from '../../src/render/valley/release.ts';

function uniform(crowd: Group, name: string) {
  const mesh = crowd.getObjectByName(name)?.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  return mesh;
}

function bands(mesh: SkinnedMesh, colour: string) {
  const skin = mesh.geometry.getAttribute('skinIndex');
  const uv = mesh.geometry.getAttribute('uv'), rgb = mesh.geometry.getAttribute('color');
  const joints = new Set<string>(), tint = new Color(colour);
  for (let i = 0; i < rgb.count; i++) {
    if (uv.getX(i) < .875) continue;
    if (Math.abs(rgb.getX(i)-tint.r) > .00001 || Math.abs(rgb.getY(i)-tint.g) > .00001 ||
        Math.abs(rgb.getZ(i)-tint.b) > .00001) continue;
    joints.add(mesh.skeleton.bones[skin.getX(i)]!.name);
  }
  return [...joints].sort();
}

test('valley saathi wear their own woven bands across reordering and pooling', () => {
  const w = createWorld(missionById(1),11,expectedLoadout(1));
  const crowd = cast();
  const foe = spawn(w,'sipahi',{ x: 620, y: 960 },0,false);
  for (const kind of SAATHI_ORDER) w.saathi.push({ kind, pos: { ...w.p.pos }, cd: 0 });
  crowd.update(w);
  const enemy = uniform(crowd.root,'foe-'+foe.id);
  const meshes = w.saathi.map((ally,i) => {
    const mesh = uniform(crowd.root,'ally--'+(i+1));
    assert.deepEqual(bands(mesh,BAND[ally.kind]),['head','left.upperArm','right.upperArm']);
    assert.deepEqual(bands(enemy,BAND[ally.kind]),[]);
    assert.equal(mesh.material,enemy.material);
    assert.ok(mesh.geometry.index!.count/3 <= 3652);
    return mesh;
  });
  w.saathi.reverse();
  crowd.update(w);
  w.saathi.forEach((ally,i) => {
    const mesh = uniform(crowd.root,'ally--'+(i+1));
    assert.equal(mesh,meshes[SAATHI_ORDER.indexOf(ally.kind)]);
  });
  const last = w.saathi.pop()!;
  crowd.update(w);
  w.saathi.push(last);
  crowd.update(w);
  assert.equal(uniform(crowd.root,'ally--4'),meshes[0]);
  assert.equal(crowd.root.children.length,5);
  release(crowd.root);
});
