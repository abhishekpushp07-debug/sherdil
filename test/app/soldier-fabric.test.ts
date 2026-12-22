import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SkinnedMesh } from 'three';
import { makeSoldier } from '../../src/render/valley/soldier.ts';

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
