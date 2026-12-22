import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Color, DirectionalLight, FogExp2, HemisphereLight, InstancedMesh, MeshLambertMaterial } from 'three';
import { loadoutFor, missionById } from '../../src/core/data/missions.ts';
import { createWorld } from '../../src/core/sim.ts';
import { atmosphere } from '../../src/render/valley/atmosphere.ts';
import { missionScene } from '../../src/render/valley/mission.ts';
import { establish } from '../../src/render/valley/portrait.ts';
import { release } from '../../src/render/valley/release.ts';

const image = { width: 1536, height: 1024 } as HTMLImageElement;

test('valley blizzard: cools the daylight and preserves sight falloff and flare colour', () => {
  const weather = atmosphere(image, false);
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

test('valley pines: title and missions share a depth-writing needle cutout without alpha-to-coverage', async t => {
  for (const [name, id] of [
    ['title'],
    ['clear daylight', 1],
    ['clear night', 5],
    ['day blizzard', 8],
    ['night blizzard', 18],
  ] as const) {
    await t.test(name, () => {
      const view = id === undefined ? establish(image)
        : missionScene(image, createWorld(missionById(id), 3, loadoutFor([], 0)));
      try {
        const pines = view.scene.getObjectByName('Valley pines');
        assert.ok(pines instanceof InstancedMesh && pines.material instanceof MeshLambertMaterial);
        const { material } = pines;
        assert.equal(material.alphaToCoverage, false);
        assert.equal(material.alphaTest, .25);
        assert.ok(material.map);
        assert.equal(material.transparent, false);
        assert.equal(material.depthWrite, true);
      } finally {
        view.dispose();
        release(view.scene);
      }
    });
  }
});
