import { createCanvas } from '@napi-rs/canvas';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SkinnedMesh } from 'three';
import { createHomeController } from '../../src/app/home.ts';
import { newSave } from '../../src/app/save.ts';
import { DEFAULT_LOOK, lookFor } from '../../src/render/look.ts';
import { chowki } from '../../src/render/valley/chowki.ts';
import { release } from '../../src/render/valley/release.ts';
import { makePlayerSoldier } from '../../src/render/valley/soldier.ts';
import { fakeCanvas } from './fake-canvas.ts';

test('chowki: re-entering after a kit change supplies one complete look for the whole turn', () => {
  const save = newSave();
  const looks: unknown[] = [];
  const controller = createHomeController({
    getSave: () => save, today: () => '2026-12-22', t: key => key, getPressed: () => undefined,
    update() {}, portrait(_c, _seconds, _angle, look) { looks.push(look); return true; },
    reduced: () => false, dismiss() {},
  });
  const { c } = fakeCanvas();
  controller.enter();
  controller.draw(c,0);
  assert.deepEqual(looks[0],DEFAULT_LOOK);
  controller.leave();
  save.wearing = { uniform: 'patch', helmet: 'goggles', gun: 'blue' };
  controller.enter();
  controller.draw(c,800);
  controller.draw(c,1900);
  assert.deepEqual(looks[1],lookFor(save.wearing));
  assert.equal(looks[1],looks[2]);
});

test('chowki: the sentry shares the field skin through the idle pose and gaze', () => {
  const atlas = Object.assign(createCanvas(48,32), { naturalWidth: 48, naturalHeight: 32 });
  Object.defineProperty(globalThis,'document',{ configurable:true, value:{ createElement: () => createCanvas(16,16) } });
  try {
    const look = lookFor({ uniform: 'snow', helmet: 'goggles', gun: 'blue' });
    const view = chowki(atlas as unknown as HTMLImageElement,look);
    const field = makePlayerSoldier(look);
    const sentry = view.scene.getObjectByName('uniform'), skin = field.root.getObjectByName('uniform');
    assert.ok(sentry instanceof SkinnedMesh && skin instanceof SkinnedMesh);
    const bone = view.scene.getObjectByName('head')!;
    view.advance(0,0);
    const start = bone.quaternion.clone();
    view.advance(1.3,0);
    assert.ok(start.angleTo(bone.quaternion) > .2);
    assert.equal(sentry.geometry,skin.geometry);
    assert.equal(sentry.material,skin.material);
    view.scene.add(field.root);
    view.dispose();
    release(view.scene);
  } finally {
    Reflect.deleteProperty(globalThis,'document');
  }
});
