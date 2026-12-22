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

test('rifle glass: the near and far optical faces have independent radial coordinates', () => {
  const figure = makeSoldier('hero');
  const mesh = figure.root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  const bone = mesh.skeleton.bones.findIndex(b=>b.name==='rifle');
  const uv = mesh.geometry.getAttribute('uv'), skin = mesh.geometry.getAttribute('skinIndex');
  const positions = mesh.geometry.getAttribute('position');
  const radii = new Set<number>(), poles = new Set<number>();
  for (let i=0;i<uv.count;i++) {
    const v=uv.getY(i);
    if (v> -4 || v< -5) continue;
    assert.equal(skin.getX(i),bone);
    assert.equal(uv.getX(i),0);
    const p = new Vector3().fromBufferAttribute(positions,i).applyMatrix4(mesh.skeleton.boneInverses[bone]!);
    if (v === -4) poles.add(Math.round(-1000*p.z));
    if (v> -5 && v< -4) radii.add(Math.round(1000*Math.hypot(p.x,p.y-.083)));
  }
  assert.deepEqual([...poles],[158,355]);
  assert.deepEqual([...radii],[24,26]);
});

test('rifle finish: worn enamel is confined to the player receiver, barrel and hard fittings', () => {
  for (const role of ['hero','ally','foe'] as const) {
    const figure = makeSoldier(role);
    const mesh = figure.root.getObjectByName('uniform');
    assert.ok(mesh instanceof SkinnedMesh);
    const bone = mesh.skeleton.bones.findIndex(b=>b.name==='rifle');
    const uv = mesh.geometry.getAttribute('uv'), skin = mesh.geometry.getAttribute('skinIndex');
    let ends = 0, body = 0;
    for (let i=0; i<uv.count; i++) {
      if (uv.getY(i)>-2 || uv.getY(i)<-3) continue;
      assert.equal(skin.getX(i),bone);
      assert.equal(uv.getX(i),0);
      if (uv.getY(i)<-2.6) ends++;
      else body++;
    }
    if (role==='hero') assert.ok(ends>30 && body>ends);
    else assert.equal(ends+body,0);
  }
});

test('rifle finish: the leading end has a shaded recess inside a continuous rim', () => {
  const {points,triangles} = firearm();
  assert.ok(triangles<=22468);
  const end = Math.min(...points.map(p=>p.z));
  const lip = points.filter(p=>Math.abs(p.z-end)<.00001);
  assert.ok(lip.length>=16);
  const radii = new Set(lip.map(p=>Math.round(1000*Math.hypot(p.x,p.y))));
  assert.deepEqual([...radii].sort((a,b)=>a-b),[11,20]);
  assert.ok(points.some(p=>Math.hypot(p.x,p.y,p.z-end-.018)<.00001));
});
