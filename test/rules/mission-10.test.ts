import { test } from 'node:test';
import { missionById } from '../../src/core/data/missions.ts';
import { assertClearWeather, assertFirstArrivals, assertMapFair, assertMissionRecord, assertMissionSchedule, assertMissionStrings, worldWithoutWaves } from './mission-world.ts';
import assert from 'node:assert/strict';
import { hurtEnemy } from '../../src/core/combat.ts';

const mission = missionById(10);

test('m10: record matches design', () => assertMissionRecord(mission));

test('m10: map is fair', () => assertMapFair(mission));

test('m10: goal', () => {
  const w = worldWithoutWaves(mission);
  const boss = w.enemies.find(({ kind, target }) => kind === 'boss' && target);
  assert.ok(boss);
  const bunkers = w.enemies.filter(({ kind, hp }) => kind === 'bunker' && hp > 0);
  assert.ok(bunkers.length > 0);
  const hp = boss.hp;
  hurtEnemy(w, boss, 500);
  assert.equal(boss.hp, hp);
  for (const bunker of bunkers) bunker.hp = 0;
  hurtEnemy(w, boss, 500);
  assert.equal(boss.hp, hp - 500);
});

test('m10: weather', () => assertClearWeather(mission));

test('m10: first arrivals', () => assertFirstArrivals(mission));

test('m10: crates and radio', () => assertMissionSchedule(mission, [['gussa', 60], ['hawai', 150], ['tiranga', 240], ['gussa', 300]], [1, 200]));

test('m10: strings', () => assertMissionStrings(mission.id));
