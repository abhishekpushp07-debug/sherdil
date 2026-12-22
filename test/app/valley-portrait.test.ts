import assert from 'node:assert/strict';
import test from 'node:test';
import { establish } from '../../src/render/valley/portrait.ts';
import { release } from '../../src/render/valley/release.ts';

test('portrait: the opening move settles, keeps the boots fixed and does not accumulate pose offsets', () => {
  const view = establish({ width: 1536, height: 1024 } as HTMLImageElement);
  const position = view.figure.root.position.clone();
  const foot = view.figure.root.getObjectByName('right.foot')!;
  const head = view.figure.root.getObjectByName('head')!;
  const pose = () => {
    view.figure.root.updateMatrixWorld(true);
    return [view.camera.position.toArray(), head.matrixWorld.toArray(), foot.matrixWorld.toArray()];
  };
  assert.equal(view.advance(0), true);
  const first = pose();
  assert.equal(view.advance(1.2), true);
  const moving = pose();
  assert.notDeepEqual(moving[0], first[0]);
  assert.notDeepEqual(moving[1], first[1]);
  assert.deepEqual(moving[2], first[2]);
  view.advance(1.2);
  assert.deepEqual(pose(), moving);
  assert.equal(view.advance(4), false);
  const end = pose();
  assert.equal(view.advance(30), false);
  assert.deepEqual(pose(), end);
  assert.deepEqual(view.figure.root.position, position);
  view.dispose();
  release(view.scene);
});

test('portrait: the title wears the selected kit without changing the camera move', async () => {
  const { lookFor } = await import('../../src/render/look.ts');
  const { SkinnedMesh } = await import('three');
  const { makePlayerSoldier } = await import('../../src/render/valley/soldier.ts');
  const image = { width: 1536, height: 1024 } as HTMLImageElement;
  const look = lookFor({ uniform: 'patch', gun: 'sand', helmet: 'stripe' });
  const portrait = establish(image,look);
  const patrol = makePlayerSoldier(look);
  const skin = patrol.root.getObjectByName('uniform'), hero = portrait.figure.root.getObjectByName('uniform');
  assert.ok(skin instanceof SkinnedMesh && hero instanceof SkinnedMesh);
  assert.equal(hero.geometry,skin.geometry);
  portrait.advance(Infinity);
  assert.deepEqual(portrait.camera.position.toArray(),[14,1.04,8]);
  portrait.scene.add(patrol.root);
  portrait.dispose();
  release(portrait.scene);
});
