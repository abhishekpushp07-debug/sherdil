import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { test } from 'node:test';
import music from '../../design/music.json' with { type: 'json' };
import {
  createEndlessController, endlessResult, endlessScore, endlessTrack, lobbyView, offerList, startEndless, submitEndless, trackChange, weeklyRank,
} from '../../src/app/endless.ts';
import { endMission, endlessOpen, loadoutForSave } from '../../src/app/progress.ts';
import { recordNow } from '../../src/app/revive.ts';
import { newSave } from '../../src/app/save.ts';
import { SCREENS } from '../../src/app/screens.ts';
import { summarize } from '../../src/app/summary.ts';
import { VIEW } from '../../src/core/data/arsenal.ts';
import { missionById } from '../../src/core/data/missions.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import { createWorld } from '../../src/core/sim.ts';
import { offlineNet, scriptedNet } from '../../src/platform/net.ts';
import { cardName } from '../../src/render/collection.ts';
import type { Ctx } from '../../src/render/primitives.ts';

test('endless: lobby shows best time and empty rank', () => {
  const save = newSave();
  assert.deepEqual(lobbyView(save, null), { bestTime: '–', rank: '–' });
  save.endlessBest = 125.9;
  assert.deepEqual(lobbyView(save, null), { bestTime: '2:05', rank: '–' });
  assert.deepEqual(lobbyView(save, 7), { bestTime: '2:05', rank: '7' });
});

test('endless: lobby screen keys exist', () => {
  for (const key of ['endless.best', 'endless.rank', 'endless.offer']) {
    assert.equal(STRINGS[key]?.length, 3);
    assert.ok(STRINGS[key]?.every(label => label.trim().length > 0), key);
  }
  const lobby = SCREENS.find(screen => screen.id === 'endless');
  assert.ok(lobby);
  assert.equal(lobby.elements.length, 5);
  for (const { x, y, w, h } of lobby.elements) {
    assert.ok(w > 0 && h > 0 && x >= 0 && y >= 0 && x + w <= VIEW.w && y + h <= VIEW.h);
  }
});

test('endless: lobby lists the unlocked loadout', () => {
  let save = newSave();
  const labels: string[] = [];
  const noop = () => {};
  const canvas = {
    beginPath: noop, moveTo: noop, lineTo: noop, rect: noop, roundRect: noop, stroke: noop, fill: noop,
    fillText: (label: string) => labels.push(label),
    measureText: (label: string) => ({ width: label.length * 10 }),
  } as unknown as Ctx;
  const lobby = createEndlessController({ getSave: () => save, t: key => STRINGS[key]?.[2] ?? key });
  lobby.draw?.(canvas, 0);
  assert.deepEqual(offerList(save), ['card.insas']);
  assert.ok(labels.includes(cardName(STRINGS['card.insas']![2])));
  assert.ok(!labels.includes(cardName(STRINGS['card.saathi.rifle']![2])));

  save = { ...save, stars: Object.fromEntries(Array.from({ length: 20 }, (_, index) => [index + 1, 3])) };
  labels.length = 0;
  lobby.draw?.(canvas, 0);
  const unlocked = offerList(save);
  assert.equal(unlocked.length, 14);
  assert.ok(unlocked.includes('card.jacket') && unlocked.includes('card.saathi.medic'));
  for (const key of unlocked) assert.ok(labels.includes(cardName(STRINGS[key]![2])), key);
});

test('endless: opens only after mission 10', () => {
  const save = newSave();
  assert.equal(endlessOpen(save), false);
  for (let mission = 1; mission < 10; mission++) save.stars[mission] = 3;
  assert.equal(endlessOpen(save), false);
  assert.equal(endlessOpen({ ...save, stars: { ...save.stars, 10: 1 } }), true);
});

test('endless: a run uses mission 21', () => {
  const save = { ...newSave(), stars: { 1: 2, 2: 2, 10: 1 } };
  assert.deepEqual(startEndless(save, 717), createWorld(missionById(21), 717, loadoutForSave(save)));
  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.match(main, /\bstartEndless\(save, next\.seed\)/);
});

