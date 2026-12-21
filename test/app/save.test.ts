import assert from 'node:assert/strict';
import { test } from 'node:test';
import { migrate, newSave, type Save } from '../../src/app/save.ts';

test('fresh v1 profiles contain all defaults and no personal details', () => {
  const save: Save = newSave();
  assert.deepEqual(save, {
    v: 1, playerId: null, lang: 0, blood: true, sound: true, music: true, vibrate: true,
    birthYear: null, adsPersonal: false, stars: {}, best: {}, endlessBest: 0, coins: 0,
    totals: {
      runs: 0, wins: 0, kills: 0, seconds: 0,
      byKind: { sipahi: 0, tez: 0, bhaari: 0, bunker: 0, sniper: 0, top: 0, drone: 0, boss: 0 },
    },
    owned: { uniforms: ['default'], guns: ['default'], helmets: ['default'] },
    wearing: { uniform: 'default', gun: 'default', helmet: 'default' },
    medals: {}, daily: { lastDay: null, streakDay: 0, claims: 0 }, seen: [],
    cloudVersion: 0, updatedAt: '1970-01-01T00:00:00.000Z',
  });
});

test('new profiles never share mutable progress, inventory or settings', () => {
  const a = newSave(), b = newSave();
  const untouched = structuredClone(b);
  a.stars[1] = 2;
  a.best[1] = { seconds: 31, kills: 8 };
  a.totals.runs++;
  a.totals.byKind.sipahi++;
  a.owned.uniforms.push('uniform');
  a.owned.guns.push('gun');
  a.owned.helmets.push('helmet');
  a.wearing.gun = 'gun';
  a.medals.first = '2026-01-01';
  a.daily.claims++;
  a.seen.push('tutorial');
  a.sound = false;
  assert.deepEqual(b, untouched);
});

const prototype = { stars: { 1: 0, 2: 3, 11: 2 }, blood: false, lang: 2 };

test('prototype and v0 migrate one step without mutating or sharing old data', () => {
  for (const input of [prototype, { ...prototype, v: 0 }]) {
    const before = structuredClone(input);
    const save = migrate(input);
    assert.ok(save);
    assert.deepEqual(save, { ...newSave(), ...prototype });
    assert.deepEqual(save, migrate(input));
    save.stars[1] = 3;
    assert.deepEqual(input, before);
  }
  assert.deepEqual(migrate({ stars: {}, blood: true, lang: 0 }), newSave());
});

test('migration rejects incomplete or unrecognized formats and invalid settings', () => {
  for (const bad of [
    null, [], {}, { stars: {} }, { ...prototype, v: null }, { ...prototype, v: 1 },
    { ...prototype, v: '0' }, { ...prototype, lang: 3 }, { ...prototype, lang: '2' },
    { ...prototype, blood: 1 }, { ...prototype, coins: 25 },
  ]) assert.equal(migrate(bad), null);
});

test('migration validates all stars before accepting progress', () => {
  for (const stars of [
    [], null, '3', { 1: -1 }, { 1: 2.5 }, { 1: 4 }, { 1: '2' }, { 0: 1 },
    { bad: 1 }, { '01': 2 }, { '1e1': 1 }, { '9007199254740992': 3 },
  ]) assert.equal(migrate({ ...prototype, stars }), null);
});
