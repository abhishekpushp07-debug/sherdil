import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Color, DirectionalLight, FogExp2, HemisphereLight, Mesh, MeshLambertMaterial } from 'three';
import { missionById } from '../../src/core/data/missions.ts';
import { atmosphere } from '../../src/render/valley/atmosphere.ts';
import { makeLandscape } from '../../src/render/valley/landscape.ts';
import { release } from '../../src/render/valley/release.ts';

test('valley blizzard: cools the daylight and preserves sight falloff and flare colour', () => {
  const weather = atmosphere({ width: 1536, height: 1024 } as HTMLImageElement, false);
  const { scene } = weather;
  const pos = { x: 748, y: 1050 };
  const fog = scene.fog;
  const sky = scene.children.find(item => item instanceof HemisphereLight);
  const sun = scene.children.find(item => item instanceof DirectionalLight && item.castShadow);
  assert.ok(fog instanceof FogExp2 && sky instanceof HemisphereLight && sun instanceof DirectionalLight);
  const objects = scene.children.length;

  weather.light(pos, 300, false, 0, true);
  assert.equal(scene.children.length, objects);
  assert.ok(sun.color.b > sun.color.r && sky.groundColor.b > sky.groundColor.r);
  assert.equal(fog.density, .83 / (14 + 300 / 20));

  weather.light(pos, 10000, false);
  assert.equal(sun.color.getHex(), 0xffe0ba);
  assert.equal(sky.groundColor.getHex(), 0x978675);
  assert.equal(fog.density, .0041);

  weather.light(pos, 280, true, 0, true);
  const night = scene.background;
  assert.ok(night instanceof Color && night.b > night.r);
  assert.equal(scene.getObjectByName('Moonlit pass'), undefined);
  assert.equal(fog.density, .83 / (14 + 280 / 20));

  weather.light(pos, 560, true, 1, true, 280);
  assert.equal(sun.color.getHex(), 0xffd59c);
  assert.equal(sky.groundColor.getHex(), 0x978675);
  assert.equal(fog.density, .83 / (14 + 560 / 20));
  assert.equal(scene.children.length, objects);
  weather.dispose();
});

test('valley blizzard: removes coverage speckles from storm pines only', () => {
  for (const id of [1, 8, 18]) {
    const valley = makeLandscape(34, 38, [], missionById(id).modifiers);
    const pines = valley.getObjectByName('Valley pines');
    assert.ok(pines instanceof Mesh && pines.material instanceof MeshLambertMaterial);
    assert.equal(pines.material.alphaToCoverage, id === 1);
    release(valley);
  }
});