test('endless: score is whole seconds survived', () => {
  const save = { ...newSave(), stars: { 10: 1 } };
  const world = startEndless(save, 3);
  world.tick = 2999;
  world.status = 'lost';
  assert.equal(endlessScore(world), 99);
  assert.equal(summarize(save, world).seconds, 99);
});

test('endless: result view marks a new best', () => {
  const save = { ...newSave(), endlessBest: 101 };
  assert.deepEqual(endlessResult(save, 102.9), { seconds: 102, bestSeconds: 102, newBest: true, coins: 51 });
  assert.deepEqual(endlessResult(save, 101), { seconds: 101, bestSeconds: 101, newBest: false, coins: 50 });
  assert.deepEqual(endlessResult(save, 99), { seconds: 99, bestSeconds: 101, newBest: false, coins: 49 });
});

test('endless: best time never goes down', () => {
  const save = newSave();
  const run = { mission: 21, won: false, stars: 0, seconds: 200, kills: 0 };
  const first = endMission(save, run, save.totals.byKind).save;
  const replay = endMission(first, { ...run, seconds: 100 }, save.totals.byKind).save;
  assert.equal(first.endlessBest, 200);
  assert.equal(replay.endlessBest, 200);
  assert.equal(replay.totals.runs, 2);
  assert.ok(!Object.hasOwn(replay.stars, 21));
});

test('endless: a finished run is saved once', () => {
  const world = startEndless(newSave(), 53);
  world.status = 'lost';
  assert.equal(recordNow(world, 'lose', false), true);
  assert.equal(recordNow(world, 'lose', true), false);
  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.equal([...main.matchAll(/\bendMission\(/g)].length, 1);
});

test('endless: run submits all-time and weekly', async () => {
  const net = scriptedNet({ submitScore: { kind: 'ok', data: true } });
  await submitEndless(net, 7201);
  assert.deepEqual(net.calls, [
    { name: 'submitScore', args: ['endless', 21, 7201] },
    { name: 'submitScore', args: ['endless_week', 21, 7201] },
  ]);
  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.match(main, /\brunRecorded = true;[^]*?\bsubmitEndless\(offlineNet, summary\.seconds\)/);
});

test('endless: offline boards show a dash', async () => {
  const refused = scriptedNet({ board: { kind: 'fail' } });
  const publicBoard = scriptedNet({ board: { kind: 'ok', rows: [{ place: 1, name: 'A', value: 45 }] } });
  const thrown = { board() { throw new Error('unavailable'); } };
  for (const net of [offlineNet, refused, thrown, publicBoard]) {
    assert.equal(lobbyView(newSave(), await weeklyRank(net, '2026-12-23')).rank, '–');
  }
  const request = { name: 'board', args: [{ board: 'endless_week', mission: 21, week: '2026-12-21', limit: 50 }] };
  assert.deepEqual(refused.calls, [request]);
  assert.deepEqual(publicBoard.calls, [request]);
  let draws = 0;
  const lobby = createEndlessController({ getSave: newSave, t: key => key, net: publicBoard, invalidate: () => draws++ });
  lobby.enter();
  lobby.leave();
  lobby.enter();
  await new Promise<void>(resolve => setImmediate(resolve));
  assert.equal(draws, 1);
});

test('endless: music changes with time', () => {
  const tracks = [endlessTrack(0, false), endlessTrack(179, false), endlessTrack(180, false), endlessTrack(1, true), endlessTrack(600, true)];
  assert.deepEqual(tracks, ['ladai', 'ladai', 'sarhad', 'commander', 'commander']);
  for (const track of tracks) assert.ok(music.some(row => row.name === track));
});

test('endless: track changes are reported once', () => {
  assert.equal(trackChange(null, 0, false), 'ladai');
  assert.equal(trackChange('ladai', 179, false), null);
  assert.equal(trackChange('ladai', 180, false), 'sarhad');
  assert.equal(trackChange('sarhad', 181, false), null);
  assert.equal(trackChange('sarhad', 420, true), 'commander');
  assert.equal(trackChange('commander', 421, true), null);
  assert.equal(trackChange('commander', 422, false), 'sarhad');
  const main = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.match(main, /\btrackChange\(lastEndlessTrack, endlessScore\(world\),/);
});
