import assert from 'node:assert/strict';
import { test } from 'node:test';
import { newSave, type Save } from '../../src/app/save.ts';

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
