import { loopFrame, loopNew } from '../../src/app/loop.ts';
import { readFileSync } from 'node:fs';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { newSave } from '../../src/app/save.ts';
import { timeScale, tutSeen, tutStart, tutStep, type PromptTrigger } from '../../src/app/tutorial.ts';
import { expectedLoadout, missionById } from '../../src/core/data/missions.ts';
import { spawn } from '../../src/core/foes.ts';
import { createWorld } from '../../src/core/sim.ts';
import type { Blast, Shot } from '../../src/core/types.ts';

function tutorialWorld(mission = 1) {
  return createWorld(missionById(mission), 42, expectedLoadout(mission));
}

test('tutorial: nothing shows when no trigger is true', () => {
  const world = tutorialWorld(2);
  const start = tutStart([]);
  const next = tutStep(start, world, false, 0);
  assert.equal(next, start);
  assert.equal(next.active, null);
});

test('tutorial: a seen prompt never shows again', () => {
  const world = tutorialWorld();
  const triggers: readonly PromptTrigger[] = [{ id: 'tut.move', seconds: 3, when: () => true }];
  assert.equal(tutStep(tutStart([]), world, false, 0, triggers).active, 'tut.move');
  const seen = tutStart(['tut.move', 'some.other.seen.id']);
  assert.equal(tutStep(seen, world, false, 0, triggers), seen);
});

test('tutorial: only one prompt shows at a time', () => {
  const world = tutorialWorld();
  const triggers: readonly PromptTrigger[] = [
    { id: 'tut.red', seconds: 3, when: () => true },
    { id: 'tut.move', seconds: 3, when: () => true },
  ];
  const first = tutStep(tutStart([]), world, false, 0, triggers);
  assert.equal(first.active, 'tut.red');
  assert.equal(tutStep(first, world, false, 0, triggers.slice(1)).active, 'tut.red');
  assert.ok(!first.seen.includes('tut.move'));
});

test('tutorial: a timed prompt leaves after its time', () => {
  const world = tutorialWorld();
  const triggers: readonly PromptTrigger[] = [{ id: 'tut.red', seconds: 3, when: () => true }];
  const start = tutStep(tutStart([]), world, false, 0, triggers);
  const reading = tutStep(start, world, false, 1, triggers);
  assert.equal(reading.age, 1);
  world.status = 'choosing';
  const choosing = tutStep(reading, world, false, 5, triggers);
  assert.equal(choosing.active, reading.active);
  assert.equal(choosing.age, reading.age);
  world.status = 'playing';
  assert.equal(tutStep(reading, world, false, 1.99, triggers).active, 'tut.red');
  assert.equal(tutStep(reading, world, false, 2, triggers).active, null);
});

test('tutorial: a done action removes its prompt', () => {
  const world = tutorialWorld();
  world.stats.kills = 8;
  world.stats.joshCollected = 5;
  const alreadyMoved = tutStep(tutStart([]), world, true, 3, []);
  const triggers: readonly PromptTrigger[] = [{
    id: 'tut.josh', seconds: 10, when: () => true,
    done: (world, start, movedSeconds) => world.stats.kills > start.kills
      || world.stats.joshCollected > start.joshCollected
      || movedSeconds - start.movedSeconds >= 1,
  }];
  const start = tutStep(alreadyMoved, world, false, 0, triggers);
  const reading = tutStep(start, world, true, 0.5, triggers);
  assert.equal(reading.active, 'tut.josh');
  assert.equal(tutStep(reading, world, true, 0.5, triggers).active, null);
  world.stats.joshCollected += 1;
  assert.equal(tutStep(reading, world, false, 0, triggers).active, null);
});

test('tutorial: shown ids are added to seen', () => {
  const world = tutorialWorld();
  const triggers: readonly PromptTrigger[] = [{ id: 'tut.move', seconds: 1, when: () => true }];
  const start = tutStart(['prior', 'prior']);
  const shown = tutStep(start, world, false, 0, triggers);
  assert.deepEqual(start.seen, ['prior']);
  assert.deepEqual(shown.seen, ['prior', 'tut.move']);
  const ended = tutStep(shown, world, false, 1, triggers);
  assert.equal(tutStep(ended, world, false, 0, triggers), ended);

  const save = newSave();
  save.seen = ['from.newer.save', 'tut.move'];
  const merged = tutSeen(ended, save);
  assert.notEqual(merged, save);
  assert.deepEqual(save.seen, ['from.newer.save', 'tut.move']);
  assert.deepEqual(merged.seen, ['from.newer.save', 'tut.move', 'prior']);
});

