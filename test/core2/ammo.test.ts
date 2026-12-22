import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import type { Cal } from '../../src/core2/ammo.ts';
import { WEAPONS2 } from '../../src/core2/data/weapons.ts';
import type { WeaponId2 } from '../../src/core2/data/weapons.ts';

test('ammo: seven calibres match the table', async () => {
  const { CALIBRES } = await import('../../src/core2/ammo.ts');
  const design = JSON.parse(readFileSync(new URL('../../design2/ammo.json', import.meta.url), 'utf8')) as {
    calibres: Record<string, { weight: number; carry: number }>;
  };
  const ids: Cal[] = ['9mm', '5.56', '7.62', '12b', '.338', '40mm', '84mm'];

  assert.deepEqual(Object.keys(CALIBRES).sort(), ids.sort());
  assert.deepEqual(CALIBRES, design.calibres);
  assert.equal(WEAPONS2.khukri.cal, null);
  const gunCalibres = new Set(Object.values(WEAPONS2).flatMap(({ cal }) => cal === null ? [] : [cal]));
  assert.deepEqual([...gunCalibres].sort(), ids);
});

test('ammo: a weapon takes only its calibre', async () => {
  const { accepts, calOf } = await import('../../src/core2/ammo.ts');
  const weapons = JSON.parse(readFileSync(new URL('../../design2/weapons.json', import.meta.url), 'utf8')) as
    { id: WeaponId2; cal: Cal | null }[];
  const { calibres } = JSON.parse(readFileSync(new URL('../../design2/ammo.json', import.meta.url), 'utf8')) as {
    calibres: Record<Cal, unknown>;
  };
  const ids = Object.keys(calibres) as Cal[];
  assert.deepEqual(Object.keys(WEAPONS2).sort(), weapons.map(({ id }) => id).sort());
  assert.equal(weapons.length, 12);
  assert.equal(ids.length, 7);

  for (const { id, cal: expected } of weapons) {
    assert.equal(calOf(id), expected, id);
    for (const cal of ids) {
      assert.equal(accepts(id, cal), expected === cal, `${id} and ${cal}`);
    }
  }
  assert.equal(calOf('khukri'), null);
  // @ts-expect-error A string outside Cal is not an ammunition calibre.
  assert.equal(accepts('pistol', 'not-a-calibre'), false);
});

test('ammo: reserve stops at the carry limit', async () => {
  const { addAmmo, CALIBRES } = await import('../../src/core2/ammo.ts');
  const { range } = await import('../../src/core2/scenarios/range.ts');
  const { createWorld2 } = await import('../../src/core2/world.ts');
  const { soldier } = createWorld2(range(), 7);
  const { ammo } = soldier;
  assert.ok(ammo);
  assert.deepEqual(ammo, { '9mm': 26, '5.56': 90, '7.62': 0, '12b': 0, '.338': 0, '40mm': 0, '84mm': 0 });

  assert.equal(addAmmo(soldier, '5.56', 10), 0);
  assert.equal(ammo['5.56'], 100);
  assert.equal(addAmmo(soldier, '5.56', 200), 150);
  assert.equal(ammo['5.56'], 150);
  assert.equal(addAmmo(soldier, '5.56', 1), 1);
  assert.equal(ammo['5.56'], 150);
  assert.equal(ammo['9mm'], 26);

  const before = { ...ammo };
  for (const bad of [-1, 0.5, NaN, Infinity, -Infinity, Number.MAX_SAFE_INTEGER + 1]) {
    assert.throws(() => addAmmo(soldier, '9mm', bad), RangeError);
    assert.deepEqual(ammo, before);
  }

  const uninitialized = createWorld2(range(), 7).soldier;
  delete uninitialized.ammo;
  assert.equal(addAmmo(uninitialized, '9mm', 0), 0);
  assert.equal(uninitialized.ammo, undefined);
  const expectedCaps = {
    '9mm': 120, '5.56': 150, '7.62': 150, '12b': 30, '.338': 20, '40mm': 4, '84mm': 2,
  } satisfies Record<Cal, number>;
  const ids = Object.keys(expectedCaps) as Cal[];
  assert.equal(addAmmo(uninitialized, '84mm', 1), 0);
  assert.deepEqual(uninitialized.ammo, { '9mm': 0, '5.56': 0, '7.62': 0, '12b': 0, '.338': 0, '40mm': 0, '84mm': 1 });
  for (const cal of ids) {
    const bare = createWorld2(range(), 7).soldier;
    delete bare.ammo;
    const limit = expectedCaps[cal];
    assert.equal(CALIBRES[cal].carry, limit);
    assert.equal(addAmmo(bare, cal, Number.MAX_SAFE_INTEGER), Number.MAX_SAFE_INTEGER - limit, cal);
    assert.equal(bare.ammo?.[cal], limit, cal);
  }
  assert.deepEqual(ammo, before);
});

