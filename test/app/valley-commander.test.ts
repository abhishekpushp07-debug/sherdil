import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SkinnedMesh, type Object3D } from 'three';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';
import { cast } from '../../src/render/valley/cast.ts';
import { release } from '../../src/render/valley/release.ts';

function uniform(root: Object3D) {
  const mesh = root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  const visible: SkinnedMesh[] = [];
  root.traverseVisible(child => {
    if (child instanceof SkinnedMesh) visible.push(child);
  });
  assert.equal(visible.length, 1);
  assert.equal(visible[0], mesh);
  return mesh;
}

function dress(mesh: SkinnedMesh) {
  const head = mesh.skeleton.bones.findIndex(bone => bone.name === 'head');
  const chest = mesh.skeleton.bones.findIndex(bone => bone.name === 'chest');
  const skin = mesh.geometry.getAttribute('skinIndex'), pos = mesh.geometry.getAttribute('position');
  const color = mesh.geometry.getAttribute('color');
  const details = new Set<string>();
  for (let i = 0; i < pos.count; i++) {
    const r = color.getX(i), g = color.getY(i), b = color.getZ(i);
    if (skin.getX(i) === head && pos.getY(i) > 1.75 && r > .25 && r > g*3) details.add('russet cap');
    if (skin.getX(i) === chest && pos.getY(i) > 1.55 && r > .45 && g > .25 && b < g*.5) {
      if (pos.getX(i) < -.15) details.add('left bar');
      if (pos.getX(i) > .15) details.add('right bar');
    }
  }
  return details;
}

test('valley: reusing a Commander rig restores the regular heavy kit and keeps one visible skin', () => {
  const world = createWorld(missionById(10), 47, expectedLoadout(10));
  const boss = world.enemies.find(e => e.kind === 'boss')!;
  world.p.pos = { x: boss.pos.x, y: boss.pos.y + 100 };
  const actors = cast();
  actors.update(world);
  const root = actors.root.getObjectByName('heavy-' + boss.id)!;
  const commander = uniform(root);
  assert.ok(commander.geometry.index!.count / 3 <= 3672);
  assert.deepEqual(dress(commander), new Set(['russet cap', 'left bar', 'right bar']));
  boss.hp = 0;
  const regular = spawn(world, 'bhaari', boss.pos, 0, false);
  actors.update(world);
  assert.equal(actors.root.getObjectByName('heavy-' + regular.id), root);
  const heavy = uniform(root);
  assert.ok(heavy.geometry !== commander.geometry);
  assert.equal(dress(heavy).size, 0);
  assert.equal(heavy.material, commander.material);
  assert.equal(heavy.skeleton, commander.skeleton);
  assert.equal(root.scale.x, 1);
  regular.hp = 0;
  boss.hp = 1;
  actors.update(world);
  assert.equal(uniform(root), commander);
  assert.equal(root.scale.x, 1.14);
  let retired = 0;
  for (const skin of [heavy, commander]) skin.geometry.addEventListener('dispose', () => retired++);
  release(actors.root);
  assert.equal(retired, 2);
});