test('tutorial: move prompt starts on mission one', () => {
  const start = tutStart([]);
  const laterMission = tutorialWorld(2);
  laterMission.tick = 1;
  assert.equal(tutStep(start, laterMission, false, 0).active, null);
  const world = tutorialWorld();
  assert.equal(tutStep(start, world, false, 0).active, null);
  world.tick = 1;
  const move = tutStep(start, world, false, 0);
  assert.equal(move.active, 'tut.move');

  const ambling = tutStep(move, world, true, 0.5);
  assert.equal(tutStep(ambling, world, false, 0.5).active, 'tut.move');
  assert.equal(tutStep(ambling, world, true, 0.5).active, null);
  assert.equal(tutStep(move, world, false, 7.99).active, 'tut.move');
  assert.equal(tutStep(move, world, false, 8).active, null);
});

test('tutorial: josh prompt waits for a near drop', () => {
  const world = tutorialWorld(2);
  const start = tutStart([]);
  const { x, y } = world.p.pos;
  world.stats.joshCollected = 25;
  world.pickups = [
    { kind: 'dawai', pos: { x, y }, value: 1 },
    { kind: 'josh', pos: { x: x + 221, y }, value: 1 },
  ];
  assert.equal(tutStep(start, world, false, 0).active, null);
  world.pickups.push({ kind: 'josh', pos: { x: x + 220, y }, value: 1 });
  const josh = tutStep(start, world, false, 0);
  assert.equal(josh.active, 'tut.josh');
  assert.equal(tutStep(josh, world, false, 5.99).active, 'tut.josh');
  assert.equal(tutStep(josh, world, false, 6).active, null);
  world.stats.joshCollected++;
  assert.equal(tutStep(josh, world, false, 0).active, null);
});

test('tutorial: cover prompt needs fire and a rock', () => {
  const world = tutorialWorld(2);
  const start = tutStart([]);
  const { x, y } = world.p.pos;
  const shot: Shot = { side: 'them', pos: { x, y }, vel: { x: 0, y: 1 }, damage: 1, pierce: 0, life: 1, r: 1, hit: [] };
  world.shots = [shot];
  world.m = { ...world.m, obstacles: [{ kind: 'rock', pos: { x: x + 251, y }, r: 40 }] };
  assert.equal(tutStep(start, world, false, 0).active, null);

  world.m = { ...world.m, obstacles: [{ kind: 'rock', pos: { x: x + 250, y }, r: 40 }] };
  world.shots = [];
  assert.equal(tutStep(start, world, false, 0).active, null);
  world.shots = [{ ...shot, side: 'us' }];
  assert.equal(tutStep(start, world, false, 0).active, null);

  world.shots = [shot];
  const cover = tutStep(start, world, false, 0);
  assert.equal(cover.active, 'tut.cover');
  assert.equal(tutStep(cover, world, false, 6).active, null);

  world.shots = [];
  const sniper = spawn(world, 'sniper', { x: x + 800, y }, 0, false);
  sniper.aimAt = { x, y };
  assert.equal(tutStep(tutStart(['tut.red']), world, false, 0).active, 'tut.cover');
});

test('tutorial: red prompt starts at first warning', () => {
  const world = tutorialWorld();
  const start = tutStart([]);
  world.tick = 1;
  const blast: Blast = { side: 'us', pos: { ...world.p.pos }, r: 80, damage: 1, fuse: 2, total: 2, tag: 'mortar' };
  world.blasts = [blast];
  const moving = tutStep(start, world, false, 0);
  assert.equal(moving.active, 'tut.move');

  world.blasts = [{ ...blast, side: 'them' }];
  assert.equal(tutStep(start, world, false, 0).active, 'tut.red');
  const warning = tutStep(moving, world, false, 0);
  assert.equal(warning.active, 'tut.red');
  assert.deepEqual(warning.seen, ['tut.move', 'tut.red']);

  world.blasts = [];
  const sniper = spawn(world, 'sniper', { x: world.p.pos.x + 800, y: world.p.pos.y }, 0, false);
  sniper.aimAt = { ...world.p.pos };
  assert.equal(tutStep(start, world, false, 0).active, 'tut.red');
});

