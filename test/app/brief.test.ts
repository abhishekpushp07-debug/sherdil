import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createCanvas } from '@napi-rs/canvas';
import { MISSIONS, missionById } from '../../src/core/data/missions.ts';
import { planCache, planFit } from '../../src/render/plan.ts';
import { starGoals } from '../../src/app/brief.ts';
import { STRINGS } from '../../src/core/data/strings.ts';

test('brief: plan fits 500 by 560 for every mission', () => {
  assert.equal(MISSIONS.length, 20);
  for (const { id, size } of MISSIONS) {
    const { columns, scale, columnWidth, columnHeight, gap, left, top } = planFit(size, 500, 560);
    const span = columns * columnWidth + (columns - 1) * gap;
    assert.equal(columns, Math.ceil(size.h / 3200));
    assert.ok(scale > 0 && gap > 0);
    assert.equal(columnWidth, size.w * scale);
    assert.equal(columnHeight, Math.min(3200, size.h) * scale);
    assert.ok(left >= 0 && left + span <= 500, `mission ${id} horizontal bounds`);
    assert.ok(top >= 0 && top + columnHeight <= 560, `mission ${id} vertical bounds`);
    assert.ok(Math.abs(2 * left + span - 500) < 1e-8);
    assert.ok(Math.abs(2 * top + columnHeight - 560) < 1e-8);
  }
});

test('brief: plan cache draws once', () => {
  let made = 0;
  const labels: string[] = [];
  const cache = planCache((width, height) => {
    made++;
    const canvas = createCanvas(width, height);
    canvas.getContext('2d').fillText = (s) => { labels.push(s); };
    return canvas as unknown as HTMLCanvasElement;
  });
  assert.equal(made, 0);
  const mission = missionById(2);
  const first = cache.get(mission);
  assert.deepEqual([first.width, first.height], [500, 560]);
  assert.ok(labels.includes('1') && !labels.includes('500'), 'delivery stops without grid numbers');
  assert.notEqual(cache.get(missionById(10)), first);
  labels.length = 0;
  assert.equal(cache.get({ ...mission }), first);
  assert.deepEqual(labels, [], 'the existing plan was not redrawn');
  assert.equal(made, 2);
});

test('brief: star goals by mission kind', () => {
  const win = { kind: 'win' };
  assert.deepEqual(starGoals(missionById(1)), [win, { kind: 'kills', kills: 280 }, { kind: 'damage', maxDamage: 40 }]);
  assert.deepEqual(starGoals(missionById(3)), [win, { kind: 'time', seconds: 180 }, { kind: 'damage', maxDamage: 50 }]);
  assert.deepEqual(starGoals(missionById(6)), [win, { kind: 'kills', kills: 350 }, { kind: 'damage', maxDamage: 45 }]);
});

test('brief: strings exist in three languages', () => {
  for (const key of ['brief.star.kills', 'brief.star.time', 'brief.star.hp', 'brief.best.time', 'brief.best.kills', 'brief.earned']) {
    const row = STRINGS[key];
    assert.equal(row?.length, 3, key);
    assert.ok(row?.every(label => label.trim()), key);
  }
});
