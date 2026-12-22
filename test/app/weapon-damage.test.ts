import assert from 'node:assert/strict';
import { test } from 'node:test';
import { fireWeapons, updateBlasts, updateSaathi, updateShots } from '../../src/core/combat.ts';
import { WEAPONS } from '../../src/core/data/arsenal.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { updatePickups } from '../../src/core/goals.ts';
import { createWorld } from '../../src/core/sim.ts';

const fresh = () => createWorld(missionById(1), 1999, expectedLoadout(1));
const zero = { insas: 0, lmg: 0, sniper: 0, grenade: 0, mortar: 0, bofors: 0, bayonet: 0 };

test('stats: a new world has zero damage per weapon', () => {
  const a = fresh(), b = fresh();
  a.stats.byWeapon.insas = 1;
  assert.deepEqual(b.stats.byWeapon, zero);
});

test('stats: bullet damage counts for its weapon', () => {
  for (const id of ['insas', 'lmg'] as const) {
    const w = fresh();
    w.p.weapons.insas = 0;
    w.p.weapons[id] = 1;
    spawn(w, 'bunker', { x: w.p.pos.x + 80, y: w.p.pos.y }, Math.PI, false);
    fireWeapons(w);
    assert.ok(w.shots.length > 0 && w.shots.every(shot => shot.src === id));
    assert.deepEqual(w.stats.byWeapon, zero);
    w.p.weapons[id] = 0;
    for (let tick = 0; tick < 6; tick++) updateShots(w);
    const damage = w.stats.damageDealt;
    assert.ok(damage > 0 && damage < WEAPONS[id].levels[0]!.damage, 'front armour applies first');
    assert.deepEqual(w.stats.byWeapon, { ...zero, [id]: damage });
  }
});

test('stats: blast, rail and blade damage count', () => {
  for (const id of ['grenade', 'mortar', 'bofors', 'sniper', 'bayonet'] as const) {
    const w = fresh();
    w.p.weapons.insas = 0;
    w.p.weapons[id] = 1;
    spawn(w, 'sipahi', { x: w.p.pos.x + 58, y: w.p.pos.y }, 0, false);
    fireWeapons(w);
    if (w.blasts.length) {
      assert.deepEqual(w.stats.byWeapon, zero);
      for (let tick = 0; tick < 90 && w.blasts.length; tick++) updateBlasts(w);
    }
    assert.equal(w.stats.damageDealt, WEAPONS[id].levels[0]!.damage, id);
    assert.deepEqual(w.stats.byWeapon, { ...zero, [id]: w.stats.damageDealt });
  }
});

test('stats: saathi and air strike add no weapon damage', () => {
  for (const kind of ['rifle', 'marksman'] as const) {
    const w = fresh();
    spawn(w, 'bunker', { x: w.p.pos.x + 120, y: w.p.pos.y }, 0, false);
    w.saathi.push({ kind, pos: { ...w.p.pos }, cd: 0 });
    updateSaathi(w);
    assert.ok(w.shots.every(shot => shot.src === undefined));
    for (let tick = 0; tick < 8; tick++) updateShots(w);
    const helper = w.stats.damageDealt;
    assert.ok(helper > 0);
    assert.deepEqual(w.stats.byWeapon, zero);

    w.pickups.push({ kind: 'hawai', pos: { ...w.p.pos }, value: 0 });
    updatePickups(w);
    for (let tick = 0; tick < 45 && w.blasts.length; tick++) updateBlasts(w);
    assert.ok(w.stats.damageDealt > helper);
    assert.deepEqual(w.stats.byWeapon, zero);
  }
});