test('tutorial: a new enemy kind in view shows its line', () => {
  const world = tutorialWorld(2);
  const start = tutStart([]);
  const { x, y } = world.p.pos;
  const drone = spawn(world, 'drone', { x: x + 421, y }, 0, false);
  assert.equal(tutStep(start, world, false, 0).active, null);
  drone.pos.x = x + 420;
  const shown = tutStep(start, world, false, 0);
  assert.equal(shown.active, 'foe.drone');
  assert.equal(tutStep(shown, world, false, 3.99).active, 'foe.drone');
  assert.equal(tutStep(shown, world, false, 4).active, null);

  world.m = { ...world.m, modifiers: { ...world.m.modifiers, night: { vision: 150, flareEvery: 10, flareFor: 2 } } };
  assert.equal(tutStep(start, world, false, 0).active, null);
  drone.pos.x = x + 150;
  assert.equal(tutStep(start, world, false, 0).active, 'foe.drone');
});

test('tutorial: two new kinds show one after another', () => {
  const world = tutorialWorld(2);
  const { x, y } = world.p.pos;
  const tez = spawn(world, 'tez', { x: x + 100, y }, 0, false);
  spawn(world, 'sipahi', { x: x + 100, y }, 0, false);
  const first = tutStep(tutStart([]), world, false, 0);
  assert.equal(first.active, 'foe.sipahi');
  assert.deepEqual(first.seen, ['foe.sipahi']);
  const ended = tutStep(first, world, false, 4);
  assert.equal(ended.active, null);
  const waiting = tutStep(ended, world, false, 1.99);
  assert.equal(waiting.active, null);

  tez.hp = 0;
  const absent = tutStep(waiting, world, false, 0.01);
  assert.equal(absent.active, null);
  spawn(world, 'tez', { x: x + 100, y }, 0, false);
  const second = tutStep(absent, world, false, 0);
  assert.equal(second.active, 'foe.tez');
  assert.deepEqual(second.seen, ['foe.sipahi', 'foe.tez']);

  world.blasts.push({ side: 'them', pos: { x, y }, r: 80, damage: 1, fuse: 2, total: 2, tag: 'shell' });
  assert.equal(tutStep(waiting, world, false, 0).active, 'tut.red');
});

test('tutorial: retains a brief sighting during a warning and card choice', () => {
  const world = tutorialWorld(2);
  world.blasts.push({ side: 'them', pos: { ...world.p.pos }, r: 80, damage: 1, fuse: 2, total: 2, tag: 'shell' });
  const save = newSave();
  const warning = tutStep(tutStart(save.seen), world, false, 0);
  assert.equal(warning.active, 'tut.red');

  world.status = 'choosing';
  const { x, y } = world.p.pos;
  const top = spawn(world, 'top', { x: x + 120, y }, 0, false);
  const choosing = tutStep(warning, world, false, 0);
  assert.equal(choosing.active, 'tut.red');
  assert.equal(choosing.cardArrow, true);
  const saved = tutSeen(choosing, save);
  assert.ok(!saved.seen.includes('foe.top'));
  assert.equal(tutStep(tutStart(saved.seen), tutorialWorld(3), false, 0).active, null);

  top.pos.x = x + 500;
  world.blasts.length = 0;
  world.status = 'playing';
  const resumed = tutStep(choosing, world, false, 0);
  assert.equal(resumed.cardArrow, false);
  const ended = tutStep(resumed, world, false, 6);
  const shown = tutStep(ended, world, false, 2);
  assert.equal(shown.active, 'foe.top');
  assert.deepEqual(tutSeen(shown, save).seen, ['tut.red', 'cards', 'foe.top']);
  top.pos.x = x + 120;
  assert.equal(tutStep(tutStep(shown, world, false, 4), world, false, 2).active, null);
});

