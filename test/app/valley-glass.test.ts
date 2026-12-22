import assert from 'node:assert/strict';
import { test } from 'node:test';
import { ShaderLib, SkinnedMesh, MeshStandardMaterial, type WebGLRenderer } from 'three';
import { makeSoldier } from '../../src/render/valley/soldier.ts';
import { release } from '../../src/render/valley/release.ts';

test('valley glass: only the continuous player visor occupies the optical UV strip', () => {
  for (const role of ['hero', 'ally', 'heavy', 'foe'] as const) {
    const { root } = makeSoldier(role);
    const mesh = root.getObjectByName('uniform');
    assert.ok(mesh instanceof SkinnedMesh && !Array.isArray(mesh.material));
    const joint = mesh.skeleton.bones.findIndex(bone => bone.name === 'head');
    const uv = mesh.geometry.getAttribute('uv'), bones = mesh.geometry.getAttribute('skinIndex');
    let tagged = 0;
    for (let i = 0; i < uv.count; i++) if (uv.getY(i) < -7.5) {
      assert.equal(uv.getX(i), 0);
      assert.ok(uv.getY(i) >= -9 && uv.getY(i) <= -8);
      assert.equal(bones.getX(i), joint);
      tagged++;
    }
    assert.equal(tagged, role === 'hero' ? 21 * 15 : 0);
    release(root);
  }
});

test('valley glass: the visor uses world reflection and scene light in the shared clothing draw', () => {
  const { root } = makeSoldier('hero');
  const mesh = root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh && mesh.material instanceof MeshStandardMaterial);
  const shader = { fragmentShader: ShaderLib.standard.fragmentShader } as Parameters<MeshStandardMaterial['onBeforeCompile']>[0];
  mesh.material.onBeforeCompile(shader, {} as WebGLRenderer);
  const { fragmentShader: code } = shader;
  assert.ok(code.includes('reflect(-eye, nonPerturbedNormal)'));
  assert.ok(code.includes('dot(irradiance,'));
  assert.ok(code.indexOf('float lensH') > code.indexOf('#include <roughnessmap_fragment>'));
  assert.ok(code.indexOf('if (glass > 0.)') < code.indexOf('#include <opaque_fragment>'));
  assert.equal(mesh.material.envMap, null);
  release(root);
});

test('valley glass: smooth cylindrical wrap stays continuous across the raised nose and seals', () => {
  const { root } = makeSoldier('hero');
  const mesh = root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  const normal = mesh.geometry.getAttribute('normal'), uv = mesh.geometry.getAttribute('uv');
  const rows = new Map<number, number[]>();
  for (let i = 0; i < uv.count; i++) {
    const h = -8 - uv.getY(i);
    if (h <= .09 || h >= .92) continue;
    const line = rows.get(h) ?? [];
    const x = normal.getX(i), y = normal.getY(i), z = normal.getZ(i);
    assert.ok(z < -.2 && Math.abs(Math.hypot(x,y,z)-1) < .0001);
    assert.ok(Math.abs(y/z + .29*(2*h-1)) < .00001);
    line.push(x);
    rows.set(h, line);
  }
  assert.ok(rows.size >= 9);
  for (const row of rows.values()) {
    assert.equal(row.length, 21);
    for (let i = 1; i < row.length; i++) {
      assert.ok(row[i]! > row[i-1]! && row[i]!-row[i-1]! < .14);
    }
  }
  release(root);
});

test('valley glass: scope coating is masked to the two recessed discs and follows scene lighting', () => {
  const {root} = makeSoldier('hero');
  const mesh = root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh && mesh.material instanceof MeshStandardMaterial);
  const shader = { fragmentShader: ShaderLib.standard.fragmentShader } as Parameters<MeshStandardMaterial['onBeforeCompile']>[0];
  mesh.material.onBeforeCompile(shader,{} as WebGLRenderer);
  const code = shader.fragmentShader;
  assert.ok(code.includes('float opticRadius = -vMapUv.y - 4.'));
  assert.ok(code.includes('if (scopeGlass > 0.)'));
  assert.ok(code.includes('reflect(-sightEye,nonPerturbedNormal)'));
  assert.ok(code.includes('film*skyLight'));
  assert.equal(code.split('#include <opaque_fragment>').length,2);
  release(root);
});
