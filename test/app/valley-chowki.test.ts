import { createCanvas } from '@napi-rs/canvas';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { SkinnedMesh, Vector3 } from 'three';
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

test('chowki camera: keep the entire helmet below the wallet through a full turn and zoom', () => {
  const atlas = Object.assign(createCanvas(48,32),{ naturalWidth:48, naturalHeight:32 });
  Object.defineProperty(globalThis,'document',{ configurable:true, value:{ createElement: () => createCanvas(16,16) } });
  try {
    const view = chowki(atlas as unknown as HTMLImageElement);
    const { scene,camera } = view;
    const original = camera.projectionMatrix.clone();
    const head = scene.getObjectByName('head')!;
    for (const t of [0,.25,.5,.75,1]) {
      view.focus(t);
      camera.updateMatrixWorld();
      for (let i=0; i<72; i++) {
        view.advance(i*.29,i*Math.PI/36);
        scene.updateMatrixWorld(true);
        for (const x of [-.13,.13]) for (const z of [-.11,.11]) for (const y of [.04,.275]) {
          const projected = head.localToWorld(new Vector3(x,y,z)).project(camera);
          const row = 640*(1-projected.y);
          assert.ok(row>80 && row<536 && Math.abs(projected.x)<.94, 'frame '+i+' at '+t+' row '+row);
        }
      }
    }
    view.focus(0);
    assert.deepEqual(camera.projectionMatrix,original);
    assert.equal(camera.position.y,1.5);
    view.dispose();
    release(scene);
  } finally {
    Reflect.deleteProperty(globalThis,'document');
  }
});

test('chowki inspection: only a live scene can turn and each fresh visit restores the full figure', () => {
  const save = newSave();
  const zooms: number[] = [];
  let live = false;
  const home = createHomeController({
    getSave: () => save, today: () => '2026-12-22', t: key => key, getPressed: () => undefined,
    update() {}, portrait(_c,_seconds,_angle,_look,zoom) { zooms.push(zoom); return true; },
    live: () => live, reduced: () => true, dismiss() {},
  });
  const {c} = fakeCanvas();
  home.enter();
  assert.equal(home.inspect.key('i',10),false);
  home.draw(c,20);
  live = true;
  home.draw(c,30);
  assert.ok(home.inspect.key('i',35));
  home.draw(c,40);
  home.ask(true);
  assert.equal(home.inspect.key('i',45),false);
  home.ask(false);
  home.leave();
  home.enter();
  home.draw(c,50);
  assert.deepEqual(zooms,[0,0,1,0]);
});
