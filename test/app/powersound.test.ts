import assert from 'node:assert/strict';
import { test } from 'node:test';
import recipes from '../../design/sfx.json' with { type: 'json' };
import { pickupSound } from '../../src/audio/sfx.ts';
import type { PickupKind } from '../../src/core/types.ts';

test('sound: pickup kinds', () => {
  const expected = {
    gussa: 'gussa', tiranga: 'tiranga', hawai: 'plane', roshni: 'flare',
    dawai: 'pickup', goli: 'pickup', josh: 'josh',
  } satisfies Record<PickupKind, string>;
  for (const kind of Object.keys(expected) as PickupKind[]) {
    const name = pickupSound(kind);
    assert.equal(name, expected[kind]);
    assert.ok(recipes.some(row => row.name === name), name);
  }
});
