import assert from 'node:assert/strict';
import { test } from 'node:test';
import { getBriefing } from '../../src/app/briefing.ts';
import { newSave } from '../../src/app/save.ts';
import { ENDLESS, missionById } from '../../src/core/data/missions.ts';

test('a briefing is available only for unlocked missions', () => {
  const save = newSave();
  assert.equal(getBriefing(save, 2), null);
  assert.equal(getBriefing(save, ENDLESS.id), null);
  assert.equal(getBriefing(save, 22), null);
  assert.equal(getBriefing(save, Number.NaN), null);

  const brief = getBriefing(save, 1);
  assert.equal(brief?.kind, 'mission');
  assert.equal(brief.mission, missionById(1));
  assert.equal(brief.stars, 0);
  assert.equal(brief.best, null);

  save.stars[1] = 1;
  assert.equal(getBriefing(save, 2)?.kind, 'mission');
});

test('story and Endless briefings show their own saved records', () => {
  const save = newSave();
  save.stars[1] = 3;
  save.stars[10] = 1;
  save.stars[ENDLESS.id] = 2;
  save.best[1] = { seconds: 180, kills: 300 };
  save.best[ENDLESS.id] = { seconds: 111, kills: 200 };
  save.endlessBest = 125.5;

  const brief = getBriefing(save, 1);
  assert.equal(brief?.kind, 'mission');
  assert.equal(brief.stars, 3);
  assert.deepEqual(brief.best, { seconds: 180, kills: 300 });

  const endless = getBriefing(save, ENDLESS.id);
  assert.deepEqual(endless, {
    kind: 'endless', mission: ENDLESS, hazards: [], endlessBest: 125.5, starCriteria: null, objective: { kind: 'endless' },
  });
});

test('star criteria use kills for fixed clocks and time for other objectives', () => {
  const save = newSave();
  save.stars[1] = 1;
  save.stars[5] = 1;
  const win = { kind: 'win' };

  assert.deepEqual(getBriefing(save, 1)?.starCriteria, [win, { kind: 'kills', kills: 280 }, { kind: 'damage', maxDamage: 40 }]);
  assert.deepEqual(getBriefing(save, 6)?.starCriteria, [win, { kind: 'kills', kills: 350 }, { kind: 'damage', maxDamage: 45 }]);
  assert.deepEqual(getBriefing(save, 2)?.starCriteria, [win, { kind: 'time', seconds: 300 }, { kind: 'damage', maxDamage: 45 }]);
});

test('mission objectives summarize the actual win and loss conditions', () => {
  const save = newSave();
  for (const id of [1, 2, 3, 5, 8, 9, 10, 13]) save.stars[id] = 1;

  assert.deepEqual(getBriefing(save, 1)?.objective, { kind: 'survive', seconds: 180 });
  assert.deepEqual(getBriefing(save, 2)?.objective, { kind: 'deliver', stopCount: 3, holdSeconds: 8 });
  assert.deepEqual(getBriefing(save, 3)?.objective, { kind: 'destroy', targetCount: 3 });
  assert.deepEqual(getBriefing(save, 4)?.objective, { kind: 'rescue', casualtyCount: 1, liftSeconds: 5 });
  assert.deepEqual(getBriefing(save, 6)?.objective, { kind: 'hold', seconds: 210, failAtLeaks: 12, graceSeconds: 4 });
  assert.deepEqual(getBriefing(save, 9)?.objective, { kind: 'climb' });
  assert.deepEqual(getBriefing(save, 10)?.objective, { kind: 'boss', targetCount: 1 });
  assert.deepEqual(getBriefing(save, 14)?.objective, { kind: 'rescue', casualtyCount: 2, liftSeconds: 5 });
});

test('briefings expose only the enabled map hazards', () => {
  const save = newSave();
  for (const id of [5, 10, 14, 17, 18]) save.stars[id] = 1;

  assert.deepEqual(getBriefing(save, 1)?.hazards, []);
  assert.deepEqual(getBriefing(save, 6)?.hazards, ['march']);
  assert.deepEqual(getBriefing(save, 15)?.hazards, ['night', 'shelling']);
  assert.deepEqual(getBriefing(save, 18)?.hazards, ['night', 'blizzard']);
  assert.deepEqual(getBriefing(save, 19)?.hazards, ['shelling', 'rockfall']);
});

test('a partial imported save cannot skip the Part 2 gate through a briefing', () => {
  const save = newSave();
  save.stars[13] = 1;
  assert.equal(getBriefing(save, 14), null);
  save.stars[10] = 1;
  assert.equal(getBriefing(save, 14)?.mission.id, 14);
});
