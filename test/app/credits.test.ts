import assert from 'node:assert/strict';
import { test } from 'node:test';
import { createCreditsController } from '../../src/app/credits.ts';
import { newSave } from '../../src/app/save.ts';
import { SCREENS } from '../../src/app/screens.ts';
import { STRINGS } from '../../src/core/data/strings.ts';
import type { Ctx } from '../../src/render/primitives.ts';

test('credits: roll draws three lines and keeps Back fixed', () => {
  const names = ['app.tribute', 'app.fiction', 'credits.respect', 'menu.skip'];
  const positions = new Map<string, number>();
  const offsets: number[] = [];
  const noop = () => {};
  let offset = 0;
  const ctx = {
    save: () => offsets.push(offset), restore: () => { offset = offsets.pop()!; },
    beginPath: noop, rect: noop, roundRect: noop, clip: noop, stroke: noop, fill: noop, fillRect: noop,
    translate: (_x: number, y: number) => { offset += y; },
    createLinearGradient: () => ({ addColorStop: noop }),
    measureText: (value: string) => ({ width: value.length * 9 }),
    fillText: (value: string, _x: number, y: number) => positions.set(value, offset + y),
  } as unknown as Ctx;
  const credits = createCreditsController({ t: key => key });
  credits.enter();
  assert.equal(credits.tick(2), null);
  credits.startRoll();
  assert.deepEqual(credits.tick(17), { y: 260, done: false });
  credits.draw?.(ctx, 17_000);
  assert.deepEqual([...positions.keys()], names);
  const first = new Map(positions);
  credits.tick(18);
  credits.draw?.(ctx, 18_000);
  for (const name of names.slice(0, 3)) assert.equal(positions.get(name), first.get(name)! - 60);
  assert.equal(positions.get('menu.skip'), first.get('menu.skip'));
  assert.deepEqual(credits.tick(100), { y: -630, done: true });
  credits.leave();
  assert.equal(credits.tick(100), null);
});

test('credits: replay buttons follow campaign wins', () => {
  const save = newSave();
  const credits = createCreditsController({ t: key => key, getSave: () => save });
  const flag = 'credits.replayFlag', homecoming = 'credits.replayHomecoming';
  for (const key of [flag, homecoming]) {
    assert.equal(STRINGS[key]?.length, 3);
    assert.ok(STRINGS[key]?.every(text => text.trim()));
    assert.ok(SCREENS.find(screen => screen.id === 'credits')?.elements.some(element => element.content === key));
    assert.deepEqual(credits.action(key), { kind: 'stay' });
  }
  assert.equal(credits.takeReplay(), null);
  save.stars[10] = 1;
  assert.deepEqual(credits.action(flag), { kind: 'push', id: 'flag' });
  credits.leave();
  assert.equal(credits.takeReplay(), 'flag');
  assert.equal(credits.takeReplay(), null);
  assert.deepEqual(credits.action(homecoming), { kind: 'stay' });
  save.stars[20] = 1;
  assert.deepEqual(credits.action(homecoming), { kind: 'push', id: 'story' });
  assert.equal(credits.takeReplay(), 'homecoming');
});

test('credits: ending roll waits two seconds', () => {
  const ending = createCreditsController({ t: key => key, fromEnding: true });
  ending.enter();
  ending.tick(1.9);
  assert.deepEqual(ending.action('menu.back'), { kind: 'stay' });
  assert.deepEqual(ending.action('credits.skip'), { kind: 'stay' });
  ending.tick(2);
  assert.deepEqual(ending.action('menu.back'), { kind: 'pop' });
  assert.deepEqual(ending.action('credits.skip'), { kind: 'pop' });
  ending.leave();
  assert.deepEqual(ending.action('menu.back'), { kind: 'pop' });
  ending.enter();
  assert.deepEqual(ending.action('menu.back'), { kind: 'stay' });

  const settings = createCreditsController({ t: key => key });
  settings.enter();
  assert.deepEqual(settings.action('menu.back'), { kind: 'pop' });
  settings.startRoll();
  assert.deepEqual(settings.action('menu.back'), { kind: 'stay' });
});
