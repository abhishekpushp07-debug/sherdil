import { pop, push, top } from '../../src/app/stack.ts';
import { createSaver, newSave } from '../../src/app/save.ts';
import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createTitleController, driftPos, flakes, titleWorld } from '../../src/app/title.ts';
import { VIEW } from '../../src/core/data/arsenal.ts';

test('title scene: no enemies', () => {
  const world = titleWorld();
  assert.equal(world.m.id, 1);
  assert.equal(world.tick, 0);
  assert.deepEqual(world.p.pos, world.m.start);
  assert.deepEqual(world.loadout, { weapons: ['insas'], passives: [], saathi: [] });
  assert.ok(world.m.obstacles.length > 0);
  assert.deepEqual(world.enemies, []);
  assert.deepEqual(world.shots, []);
  assert.deepEqual(world.blasts, []);
});

test('title drift: slow', () => {
  const start = Object.freeze({ x: 700, y: 940 });
  const period = 64;
  const step = 1 / 8;
  assert.deepEqual(driftPos(0, start), start);
  assert.deepEqual(driftPos(period, start), start);
  assert.notDeepEqual(driftPos(period / 4, start), start);
  let before = driftPos(0, start);
  for (let time = step; time <= period; time += step) {
    const after = driftPos(time, start);
    assert.ok(Math.hypot(after.x - start.x, after.y - start.y) <= 300);
    assert.ok(Math.hypot(after.x - before.x, after.y - before.y) <= 20 * step);
    before = after;
  }
});

test('title snow: on screen', () => {
  let wrapped = false;
  for (const time of [-31.75, 0, 7.25, 101.75]) {
    const first = flakes(time);
    const second = flakes(time + 1);
    assert.equal(first.length, 120);
    assert.deepEqual(first, flakes(time));
    assert.deepEqual(first, flakes(time + VIEW.h));
    for (const [i, flake] of first.entries()) {
      const after = second[i];
      assert.ok(after);
      assert.ok(flake.x >= 0 && flake.x < VIEW.w);
      assert.ok(flake.y >= 0 && flake.y < VIEW.h);
      assert.ok(flake.size > 0);
      assert.equal(after.x, flake.x);
      assert.equal(after.size, flake.size);
      if (after.y < flake.y) wrapped = true;
      const distance = (after.y - flake.y + VIEW.h) % VIEW.h;
      assert.ok(distance >= 30 - 1e-9 && distance <= 60 + 1e-9);
    }
  }
  assert.ok(wrapped, 'flakes return to the top');
});

test('title buttons: play', () => {
  const title = createTitleController(key => key);
  assert.deepEqual(title.action('menu.play'), { kind: 'play' });
  assert.deepEqual(title.action(''), { kind: 'stay' });
});

test('title buttons: language', () => {
  let save = newSave();
  const title = createTitleController(key => key);
  for (const lang of [1, 2, 0]) {
    const result = title.action('settings.lang', save);
    assert.equal(result.kind, 'language');
    save = result.save;
    assert.equal(save.lang, lang);
  }
});

test('title buttons: settings', () => {
  const title = createTitleController(key => key);
  const result = title.action('menu.settings');
  assert.equal(result.kind, 'push');
  const settings = push(['title'], result.id);
  assert.equal(top(settings), 'settings');
  assert.deepEqual(pop(settings), ['title']);
  assert.deepEqual(pop(pop(settings)), ['title']);
  const writes: number[] = [];
  const saver = createSaver(save => { writes.push(save.lang); }, () => {});
  const language = title.action('settings.lang', newSave());
  assert.equal(language.kind, 'language');
  saver.change(language.save);
  saver.flush();
  saver.flush();
  assert.deepEqual(writes, [1]);
});
