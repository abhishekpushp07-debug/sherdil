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
