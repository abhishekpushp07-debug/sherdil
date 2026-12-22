import assert from 'node:assert/strict';
import { test } from 'node:test';
import { defaultFireMode2, WEAPONS2, type WeaponId2 } from '../../src/core2/data/weapons.ts';
import { range } from '../../src/core2/scenarios/range.ts';
import type { Gun2 } from '../../src/core2/types.ts';
import { createWorld2 } from '../../src/core2/world.ts';

test('slots: two long, one sidearm, one khukri', async () => {
  const { putGun, selectSlot } = await import('../../src/core2/slots.ts');
  const makeGun = (id: WeaponId2, mag: number): Gun2 => {
    const mode = defaultFireMode2(id);
    assert.ok(mode);
    return { id, mode, mag, bloom: 0, cooldown: 0 };
  };

  const { soldier } = createWorld2(range(), 7);
  const { gun: insas, stowed } = soldier;
  assert.ok(insas && stowed?.side);
  const pistol = stowed.side;
  assert.equal(soldier.hand, 'long0');
  assert.equal(insas.id, 'insas');
  assert.equal(insas.mag, 20);
  assert.equal(pistol.id, 'pistol');
  assert.equal(pistol.mag, 13);
  assert.equal(stowed.long0, null);
  assert.equal(stowed.long1, null);
  assert.equal(stowed.khukri, null);

  const emptyLong = structuredClone(soldier);
  assert.equal(putGun(soldier, makeGun('pistol', 3)), false);
  assert.equal(putGun(soldier, { ...insas, id: 'khukri' }), false);
  assert.equal(putGun(soldier, insas), false);
  assert.equal(selectSlot(soldier, 'long1'), false);
  assert.deepEqual(soldier, emptyLong);

  insas.mag = 11;
  pistol.mag = 5;
  assert.equal(WEAPONS2.dmr.weight, 34);
  const donor = makeGun('dmr', 0);
  assert.equal(putGun(soldier, donor), true);
  const dmr = soldier.stowed?.long1;
  assert.ok(dmr);
  assert.deepEqual(dmr, donor);
  assert.notEqual(dmr, donor);
  donor.mag = 9;
  assert.equal(dmr.mag, 0);
  assert.equal(soldier.heavy, true);

  const full = structuredClone(soldier);
  assert.equal(putGun(soldier, makeGun('ak', 2)), false);
  assert.deepEqual(soldier, full);

  assert.equal(selectSlot(soldier, 'long1'), true);
  assert.equal(soldier.hand, 'long1');
  assert.equal(soldier.gun, dmr);
  assert.equal(stowed.long1, null);
  assert.equal(stowed.long0, insas);
  dmr.mag = 4;

  assert.equal(selectSlot(soldier, 'khukri'), true);
  assert.equal(soldier.hand, 'khukri');
  assert.equal(soldier.gun, null);
  assert.equal(stowed.khukri, null);
  assert.equal(stowed.long1, dmr);
  assert.equal(dmr.mag, 4);
  assert.equal(soldier.heavy, true);

  assert.equal(selectSlot(soldier, 'side'), true);
  assert.equal(soldier.gun, pistol);
  assert.equal(pistol.mag, 5);
  assert.equal(stowed.side, null);
  assert.equal(selectSlot(soldier, 'long0'), true);
  assert.equal(soldier.gun, insas);
  assert.equal(insas.mag, 11);
  assert.equal(stowed.long0, null);
  assert.equal(stowed.side, pistol);
  assert.equal(stowed.long1, dmr);

  const light = createWorld2(range(), 7).soldier;
  assert.ok(light.stowed);
  light.stowed.side = null;
  assert.equal(putGun(light, makeGun('pistol', 2)), true);
  assert.equal(light.stowed.long1, null);
  assert.deepEqual(light.stowed.side, makeGun('pistol', 2));
  assert.equal(putGun(light, makeGun('ak', 7)), true);
  assert.equal(light.heavy, false);
  const mmg = createWorld2(range(), 7).soldier;
  assert.equal(putGun(mmg, makeGun('lmg', 92)), true);
  assert.equal(mmg.stowed?.long1?.mag, 92);
  assert.equal(mmg.heavy, true);
});

test('slots: swap time follows weight', async () => {
  const { swapSeconds, swapTicks } = await import('../../src/core2/slots.ts');
  assert.equal(WEAPONS2.pistol.weight, 8);
  assert.equal(WEAPONS2.rocket.weight, 60);
  assert.equal(swapSeconds(8), 0.4);
  assert.equal(swapSeconds(60), 0.9);
  assert.equal(swapSeconds(7.99), 0.4);
  assert.equal(swapSeconds(60.01), 0.9);
  assert.equal(swapSeconds(34), 0.65);
  assert.equal(swapSeconds(WEAPONS2.khukri.weight), 0.4);
  assert.ok(Math.abs(swapSeconds(WEAPONS2.lmg.weight) - 0.8519230769230769) < 1e-12);

  const expectedTicks = {
    khukri: 12, pistol: 12, smg: 15, shotgun: 16, insas: 18, ak: 18,
    carbine: 17, lmg: 26, dmr: 20, sniper: 22, ubgl: 14, rocket: 27,
  } satisfies Record<WeaponId2, number>;
  for (const id of Object.keys(expectedTicks) as WeaponId2[]) {
    assert.equal(swapTicks(id), expectedTicks[id], id);
  }
});
