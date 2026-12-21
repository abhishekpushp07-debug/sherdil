import assert from 'node:assert/strict';
import { test } from 'node:test';
import { InstancedMesh, Matrix4, Mesh, Vector3 } from 'three';
import { missionById } from '../../src/core/data/missions.ts';
import { valleyCamera, follow } from '../../src/render/valley/camera.ts';
import { missionCover } from '../../src/render/valley/cover.ts';

test('foreground post clears the soldier, then recovers depth and opacity on either side', () => {
  const cover = missionCover(missionById(1));
  const camera = valleyCamera();
  const post = cover.root.getObjectByName('Damaged timber guard post');
  assert.ok(post instanceof Mesh && !Array.isArray(post.material));
  for (const [x, y, blocked] of [[700, 940, false], [700, 707, true], [580, 707, false],
    [700, 550, false], [700, 700, true], [700, 920, false]] as const) {
    const p = { x, y };
    follow(camera, p);
    cover.update(p, camera.position);
    assert.equal(post.material.transparent, blocked);
    assert.equal(post.material.depthWrite, !blocked);
    assert.equal(post.material.opacity, blocked ? 0.2 : 1);
  }
});

test('perimeter follows the narrow bridge boundaries and leaves the interior clear', () => {
  const posts = missionCover(missionById(6)).root.getObjectByName('Route boundary');
  assert.ok(posts instanceof InstancedMesh);
  const mat = new Matrix4();
  for (let i = 0; i < posts.count; i++) {
    posts.getMatrixAt(i, mat);
    const { x, z } = new Vector3().setFromMatrixPosition(mat);
    assert.ok(x === 0 || z === 0 || x === 23 || z === 85);
    assert.ok(x >= 0 && x <= 23 && z >= 0 && z <= 85);
  }
});