test('ammo: base capacity and reserve weight follow the design', async () => {
  const { ammoWeight, CALIBRES } = await import('../../src/core2/ammo.ts');
  const { BASE_CARRY_CAPACITY2 } = await import('../../src/core2/data/index.ts');
  const { range } = await import('../../src/core2/scenarios/range.ts');
  const { createWorld2 } = await import('../../src/core2/world.ts');
  const { gear } = JSON.parse(readFileSync(new URL('../../design2/gear.json', import.meta.url), 'utf8')) as {
    gear: { id: string; effect: string }[];
  };
  const capacity = gear.find(({ id }) => id === 'pack1')?.effect.match(/\((\d+) without a pack\)/)?.[1];
  assert.equal(BASE_CARRY_CAPACITY2, Number(capacity));
  assert.equal(BASE_CARRY_CAPACITY2, 75);

  const { soldier } = createWorld2(range(), 7);
  assert.ok(soldier.gun);
  const loaded = { ...soldier, gun: { ...soldier.gun, id: 'lmg' as const, mag: 100 } };
  delete loaded.ammo;
  assert.equal(ammoWeight(loaded), 0);
  assert.equal(loaded.ammo, undefined);

  const empty = { '9mm': 0, '5.56': 0, '7.62': 0, '12b': 0, '.338': 0, '40mm': 0, '84mm': 0 };
  for (const cal of Object.keys(empty) as Cal[]) {
    assert.ok(Number.isInteger(CALIBRES[cal].weight * 10), cal);
    soldier.ammo = { ...empty, [cal]: 1 };
    assert.equal(ammoWeight(soldier), CALIBRES[cal].weight, cal);
  }

  soldier.ammo = Object.freeze({ '84mm': 1, '40mm': 1, '.338': 1, '12b': 1, '7.62': 1, '5.56': 1, '9mm': 1 });
  const before = structuredClone(soldier);
  assert.equal(ammoWeight(soldier), 32.1);
  assert.equal(ammoWeight({ ...loaded, ammo: soldier.ammo }), 32.1);
  assert.deepEqual(soldier, before);
  assert.equal(ammoWeight({ ...soldier, ammo: { ...empty, '9mm': 1, '7.62': 1, '12b': 1 } }), 2.1);
});

test('ammo: rounds weigh on the load', async () => {
  const { NEUTRAL } = await import('../../src/core2/bot2.ts');
  const { range } = await import('../../src/core2/scenarios/range.ts');
  const { step2 } = await import('../../src/core2/step.ts');
  const { createWorld2 } = await import('../../src/core2/world.ts');
  const scenario = { ...range(), cover: [], foes: [] };
  const sprint = { ...NEUTRAL, mx: 1, sprint: true, holdFire: true };
  const world = createWorld2(scenario, 7);
  const { soldier } = world;
  const ammo = { '9mm': 0, '5.56': 100, '7.62': 0, '12b': 0, '.338': 0, '40mm': 0, '84mm': 0 };
  soldier.ammo = ammo;

  for (const [rounds, roundedLoad, cost] of [[100, 0.67, 12], [120, 0.8, 12], [122, 0.81, 15], [130, 0.87, 15]] as const) {
    ammo['5.56'] = rounds;
    soldier.stamina = 100;
    step2(world, sprint);
    assert.equal(soldier.gait, 'sprint');
    assert.equal(soldier.load, (rounds * 0.5) / 75);
    assert.equal(Math.round((soldier.load ?? NaN) * 100) / 100, roundedLoad);
    assert.ok(Math.abs((soldier.stamina ?? NaN) - (100 - cost / 30)) < 1e-10);
    for (let tick = 1; tick < 30; tick++) step2(world, sprint);
    assert.ok(Math.abs((soldier.stamina ?? NaN) - (100 - cost)) < 1e-10);
    assert.equal(ammo['5.56'], rounds);
  }
  assert.equal(world.tick, 120);
  delete soldier.ammo;
  step2(world, NEUTRAL);
  assert.equal(soldier.load, 0);
});
