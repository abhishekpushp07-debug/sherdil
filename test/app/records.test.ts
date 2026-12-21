import assert from 'node:assert/strict';
import { test } from 'node:test';
import { campaignRecords } from '../../src/app/records.ts';
import { migrate, newSave } from '../../src/app/save.ts';
import { ENDLESS, MISSIONS } from '../../src/core/data/missions.ts';

test('records: campaign starts with zero progress and unknown personal records', () => {
  const view = campaignRecords(newSave());
  assert.deepEqual(
    { stars: view.stars, missionsWon: view.missionsWon, maxStars: view.maxStars, missionCount: view.missionCount },
    { stars: 0, missionsWon: 0, maxStars: 60, missionCount: 20 },
  );
  assert.deepEqual(view.chapters.map(({ part, missionsWon, missionCount }) => ({ part, missionsWon, missionCount })), [
    { part: 1, missionsWon: 0, missionCount: 10 },
    { part: 2, missionsWon: 0, missionCount: 10 },
  ]);
  assert.deepEqual(view.chapters[0]?.missions.slice(0, 2), [
    { id: 1, stars: 0, unlocked: true, bestSeconds: null, bestKills: null },
    { id: 2, stars: 0, unlocked: false, bestSeconds: null, bestKills: null },
  ]);
});

test('records: campaign preserves migrated stars and excludes out-of-range ids', () => {
  const save = migrate({ stars: { 1: 1, 2: 2, 10: 3, [ENDLESS.id]: 2, 70: 3 }, blood: true, lang: 0 });
  assert.ok(save);
  const view = campaignRecords(save);
  assert.equal(view.stars, 6);
  assert.equal(view.missionsWon, 3);
  assert.deepEqual(view.chapters[0]?.missions[1], {
    id: 2, stars: 2, unlocked: true, bestSeconds: null, bestKills: null,
  });
  assert.equal(view.chapters[1]?.missions[0]?.unlocked, true);
  assert.ok(view.chapters.flatMap(({ missions }) => missions).every(({ id }) => id < ENDLESS.id));
});

test('records: campaign counts full chapters and distinguishes unknown time from zero kills', () => {
  const save = newSave();
  for (const { id } of MISSIONS) save.stars[id] = 3;
  save.best[1] = { seconds: 180, kills: 30 };
  save.best[2] = { seconds: 0, kills: 0 };
  const view = campaignRecords(save);
  assert.equal(view.stars, view.maxStars);
  assert.equal(view.missionsWon, view.missionCount);
  for (const { stars, maxStars, missionsWon, missionCount } of view.chapters) {
    assert.equal(stars, maxStars);
    assert.equal(missionsWon, missionCount);
  }
  assert.deepEqual(view.chapters[0]?.missions.slice(0, 2), [
    { id: 1, stars: 3, unlocked: true, bestSeconds: 180, bestKills: 30 },
    { id: 2, stars: 3, unlocked: true, bestSeconds: null, bestKills: 0 },
  ]);
});
