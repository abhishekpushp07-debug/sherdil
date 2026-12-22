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