test('tutorial: arrow shows on the first cards only', () => {
  const world = tutorialWorld();
  world.tick = 1;
  const prompt = tutStep(tutStart([]), world, false, 0);
  assert.equal(prompt.active, 'tut.move');
  world.status = 'choosing';
  const choosing = tutStep(prompt, world, false, 0);
  assert.equal(choosing.cardArrow, true);
  assert.equal(choosing.active, 'tut.move');
  assert.deepEqual(choosing.seen, ['tut.move', 'cards']);
  assert.equal(tutStep(choosing, world, false, 20), choosing);

  world.status = 'playing';
  const resumed = tutStep(choosing, world, false, 0);
  assert.equal(resumed.cardArrow, false);
  assert.equal(resumed.active, 'tut.move');
  world.status = 'choosing';
  assert.equal(tutStep(resumed, world, false, 0).cardArrow, false);
  assert.equal(tutStep(tutStart(['cards']), world, false, 0).cardArrow, false);
});

test('tutorial: main keeps seen lines', () => {
  const source = readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8');
  assert.equal(source.match(/\btutSeen\(/g)?.length, 3);
  const confirm = source.slice(source.indexOf('function pauseAction'), source.indexOf('function pausedObjective'));
  // A restart must both retain real lessons and preserve the original mode.
  // A profiling run must never mark a campaign tutorial as seen.
  const restart = confirm.slice(confirm.indexOf("pauseState.kind === 'confirm'"), confirm.indexOf("action === 'leave'"));
  const leave = confirm.slice(confirm.indexOf("action === 'leave'"));
  const record = /if \(!stressRun\) keepLessons\(tutSeen\(tutorial, save\)\);/;
  assert.match(restart, record);
  assert.match(restart, /keepLessons\(tutSeen\(tutorial, save\)\);\s+return start\(world\.m\.id, stressRun\);/);
  assert.match(leave, record);
  assert.match(leave, /keepLessons\(tutSeen\(tutorial, save\)\);\s+stressRun = false;\s+screen = leaveMission\(save\)\.screen;/);
  assert.match(source, /endMission\(earnings\.save, run, summary\.byKind\)[^]*?tutSeen\(tutorial, settled.save\)[^]*?persist\(\)/);
});

test('tutorial: first red warning halves time for one second', () => {
  const world = tutorialWorld(2);
  world.blasts.push({ side: 'them', pos: { ...world.p.pos }, r: 80, damage: 1, fuse: 2, total: 2, tag: 'shell' });
  const warning = tutStep(tutStart([]), world, false, 0);
  assert.equal(timeScale(warning), 0.5);
  const halfSecond = tutStep(warning, world, false, 0.5);
  assert.equal(timeScale(halfSecond), 0.5);
  const oneSecond = tutStep(halfSecond, world, false, 0.5);
  assert.equal(oneSecond.active, 'tut.red');
  assert.equal(timeScale(oneSecond), 1);
  assert.equal(timeScale(tutStep(tutStart(['tut.red']), world, false, 0)), 1);
});

test('tutorial: half scale gives half the ticks', () => {
  for (const rate of [10, 30, 60, 120]) {
    let loop = loopFrame(loopNew(), 0).loop;
    let ticks = 0;
    for (let step = 1; step <= rate; step++) {
      const frame = loopFrame(loop, step * 1000 / rate, 0.5);
      loop = frame.loop;
      ticks += frame.ticks;
    }
    assert.equal(ticks, 15);
    for (let step = 1; step <= rate; step++) {
      const frame = loopFrame(loop, 1000 + step * 1000 / rate);
      loop = frame.loop;
      ticks += frame.ticks;
    }
    assert.equal(ticks, 45);
  }
  assert.match(readFileSync(new URL('../../src/web/main.ts', import.meta.url), 'utf8'), /timeScale\(tutorial\)/);
});

test('tutorial: fifteen slow ticks use exactly one second of warning time', () => {
  const world = tutorialWorld(2);
  world.blasts.push({ side: 'them', pos: { ...world.p.pos }, r: 80, damage: 1, fuse: 2, total: 2, tag: 'shell' });
  let state = tutStep(tutStart([]), world, false, 0);
  for (let tick = 0; tick < 15; tick++) {
    assert.equal(timeScale(state), 0.5);
    state = tutStep(state, world, false, 1 / 15);
  }
  assert.equal(timeScale(state), 1);
});
