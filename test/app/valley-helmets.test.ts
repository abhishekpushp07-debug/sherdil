import assert from 'node:assert/strict';
import { test } from 'node:test';
import { Group, SkinnedMesh } from 'three';
import { DEFAULT_LOOK, type HelmetId } from '../../src/render/look.ts';
import { release } from '../../src/render/valley/release.ts';
import { makePlayerSoldier, makeSaathi } from '../../src/render/valley/soldier.ts';

const helmets: HelmetId[] = ['standard', 'net', 'snowcover', 'goggles', 'stripe', 'gold'];

function uniform(root: Group, actor: ReturnType<typeof makePlayerSoldier>) {
  root.add(actor.root);
  const mesh = actor.root.getObjectByName('uniform');
  assert.ok(mesh instanceof SkinnedMesh);
  return mesh;
}

test('valley helmets: cache each worn cover by helmet, uniform and squad band', () => {
  const root = new Group();
  for (const band of [undefined, '#5fadb2']) {
    const wear = (helmet?: HelmetId, body = DEFAULT_LOOK.body) => {
      const look = helmet ? { ...DEFAULT_LOOK, body, helmet } : undefined;
      return uniform(root, band ? makeSaathi(band, look) : makePlayerSoldier(look));
    };
    const baseline = wear();
    assert.equal(wear('standard').geometry, baseline.geometry);
    const patterns = new Set();
    for (const helmet of helmets) {
      const worn = wear(helmet);
      assert.equal(worn.material, baseline.material);
      assert.equal(worn.geometry, wear(helmet).geometry);
      assert.notEqual(worn.geometry, wear(helmet, '#545448').geometry);
      if (band) assert.notEqual(worn.geometry, uniform(root, makeSaathi('#a37652', { ...DEFAULT_LOOK, helmet })).geometry);
      patterns.add(worn.geometry);
    }
    assert.equal(patterns.size, helmets.length);
  }
  release(root);
});
