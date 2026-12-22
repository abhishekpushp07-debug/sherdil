import assert from 'node:assert/strict';
import test from 'node:test';
import { ClampToEdgeWrapping, FogExp2, Texture } from 'three';
import { atmosphere } from '../../src/render/valley/atmosphere.ts';

test('valley: daylight preserves distant ridge contrast without weakening storm visibility', () => {
  const sky = atmosphere({ width: 1536, height: 1024 } as HTMLImageElement, false);
  const pos = { x: 500, y: 5850 };
  sky.light(pos, 10000, false);
  const { fog, background } = sky.scene;
  assert.ok(fog instanceof FogExp2 && background instanceof Texture);
  const transmission = (metres: number) => Math.exp(-((fog.density * metres) ** 2));
  assert.ok(transmission(220) > .35, 'distant rock relief should not be a solid fog colour');
  assert.ok(transmission(420) < .15, 'soften the far clipping plane');
  assert.equal(background.wrapT, ClampToEdgeWrapping);
  sky.light(pos, 220, false);
  assert.ok(transmission(90) < .01);
  assert.notEqual(sky.scene.background, background);
  sky.light(pos, 10000, false);
  assert.equal(sky.scene.background, background);
  sky.dispose();
});

test('valley: the sky fills the frame above the same peaks on the first clear day', () => {
  const w = 1536, h = 1024, pos = { x: 700, y: 940 };
  let x = 0, y = 0, paints = 0;
  const ctx = {
    drawImage(_: unknown, dx: number, dy: number) { x = dx; y = dy; paints++; },
    save() {}, transform() {}, restore() {}, fillRect() {},
    createLinearGradient: () => ({ addColorStop() {} }),
  };
  const canvas = { width: 0, height: 0, getContext: () => ctx };
  const image = {
    naturalWidth: w, naturalHeight: h, ownerDocument: { createElement: () => canvas },
  } as unknown as HTMLImageElement;
  const portrait = atmosphere(image, true);
  portrait.light(pos, 10000, false);
  portrait.dispose();

  const sky = atmosphere(image, false);
  const plate = sky.scene.background;
  assert.ok(plate instanceof Texture);
  const original = plate.repeat.clone(), offset = plate.offset.clone();
  sky.light(pos, 10000, true);
  sky.light(pos, 220, false);
  assert.equal(paints, 0);
  sky.light(pos, 10000, false);
  assert.equal(sky.scene.background, plate);
  assert.equal(plate.image, canvas);
  assert.ok(canvas.width * canvas.height <= w * h);
  assert.ok(plate.offset.y + plate.repeat.y <= 1);
  for (const v of [.6, .7, .85]) {
    const source = (1 - offset.y - v * original.y) * h;
    const target: number = (1 - plate.offset.y - v * plate.repeat.y) * canvas.height - y;
    assert.ok(Math.abs(source - target) < 1e-6);
  }
  assert.ok(Math.abs(offset.x * w - (plate.offset.x * canvas.width - x)) < 1e-6);
  const count = paints;
  sky.light(pos, 10000, false);
  assert.equal(paints, count);
  sky.dispose();
  assert.equal(canvas.width, 0);
});
